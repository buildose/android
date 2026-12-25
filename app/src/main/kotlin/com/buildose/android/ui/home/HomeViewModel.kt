package com.buildose.android.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buildose.android.data.AccountProfile
import com.buildose.android.data.AccountRepository
import com.buildose.android.data.BrandSummary
import com.buildose.android.data.CatalogCategory
import com.buildose.android.data.CatalogRepository
import com.buildose.android.data.HomeDiscoveryData
import com.buildose.android.data.IdeaBoard
import com.buildose.android.data.OrderSummary
import com.buildose.android.data.OrdersRepository
import com.buildose.android.data.ProductDealerItem
import com.buildose.android.data.ProductItem
import com.buildose.android.data.ProductSortOption
import com.buildose.android.data.ProjectSummary
import com.buildose.android.data.ProjectsRepository
import com.buildose.android.data.RelatedFilterMode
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

sealed interface HomeUiState {
  data object Loading : HomeUiState
  data class Error(val throwable: Throwable) : HomeUiState
  data class Success(
    val profile: AccountProfile? = null,
    val categories: List<CatalogCategory> = emptyList(),
    val brands: List<BrandSummary> = emptyList(),
    val dealers: List<ProductDealerItem> = emptyList(),
    val featuredProducts: List<ProductItem> = emptyList(),
    val newProducts: List<ProductItem> = emptyList(),
    val discovery: HomeDiscoveryData = HomeDiscoveryData(),
    val products: List<ProductItem> = emptyList(),
    val totalProductCount: Int = 0,
    val projects: List<ProjectSummary> = emptyList(),
    val orders: List<OrderSummary> = emptyList(),
    val searchQuery: String = "",
    val selectedCategoryId: String? = null,
    val selectedSubcategoryId: String? = null,
    val selectedBrandId: String? = null,
    val sortBy: ProductSortOption = ProductSortOption.RELEVANCE,
    val savedProductIds: Set<String> = emptySet(),
    val ideaBoards: List<IdeaBoard> = emptyList(),
    val recentlyViewedIds: List<String> = emptyList(),
    val personalizedSource: ProductItem? = null,
    val personalizedProducts: List<ProductItem> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val isFilteringProducts: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNextPage: Boolean = false,
    val endCursor: String? = null,
  ) : HomeUiState
}

