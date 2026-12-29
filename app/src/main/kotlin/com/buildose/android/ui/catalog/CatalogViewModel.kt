package com.buildose.android.ui.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buildose.android.data.BrandSummary
import com.buildose.android.data.CatalogCategory
import com.buildose.android.data.CatalogFacet
import com.buildose.android.data.CatalogRepository
import com.buildose.android.data.IdeaBoard
import com.buildose.android.data.ProductItem
import com.buildose.android.data.ProductSortOption
import com.buildose.android.data.ProjectSummary
import com.buildose.android.data.ProjectsRepository
import com.buildose.android.data.Result
import com.buildose.android.data.SavedProductsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch

sealed interface CatalogUiState {
  data object Loading : CatalogUiState
  data class Error(val throwable: Throwable) : CatalogUiState
  data class Success(
    val categories: List<CatalogCategory>,
    val brands: List<BrandSummary>,
    val products: List<ProductItem>,
    val totalCount: Int = 0,
    val selectedCategoryId: String? = null,
    val selectedSubcategoryId: String? = null,
    val selectedBrandId: String? = null,
    val searchQuery: String = "",
    val sortBy: ProductSortOption = ProductSortOption.RELEVANCE,
    val savedOnly: Boolean = false,
    val isGridView: Boolean = true,
    val facets: List<CatalogFacet> = emptyList(),
    val selectedSpecFilters: Map<String, List<String>> = emptyMap(),
    val availableSwatchColors: List<String> = emptyList(),
    val selectedSwatchColors: List<String> = emptyList(),
    val savedProductIds: Set<String> = emptySet(),
    val ideaBoards: List<IdeaBoard> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val compareProductIds: List<String> = emptyList(),
    val compareSkuSelections: Map<String, String> = emptyMap(),
    val compareProductDetails: Map<String, ProductItem> = emptyMap(),
    val isLoadingCompareDetails: Boolean = false,
    val activeProject: ProjectSummary? = null,
    val isRefreshingProducts: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNextPage: Boolean = false,
    val endCursor: String? = null,
    val productsError: String? = null,
    val actionFeedback: String? = null,
  ) : CatalogUiState
}

