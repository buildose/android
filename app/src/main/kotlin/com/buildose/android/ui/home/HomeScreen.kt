package com.buildose.android.ui.home

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RequestQuote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import com.buildose.android.data.AccountProfile
import com.buildose.android.data.BrandSummary
import com.buildose.android.data.CatalogCategory
import com.buildose.android.data.ProductDealerItem
import com.buildose.android.data.ProductItem
import com.buildose.android.data.ProductSortOption
import com.buildose.android.data.ProductSpecItem
import com.buildose.android.data.ProjectSummary
import com.buildose.android.di.BuildoseApplication
import com.buildose.android.ui.components.BuildoseCircleIconButton
import com.buildose.android.ui.components.BuildoseEmptyState
import com.buildose.android.ui.components.BuildoseErrorState
import com.buildose.android.ui.components.BuildoseFilterPillChip
import com.buildose.android.ui.components.BuildoseHomeSkeleton
import com.buildose.android.ui.components.BuildoseMaterialThumbnail
import com.buildose.android.ui.components.BuildoseSectionHeader
import com.buildose.android.ui.components.BuildoseSpecCard
import com.buildose.android.ui.components.BuildoseStatusBadge
import com.buildose.android.ui.components.BuildoseSwatchDot
import com.buildose.android.ui.components.BuildoseTechSpecChip
import com.buildose.android.ui.components.BuildoseWordmark
import com.buildose.android.ui.components.LocalAnimatedVisibilityScope
import com.buildose.android.ui.components.LocalSharedTransitionScope
import com.buildose.android.ui.components.LoadMoreOnScroll
import com.buildose.android.ui.components.MaterialPinCard
import com.buildose.android.ui.components.PinQuickActionSheet
import com.buildose.android.ui.components.SaveToBoardSheet
import com.buildose.android.ui.components.StatusTone
import com.buildose.android.ui.theme.BuildoseCharcoal
import com.buildose.android.ui.theme.BuildoseTerracotta
import com.buildose.android.ui.theme.BuildoseTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun HomeScreen(
  isAuthenticated: Boolean,
  onBrowseCatalog: (categoryId: String?, brandId: String?) -> Unit,
  onOpenSaved: () -> Unit = { onBrowseCatalog(null, null) },
  onOpenProjects: () -> Unit,
  onOpenRfqs: () -> Unit,
  onOpenOrders: () -> Unit,
  onOpenProduct: (String) -> Unit,
  onOpenProject: (String) -> Unit,
  onOpenAccount: () -> Unit,
  onSignInClick: () -> Unit,
  modifier: Modifier = Modifier,
  contentBottomPadding: Dp = 0.dp,
  reselectEvents: Flow<Unit> = emptyFlow(),
  viewModel: HomeViewModel = viewModel {
    val container = BuildoseApplication.getContainer()
    HomeViewModel(
      catalogRepository = container.catalogRepository,
      projectsRepository = container.projectsRepository,
      ordersRepository = container.ordersRepository,
      accountRepository = container.accountRepository,
      savedProductsRepository = container.savedProductsRepository,
    )
  },
) {
  LaunchedEffect(isAuthenticated) {
    viewModel.setAuthenticated(isAuthenticated)
  }

  val gridState = rememberLazyStaggeredGridState()
  LaunchedEffect(reselectEvents) {
    reselectEvents.collect {
      gridState.animateScrollToItem(0)
    }
  }

  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  HomeScreenContent(
    uiState = uiState,
    isAuthenticated = isAuthenticated,
    gridState = gridState,
    onRefresh = { viewModel.refresh() },
    onRetry = { viewModel.retry() },
    onSearchQueryChange = { viewModel.onSearchQueryChange(it) },
    onSubmitSearch = { viewModel.submitSearch(it) },
    onClearRecentSearches = { viewModel.clearRecentSearches() },
    onToggleSaved = { viewModel.toggleSaved(it) },
    onToggleProductInBoard = { boardId, productId -> viewModel.toggleProductInBoard(boardId, productId) },
    onCreateBoardAndSave = { name, productId -> viewModel.createBoardAndSave(name, productId) },
    onSelectCategory = { viewModel.selectCategory(it) },
    onSelectSubcategory = { viewModel.selectSubcategory(it) },
    onSelectBrand = { viewModel.selectBrand(it) },
    onApplyFilters = { sort, brand -> viewModel.applyFilters(sort, brand) },
    onResetFilters = { viewModel.resetDiscoveryFilters() },
    onBrowseCatalog = onBrowseCatalog,
    onOpenSaved = onOpenSaved,
    onOpenProjects = onOpenProjects,
    onOpenRfqs = onOpenRfqs,
    onOpenOrders = onOpenOrders,
    onOpenProduct = onOpenProduct,
    onOpenProject = onOpenProject,
    onOpenAccount = onOpenAccount,
    onSignInClick = onSignInClick,
    onLoadMore = { viewModel.loadMoreProducts() },
    contentBottomPadding = contentBottomPadding,
    modifier = modifier,
  )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun HomeScreenContent(
  uiState: HomeUiState,
  isAuthenticated: Boolean,
  onRefresh: () -> Unit,
  onRetry: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onSubmitSearch: (String) -> Unit,
  onClearRecentSearches: () -> Unit,
  onToggleSaved: (String) -> Unit,
  onSelectCategory: (String?) -> Unit,
  onSelectSubcategory: (String?) -> Unit,
  onSelectBrand: (String?) -> Unit,
  onApplyFilters: (ProductSortOption, String?) -> Unit,
  onResetFilters: () -> Unit,
  onBrowseCatalog: (categoryId: String?, brandId: String?) -> Unit,
  onOpenSaved: () -> Unit,
  onOpenProjects: () -> Unit,
  onOpenRfqs: () -> Unit,
  onOpenOrders: () -> Unit,
  onOpenProduct: (String) -> Unit,
  onOpenProject: (String) -> Unit,
  onOpenAccount: () -> Unit,
  onSignInClick: () -> Unit,
  onLoadMore: () -> Unit = {},
  modifier: Modifier = Modifier,
  gridState: LazyStaggeredGridState = rememberLazyStaggeredGridState(),
  onToggleProductInBoard: (String, String) -> Unit = { _, _ -> },
  onCreateBoardAndSave: (String, String) -> Unit = { _, _ -> },
  contentBottomPadding: Dp = 0.dp,
) {
  val haptics = LocalHapticFeedback.current
  val focusManager = LocalFocusManager.current
  var isSearchFocused by remember { mutableStateOf(false) }
  var showFilterSheet by remember { mutableStateOf(false) }
  var quickActionProduct by remember { mutableStateOf<ProductItem?>(null) }
  var boardPickerProduct by remember { mutableStateOf<ProductItem?>(null) }

  val successState = uiState as? HomeUiState.Success

  quickActionProduct?.let { target ->
    val targetSaved = target.id in (successState?.savedProductIds ?: emptySet()) || target.isFavorited
    PinQuickActionSheet(
      product = target,
      isSaved = targetSaved,
      onDismiss = { quickActionProduct = null },
      onToggleSave = { onToggleSaved(target.id) },
      onSaveToBoard = { boardPickerProduct = target },
      onFindSimilar = { onOpenProduct(target.id) },
    )
  }

  boardPickerProduct?.let { target ->
    SaveToBoardSheet(
      product = target,
      boards = successState?.ideaBoards.orEmpty(),
      onDismiss = { boardPickerProduct = null },
      onToggleBoard = { boardId -> onToggleProductInBoard(boardId, target.id) },
      onCreateBoard = { name -> onCreateBoardAndSave(name, target.id) },
    )
  }
  val topProject = successState?.projects?.firstOrNull()
  val locationLabel = when {
    topProject != null && !topProject.pincode.isNullOrBlank() && !topProject.city.isNullOrBlank() ->
      "${topProject.pincode} · ${topProject.city}"
    topProject?.city != null -> topProject.city
    successState?.profile?.location != null -> successState.profile.location
    else -> "Select Site PIN"
  }

  if (showFilterSheet && successState != null) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draftSort by remember(successState.sortBy) { mutableStateOf(successState.sortBy) }
    var draftBrand by remember(successState.selectedBrandId) { mutableStateOf(successState.selectedBrandId) }

    ModalBottomSheet(
      onDismissRequest = { showFilterSheet = false },
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
      shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Filter & Sort Materials",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          TextButton(
            onClick = {
              draftSort = ProductSortOption.RELEVANCE
              draftBrand = null
            },
          ) {
            Text("Reset")
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Sort By", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ProductSortOption.entries.forEach { option ->
              BuildoseFilterPillChip(
                label = option.label,
                selected = draftSort == option,
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  draftSort = option
                },
              )
            }
          }
        }

        if (successState.brands.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Brand House", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              item {
                BuildoseFilterPillChip(
                  label = "All Brands",
                  selected = draftBrand == null,
                  onClick = { draftBrand = null },
                )
              }
              items(successState.brands, key = { it.id }, contentType = { "brand" }) { brand ->
                BuildoseFilterPillChip(
                  label = brand.name,
                  selected = draftBrand == brand.id,
                  onClick = { draftBrand = if (draftBrand == brand.id) null else brand.id },
                )
              }
            }
          }
        }

        Button(
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            showFilterSheet = false
            onApplyFilters(draftSort, draftBrand)
          },
          shape = CircleShape,
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        ) {
          Text("Apply Filters", style = MaterialTheme.typography.labelLarge)
        }
      }
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.background)
          .statusBarsPadding(),
      ) {
        HomeTopHeader(
          locationLabel = locationLabel,
          isAuthenticated = isAuthenticated,
          hasSavedItems = successState?.savedProductIds?.isNotEmpty() == true,
          onLocationClick = {
            if (isAuthenticated) onOpenProjects() else onSignInClick()
          },
          onSavedClick = onOpenSaved,
          onAccountClick = dropUnlessResumed { onOpenAccount() },
        )

        StickySearchBar(
          query = successState?.searchQuery.orEmpty(),
          hasActiveAdvancedFilters = successState != null &&
            (successState.sortBy != ProductSortOption.RELEVANCE),
          onFocusChange = { isSearchFocused = it },
          onQueryChange = onSearchQueryChange,
          onSubmit = {
            focusManager.clearFocus()
            isSearchFocused = false
            onSubmitSearch(successState?.searchQuery.orEmpty())
          },
          onFilterClick = { showFilterSheet = true },
        )

        AnimatedVisibility(
          visible = isSearchFocused && successState != null &&
            (successState.recentSearches.isNotEmpty() || successState.brands.isNotEmpty()),
          enter = expandVertically() + fadeIn(),
          exit = shrinkVertically() + fadeOut(),
        ) {
          successState?.let { state ->
            SearchSuggestionsDrawer(
              recentSearches = state.recentSearches,
              brands = state.brands.take(6),
              onPickQuery = { q ->
                focusManager.clearFocus()
                isSearchFocused = false
                onSubmitSearch(q)
              },
              onPickBrand = { brandId ->
                focusManager.clearFocus()
                isSearchFocused = false
                onSelectBrand(brandId)
              },
              onClearRecents = onClearRecentSearches,
            )
          }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      }
    },
  ) { innerPadding ->
    when (uiState) {
      is HomeUiState.Loading -> {
        BuildoseHomeSkeleton(
          modifier = Modifier
            .padding(innerPadding)
            .padding(bottom = contentBottomPadding),
        )
      }

      is HomeUiState.Error -> {
        BuildoseErrorState(
          icon = Icons.Rounded.CloudOff,
          title = "Unable to load discovery hub",
          message = uiState.throwable.message ?: "Check your connection and try again.",
          onRetry = onRetry,
          modifier = Modifier
            .padding(innerPadding)
            .padding(bottom = contentBottomPadding),
        )
      }

      is HomeUiState.Success -> {
        val hasDiscoveryFilter = uiState.searchQuery.isNotBlank() ||
          uiState.selectedCategoryId != null ||
          uiState.selectedSubcategoryId != null ||
          uiState.selectedBrandId != null ||
          uiState.sortBy != ProductSortOption.RELEVANCE

        val selectedRootCategory = uiState.categories.firstOrNull { it.id == uiState.selectedCategoryId }

        LoadMoreOnScroll(
          gridState = gridState,
          enabled = uiState.hasNextPage && !uiState.isLoadingMore && uiState.products.isNotEmpty(),
          onLoadMore = onLoadMore,
        )

        PullToRefreshBox(
          isRefreshing = uiState.isRefreshing,
          onRefresh = onRefresh,
          modifier = Modifier
            .fillMaxSize()
            .padding(top = innerPadding.calculateTopPadding()),
        ) {
          LazyVerticalStaggeredGrid(
            state = gridState,
            columns = StaggeredGridCells.Adaptive(minSize = 160.dp),
            modifier = Modifier
              .fillMaxSize()
              .consumeWindowInsets(innerPadding),
            contentPadding = PaddingValues(
              start = 16.dp,
              end = 16.dp,
              top = 12.dp,
              bottom = innerPadding.calculateBottomPadding() + contentBottomPadding + 28.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalItemSpacing = 16.dp,
          ) {
            if (uiState.isFilteringProducts) {
              item(key = "filtering_bar", span = StaggeredGridItemSpan.FullLine) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
              }
            }

            if (uiState.categories.isNotEmpty()) {
              item(key = "categories_rail", span = StaggeredGridItemSpan.FullLine) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  SectionHeaderRow(
                    title = "Browse by Architectural Trade",
                    actionLabel = "All ${uiState.categories.size}",
                    onActionClick = { onBrowseCatalog(null, null) },
                  )
                  LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    items(uiState.categories, key = { it.id }, contentType = { "category" }) { category ->
                      CategoryThumbnailTile(
                        category = category,
                        selected = category.id == uiState.selectedCategoryId,
                        onClick = {
                          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                          onSelectCategory(category.id)
                        },
                      )
                    }
                  }

                  AnimatedVisibility(
                    visible = selectedRootCategory != null && selectedRootCategory.children.isNotEmpty(),
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                  ) {
                    selectedRootCategory?.let { root ->
                      LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp),
                      ) {
                        item(key = "sub_all_${root.id}") {
                          BuildoseFilterPillChip(
                            label = "All ${root.name}",
                            selected = uiState.selectedSubcategoryId == null,
                            onClick = { onSelectSubcategory(null) },
                          )
                        }
                        items(root.children, key = { it.id }, contentType = { "subcategory" }) { sub ->
                          BuildoseFilterPillChip(
                            label = sub.name,
                            selected = uiState.selectedSubcategoryId == sub.id,
                            onClick = {
                              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                              onSelectSubcategory(sub.id)
                            },
                          )
                        }
                      }
                    }
                  }
                }
              }
            }

            if (!hasDiscoveryFilter && uiState.personalizedSource != null && uiState.personalizedProducts.isNotEmpty()) {
              item(key = "personalized_rail", span = StaggeredGridItemSpan.FullLine) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  SectionHeaderRow(
                    title = "Inspired by ${uiState.personalizedSource.name}",
                    actionLabel = "View",
                    onActionClick = { onOpenProduct(uiState.personalizedSource.id) },
                  )
                  LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    items(uiState.personalizedProducts, key = { "insp_${it.id}" }, contentType = { "inspired_pin" }) { item ->
                      val isSaved = item.id in uiState.savedProductIds || item.isFavorited
                      MaterialPinCard(
                        product = item,
                        isSaved = isSaved,
                        onClick = dropUnlessResumed { onOpenProduct(item.id) },
                        onToggleSave = { onToggleSaved(item.id) },
                        onLongPress = { quickActionProduct = item },
                        modifier = Modifier.width(156.dp),
                        aspectRatio = 0.88f,
                      )
                    }
                  }
                }
              }
            }

            if (!hasDiscoveryFilter && uiState.featuredProducts.isNotEmpty()) {
              item(key = "featured_carousel", span = StaggeredGridItemSpan.FullLine) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  SectionHeaderRow(
                    title = "Featured Materials",
                    actionLabel = "View catalog",
                    onActionClick = { onBrowseCatalog(null, null) },
                  )
                  LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    items(uiState.featuredProducts, key = { it.id }, contentType = { "featured_product" }) { product ->
                      MaterialPinCard(
                        product = product,
                        isSaved = product.id in uiState.savedProductIds || product.isFavorited,
                        onToggleSave = { onToggleSaved(product.id) },
                        onLongPress = { quickActionProduct = product },
                        onClick = dropUnlessResumed { onOpenProduct(product.id) },
                        modifier = Modifier.width(168.dp),
                        aspectRatio = 0.92f,
                      )
                    }
                  }
                }
              }
            }

            if (!hasDiscoveryFilter && uiState.newProducts.isNotEmpty()) {
              item(key = "new_arrivals_carousel", span = StaggeredGridItemSpan.FullLine) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  SectionHeaderRow(
                    title = "New Arrivals",
                    actionLabel = "View catalog",
                    onActionClick = { onBrowseCatalog(null, null) },
                  )
                  LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    items(uiState.newProducts, key = { "new_${it.id}" }, contentType = { "new_product" }) { product ->
                      MaterialPinCard(
                        product = product,
                        isSaved = product.id in uiState.savedProductIds || product.isFavorited,
                        onToggleSave = { onToggleSaved(product.id) },
                        onLongPress = { quickActionProduct = product },
                        onClick = dropUnlessResumed { onOpenProduct(product.id) },
                        modifier = Modifier.width(168.dp),
                        aspectRatio = 0.92f,
                      )
                    }
                  }
                }
              }
            }

            if (!hasDiscoveryFilter && uiState.discovery.styleCollections.isNotEmpty()) {
              item(key = "style_collections_section", span = StaggeredGridItemSpan.FullLine) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  BuildoseSectionHeader(title = "Style Collections")
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(uiState.discovery.styleCollections, key = { "col_${it.id}" }) { collection ->
                      Column(
                        modifier = Modifier.width(204.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        BuildoseMaterialThumbnail(
                          imageUrl = collection.coverImageUrl,
                          contentDescription = collection.name,
                          modifier = Modifier.fillMaxWidth().height(124.dp),
                        )
                        Text(
                          text = collection.name,
                          style = MaterialTheme.typography.labelLarge,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        if (collection.brandName.isNotBlank()) {
                          Text(
                            text = collection.brandName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                      }
                    }
                  }
                }
              }
            }

            if (!hasDiscoveryFilter && uiState.discovery.topics.isNotEmpty()) {
              item(key = "topics_section", span = StaggeredGridItemSpan.FullLine) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  BuildoseSectionHeader(title = "Discover Topics")
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(uiState.discovery.topics, key = { "topic_${it.id}" }) { topic ->
                      Column(
                        modifier = Modifier.width(172.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        BuildoseMaterialThumbnail(
                          imageUrl = topic.coverImageUrl,
                          contentDescription = topic.title,
                          modifier = Modifier.fillMaxWidth().height(108.dp),
                        )
                        Text(
                          text = topic.title,
                          style = MaterialTheme.typography.labelLarge,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                          text = topic.axis.replaceFirstChar { it.uppercase() },
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.primary,
                          maxLines = 1,
                        )
                      }
                    }
                  }
                }
              }
            }

            if (!hasDiscoveryFilter && uiState.discovery.brandVideos.isNotEmpty()) {
              item(key = "brand_videos_section", span = StaggeredGridItemSpan.FullLine) {
                val uriHandler = LocalUriHandler.current
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  BuildoseSectionHeader(title = "Brand Videos")
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(uiState.discovery.brandVideos, key = { "vid_${it.id}" }) { video ->
                      Column(
                        modifier = Modifier
                          .width(224.dp)
                          .clickable { runCatching { uriHandler.openUri(video.youtubeUrl) } },
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Box(
                          modifier = Modifier.fillMaxWidth().height(126.dp),
                          contentAlignment = Alignment.Center,
                        ) {
                          BuildoseMaterialThumbnail(
                            imageUrl = video.thumbnailUrl,
                            contentDescription = video.title,
                            modifier = Modifier.fillMaxSize(),
                          )
                          Icon(
                            imageVector = Icons.Rounded.PlayCircle,
                            contentDescription = "Play video",
                            tint = Color.White,
                            modifier = Modifier.size(40.dp),
                          )
                        }
                        Text(
                          text = video.title,
                          style = MaterialTheme.typography.labelLarge,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                          text = video.brandName,
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                    }
                  }
                }
              }
            }

            if (!hasDiscoveryFilter && uiState.discovery.upcomingEvents.isNotEmpty()) {
              item(key = "upcoming_events_section", span = StaggeredGridItemSpan.FullLine) {
                val uriHandler = LocalUriHandler.current
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  BuildoseSectionHeader(title = "Upcoming Events")
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(uiState.discovery.upcomingEvents, key = { "evt_${it.id}" }) { event ->
                      BuildoseSpecCard(
                        modifier = Modifier
                          .width(232.dp)
                          .clickable(enabled = !event.eventUrl.isNullOrBlank()) {
                            event.eventUrl?.let { runCatching { uriHandler.openUri(it) } }
                          },
                      ) {
                        Column(
                          modifier = Modifier.padding(14.dp),
                          verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                          Text(
                            text = event.startsAtLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                          )
                          Text(
                            text = event.title,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                          )
                          if (!event.location.isNullOrBlank()) {
                            Text(
                              text = event.location,
                              style = MaterialTheme.typography.labelSmall,
                              color = MaterialTheme.colorScheme.onSurfaceVariant,
                              maxLines = 1,
                              overflow = TextOverflow.Ellipsis,
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }
            }

            if (!hasDiscoveryFilter && uiState.discovery.activeCompetitions.isNotEmpty()) {
              item(key = "competitions_section", span = StaggeredGridItemSpan.FullLine) {
                val uriHandler = LocalUriHandler.current
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  BuildoseSectionHeader(title = "Competitions & Awards")
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(uiState.discovery.activeCompetitions, key = { "comp_${it.id}" }) { item ->
                      BuildoseSpecCard(
                        modifier = Modifier
                          .width(240.dp)
                          .clickable(enabled = !item.entryUrl.isNullOrBlank()) {
                            item.entryUrl?.let { runCatching { uriHandler.openUri(it) } }
                          },
                      ) {
                        Column(
                          modifier = Modifier.padding(14.dp),
                          verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                          Text(
                            text = item.kind.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold,
                          )
                          Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                          )
                          Text(
                            text = "Closes ${item.closesAtLabel}" + (item.prize?.let { " · $it" } ?: ""),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                      }
                    }
                  }
                }
              }
            }

            if (!hasDiscoveryFilter) {
              item(key = "quick_actions", span = StaggeredGridItemSpan.FullLine) {
                QuickActionsSection(
                  isAuthenticated = isAuthenticated,
                  topProject = topProject,
                  productCount = uiState.totalProductCount.takeIf { it > 0 } ?: uiState.products.size,
                  categoryCount = uiState.categories.size,
                  orderCount = uiState.orders.size,
                  onContinueProject = {
                    if (topProject != null) onOpenProject(topProject.id) else onOpenProjects()
                  },
                  onOpenRfqs = onOpenRfqs,
                  onOpenOrders = onOpenOrders,
                  onOpenCatalog = { onBrowseCatalog(null, null) },
                )
              }
            }

            if (uiState.searchQuery.isBlank() && uiState.selectedCategoryId == null && uiState.brands.isNotEmpty()) {
              item(key = "brands_row_section", span = StaggeredGridItemSpan.FullLine) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  SectionHeaderRow(
                    title = "Verified Brand Houses",
                    actionLabel = "Explore",
                    onActionClick = { onBrowseCatalog(null, null) },
                  )
                  LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    items(uiState.brands, key = { it.id }, contentType = { "brand" }) { brand ->
                      HomeBrandCard(
                        brand = brand,
                        selected = uiState.selectedBrandId == brand.id,
                        onClick = {
                          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                          onSelectBrand(brand.id)
                        },
                      )
                    }
                  }
                }
              }
            }

            item(key = "spec_feed_header", span = StaggeredGridItemSpan.FullLine) {
              val feedCount = uiState.totalProductCount.takeIf { it > 0 } ?: uiState.products.size
              BuildoseSectionHeader(
                title = if (hasDiscoveryFilter) {
                  "Matching Materials ($feedCount)"
                } else {
                  "Discover Materials"
                },
                actionLabel = if (hasDiscoveryFilter) "Reset" else "Full Catalog",
                onActionClick = {
                  if (hasDiscoveryFilter) onResetFilters() else onBrowseCatalog(null, null)
                },
              )
            }

            if (uiState.products.isEmpty()) {
              item(key = "products_empty", span = StaggeredGridItemSpan.FullLine) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                ) {
                  BuildoseEmptyState(
                    icon = Icons.Rounded.Inventory2,
                    title = "No matching materials",
                    subtitle = "Try another material keyword, grade, brand, or reset filters.",
                    actionLabel = "Reset filters",
                    onActionClick = onResetFilters,
                  )
                }
              }
            } else {
              staggeredItems(uiState.products, key = { it.id }, contentType = { "pin" }) { product ->
                MaterialPinCard(
                  product = product,
                  isSaved = product.id in uiState.savedProductIds || product.isFavorited,
                  onToggleSave = { onToggleSaved(product.id) },
                  onLongPress = { quickActionProduct = product },
                  onClick = dropUnlessResumed { onOpenProduct(product.id) },
                  useSharedElement = true,
                )
              }
              if (uiState.isLoadingMore) {
                item(key = "loading_more", span = StaggeredGridItemSpan.FullLine) {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    ContainedLoadingIndicator()
                  }
                }
              }
            }

            if (!hasDiscoveryFilter && uiState.dealers.isNotEmpty()) {
              item(key = "dealers_section", span = StaggeredGridItemSpan.FullLine) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                  BuildoseSectionHeader(title = "Authorized Supply Dealers")
                  LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    items(uiState.dealers, key = { it.id }, contentType = { "dealer" }) { dealer ->
                      HomeDealerCard(dealer = dealer)
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HomeTopHeader(
  locationLabel: String,
  isAuthenticated: Boolean,
  hasSavedItems: Boolean,
  onLocationClick: () -> Unit,
  onSavedClick: () -> Unit,
  onAccountClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      modifier = Modifier.weight(1f),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      BuildoseWordmark(height = 24.dp)
      Surface(
        onClick = onLocationClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.LocationOn,
            contentDescription = null,
            tint = BuildoseTerracotta,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = locationLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Icon(
            imageVector = Icons.Rounded.ExpandMore,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
          )
        }
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      BuildoseCircleIconButton(
        icon = if (hasSavedItems) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
        contentDescription = "Saved materials",
        onClick = onSavedClick,
        iconTint = if (hasSavedItems) BuildoseTerracotta else MaterialTheme.colorScheme.onSurface,
        showDot = hasSavedItems,
      )
      BuildoseCircleIconButton(
        icon = if (isAuthenticated) Icons.Rounded.Person else Icons.Rounded.Notifications,
        contentDescription = "Account",
        onClick = onAccountClick,
        showDot = !isAuthenticated,
      )
    }
  }
}

