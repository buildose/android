package com.buildose.android.ui.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.buildose.android.data.CatalogRepository
import com.buildose.android.data.IdeaBoard
import com.buildose.android.data.ProductItem
import com.buildose.android.data.ProjectSummary
import com.buildose.android.data.ProjectsRepository
import com.buildose.android.data.RelatedFilterMode
import com.buildose.android.data.Result
import com.buildose.android.data.SavedProductsRepository
import kotlinx.coroutines.Job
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
    val savedProductIds: Set<String> = emptySet(),
    val ideaBoards: List<IdeaBoard> = emptyList(),
    val brandProducts: List<ProductItem> = emptyList(),
    val relatedProducts: List<ProductItem> = emptyList(),
    val relatedMode: RelatedFilterMode = RelatedFilterMode.SIMILAR,
    val isLoadingRelated: Boolean = false,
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
  private var relatedJob: Job? = null

  init {
    savedProductsRepository?.recordViewed(productId)
    observeSaved()
    loadProduct()
  }

  private fun observeSaved() {
    val repo = savedProductsRepository ?: return
    viewModelScope.launch {
      repo.savedIds.collectLatest { ids ->
        val current = _uiState.value as? ProductDetailUiState.Success ?: return@collectLatest
        _uiState.value = current.copy(
          isSaved = productId in ids,
          savedProductIds = ids,
        )
      }
    }
    viewModelScope.launch {
      repo.ideaBoards.collectLatest { boards ->
        val current = _uiState.value as? ProductDetailUiState.Success ?: return@collectLatest
        _uiState.value = current.copy(ideaBoards = boards)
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

  fun toggleSaved(targetProductId: String = productId) {
    savedProductsRepository?.toggleSaved(targetProductId, isAuthenticated)
  }

  fun toggleProductInBoard(boardId: String, targetProductId: String) {
    savedProductsRepository?.toggleProductInBoard(boardId, targetProductId, isAuthenticated)
  }

  fun createBoardAndSave(name: String, targetProductId: String) {
    val created = savedProductsRepository?.createBoard(
      name = name,
      initialProductId = targetProductId,
      isAuthenticated = isAuthenticated,
    )
    if (created != null) {
      val current = _uiState.value as? ProductDetailUiState.Success ?: return
      _uiState.value = current.copy(actionFeedback = "Saved to board \"${created.name}\"")
    }
  }

  fun selectRelatedMode(mode: RelatedFilterMode) {
    val current = _uiState.value as? ProductDetailUiState.Success ?: return
    if (current.relatedMode == mode && current.relatedProducts.isNotEmpty()) return
    _uiState.value = current.copy(relatedMode = mode, isLoadingRelated = true)
    loadRelatedFor(current.product, mode)
  }

  private fun loadRelatedFor(product: ProductItem, mode: RelatedFilterMode) {
    relatedJob?.cancel()
    relatedJob = viewModelScope.launch {
      val brandDeferred = async {
        catalogRepository.getRelatedProducts(product.id, RelatedFilterMode.BRAND, first = 12)
      }
      val relatedDeferred = async {
        catalogRepository.getRelatedProducts(product.id, mode, first = 20)
      }

      val brandResult = brandDeferred.await()
      val relatedResult = relatedDeferred.await()

      val latest = _uiState.value as? ProductDetailUiState.Success ?: return@launch
      if (latest.product.id != product.id) return@launch
      _uiState.value = latest.copy(
        brandProducts = (brandResult as? Result.Success)?.data?.products ?: latest.brandProducts,
        relatedProducts = if (latest.relatedMode == mode) {
          (relatedResult as? Result.Success)?.data?.products.orEmpty()
        } else {
          latest.relatedProducts
        },
        isLoadingRelated = false,
      )
    }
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
        is Result.Success -> {
          val loadedProduct = productResult.data
          val currentSaved = savedProductsRepository?.savedIds?.value ?: emptySet()
          val currentBoards = savedProductsRepository?.ideaBoards?.value.orEmpty()
          loadRelatedFor(loadedProduct, RelatedFilterMode.SIMILAR)
          ProductDetailUiState.Success(
            product = loadedProduct,
            projects = (projectsResult as? Result.Success)?.data.orEmpty(),
            isSaved = (productId in currentSaved) || loadedProduct.isFavorited,
            savedProductIds = currentSaved,
            ideaBoards = currentBoards,
            isLoadingRelated = true,
          )
        }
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