private data class CatalogFilterTrigger(
  val categoryId: String?,
  val brandId: String?,
  val search: String,
  val sortBy: ProductSortOption,
  val savedOnly: Boolean,
  val specFilters: Map<String, List<String>>,
  val swatchColors: List<String>,
  val nonce: Int,
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class CatalogViewModel(
  private val catalogRepository: CatalogRepository,
  private val savedProductsRepository: SavedProductsRepository? = null,
  private val projectsRepository: ProjectsRepository? = null,
) : ViewModel() {

  private val _uiState = MutableStateFlow<CatalogUiState>(CatalogUiState.Loading)
  val uiState: StateFlow<CatalogUiState> = _uiState.asStateFlow()

  private val filterTrigger = MutableStateFlow(
    CatalogFilterTrigger(null, null, "", ProductSortOption.RELEVANCE, false, emptyMap(), emptyList(), 0),
  )
  private var isAuthenticated: Boolean = false
  private var triggerNonce = 0
  private var facetsJob: Job? = null
  private var loadMoreJob: Job? = null

  init {
    observeSavedState()
    observeFilters()
    loadCatalog()
  }

  private fun observeSavedState() {
    val repo = savedProductsRepository ?: return
    viewModelScope.launch {
      repo.savedIds.collectLatest { ids ->
        val current = _uiState.value as? CatalogUiState.Success ?: return@collectLatest
        _uiState.value = current.copy(savedProductIds = ids)
        if (current.savedOnly) {
          emitTrigger(current.copy(savedProductIds = ids))
        }
      }
    }
    viewModelScope.launch {
      repo.recentSearches.collectLatest { recents ->
        val current = _uiState.value as? CatalogUiState.Success ?: return@collectLatest
        _uiState.value = current.copy(recentSearches = recents)
      }
    }
    viewModelScope.launch {
      repo.ideaBoards.collectLatest { boards ->
        val current = _uiState.value as? CatalogUiState.Success ?: return@collectLatest
        _uiState.value = current.copy(ideaBoards = boards)
      }
    }
  }

  private fun refreshFacets(
    categoryId: String?,
    brandId: String?,
    search: String?,
  ) {
    facetsJob?.cancel()
    facetsJob = viewModelScope.launch {
      val result = catalogRepository.getCatalogFacets(
        categoryId = categoryId,
        brandId = brandId,
        search = search,
      )
      val current = _uiState.value as? CatalogUiState.Success ?: return@launch
      if (result is Result.Success) {
        _uiState.value = current.copy(facets = result.data)
      }
    }
  }

  private fun observeFilters() {
    viewModelScope.launch {
      filterTrigger
        .drop(1)
        .debounce { if (it.search.isNotBlank()) 180L else 0L }
        .distinctUntilChanged()
        .flatMapLatest { req ->
          flow {
            val current = _uiState.value as? CatalogUiState.Success ?: return@flow
            _uiState.value = current.copy(isRefreshingProducts = true, productsError = null)
            val result = if (req.savedOnly) {
              val ids = current.savedProductIds.toList()
              val byIds = catalogRepository.getProductsByIds(ids)
              when (byIds) {
                is Result.Success -> Result.Success(
                  com.buildose.android.data.CatalogSearchResult(
                    products = byIds.data,
                    totalCount = byIds.data.size,
                    hasNextPage = false,
                    endCursor = null,
                  ),
                )
                is Result.Failure -> byIds
              }
            } else {
              catalogRepository.searchProducts(
                categoryId = req.categoryId,
                brandId = req.brandId,
                search = req.search,
                sortBy = req.sortBy,
                specFilters = req.specFilters,
                swatchColors = req.swatchColors,
              )
            }
            emit(result)
          }
        }
        .collectLatest { result ->
          val latest = _uiState.value as? CatalogUiState.Success ?: return@collectLatest
          _uiState.value = when (result) {
            is Result.Success -> {
              val dynamicSwatches = result.data.products
                .flatMap { it.skus }
                .mapNotNull { it.swatchColorHex?.trim()?.takeIf { h -> h.startsWith("#") && (h.length == 7 || h.length == 9) } }
                .distinct()
                .take(12)
              val updated = latest.copy(
                products = result.data.products,
                totalCount = result.data.totalCount,
                availableSwatchColors = if (latest.selectedSwatchColors.isEmpty()) dynamicSwatches else latest.availableSwatchColors,
                isRefreshingProducts = false,
                isLoadingMore = false,
                hasNextPage = result.data.hasNextPage,
                endCursor = result.data.endCursor,
                productsError = null,
              )
              if (!updated.savedOnly) {
                refreshFacets(
                  categoryId = updated.selectedSubcategoryId ?: updated.selectedCategoryId,
                  brandId = updated.selectedBrandId,
                  search = updated.searchQuery,
                )
              }
              updated
            }
            is Result.Failure -> latest.copy(
              isRefreshingProducts = false,
              isLoadingMore = false,
              productsError = result.exception.message ?: "Failed to load products",
            )
          }
        }
    }
  }

  fun setAuthenticated(authenticated: Boolean) {
    if (isAuthenticated == authenticated) return
    isAuthenticated = authenticated
    if (authenticated) {
      viewModelScope.launch {
        savedProductsRepository?.syncWithServer(true)
        refreshActiveProject()
      }
    } else {
      val current = _uiState.value as? CatalogUiState.Success ?: return
      _uiState.value = current.copy(activeProject = null)
    }
  }

  private suspend fun refreshActiveProject() {
    val projRepo = projectsRepository ?: return
    val projectsRes = projRepo.getProjects()
    val current = _uiState.value as? CatalogUiState.Success ?: return
    if (projectsRes is Result.Success) {
      val preferredId = savedProductsRepository?.activeProjectId?.value
      val active = projectsRes.data.firstOrNull { it.id == preferredId } ?: projectsRes.data.firstOrNull()
      _uiState.value = current.copy(activeProject = active)
    }
  }

  fun loadCatalog() {
    viewModelScope.launch {
      val cachedFilters = catalogRepository.getCachedFilters()
      val cachedSearch = catalogRepository.getCachedSearch()
      if (_uiState.value !is CatalogUiState.Success && cachedFilters != null && cachedSearch != null) {
        _uiState.value = CatalogUiState.Success(
          categories = cachedFilters.categories,
          brands = cachedFilters.brands,
          products = cachedSearch.products,
          totalCount = cachedSearch.totalCount,
          savedProductIds = savedProductsRepository?.savedIds?.value ?: emptySet(),
          recentSearches = savedProductsRepository?.recentSearches?.value ?: emptyList(),
          isRefreshingProducts = true,
          hasNextPage = cachedSearch.hasNextPage,
          endCursor = cachedSearch.endCursor,
        )
      } else {
        _uiState.value = CatalogUiState.Loading
      }

      val filtersDeferred = async { catalogRepository.getCatalogFilters() }
      val productsDeferred = async { catalogRepository.searchProducts() }
      val projectsDeferred = if (isAuthenticated && projectsRepository != null) {
        async { projectsRepository.getProjects() }
      } else {
        null
      }

      val filtersResult = filtersDeferred.await()
      val productsResult = productsDeferred.await()
      val projectsResult = projectsDeferred?.await()

      _uiState.value = when {
        productsResult is Result.Failure && _uiState.value !is CatalogUiState.Success -> {
          CatalogUiState.Error(productsResult.exception)
        }
        else -> {
          val filters = (filtersResult as? Result.Success)?.data
          val searchData = (productsResult as? Result.Success)?.data
          val projects = (projectsResult as? Result.Success)?.data.orEmpty()
          val preferredId = savedProductsRepository?.activeProjectId?.value
          val activeProj = projects.firstOrNull { it.id == preferredId } ?: projects.firstOrNull()
          CatalogUiState.Success(
            categories = filters?.categories.orEmpty(),
            brands = filters?.brands.orEmpty(),
            products = searchData?.products.orEmpty(),
            totalCount = searchData?.totalCount ?: 0,
            savedProductIds = savedProductsRepository?.savedIds?.value ?: emptySet(),
            ideaBoards = savedProductsRepository?.ideaBoards?.value.orEmpty(),
            recentSearches = savedProductsRepository?.recentSearches?.value ?: emptyList(),
            activeProject = activeProj,
            isRefreshingProducts = false,
            hasNextPage = searchData?.hasNextPage ?: false,
            endCursor = searchData?.endCursor,
          ).also {
            refreshFacets(
              categoryId = null,
              brandId = null,
              search = null,
            )
          }
        }
      }
    }
  }

  fun loadMoreProducts() {
    val current = _uiState.value as? CatalogUiState.Success ?: return
    if (current.savedOnly || current.isLoadingMore || !current.hasNextPage) return
    val cursor = current.endCursor ?: return

    loadMoreJob?.cancel()
    loadMoreJob = viewModelScope.launch {
      _uiState.value = current.copy(isLoadingMore = true)
      val result = catalogRepository.searchProducts(
        categoryId = current.selectedSubcategoryId ?: current.selectedCategoryId,
        brandId = current.selectedBrandId,
        search = current.searchQuery,
        sortBy = current.sortBy,
        after = cursor,
      )
      val latest = _uiState.value as? CatalogUiState.Success ?: return@launch
      val sameQuery = latest.selectedCategoryId == current.selectedCategoryId &&
        latest.selectedSubcategoryId == current.selectedSubcategoryId &&
        latest.selectedBrandId == current.selectedBrandId &&
        latest.searchQuery == current.searchQuery &&
        latest.sortBy == current.sortBy
      _uiState.value = when {
        !sameQuery -> latest.copy(isLoadingMore = false)
        result is Result.Success -> {
          val merged = (latest.products + result.data.products).distinctBy { it.id }
          latest.copy(
            products = merged,
            totalCount = merged.size,
            hasNextPage = result.data.hasNextPage,
            endCursor = result.data.endCursor,
            isLoadingMore = false,
            productsError = null,
          )
        }
        else -> {
          val message = (result as? Result.Failure)?.exception?.message
          latest.copy(
            isLoadingMore = false,
            productsError = message ?: "Failed to load more products",
          )
        }
      }
    }
  }

  fun selectCategory(categoryId: String?) {
    val current = _uiState.value as? CatalogUiState.Success ?: return
    val nextCategory = if (current.selectedCategoryId == categoryId) null else categoryId
    val updated = current.copy(
      selectedCategoryId = nextCategory,
      selectedSubcategoryId = null,
      savedOnly = false,
    )
    _uiState.value = updated
    emitTrigger(updated)
  }

  fun selectSubcategory(subcategoryId: String?) {
    val current = _uiState.value as? CatalogUiState.Success ?: return
    val next = if (current.selectedSubcategoryId == subcategoryId) null else subcategoryId
    val updated = current.copy(selectedSubcategoryId = next, savedOnly = false)
    _uiState.value = updated
    emitTrigger(updated)
  }

  fun selectBrand(brandId: String?) {
    val current = _uiState.value as? CatalogUiState.Success ?: return
    val nextBrand = if (current.selectedBrandId == brandId) null else brandId
    val updated = current.copy(selectedBrandId = nextBrand, savedOnly = false)
    _uiState.value = updated
    emitTrigger(updated)
  }

  fun onSearchQueryChange(query: String) {
    val current = _uiState.value as? CatalogUiState.Success ?: return
    val updated = current.copy(searchQuery = query, savedOnly = false)
    _uiState.value = updated
    emitTrigger(updated)
  }

  fun submitSearch(query: String) {
    val clean = query.trim()
    if (clean.isNotEmpty()) {
      savedProductsRepository?.recordSearch(clean)
    }
    onSearchQueryChange(clean)
  }

  fun clearRecentSearches() {
    savedProductsRepository?.clearRecentSearches()
  }

  fun applyFilterOptions(sortBy: ProductSortOption, brandId: String?) {
    val current = _uiState.value as? CatalogUiState.Success ?: return
    val updated = current.copy(
      sortBy = sortBy,
      selectedBrandId = brandId,
      savedOnly = false,
    )
    _uiState.value = updated
    emitTrigger(updated)
  }

  fun applyAllFilters(
    categoryId: String?,
    subcategoryId: String?,
    brandId: String?,
    sortBy: ProductSortOption,
    specFilters: Map<String, List<String>>,
    swatchColors: List<String>,
  ) {
    val current = _uiState.value as? CatalogUiState.Success ?: return
    val updated = current.copy(
      selectedCategoryId = categoryId,
      selectedSubcategoryId = subcategoryId,
      selectedBrandId = brandId,
      sortBy = sortBy,
      selectedSpecFilters = specFilters,
      selectedSwatchColors = swatchColors,
      savedOnly = false,
    )
    _uiState.value = updated
    emitTrigger(updated)
  }

  fun toggleSavedOnly() {
    val current = _uiState.value as? CatalogUiState.Success ?: return
    val updated = current.copy(savedOnly = !current.savedOnly)
    _uiState.value = updated
    emitTrigger(updated)
  }

  fun toggleSaved(productId: String) {
    savedProductsRepository?.toggleSaved(productId, isAuthenticated)
  }

  fun toggleViewMode() {
    val current = _uiState.value as? CatalogUiState.Success ?: return
    _uiState.value = current.copy(isGridView = !current.isGridView)
  }

  fun toggleSpecFilterValue(attributeKey: String, value: String) {
    val current = _uiState.value as? CatalogUiState.Success ?: return
    val existing = current.selectedSpecFilters[attributeKey].orEmpty()
    val nextValues = if (value in existing) existing - value else existing + value
    val nextMap = if (nextValues.isEmpty()) {
      current.selectedSpecFilters - attributeKey
    } else {
      current.selectedSpecFilters + (attributeKey to nextValues)
    }
    val updated = current.copy(selectedSpecFilters = nextMap, savedOnly = false)
    _uiState.value = updated
    emitTrigger(updated)
  }

  fun toggleSwatchColor(hex: String) {
    val current = _uiState.value as? CatalogUiState.Success ?: return
    val next = if (hex in current.selectedSwatchColors) {
      current.selectedSwatchColors - hex
    } else {
      current.selectedSwatchColors + hex
    }
    val updated = current.copy(selectedSwatchColors = next, savedOnly = false)
    _uiState.value = updated
    emitTrigger(updated)
  }

  fun clearSpecFilters() {
    val current = _uiState.value as? CatalogUiState.Success ?: return
    val updated = current.copy(selectedSpecFilters = emptyMap())
    _uiState.value = updated
    emitTrigger(updated)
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
      val current = _uiState.value as? CatalogUiState.Success ?: return
      _uiState.value = current.copy(actionFeedback = "Saved to board \"${created.name}\"")
    }
  }

  fun toggleCompare(productId: String) {
    val current = _uiState.value as? CatalogUiState.Success ?: return
    val list = current.compareProductIds
    val removedId: String?
    val next = when {
      productId in list -> {
        removedId = productId
        list - productId
      }
      list.size < 3 -> {
        removedId = null
        list + productId
      }
      else -> {
        removedId = list.first()
        list.drop(1) + productId
      }
    }
    val nextSelections = if (removedId != null) {
      current.compareSkuSelections - removedId
    } else {
      current.compareSkuSelections
    }
    _uiState.value = current.copy(
      compareProductIds = next,
      compareSkuSelections = nextSelections,
    )
    if (productId in next && productId !in current.compareProductDetails) {
      fetchCompareProductDetails(listOf(productId))
    }
  }

  fun selectCompareSku(productId: String, skuId: String) {
    val current = _uiState.value as? CatalogUiState.Success ?: return
    if (current.compareSkuSelections[productId] == skuId) return
    _uiState.value = current.copy(
      compareSkuSelections = current.compareSkuSelections + (productId to skuId),
    )
  }

  fun refreshCompareDetails() {
    val current = _uiState.value as? CatalogUiState.Success ?: return
    val missingIds = current.compareProductIds.filter { it !in current.compareProductDetails }
    if (missingIds.isNotEmpty()) {
      fetchCompareProductDetails(missingIds)
    }
  }

  private fun fetchCompareProductDetails(productIds: List<String>) {
    val targetIds = productIds.distinct()
    if (targetIds.isEmpty()) return
    val current = _uiState.value as? CatalogUiState.Success ?: return
    _uiState.value = current.copy(isLoadingCompareDetails = true)
    viewModelScope.launch {
      val fetched = mutableMapOf<String, ProductItem>()
      targetIds.forEach { id ->
        val res = catalogRepository.getProductDetail(id)
        if (res is Result.Success) {
          fetched[id] = res.data
        }
      }
      val latest = _uiState.value as? CatalogUiState.Success ?: return@launch
      _uiState.value = latest.copy(
        compareProductDetails = latest.compareProductDetails + fetched,
        isLoadingCompareDetails = false,
      )
    }
  }

  fun clearCompare() {
    val current = _uiState.value as? CatalogUiState.Success ?: return
    _uiState.value = current.copy(
      compareProductIds = emptyList(),
      compareSkuSelections = emptyMap(),
      compareProductDetails = emptyMap(),
      isLoadingCompareDetails = false,
    )
  }

  fun quickPinToActiveProject(product: ProductItem) {
    val current = _uiState.value as? CatalogUiState.Success ?: return
    val project = current.activeProject ?: return
    val sku = product.skus.firstOrNull() ?: return
    viewModelScope.launch {
      val result = catalogRepository.addProjectSku(
        projectId = project.id,
        productSkuId = sku.id,
        quantity = "1",
        unit = sku.unit,
      )
      val latest = _uiState.value as? CatalogUiState.Success ?: return@launch
      val msg = when (result) {
        is Result.Success -> "Pinned ${product.name} to ${project.name}"
        is Result.Failure -> result.exception.message ?: "Unable to pin SKU"
      }
      _uiState.value = latest.copy(actionFeedback = msg)
    }
  }

  fun clearFeedback() {
    val current = _uiState.value as? CatalogUiState.Success ?: return
    _uiState.value = current.copy(actionFeedback = null)
  }

  fun resetFilters() {
    val current = _uiState.value as? CatalogUiState.Success ?: return
    val updated = current.copy(
      selectedCategoryId = null,
      selectedSubcategoryId = null,
      selectedBrandId = null,
      searchQuery = "",
      sortBy = ProductSortOption.RELEVANCE,
      selectedSpecFilters = emptyMap(),
      selectedSwatchColors = emptyList(),
      savedOnly = false,
    )
    _uiState.value = updated
    emitTrigger(updated)
  }

  fun applyExternalFilter(categoryId: String?, brandId: String?, savedOnly: Boolean = false) {
    val current = _uiState.value as? CatalogUiState.Success ?: return
    val updated = current.copy(
      selectedCategoryId = categoryId,
      selectedSubcategoryId = null,
      selectedBrandId = brandId,
      searchQuery = "",
      savedOnly = savedOnly,
    )
    _uiState.value = updated
    emitTrigger(updated)
  }

  private fun emitTrigger(state: CatalogUiState.Success) {
    triggerNonce++
    filterTrigger.value = CatalogFilterTrigger(
      categoryId = state.selectedSubcategoryId ?: state.selectedCategoryId,
      brandId = state.selectedBrandId,
      search = state.searchQuery,
      sortBy = state.sortBy,
      savedOnly = state.savedOnly,
      specFilters = state.selectedSpecFilters,
      swatchColors = state.selectedSwatchColors,
      nonce = triggerNonce,
    )
  }
}
