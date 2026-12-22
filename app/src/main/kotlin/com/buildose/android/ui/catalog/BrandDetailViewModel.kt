package com.buildose.android.ui.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.buildose.android.data.BrandDetailData
import com.buildose.android.data.CatalogRepository
import com.buildose.android.data.IdeaBoard
import com.buildose.android.data.ProductItem
import com.buildose.android.data.Result
import com.buildose.android.data.SavedProductsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

sealed interface BrandDetailUiState {
  data object Loading : BrandDetailUiState
  data class Error(val throwable: Throwable) : BrandDetailUiState
  data class Success(
    val brand: BrandDetailData,
    val selectedCategoryId: String? = null,
    val savedProductIds: Set<String> = emptySet(),
    val ideaBoards: List<IdeaBoard> = emptyList(),
    val isLoadingMore: Boolean = false,
    val actionFeedback: String? = null,
  ) : BrandDetailUiState
}

class BrandDetailViewModel(
  private val brandId: String,
  private val catalogRepository: CatalogRepository,
  private val savedProductsRepository: SavedProductsRepository? = null,
) : ViewModel() {

  private val _uiState = MutableStateFlow<BrandDetailUiState>(BrandDetailUiState.Loading)
  val uiState: StateFlow<BrandDetailUiState> = _uiState.asStateFlow()

  private var isAuthenticated: Boolean = false

  init {
    observeSaved()
    loadBrand()
  }

  private fun observeSaved() {
    val repo = savedProductsRepository ?: return
    viewModelScope.launch {
      repo.savedIds.collectLatest { ids ->
        val current = _uiState.value as? BrandDetailUiState.Success ?: return@collectLatest
        _uiState.value = current.copy(savedProductIds = ids)
      }
    }
    viewModelScope.launch {
      repo.ideaBoards.collectLatest { boards ->
        val current = _uiState.value as? BrandDetailUiState.Success ?: return@collectLatest
        _uiState.value = current.copy(ideaBoards = boards)
      }
    }
  }

  fun setAuthenticated(authenticated: Boolean) {
    isAuthenticated = authenticated
  }

  fun loadBrand() {
    viewModelScope.launch {
      val cachedSummary = catalogRepository.getCachedBrandSummary(brandId)
      if (cachedSummary != null && _uiState.value !is BrandDetailUiState.Success) {
        _uiState.value = BrandDetailUiState.Success(
          brand = BrandDetailData(
            id = cachedSummary.id,
            name = cachedSummary.name,
            slug = cachedSummary.slug,
            description = cachedSummary.tagline.takeIf { it.isNotBlank() },
            isVerified = cachedSummary.isVerified,
            logoUrl = cachedSummary.logoUrl,
          ),
          savedProductIds = savedProductsRepository?.savedIds?.value ?: emptySet(),
          ideaBoards = savedProductsRepository?.ideaBoards?.value.orEmpty(),
        )
      } else if (_uiState.value !is BrandDetailUiState.Success) {
        _uiState.value = BrandDetailUiState.Loading
      }

      when (val result = catalogRepository.getBrandDetail(brandId = brandId, first = 30)) {
        is Result.Success -> {
          val latest = _uiState.value as? BrandDetailUiState.Success
          _uiState.value = BrandDetailUiState.Success(
            brand = result.data,
            selectedCategoryId = latest?.selectedCategoryId,
            savedProductIds = savedProductsRepository?.savedIds?.value ?: emptySet(),
            ideaBoards = savedProductsRepository?.ideaBoards?.value.orEmpty(),
          )
        }
        is Result.Failure -> {
          if (_uiState.value !is BrandDetailUiState.Success) {
            _uiState.value = BrandDetailUiState.Error(result.exception)
          }
        }
      }
    }
  }

  fun loadMore() {
    val current = _uiState.value as? BrandDetailUiState.Success ?: return
    if (current.isLoadingMore || !current.brand.hasNextPage) return
    val cursor = current.brand.endCursor ?: return

    viewModelScope.launch {
      _uiState.value = current.copy(isLoadingMore = true)
      when (val result = catalogRepository.getBrandDetail(brandId = brandId, first = 30, after = cursor)) {
        is Result.Success -> {
          val latest = _uiState.value as? BrandDetailUiState.Success ?: return@launch
          val merged = (latest.brand.products + result.data.products).distinctBy { it.id }
          _uiState.value = latest.copy(
            brand = latest.brand.copy(
              products = merged,
              hasNextPage = result.data.hasNextPage,
              endCursor = result.data.endCursor,
            ),
            isLoadingMore = false,
          )
        }
        is Result.Failure -> {
          val latest = _uiState.value as? BrandDetailUiState.Success ?: return@launch
          _uiState.value = latest.copy(isLoadingMore = false)
        }
      }
    }
  }

  fun selectCategory(categoryId: String?) {
    val current = _uiState.value as? BrandDetailUiState.Success ?: return
    val next = if (current.selectedCategoryId == categoryId) null else categoryId
    _uiState.value = current.copy(selectedCategoryId = next)
  }

  fun toggleSaved(productId: String) {
    savedProductsRepository?.toggleSaved(productId, isAuthenticated)
  }

  fun toggleProductInBoard(boardId: String, productId: String) {
    savedProductsRepository?.toggleProductInBoard(boardId, productId, isAuthenticated)
  }

  fun createBoardAndSave(name: String, productId: String) {
    val created = savedProductsRepository?.createBoard(
      name = name,
      initialProductId = productId,
      isAuthenticated = isAuthenticated,
    )
    if (created != null) {
      val current = _uiState.value as? BrandDetailUiState.Success ?: return
      _uiState.value = current.copy(actionFeedback = "Saved to board \"${created.name}\"")
    }
  }

  fun clearFeedback() {
    val current = _uiState.value as? BrandDetailUiState.Success ?: return
    _uiState.value = current.copy(actionFeedback = null)
  }

  class Factory(
    private val brandId: String,
    private val catalogRepository: CatalogRepository,
    private val savedProductsRepository: SavedProductsRepository? = null,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return BrandDetailViewModel(
        brandId = brandId,
        catalogRepository = catalogRepository,
        savedProductsRepository = savedProductsRepository,
      ) as T
    }
  }
}