@Composable
private fun StickySearchBar(
  query: String,
  hasActiveAdvancedFilters: Boolean,
  onFocusChange: (Boolean) -> Unit,
  onQueryChange: (String) -> Unit,
  onSubmit: () -> Unit,
  onFilterClick: () -> Unit,
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 10.dp),
  ) {
    Surface(
      shape = CircleShape,
      color = MaterialTheme.colorScheme.surfaceContainer,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Search,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
        Box(
          modifier = Modifier.weight(1f),
          contentAlignment = Alignment.CenterStart,
        ) {
          if (query.isEmpty()) {
            Text(
              text = "Search tiles, stone, sanitaryware, SKU...",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
            textStyle = MaterialTheme.typography.bodyMedium.copy(
              color = MaterialTheme.colorScheme.onSurface,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier
              .fillMaxWidth()
              .onFocusChanged { onFocusChange(it.isFocused) },
          )
        }
        if (query.isNotEmpty()) {
          IconButton(
            onClick = { onQueryChange("") },
            modifier = Modifier.size(32.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "Clear search",
              modifier = Modifier.size(18.dp),
            )
          }
        }
        Surface(
          onClick = onFilterClick,
          modifier = Modifier.size(32.dp),
          shape = CircleShape,
          color = if (hasActiveAdvancedFilters) {
            MaterialTheme.colorScheme.primaryContainer
          } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
          },
          border = BorderStroke(
            width = 1.dp,
            color = if (hasActiveAdvancedFilters) BuildoseTerracotta else MaterialTheme.colorScheme.outlineVariant,
          ),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.Tune,
              contentDescription = "Filter & sort materials",
              tint = if (hasActiveAdvancedFilters) {
                MaterialTheme.colorScheme.onPrimaryContainer
              } else {
                MaterialTheme.colorScheme.onSurface
              },
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchSuggestionsDrawer(
  recentSearches: List<String>,
  brands: List<BrandSummary>,
  onPickQuery: (String) -> Unit,
  onPickBrand: (String) -> Unit,
  onClearRecents: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(MaterialTheme.colorScheme.surfaceContainerLow)
      .padding(horizontal = 16.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    if (recentSearches.isNotEmpty()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Recent Searches",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "Clear",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.clickable(onClick = onClearRecents),
        )
      }
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        recentSearches.forEach { term ->
          BuildoseFilterPillChip(
            label = term,
            selected = false,
            onClick = { onPickQuery(term) },
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
              )
            },
          )
        }
      }
    }

    if (brands.isNotEmpty()) {
      Text(
        text = "Quick Brand Filter",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(brands, key = { "sugg_${it.id}" }, contentType = { "brand" }) { brand ->
          BuildoseFilterPillChip(
            label = brand.name,
            selected = false,
            onClick = { onPickBrand(brand.id) },
          )
        }
      }
    }
  }
}