private data class HomeFilterTrigger(
  val categoryId: String?,
  val brandId: String?,
  val search: String,
  val sortBy: ProductSortOption,
  val nonce: Int,
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class HomeViewModel(
  private val catalogRepository: CatalogRepository,
  private val projectsRepository: ProjectsRepository,
  private val ordersRepository: OrdersRepository,
  private val accountRepository: AccountRepository,
  private val savedProductsRepository: SavedProductsRepository? = null,
) : ViewModel() {

  private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
  val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

  private val filterTrigger = MutableStateFlow(
    HomeFilterTrigger(null, null, "", ProductSortOption.RELEVANCE, 0),
  )

  private var isAuthenticated: Boolean = false
  private var triggerNonce = 0
  private var personalizedJob: Job? = null
  private var loadMoreJob: Job? = null

  init {
    observeSavedState()
    observeFilterQueries()
    loadHome(showLoading = true)
  }

  private fun observeSavedState() {
    val repo = savedProductsRepository ?: return
    viewModelScope.launch {
      repo.savedIds.collectLatest { ids ->
        val current = _uiState.value as? HomeUiState.Success ?: return@collectLatest
        _uiState.value = current.copy(savedProductIds = ids)
      }
    }
    viewModelScope.launch {
      repo.recentSearches.collectLatest { recents ->
        val current = _uiState.value as? HomeUiState.Success ?: return@collectLatest
        _uiState.value = current.copy(recentSearches = recents)
      }
    }
    viewModelScope.launch {
      repo.ideaBoards.collectLatest { boards ->
        val current = _uiState.value as? HomeUiState.Success ?: return@collectLatest
        _uiState.value = current.copy(ideaBoards = boards)
      }
    }
    viewModelScope.launch {
      repo.recentlyViewedIds.collectLatest { viewed ->
        val current = _uiState.value as? HomeUiState.Success ?: return@collectLatest
        // Only update the ID list here; defer network refresh of the personalized rail
        // to loadHome()/refresh() so opening a product never triggers background Home recomposition
        // while the user is navigating or popping back.
        _uiState.value = current.copy(recentlyViewedIds = viewed)
      }
    }
  }

  private fun loadPersonalizedRail(seedProductId: String) {
    personalizedJob?.cancel()
    personalizedJob = viewModelScope.launch {
      if (isAuthenticated) {
        val forYouRes = catalogRepository.getForYou(first = 12)
        if (forYouRes is Result.Success && forYouRes.data.products.isNotEmpty()) {
          val latest = _uiState.value as? HomeUiState.Success ?: return@launch
          val cached = catalogRepository.getCachedProduct(seedProductId)
          _uiState.value = latest.copy(
            personalizedSource = cached,
            personalizedProducts = forYouRes.data.products,
          )
          return@launch
        }
      }
      val cached = catalogRepository.getCachedProduct(seedProductId)
      val source = cached ?: when (val res = catalogRepository.getProductDetail(seedProductId)) {
        is Result.Success -> res.data
        is Result.Failure -> return@launch
      }
      val related = catalogRepository.getRelatedProducts(source.id, RelatedFilterMode.SIMILAR, first = 12)
      val latest = _uiState.value as? HomeUiState.Success ?: return@launch
      if (related is Result.Success && related.data.products.isNotEmpty()) {
        _uiState.value = latest.copy(
          personalizedSource = source,
          personalizedProducts = related.data.products,
        )
      }
    }
  }

  private fun observeFilterQueries() {
    viewModelScope.launch {
      filterTrigger
        .drop(1)
        .debounce { if (it.search.isNotBlank()) 180L else 0L }
        .distinctUntilChanged()
        .flatMapLatest { req ->
          flow {
            val current = _uiState.value as? HomeUiState.Success ?: return@flow
            _uiState.value = current.copy(isFilteringProducts = true)
            val result = catalogRepository.searchProducts(
              categoryId = req.categoryId,
              brandId = req.brandId,
              search = req.search,
              sortBy = req.sortBy,
            )
            emit(result)
          }
        }
        .collectLatest { result ->
          val latest = _uiState.value as? HomeUiState.Success ?: return@collectLatest
          _uiState.value = when (result) {
            is Result.Success -> latest.copy(
              products = result.data.products,
              totalProductCount = result.data.totalCount,
              isFilteringProducts = false,
              isLoadingMore = false,
              hasNextPage = result.data.hasNextPage,
              endCursor = result.data.endCursor,
            )
            is Result.Failure -> latest.copy(
              isFilteringProducts = false,
              isLoadingMore = false,
            )
          }
        }
    }
  }

  fun setAuthenticated(authenticated: Boolean) {
    if (isAuthenticated == authenticated) return
    isAuthenticated = authenticated
    if (authenticated) {
      viewModelScope.launch { savedProductsRepository?.syncWithServer(true) }
    }
    loadHome(showLoading = _uiState.value !is HomeUiState.Success)
  }

  fun refresh() {
    loadHome(showLoading = false)
  }

  fun retry() {
    loadHome(showLoading = true)
  }

  fun onSearchQueryChange(query: String) {
    val current = _uiState.value as? HomeUiState.Success ?: return
    _uiState.value = current.copy(searchQuery = query)
    emitFilterTrigger(current.copy(searchQuery = query))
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

  fun toggleSaved(productId: String) {
    savedProductsRepository?.toggleSaved(productId, isAuthenticated)
  }

  fun toggleProductInBoard(boardId: String, productId: String) {
    savedProductsRepository?.toggleProductInBoard(boardId, productId, isAuthenticated)
  }

  fun createBoardAndSave(name: String, productId: String) {
    savedProductsRepository?.createBoard(
      name = name,
      initialProductId = productId,
      isAuthenticated = isAuthenticated,
    )
  }

  fun selectCategory(categoryId: String?) {
    val current = _uiState.value as? HomeUiState.Success ?: return
    val next = if (current.selectedCategoryId == categoryId) null else categoryId
    val updated = current.copy(selectedCategoryId = next, selectedSubcategoryId = null)
    _uiState.value = updated
    emitFilterTrigger(updated)
  }

  fun selectSubcategory(subcategoryId: String?) {
    val current = _uiState.value as? HomeUiState.Success ?: return
    val next = if (current.selectedSubcategoryId == subcategoryId) null else subcategoryId
    val updated = current.copy(selectedSubcategoryId = next)
    _uiState.value = updated
    emitFilterTrigger(updated)
  }

  fun selectBrand(brandId: String?) {
    val current = _uiState.value as? HomeUiState.Success ?: return
    val next = if (current.selectedBrandId == brandId) null else brandId
    val updated = current.copy(selectedBrandId = next)
    _uiState.value = updated
    emitFilterTrigger(updated)
  }

  fun applyFilters(
    sortBy: ProductSortOption,
    brandId: String?,
  ) {
    val current = _uiState.value as? HomeUiState.Success ?: return
    val updated = current.copy(
      sortBy = sortBy,
      selectedBrandId = brandId,
    )
    _uiState.value = updated
    emitFilterTrigger(updated)
  }

  fun loadMoreProducts() {
    val current = _uiState.value as? HomeUiState.Success ?: return
    if (current.isLoadingMore || !current.hasNextPage) return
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
      val latest = _uiState.value as? HomeUiState.Success ?: return@launch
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
            totalProductCount = merged.size,
            hasNextPage = result.data.hasNextPage,
            endCursor = result.data.endCursor,
            isLoadingMore = false,
          )
        }
        else -> latest.copy(isLoadingMore = false)
      }
    }
  }

  fun resetDiscoveryFilters() {
    val current = _uiState.value as? HomeUiState.Success ?: return
    val updated = current.copy(
      searchQuery = "",
      selectedCategoryId = null,
      selectedSubcategoryId = null,
      selectedBrandId = null,
      sortBy = ProductSortOption.RELEVANCE,
    )
    _uiState.value = updated
    emitFilterTrigger(updated)
  }

  private fun emitFilterTrigger(state: HomeUiState.Success) {
    triggerNonce++
    filterTrigger.value = HomeFilterTrigger(
      categoryId = state.selectedSubcategoryId ?: state.selectedCategoryId,
      brandId = state.selectedBrandId,
      search = state.searchQuery,
      sortBy = state.sortBy,
      nonce = triggerNonce,
    )
  }

  private fun loadHome(showLoading: Boolean) {
    viewModelScope.launch {
      val currentSuccess = _uiState.value as? HomeUiState.Success
      val cachedFilters = catalogRepository.getCachedFilters()
      val cachedProducts = catalogRepository.getCachedSearch()

      if (showLoading && currentSuccess == null && cachedFilters != null && cachedProducts != null) {
        val base = cachedProducts.products
        _uiState.value = HomeUiState.Success(
          categories = cachedFilters.categories,
          brands = cachedFilters.brands,
          dealers = cachedFilters.dealers,
          featuredProducts = base.filter { it.isFeatured }.ifEmpty { base }.take(6),
          products = base,
          totalProductCount = cachedProducts.totalCount,
          savedProductIds = savedProductsRepository?.savedIds?.value ?: emptySet(),
          recentSearches = savedProductsRepository?.recentSearches?.value ?: emptyList(),
          isRefreshing = true,
          hasNextPage = cachedProducts.hasNextPage,
          endCursor = cachedProducts.endCursor,
        )
      } else if (showLoading || currentSuccess == null) {
        _uiState.value = HomeUiState.Loading
      } else {
        _uiState.value = currentSuccess.copy(isRefreshing = true)
      }

      val activeCategory = currentSuccess?.selectedSubcategoryId ?: currentSuccess?.selectedCategoryId
      val filtersDeferred = async { catalogRepository.getCatalogFilters(forceRefresh = !showLoading) }
      val productsDeferred = async {
        catalogRepository.searchProducts(
          categoryId = activeCategory,
          brandId = currentSuccess?.selectedBrandId,
          search = currentSuccess?.searchQuery,
          sortBy = currentSuccess?.sortBy ?: ProductSortOption.RELEVANCE,
        )
      }
      val featuredDeferred = async {
        catalogRepository.searchProducts(featuredOnly = true, sortBy = ProductSortOption.FEATURED, first = 6)
      }
      val newestDeferred = async {
        catalogRepository.searchProducts(sortBy = ProductSortOption.NEWEST, first = 12)
      }
      val discoveryDeferred = async {
        catalogRepository.getHomeDiscovery()
      }

      val meDeferred = if (isAuthenticated) async { accountRepository.getMe() } else null
      val projectsDeferred = if (isAuthenticated) async { projectsRepository.getProjects() } else null
      val ordersDeferred = if (isAuthenticated) async { ordersRepository.getOrders() } else null

      val filtersResult = filtersDeferred.await()
      val productsResult = productsDeferred.await()
      val featuredResult = featuredDeferred.await()
      val newestResult = newestDeferred.await()
      val discoveryResult = discoveryDeferred.await()
      val meResult = meDeferred?.await()
      val projectsResult = projectsDeferred?.await()
      val ordersResult = ordersDeferred?.await()

      if (productsResult is Result.Failure && _uiState.value !is HomeUiState.Success) {
        _uiState.value = HomeUiState.Error(productsResult.exception)
        return@launch
      }

      val filters = (filtersResult as? Result.Success)?.data
      val searchRes = (productsResult as? Result.Success)?.data
      val filteredProducts = searchRes?.products.orEmpty()
      val featuredList = (featuredResult as? Result.Success)?.data?.products
        ?.takeIf { it.isNotEmpty() }
        ?: filteredProducts.filter { it.isFeatured }.ifEmpty { filteredProducts }.take(6)
      val newestList = (newestResult as? Result.Success)?.data?.products.orEmpty()
      val discoveryData = (discoveryResult as? Result.Success)?.data ?: currentSuccess?.discovery ?: HomeDiscoveryData()

      _uiState.value = HomeUiState.Success(
        profile = if (isAuthenticated) (meResult as? Result.Success)?.data else null,
        categories = filters?.categories.orEmpty(),
        brands = filters?.brands.orEmpty(),
        dealers = filters?.dealers.orEmpty(),
        featuredProducts = featuredList,
        newProducts = newestList,
        discovery = discoveryData,
        products = filteredProducts,
        totalProductCount = searchRes?.totalCount ?: filteredProducts.size,
        projects = if (isAuthenticated) (projectsResult as? Result.Success)?.data.orEmpty() else emptyList(),
        orders = if (isAuthenticated) (ordersResult as? Result.Success)?.data.orEmpty() else emptyList(),
        searchQuery = currentSuccess?.searchQuery ?: "",
        selectedCategoryId = currentSuccess?.selectedCategoryId,
        selectedSubcategoryId = currentSuccess?.selectedSubcategoryId,
        selectedBrandId = currentSuccess?.selectedBrandId,
        sortBy = currentSuccess?.sortBy ?: ProductSortOption.RELEVANCE,
        savedProductIds = savedProductsRepository?.savedIds?.value ?: emptySet(),
        ideaBoards = savedProductsRepository?.ideaBoards?.value.orEmpty(),
        recentlyViewedIds = savedProductsRepository?.recentlyViewedIds?.value.orEmpty(),
        personalizedSource = currentSuccess?.personalizedSource,
        personalizedProducts = currentSuccess?.personalizedProducts.orEmpty(),
        recentSearches = savedProductsRepository?.recentSearches?.value ?: emptyList(),
        isFilteringProducts = false,
        isRefreshing = false,
        hasNextPage = searchRes?.hasNextPage ?: false,
        endCursor = searchRes?.endCursor,
      )
      val seedId = savedProductsRepository?.recentlyViewedIds?.value?.firstOrNull()
        ?: savedProductsRepository?.savedIds?.value?.firstOrNull()
      if (seedId != null && currentSuccess?.personalizedSource?.id != seedId) {
        loadPersonalizedRail(seedId)
      }
    }
  }
}
