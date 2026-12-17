package com.buildose.android.ui.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.buildose.android.data.CatalogRepository
import com.buildose.android.data.ProductItem
import com.buildose.android.data.ProjectSummary
import com.buildose.android.data.ProjectsRepository
import com.buildose.android.data.Result
import com.buildose.android.data.SavedProductsRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

sealed interface ProductDetailUiState {
  data object Loading : ProductDetailUiState
  data class Error(val throwable: Throwable) : ProductDetailUiState
  data class Success(
    val product: ProductItem,
    val projects: List<ProjectSummary> = emptyList(),
    val isSaved: Boolean = false,
    val isSubmittingBoq: Boolean = false,
    val actionFeedback: String? = null,
  ) : ProductDetailUiState
}

class ProductDetailViewModel(
  private val productId: String,
  private val catalogRepository: CatalogRepository,
  private val projectsRepository: ProjectsRepository,
  private val savedProductsRepository: SavedProductsRepository? = null,
) : ViewModel() {

  private val _uiState = MutableStateFlow<ProductDetailUiState>(ProductDetailUiState.Loading)
  val uiState: StateFlow<ProductDetailUiState> = _uiState.asStateFlow()

  private var isAuthenticated: Boolean = false

  init {
    observeSaved()
    loadProduct()
  }

  private fun observeSaved() {
    val repo = savedProductsRepository ?: return
    viewModelScope.launch {
      repo.savedIds.collectLatest { ids ->
        val current = _uiState.value as? ProductDetailUiState.Success ?: return@collectLatest
        _uiState.value = current.copy(isSaved = productId in ids)
      }
    }
  }

  fun setAuthenticated(authenticated: Boolean) {
    val changedToAuthed = !isAuthenticated && authenticated
    isAuthenticated = authenticated
    if (changedToAuthed) {
      refreshProjects()
    } else if (!authenticated) {
      val current = _uiState.value as? ProductDetailUiState.Success ?: return
      if (current.projects.isNotEmpty()) {
        _uiState.value = current.copy(projects = emptyList())
      }
    }
  }

  fun toggleSaved() {
    savedProductsRepository?.toggleSaved(productId, isAuthenticated)
  }

  fun loadProduct() {
    viewModelScope.launch {
      val cached = catalogRepository.getCachedProduct(productId)
      val savedIds = savedProductsRepository?.savedIds?.value ?: emptySet()
      if (cached != null && _uiState.value !is ProductDetailUiState.Success) {
        _uiState.value = ProductDetailUiState.Success(
          product = cached,
          isSaved = (productId in savedIds) || cached.isFavorited,
        )
      } else if (_uiState.value !is ProductDetailUiState.Success) {
        _uiState.value = ProductDetailUiState.Loading
      }

      val productDeferred = async { catalogRepository.getProductDetail(productId) }
      val projectsDeferred = if (isAuthenticated) {
        async { projectsRepository.getProjects() }
      } else {
        null
      }

      val productResult = productDeferred.await()
      val projectsResult = projectsDeferred?.await()

      _uiState.value = when (productResult) {
        is Result.Success -> ProductDetailUiState.Success(
          product = productResult.data,
          projects = (projectsResult as? Result.Success)?.data.orEmpty(),
          isSaved = (productId in (savedProductsRepository?.savedIds?.value ?: emptySet())) ||
            productResult.data.isFavorited,
        )
        is Result.Failure -> {
          if (_uiState.value is ProductDetailUiState.Success) {
            _uiState.value
          } else {
            ProductDetailUiState.Error(productResult.exception)
          }
        }
      }
    }
  }

  private fun refreshProjects() {
    viewModelScope.launch {
      val result = projectsRepository.getProjects()
      val current = _uiState.value as? ProductDetailUiState.Success ?: return@launch
      if (result is Result.Success) {
        _uiState.value = current.copy(projects = result.data)
      }
    }
  }

  fun addToProjectBoq(
    project: ProjectSummary,
    skuId: String,
    quantity: String,
    unit: String,
    notes: String? = null,
  ) {
    val current = _uiState.value as? ProductDetailUiState.Success ?: return
    savedProductsRepository?.setActiveProjectId(project.id)
    viewModelScope.launch {
      _uiState.value = current.copy(isSubmittingBoq = true, actionFeedback = null)
      val result = catalogRepository.addProjectSku(
        projectId = project.id,
        productSkuId = skuId,
        quantity = quantity,
        unit = unit,
        notes = notes,
      )
      val latest = _uiState.value as? ProductDetailUiState.Success ?: return@launch
      _uiState.value = when (result) {
        is Result.Success -> latest.copy(
          isSubmittingBoq = false,
          actionFeedback = "Added to ${project.name} BOQ",
        )
        is Result.Failure -> latest.copy(
          isSubmittingBoq = false,
          actionFeedback = result.exception.message ?: "Failed to add SKU to project",
        )
      }
    }
  }

  fun clearFeedback() {
    val current = _uiState.value as? ProductDetailUiState.Success ?: return
    _uiState.value = current.copy(actionFeedback = null)
  }

  class Factory(
    private val productId: String,
    private val catalogRepository: CatalogRepository,
    private val projectsRepository: ProjectsRepository,
    private val savedProductsRepository: SavedProductsRepository? = null,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return ProductDetailViewModel(
        productId = productId,
        catalogRepository = catalogRepository,
        projectsRepository = projectsRepository,
        savedProductsRepository = savedProductsRepository,
      ) as T
    }
  }
}