@Composable
private fun SectionHeaderRow(
  title: String,
  actionLabel: String,
  onActionClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )
    TextButton(
      onClick = onActionClick,
      contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
    ) {
      Text(
        text = actionLabel,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
      )
    }
  }
}

@Composable
private fun EditorialLookbookCard(
  featuredProduct: ProductItem?,
  cityLabel: String?,
  totalProducts: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BuildoseSpecCard(onClick = onClick, modifier = modifier) {
    val heroImage = featuredProduct?.imageUrls?.firstOrNull()
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(196.dp)
        .background(MaterialTheme.colorScheme.surfaceContainerLowest),
    ) {
      if (heroImage != null) {
        BuildoseMaterialThumbnail(
          imageUrl = heroImage,
          contentDescription = featuredProduct.name,
          shape = RoundedCornerShape(0.dp),
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(BuildoseCharcoal)
            .padding(20.dp),
        ) {
          Column(
            modifier = Modifier.align(Alignment.BottomStart),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            BuildoseStatusBadge(
              label = featuredProduct?.categoryName ?: "MATERIAL STUDIO",
              tone = StatusTone.PRIMARY,
            )
            Text(
              text = featuredProduct?.brandName ?: "Architectural Catalog",
              style = MaterialTheme.typography.headlineMedium,
              color = Color.White,
            )
          }
        }
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = featuredProduct?.categoryName ?: "2026 Material Series",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = featuredProduct?.name ?: "Verified Architectural Materials",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        val sub = buildString {
          append(
            if (totalProducts > 0) "$totalProducts verified specifications" else "Browse structural & finish SKUs",
          )
          if (!cityLabel.isNullOrBlank()) append(" · $cityLabel")
        }
        Text(
          text = sub,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Surface(
        onClick = onClick,
        modifier = Modifier.size(40.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = "Open featured material",
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun CategoryThumbnailTile(
  category: CatalogCategory,
  selected: Boolean,
  onClick: () -> Unit,
) {
  Column(
    modifier = Modifier
      .width(80.dp)
      .clickable(onClick = onClick),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Surface(
      modifier = Modifier.size(80.dp),
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLowest,
      border = BorderStroke(
        width = if (selected) 2.dp else 1.dp,
        color = if (selected) BuildoseTerracotta else MaterialTheme.colorScheme.outlineVariant,
      ),
    ) {
      BuildoseMaterialThumbnail(
        imageUrl = category.imageUrl,
        contentDescription = category.name,
        fallbackIcon = Icons.Rounded.Category,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxSize(),
      )
    }
    Text(
      text = category.name,
      style = MaterialTheme.typography.labelSmall,
      color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun FeaturedMaterialCard(
  product: ProductItem,
  isSaved: Boolean,
  onToggleSave: () -> Unit,
  onClick: () -> Unit,
) {
  val sharedScope = LocalSharedTransitionScope.current
  val animScope = LocalAnimatedVisibilityScope.current
  val thumbMod = if (sharedScope != null && animScope != null) {
    with(sharedScope) {
      Modifier.sharedElement(
        sharedContentState = rememberSharedContentState(key = "product_hero_${product.id}"),
        animatedVisibilityScope = animScope,
      )
    }
  } else {
    Modifier
  }

  BuildoseSpecCard(
    onClick = onClick,
    modifier = Modifier.width(208.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(176.dp)
        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
        .then(thumbMod),
    ) {
      BuildoseMaterialThumbnail(
        imageUrl = product.imageUrls.firstOrNull(),
        contentDescription = product.name,
        fallbackIcon = Icons.Rounded.Layers,
        fallbackLabel = product.brandName,
        shape = RoundedCornerShape(0.dp),
        modifier = Modifier.fillMaxSize(),
      )
      Surface(
        onClick = onToggleSave,
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(10.dp)
          .size(32.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = if (isSaved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = if (isSaved) "Remove bookmark" else "Bookmark ${product.name}",
            tint = if (isSaved) BuildoseTerracotta else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(17.dp),
          )
        }
      }
    }

    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = product.brandName,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = product.name,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val priceText = if (product.startingPrice == "Quote on request") {
          "Quote Only"
        } else {
          "${product.startingPrice} / ${product.unit}"
        }
        Text(
          text = priceText,
          style = MaterialTheme.typography.labelLarge,
          color = if (product.startingPrice == "Quote on request") {
            MaterialTheme.colorScheme.primary
          } else {
            MaterialTheme.colorScheme.onSurface
          },
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          val swatchSkus = product.skus.take(3)
          if (swatchSkus.isEmpty()) {
            BuildoseSwatchDot(hex = null, fallbackIndex = 0, size = 10.dp)
          } else {
            swatchSkus.forEachIndexed { idx, sku ->
              BuildoseSwatchDot(hex = sku.swatchColorHex, fallbackIndex = idx, size = 10.dp)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun QuickActionsSection(
  isAuthenticated: Boolean,
  topProject: ProjectSummary?,
  productCount: Int,
  categoryCount: Int,
  orderCount: Int,
  onContinueProject: () -> Unit,
  onOpenRfqs: () -> Unit,
  onOpenOrders: () -> Unit,
  onOpenCatalog: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(
      text = "Quick Actions",
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      BuildoseSpecCard(
        onClick = onContinueProject,
        modifier = Modifier.weight(1f),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Architecture,
              contentDescription = null,
              tint = BuildoseTerracotta,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = if (topProject != null) "${topProject.skuCount} SKUs" else "$productCount SKUs",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Text(
            text = "Continue Project",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 4.dp),
          )
          Text(
            text = topProject?.name ?: if (isAuthenticated) "Open workspace" else "Sign in to manage",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      BuildoseSpecCard(
        onClick = onOpenRfqs,
        modifier = Modifier.weight(1f),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.RequestQuote,
              contentDescription = null,
              tint = BuildoseTerracotta,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = if (topProject != null && topProject.activeRfqCount > 0) {
                "${topProject.activeRfqCount} Open"
              } else {
                "Quotes"
              },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Text(
            text = "Active RFQs",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 4.dp),
          )
          Text(
            text = "Compare dealer quotes",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        onClick = onOpenOrders,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.weight(1f),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.LocalShipping,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp),
          )
          Column {
            Text(
              text = "Site Dispatch",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
            )
            Text(
              text = if (isAuthenticated) "$orderCount active orders" else "Track POD",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      Surface(
        onClick = onOpenCatalog,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.weight(1f),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.GridView,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp),
          )
          Column {
            Text(
              text = "Categories",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
            )
            Text(
              text = "All $categoryCount lines",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalSharedTransitionApi::class)
@Composable
private fun SpecificationFeedCard(
  product: ProductItem,
  isSaved: Boolean,
  onToggleSave: () -> Unit,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val sharedScope = LocalSharedTransitionScope.current
  val animScope = LocalAnimatedVisibilityScope.current
  val thumbMod = if (sharedScope != null && animScope != null) {
    with(sharedScope) {
      Modifier.sharedElement(
        sharedContentState = rememberSharedContentState(key = "product_hero_${product.id}"),
        animatedVisibilityScope = animScope,
      )
    }
  } else {
    Modifier
  }

  BuildoseSpecCard(onClick = onClick, modifier = modifier) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.Top,
    ) {
      BuildoseMaterialThumbnail(
        imageUrl = product.imageUrls.firstOrNull(),
        contentDescription = product.name,
        fallbackIcon = Icons.Rounded.Layers,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .size(76.dp)
          .then(thumbMod),
      )
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${product.brandName} · ${product.categoryName}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          IconButton(
            onClick = onToggleSave,
            modifier = Modifier.size(26.dp),
          ) {
            Icon(
              imageVector = if (isSaved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
              contentDescription = "Save material",
              tint = if (isSaved) BuildoseTerracotta else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(16.dp),
            )
          }
        }
        Text(
          text = product.name,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        if (product.specifications.isNotEmpty()) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            product.specifications.take(2).forEach { spec ->
              BuildoseTechSpecChip(
                label = "${spec.name}: ${listOfNotNull(spec.value, spec.unit).joinToString(" ")}",
              )
            }
          }
        }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          val priceLabel = if (product.startingPrice == "Quote on request") {
            "Quote on request"
          } else {
            "${product.startingPrice} / ${product.unit}"
          }
          Text(
            text = priceLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            if (product.skus.isNotEmpty()) {
              Text(
                text = "${product.skus.size} SKU${if (product.skus.size == 1) "" else "s"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            product.skus.take(2).forEachIndexed { idx, sku ->
              BuildoseSwatchDot(hex = sku.swatchColorHex, fallbackIndex = idx, size = 10.dp)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HomeBrandCard(
  brand: BrandSummary,
  selected: Boolean,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    modifier = Modifier.width(184.dp),
    shape = RoundedCornerShape(16.dp),
    color = if (selected) {
      MaterialTheme.colorScheme.primaryContainer
    } else {
      MaterialTheme.colorScheme.surfaceContainerLowest
    },
    border = BorderStroke(
      width = if (selected) 1.5.dp else 1.dp,
      color = if (selected) BuildoseTerracotta else MaterialTheme.colorScheme.outlineVariant,
    ),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = brand.name,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        if (brand.isVerified) {
          Icon(
            imageVector = Icons.Rounded.Verified,
            contentDescription = "Verified",
            tint = BuildoseTerracotta,
            modifier = Modifier.size(16.dp),
          )
        }
      }
      Text(
        text = brand.tagline,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun HomeDealerCard(dealer: ProductDealerItem) {
  BuildoseSpecCard(modifier = Modifier.width(210.dp)) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      BuildoseStatusBadge(label = "Authorized", tone = StatusTone.SUCCESS)
      Text(
        text = dealer.name,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = "${dealer.city}, ${dealer.state}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (dealer.brandNames.isNotEmpty()) {
        Text(
          text = dealer.brandNames.take(2).joinToString(" · "),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Preview(name = "Home Light", showBackground = true, showSystemUi = true)
@Preview(
  name = "Home Dark",
  showBackground = true,
  showSystemUi = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun HomeScreenAuthenticatedPreview() {
  val sampleProduct = ProductItem(
    id = "p1",
    name = "Statuario Marmo 600×1200",
    brandName = "Kajaria Eternity",
    categoryId = "c1",
    categoryName = "Vitrified Tiles",
    shortDescription = "Full-body matte vitrified architectural slab.",
    startingPrice = "₹168",
    unit = "Sq.Ft",
    isAvailable = true,
    isFeatured = true,
    skus = emptyList(),
    specifications = listOf(
      ProductSpecItem("Slip Rating", "R10 Matte"),
      ProductSpecItem("Thickness", "9", "mm"),
    ),
  )

  BuildoseTheme {
    HomeScreenContent(
      uiState = HomeUiState.Success(
        profile = AccountProfile(
          id = "u1",
          displayName = "Arjun Menon",
          email = "arjun@buildose.com",
          phone = null,
          roles = listOf("builder"),
          companyName = "Atelier Calicut",
          designation = "Principal Architect",
          location = "Kozhikode",
          verificationStatus = "VERIFIED",
        ),
        categories = listOf(
          CatalogCategory("c1", "Vitrified Tiles", "tiles", true),
          CatalogCategory("c2", "Natural Stone", "stone", true),
          CatalogCategory("c3", "Sanitaryware", "sanitary", true),
        ),
        brands = listOf(
          BrandSummary("b1", "Kajaria Eternity", "kajaria", "Large-Format Porcelain", true),
          BrandSummary("b2", "Jaquar Artize", "artize", "Architectural Sanitaryware", true),
        ),
        dealers = listOf(
          ProductDealerItem("d1", "Malabar Ceramics Pvt Ltd", "Kozhikode", "Kerala", listOf("Kajaria Eternity")),
        ),
        featuredProducts = listOf(sampleProduct),
        products = listOf(sampleProduct),
        projects = listOf(
          ProjectSummary(
            id = "proj1",
            name = "Villa 14 – Calicut",
            slug = "villa-14-calicut",
            description = null,
            status = "ACTIVE",
            organizationName = "Atelier Calicut",
            organizationSlug = "atelier-calicut",
            addressLine1 = "Chevayur",
            city = "Kozhikode",
            state = "Kerala",
            pincode = "673014",
            spaceCount = 6,
            skuCount = 24,
            activeRfqCount = 2,
          ),
        ),
      ),
      isAuthenticated = true,
      onRefresh = {},
      onRetry = {},
      onSearchQueryChange = {},
      onSubmitSearch = {},
      onClearRecentSearches = {},
      onToggleSaved = {},
      onSelectCategory = {},
      onSelectSubcategory = {},
      onSelectBrand = {},
      onApplyFilters = { _, _ -> },
      onResetFilters = {},
      onBrowseCatalog = { _, _ -> },
      onOpenSaved = {},
      onOpenProjects = {},
      onOpenRfqs = {},
      onOpenOrders = {},
      onOpenProduct = {},
      onOpenProject = {},
      onOpenAccount = {},
      onSignInClick = {},
    )
  }
}
