package com.buildose.android.ui.catalog

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.AddToPhotos
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.buildose.android.data.BrandSummary
import com.buildose.android.data.CatalogCategory
import com.buildose.android.data.CatalogFacet
import com.buildose.android.data.ProductItem
import com.buildose.android.data.ProductSkuOption
import com.buildose.android.data.ProductSortOption
import com.buildose.android.data.ProductSpecItem
import com.buildose.android.di.BuildoseApplication
import com.buildose.android.ui.components.BuildoseCatalogSkeleton
import com.buildose.android.ui.components.BuildoseCircleIconButton
import com.buildose.android.ui.components.BuildoseEmptyState
import com.buildose.android.ui.components.BuildoseErrorState
import com.buildose.android.ui.components.BuildoseFilterPillChip
import com.buildose.android.ui.components.BuildoseHeroBand
import com.buildose.android.ui.components.BuildoseMaterialThumbnail
import com.buildose.android.ui.components.BuildoseSpecCard
import com.buildose.android.ui.components.BuildoseStatusBadge
import com.buildose.android.ui.components.BuildoseSwatchDot
import com.buildose.android.ui.components.BuildoseTechSpecChip
import com.buildose.android.ui.components.LocalAnimatedVisibilityScope
import com.buildose.android.ui.components.LocalSharedTransitionScope
import com.buildose.android.ui.components.LoadMoreOnScroll
import com.buildose.android.ui.components.MaterialPinCard
import com.buildose.android.ui.components.PinQuickActionSheet
import com.buildose.android.ui.components.SaveToBoardSheet
import com.buildose.android.ui.components.StatusTone
import com.buildose.android.ui.theme.BuildoseBandInk
import com.buildose.android.ui.theme.BuildoseBandMute
import com.buildose.android.ui.theme.BuildoseTerracotta
import com.buildose.android.ui.theme.BuildoseTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun CatalogScreen(
  onProductClick: (ProductItem) -> Unit,
  modifier: Modifier = Modifier,
  isAuthenticated: Boolean = true,
  contentBottomPadding: Dp = 0.dp,
  requestedCategoryId: String? = null,
  requestedBrandId: String? = null,
  requestedSavedOnly: Boolean = false,
  filterNonce: Int = 0,
  onFilterConsumed: () -> Unit = {},
  reselectEvents: Flow<Unit> = emptyFlow(),
  viewModel: CatalogViewModel = viewModel {
    val container = BuildoseApplication.getContainer()
    CatalogViewModel(
      catalogRepository = container.catalogRepository,
      savedProductsRepository = container.savedProductsRepository,
      projectsRepository = container.projectsRepository,
    )
  },
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val listState = rememberLazyListState()
  var lastConsumedNonce by rememberSaveable { mutableIntStateOf(0) }

  LaunchedEffect(isAuthenticated) {
    viewModel.setAuthenticated(isAuthenticated)
  }

  LaunchedEffect(filterNonce, uiState is CatalogUiState.Success) {
    if (filterNonce > 0 && filterNonce != lastConsumedNonce && uiState is CatalogUiState.Success) {
      lastConsumedNonce = filterNonce
      viewModel.applyExternalFilter(
        categoryId = requestedCategoryId,
        brandId = requestedBrandId,
        savedOnly = requestedSavedOnly,
      )
      onFilterConsumed()
    }
  }

  LaunchedEffect(reselectEvents) {
    reselectEvents.collect {
      listState.animateScrollToItem(0)
    }
  }

  CatalogScreenContent(
    uiState = uiState,
    listState = listState,
    onProductClick = onProductClick,
    onRetry = { viewModel.loadCatalog() },
    onSelectCategory = { viewModel.selectCategory(it) },
    onSelectSubcategory = { viewModel.selectSubcategory(it) },
    onSelectBrand = { viewModel.selectBrand(it) },
    onSearchQueryChange = { viewModel.onSearchQueryChange(it) },
    onSubmitSearch = { viewModel.submitSearch(it) },
    onClearRecentSearches = { viewModel.clearRecentSearches() },
    onApplyFilterOptions = { sort, brandId ->
      viewModel.applyFilterOptions(sort, brandId)
    },
    onToggleSavedOnly = { viewModel.toggleSavedOnly() },
    onToggleSaved = { viewModel.toggleSaved(it) },
    onToggleViewMode = { viewModel.toggleViewMode() },
    onToggleSpecFilterValue = { key, value -> viewModel.toggleSpecFilterValue(key, value) },
    onToggleSwatchColor = { hex -> viewModel.toggleSwatchColor(hex) },
    onToggleProductInBoard = { boardId, productId -> viewModel.toggleProductInBoard(boardId, productId) },
    onCreateBoardAndSave = { name, productId -> viewModel.createBoardAndSave(name, productId) },
    onToggleCompare = { viewModel.toggleCompare(it) },
    onClearCompare = { viewModel.clearCompare() },
    onQuickPinToBoq = { viewModel.quickPinToActiveProject(it) },
    onClearFeedback = { viewModel.clearFeedback() },
    onResetFilters = { viewModel.resetFilters() },
    onLoadMore = { viewModel.loadMoreProducts() },
    contentBottomPadding = contentBottomPadding,
    modifier = modifier,
  )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CatalogScreenContent(
  uiState: CatalogUiState,
  onProductClick: (ProductItem) -> Unit,
  onRetry: () -> Unit,
  onSelectCategory: (String?) -> Unit,
  onSelectBrand: (String?) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onResetFilters: () -> Unit,
  modifier: Modifier = Modifier,
  listState: LazyListState = rememberLazyListState(),
  onSelectSubcategory: (String?) -> Unit = {},
  onSubmitSearch: (String) -> Unit = onSearchQueryChange,
  onClearRecentSearches: () -> Unit = {},
  onApplyFilterOptions: (ProductSortOption, String?) -> Unit = { _, _ -> },
  onToggleSavedOnly: () -> Unit = {},
  onToggleSaved: (String) -> Unit = {},
  onToggleViewMode: () -> Unit = {},
  onToggleSpecFilterValue: (String, String) -> Unit = { _, _ -> },
  onToggleSwatchColor: (String) -> Unit = {},
  onToggleProductInBoard: (String, String) -> Unit = { _, _ -> },
  onCreateBoardAndSave: (String, String) -> Unit = { _, _ -> },
  onToggleCompare: (String) -> Unit = {},
  onClearCompare: () -> Unit = {},
  onQuickPinToBoq: (ProductItem) -> Unit = {},
  onClearFeedback: () -> Unit = {},
  onLoadMore: () -> Unit = {},
  contentBottomPadding: Dp = 0.dp,
) {
  val haptics = LocalHapticFeedback.current
  val snackbarHostState = remember { SnackbarHostState() }
  var showFilterSheet by remember { mutableStateOf(false) }
  var showCompareSheet by remember { mutableStateOf(false) }
  var activeFacetSheet by remember { mutableStateOf<CatalogFacet?>(null) }
  var quickActionProduct by remember { mutableStateOf<ProductItem?>(null) }
  var boardPickerProduct by remember { mutableStateOf<ProductItem?>(null) }

  val successState = uiState as? CatalogUiState.Success

  quickActionProduct?.let { target ->
    val targetSaved = target.id in (successState?.savedProductIds ?: emptySet()) || target.isFavorited
    val targetCompared = target.id in (successState?.compareProductIds ?: emptyList())
    PinQuickActionSheet(
      product = target,
      isSaved = targetSaved,
      isCompared = targetCompared,
      activeProjectName = successState?.activeProject?.name,
      onDismiss = { quickActionProduct = null },
      onToggleSave = { onToggleSaved(target.id) },
      onSaveToBoard = { boardPickerProduct = target },
      onFindSimilar = { onProductClick(target) },
      onToggleCompare = { onToggleCompare(target.id) },
      onQuickPinToBoq = if (successState?.activeProject != null) {
        { onQuickPinToBoq(target) }
      } else {
        null
      },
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

  activeFacetSheet?.let { facet ->
    FacetValuePickerSheet(
      facet = facet,
      selectedValues = successState?.selectedSpecFilters?.get(facet.key).orEmpty(),
      onToggleValue = { value -> onToggleSpecFilterValue(facet.key, value) },
      onDismiss = { activeFacetSheet = null },
    )
  }
  val compareProducts = remember(successState?.products, successState?.compareProductIds) {
    if (successState == null) emptyList()
    else successState.compareProductIds.mapNotNull { id ->
      successState.products.firstOrNull { it.id == id }
    }
  }

  LaunchedEffect(successState?.actionFeedback) {
    val msg = successState?.actionFeedback ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    onClearFeedback()
  }

  if (showFilterSheet && successState != null) {
    CatalogFilterSortSheet(
      currentSort = successState.sortBy,
      currentBrandId = successState.selectedBrandId,
      brands = successState.brands,
      onDismiss = { showFilterSheet = false },
      onApply = { sort, brandId ->
        onApplyFilterOptions(sort, brandId)
        showFilterSheet = false
      },
      onReset = {
        onResetFilters()
        showFilterSheet = false
      },
    )
  }

  if (showCompareSheet && compareProducts.isNotEmpty()) {
    MaterialComparisonSheet(
      products = compareProducts,
      onDismiss = { showCompareSheet = false },
      onRemove = onToggleCompare,
      onOpenProduct = { product ->
        showCompareSheet = false
        onProductClick(product)
      },
    )
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    snackbarHost = {
      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier.padding(
          bottom = contentBottomPadding + if (compareProducts.isNotEmpty()) 76.dp else 8.dp,
        ),
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(top = innerPadding.calculateTopPadding()),
    ) {
      when (uiState) {
        is CatalogUiState.Loading -> {
          BuildoseCatalogSkeleton(
            modifier = Modifier
              .fillMaxSize()
              .statusBarsPadding()
              .padding(bottom = contentBottomPadding),
          )
        }

        is CatalogUiState.Error -> {
          BuildoseErrorState(
            icon = Icons.Rounded.CloudOff,
            title = "Catalog unavailable",
            message = uiState.throwable.message ?: "Check your connection and try again.",
            onRetry = onRetry,
            modifier = Modifier.padding(bottom = contentBottomPadding),
          )
        }

        is CatalogUiState.Success -> {
          val selectedRoot = uiState.categories.firstOrNull { it.id == uiState.selectedCategoryId }
          val hasActiveFilter = uiState.selectedCategoryId != null ||
            uiState.selectedSubcategoryId != null ||
            uiState.selectedBrandId != null ||
            uiState.searchQuery.isNotBlank() ||
            uiState.savedOnly ||
            uiState.sortBy != ProductSortOption.RELEVANCE
          val hasSheetOverrides = uiState.sortBy != ProductSortOption.RELEVANCE ||
            uiState.selectedBrandId != null

          Column(modifier = Modifier.fillMaxSize()) {
            CatalogHeaderBand(
              state = uiState,
              hasActiveFilter = hasActiveFilter,
              hasSheetOverrides = hasSheetOverrides,
              onRefresh = onRetry,
              onOpenFilters = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                showFilterSheet = true
              },
              onSearchQueryChange = onSearchQueryChange,
              onSubmitSearch = onSubmitSearch,
              onClearRecentSearches = onClearRecentSearches,
              onToggleSavedOnly = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleSavedOnly()
              },
              onResetFilters = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onResetFilters()
              },
            )

            if (uiState.isRefreshingProducts) {
              LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            LazyColumn(
              state = listState,
              modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding),
              contentPadding = PaddingValues(
                top = 12.dp,
                bottom = contentBottomPadding + if (compareProducts.isNotEmpty()) 96.dp else 28.dp,
              ),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              if (uiState.categories.isNotEmpty()) {
                item(key = "categories_strip") {
                  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(
                      contentPadding = PaddingValues(horizontal = 16.dp),
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      item(key = "cat_all") {
                        BuildoseFilterPillChip(
                          label = "All Trades",
                          selected = uiState.selectedCategoryId == null,
                          onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectCategory(null)
                          },
                        )
                      }
                      items(uiState.categories, key = { it.id }, contentType = { "category" }) { category ->
                        BuildoseFilterPillChip(
                          label = category.name,
                          selected = uiState.selectedCategoryId == category.id,
                          onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val next = if (uiState.selectedCategoryId == category.id) null else category.id
                            onSelectCategory(next)
                          },
                        )
                      }
                    }

                    AnimatedVisibility(
                      visible = selectedRoot != null && selectedRoot.children.isNotEmpty(),
                      enter = expandVertically() + fadeIn(),
                      exit = shrinkVertically() + fadeOut(),
                    ) {
                      selectedRoot?.let { root ->
                        LazyRow(
                          contentPadding = PaddingValues(horizontal = 16.dp),
                          horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                                val next = if (uiState.selectedSubcategoryId == sub.id) null else sub.id
                                onSelectSubcategory(next)
                              },
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }

              if (uiState.brands.isNotEmpty()) {
                item(key = "brands_strip") {
                  LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    items(uiState.brands, key = { it.id }, contentType = { "brand" }) { brand ->
                      val selected = uiState.selectedBrandId == brand.id
                      BuildoseFilterPillChip(
                        label = brand.name,
                        selected = selected,
                        onClick = {
                          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                          onSelectBrand(if (selected) null else brand.id)
                        },
                        leadingIcon = if (brand.isVerified) {
                          {
                            Icon(
                              imageVector = Icons.Rounded.Verified,
                              contentDescription = null,
                              tint = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                              } else {
                                BuildoseTerracotta
                              },
                              modifier = Modifier.size(14.dp),
                            )
                          }
                        } else {
                          null
                        },
                      )
                    }
                  }
                }
              }

              if (uiState.productsError != null) {
                item(key = "products_error") {
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 16.dp),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Text(
                        text = uiState.productsError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f),
                      )
                      TextButton(onClick = onRetry) {
                        Text("Retry")
                      }
                    }
                  }
                }
              }

              if (uiState.products.isEmpty()) {
                item(key = "empty_products") {
                  BuildoseEmptyState(
                    icon = if (uiState.savedOnly) Icons.Rounded.FavoriteBorder else Icons.Rounded.SearchOff,
                    title = if (uiState.savedOnly) "No saved materials yet" else "No matching materials",
                    subtitle = if (uiState.savedOnly) {
                      "Tap the heart icon on any material card or PDP to build your architectural shortlist."
                    } else {
                      "Try adjusting your search keywords, trade category, or filters."
                    },
                    actionLabel = if (hasActiveFilter) "Reset Filters" else null,
                    onActionClick = if (hasActiveFilter) onResetFilters else null,
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(vertical = 36.dp),
                  )
                }
              } else {
                item(key = "view_mode_and_facets") {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    LazyRow(
                      modifier = Modifier.weight(1f),
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      items(uiState.facets, key = { it.key }) { facet ->
                        val activeCount = uiState.selectedSpecFilters[facet.key].orEmpty().size
                        BuildoseFilterPillChip(
                          label = if (activeCount > 0) "${facet.label} ($activeCount)" else facet.label,
                          selected = activeCount > 0,
                          onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeFacetSheet = facet
                          },
                        )
                      }
                      items(uiState.availableSwatchColors, key = { "swatch_$it" }) { hex ->
                        val selected = hex in uiState.selectedSwatchColors
                        BuildoseFilterPillChip(
                          label = hex.uppercase(),
                          selected = selected,
                          leadingIcon = {
                            BuildoseSwatchDot(hex = hex, size = 12.dp)
                          },
                          onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleSwatchColor(hex)
                          },
                        )
                      }
                    }
                    Surface(
                      onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleViewMode()
                      },
                      shape = CircleShape,
                      color = MaterialTheme.colorScheme.surfaceContainer,
                      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Icon(
                          imageVector = if (uiState.isGridView) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                          contentDescription = if (uiState.isGridView) "Switch to spec list" else "Switch to masonry grid",
                          tint = MaterialTheme.colorScheme.onSurface,
                          modifier = Modifier.size(16.dp),
                        )
                        Text(
                          text = if (uiState.isGridView) "List" else "Grid",
                          style = MaterialTheme.typography.labelMedium,
                          color = MaterialTheme.colorScheme.onSurface,
                        )
                      }
                    }
                  }
                }

                if (uiState.isGridView) {
                  val productRows = uiState.products.chunked(2)
                  items(
                    items = productRows,
                    key = { pair -> "grid_row_${pair.joinToString("_") { it.id }}" },
                    contentType = { "catalog_pin_row" },
                  ) { pair ->
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                      horizontalArrangement = Arrangement.spacedBy(12.dp),
                      verticalAlignment = Alignment.Top,
                    ) {
                      pair.forEach { product ->
                        val isSaved = product.id in uiState.savedProductIds || product.isFavorited
                        MaterialPinCard(
                          product = product,
                          isSaved = isSaved,
                          onClick = { onProductClick(product) },
                          onToggleSave = { onToggleSaved(product.id) },
                          onLongPress = { quickActionProduct = product },
                          useSharedElement = true,
                          modifier = Modifier.weight(1f),
                        )
                      }
                      if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                      }
                    }
                  }
                } else {
                  items(uiState.products, key = { it.id }, contentType = { "product" }) { product ->
                    val isSaved = product.id in uiState.savedProductIds || product.isFavorited
                    val isCompared = product.id in uiState.compareProductIds
                    ProductCatalogCard(
                      product = product,
                      isSaved = isSaved,
                      isCompared = isCompared,
                      activeProjectName = uiState.activeProject?.name,
                      onClick = { onProductClick(product) },
                      onToggleSave = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleSaved(product.id)
                      },
                      onToggleCompare = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleCompare(product.id)
                      },
                      onQuickAddBoq = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onQuickPinToBoq(product)
                      },
                      modifier = Modifier.padding(horizontal = 16.dp),
                    )
                  }
                }
                if (uiState.isLoadingMore) {
                  item(key = "loading_more") {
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
            }

            LoadMoreOnScroll(
              listState = listState,
              enabled = uiState.hasNextPage && !uiState.isLoadingMore && uiState.products.isNotEmpty(),
              onLoadMore = onLoadMore,
            )
          }

          AnimatedVisibility(
            visible = compareProducts.isNotEmpty(),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .padding(
                start = 16.dp,
                end = 16.dp,
                bottom = contentBottomPadding + 12.dp,
              ),
          ) {
            CompareFloatingTray(
              count = compareProducts.size,
              onClear = onClearCompare,
              onCompare = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                showCompareSheet = true
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CatalogHeaderBand(
  state: CatalogUiState.Success,
  hasActiveFilter: Boolean,
  hasSheetOverrides: Boolean,
  onRefresh: () -> Unit,
  onOpenFilters: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onSubmitSearch: (String) -> Unit,
  onClearRecentSearches: () -> Unit,
  onToggleSavedOnly: () -> Unit,
  onResetFilters: () -> Unit,
) {
  val focusManager = LocalFocusManager.current
  var isSearchFocused by remember { mutableStateOf(false) }
  val displayCount = state.totalCount.takeIf { it > 0 && !state.savedOnly } ?: state.products.size

  Surface(
    color = MaterialTheme.colorScheme.background,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(top = 12.dp, bottom = 10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (state.savedOnly) "Saved Material Board" else "Material Catalog",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = if (state.savedOnly) {
              "$displayCount shortlisted architectural specs"
            } else {
              "$displayCount verified architectural specs"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        BuildoseCircleIconButton(
          icon = Icons.Rounded.Refresh,
          contentDescription = "Refresh catalog",
          onClick = onRefresh,
          size = 38.dp,
          iconSize = 19.dp,
        )
      }

      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
          width = 1.dp,
          color = if (isSearchFocused) {
            MaterialTheme.colorScheme.primary
          } else {
            MaterialTheme.colorScheme.outlineVariant
          },
        ),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp)
          .height(50.dp),
      ) {
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(start = 14.dp, end = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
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
            if (state.searchQuery.isEmpty()) {
              Text(
                text = "Search tiles, brands, SKUs, finishes...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            BasicTextField(
              value = state.searchQuery,
              onValueChange = onSearchQueryChange,
              singleLine = true,
              textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface,
              ),
              cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
              keyboardActions = KeyboardActions(
                onSearch = {
                  focusManager.clearFocus()
                  onSubmitSearch(state.searchQuery)
                },
              ),
              modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { isSearchFocused = it.isFocused },
            )
          }
          if (state.searchQuery.isNotEmpty()) {
            IconButton(
              onClick = { onSearchQueryChange("") },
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
            onClick = onOpenFilters,
            shape = CircleShape,
            color = if (hasSheetOverrides) {
              BuildoseTerracotta
            } else {
              MaterialTheme.colorScheme.surfaceContainer
            },
            modifier = Modifier.size(36.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = "Filter and sort",
                tint = if (hasSheetOverrides) {
                  MaterialTheme.colorScheme.onPrimary
                } else {
                  MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }

      AnimatedVisibility(
        visible = isSearchFocused && state.recentSearches.isNotEmpty() && state.searchQuery.isBlank(),
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
      ) {
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          items(state.recentSearches, key = { "recent_$it" }, contentType = { "recent_search" }) { term ->
            BuildoseFilterPillChip(
              label = term,
              selected = false,
              onClick = {
                focusManager.clearFocus()
                onSearchQueryChange(term)
                onSubmitSearch(term)
              },
            )
          }
          item(key = "clear_recent") {
            TextButton(onClick = onClearRecentSearches) {
              Text("Clear")
            }
          }
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        BuildoseFilterPillChip(
          label = if (state.savedProductIds.isNotEmpty()) {
            "Saved (${state.savedProductIds.size})"
          } else {
            "Saved"
          },
          selected = state.savedOnly,
          onClick = onToggleSavedOnly,
          leadingIcon = {
            Icon(
              imageVector = if (state.savedOnly) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
              contentDescription = null,
              tint = if (state.savedOnly) BuildoseTerracotta else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(15.dp),
            )
          },
        )
        if (state.sortBy != ProductSortOption.RELEVANCE) {
          BuildoseFilterPillChip(
            label = state.sortBy.label,
            selected = true,
            onClick = onOpenFilters,
          )
        }
        if (hasActiveFilter) {
          BuildoseFilterPillChip(
            label = "Reset",
            selected = false,
            onClick = onResetFilters,
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.RestartAlt,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
              )
            },
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
  }
}

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalLayoutApi::class)
@Composable
private fun ProductCatalogCard(
  product: ProductItem,
  isSaved: Boolean,
  isCompared: Boolean,
  activeProjectName: String?,
  onClick: () -> Unit,
  onToggleSave: () -> Unit,
  onToggleCompare: () -> Unit,
  onQuickAddBoq: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val sharedScope = LocalSharedTransitionScope.current
  val animScope = LocalAnimatedVisibilityScope.current
  val heroSharedMod = if (sharedScope != null && animScope != null) {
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
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(176.dp),
      ) {
        BuildoseMaterialThumbnail(
          imageUrl = product.imageUrls.firstOrNull(),
          contentDescription = product.name,
          fallbackLabel = product.brandName,
          shape = RoundedCornerShape(topStart = 15.dp, topEnd = 15.dp),
          modifier = Modifier
            .fillMaxSize()
            .then(heroSharedMod),
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          BuildoseStatusBadge(
            label = if (product.isAvailable) "Ready to Quote" else "Lead Time",
            tone = if (product.isAvailable) StatusTone.SUCCESS else StatusTone.WARNING,
          )
          BuildoseCircleIconButton(
            icon = if (isSaved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = if (isSaved) "Remove from saved" else "Save material",
            onClick = onToggleSave,
            size = 36.dp,
            iconSize = 18.dp,
            iconTint = if (isSaved) BuildoseTerracotta else MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp)
          .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          BuildoseStatusBadge(
            label = product.brandName,
            tone = StatusTone.PRIMARY,
            icon = Icons.Rounded.Verified,
          )
          BuildoseStatusBadge(
            label = product.categoryName,
            tone = StatusTone.NEUTRAL,
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = product.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          val desc = product.tagline?.takeIf { it.isNotBlank() } ?: product.shortDescription
          if (desc.isNotBlank() && desc != product.brandName) {
            Text(
              text = desc,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        if (product.specifications.isNotEmpty() || product.skus.isNotEmpty()) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            product.specifications.take(2).forEach { spec ->
              val formatted = listOfNotNull(spec.value, spec.unit).joinToString(" ")
              BuildoseTechSpecChip(label = "${spec.name}: $formatted")
            }
          }
        }

        if (product.skus.isNotEmpty()) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            product.skus.take(5).forEachIndexed { idx, sku ->
              BuildoseSwatchDot(
                hex = sku.swatchColorHex,
                fallbackIndex = idx,
                size = 11.dp,
              )
            }
            Text(
              text = if (product.skus.size > 5) {
                "+${product.skus.size - 5} more · ${product.skus.size} SKUs"
              } else {
                "${product.skus.size} SKU${if (product.skus.size == 1) "" else "s"}"
              },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            val priceHeadline = if (product.startingPrice.equals("Quote on request", ignoreCase = true)) {
              product.startingPrice
            } else {
              "From ${product.startingPrice}"
            }
            Text(
              text = priceHeadline,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "per ${product.unit}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              onClick = onToggleCompare,
              shape = CircleShape,
              color = if (isCompared) {
                MaterialTheme.colorScheme.tertiaryContainer
              } else {
                MaterialTheme.colorScheme.surfaceContainer
              },
              border = BorderStroke(
                1.dp,
                if (isCompared) {
                  MaterialTheme.colorScheme.tertiary
                } else {
                  MaterialTheme.colorScheme.outlineVariant
                },
              ),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                  contentDescription = if (isCompared) "Remove from compare" else "Compare material",
                  tint = if (isCompared) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  },
                  modifier = Modifier.size(15.dp),
                )
                Text(
                  text = if (isCompared) "Added" else "Compare",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = if (isCompared) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                  } else {
                    MaterialTheme.colorScheme.onSurface
                  },
                )
              }
            }

            if (product.skus.isNotEmpty()) {
              FilledTonalButton(
                onClick = onQuickAddBoq,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.height(34.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.AddToPhotos,
                  contentDescription = null,
                  modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = if (!activeProjectName.isNullOrBlank()) {
                    "+ ${activeProjectName.take(10)}"
                  } else {
                    "+ BOQ"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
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

@Composable
private fun CompareFloatingTray(
  count: Int,
  onClear: () -> Unit,
  onCompare: () -> Unit,
) {
  BuildoseHeroBand(
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text(
          text = "Compare Materials",
          style = MaterialTheme.typography.labelLarge,
          color = BuildoseBandInk,
        )
        Text(
          text = "$count of 3 selected",
          style = MaterialTheme.typography.bodySmall,
          color = BuildoseBandMute,
        )
      }
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TextButton(onClick = onClear) {
          Text("Clear", color = BuildoseBandMute)
        }
        Button(
          onClick = onCompare,
          shape = CircleShape,
          colors = ButtonDefaults.buttonColors(containerColor = BuildoseTerracotta),
          contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
        ) {
          Text("Compare", style = MaterialTheme.typography.labelLarge)
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CatalogFilterSortSheet(
  currentSort: ProductSortOption,
  currentBrandId: String?,
  brands: List<BrandSummary>,
  onDismiss: () -> Unit,
  onApply: (ProductSortOption, String?) -> Unit,
  onReset: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedSort by remember { mutableStateOf(currentSort) }
  var selectedBrandId by remember { mutableStateOf(currentBrandId) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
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
        TextButton(onClick = onReset) {
          Text("Reset All")
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Sort By",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ProductSortOption.entries.forEach { option ->
            BuildoseFilterPillChip(
              label = option.label,
              selected = selectedSort == option,
              onClick = { selectedSort = option },
            )
          }
        }
      }

      if (brands.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Manufacturer Brand",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            BuildoseFilterPillChip(
              label = "All Brands",
              selected = selectedBrandId == null,
              onClick = { selectedBrandId = null },
            )
            brands.take(14).forEach { brand ->
              BuildoseFilterPillChip(
                label = brand.name,
                selected = selectedBrandId == brand.id,
                onClick = {
                  selectedBrandId = if (selectedBrandId == brand.id) null else brand.id
                },
              )
            }
          }
        }
      }

      Button(
        onClick = { onApply(selectedSort, selectedBrandId) },
        shape = CircleShape,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Icon(
          imageVector = Icons.Rounded.Check,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("Apply Filters", style = MaterialTheme.typography.labelLarge)
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MaterialComparisonSheet(
  products: List<ProductItem>,
  onDismiss: () -> Unit,
  onRemove: (String) -> Unit,
  onOpenProduct: (ProductItem) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val specKeys = remember(products) {
    products.flatMap { product -> product.specifications.map { it.name } }.distinct()
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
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
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Column {
        Text(
          text = "Side-by-Side Spec Comparison",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "${products.size} architectural materials",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        products.forEach { product ->
          BuildoseSpecCard(
            onClick = { onOpenProduct(product) },
            modifier = Modifier.width(210.dp),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              BuildoseMaterialThumbnail(
                imageUrl = product.imageUrls.firstOrNull(),
                contentDescription = product.name,
                fallbackLabel = product.brandName,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(104.dp),
              )
              Text(
                text = product.brandName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              CompareFieldRow("Price", "${product.startingPrice} / ${product.unit}")
              CompareFieldRow("SKUs", "${product.skus.size}")
              CompareFieldRow("Status", if (product.isAvailable) "Ready" else "Lead Time")

              specKeys.take(6).forEach { specName ->
                val spec = product.specifications.firstOrNull { it.name == specName }
                val valueText = spec?.let {
                  listOfNotNull(it.value, it.unit).joinToString(" ")
                } ?: "—"
                CompareFieldRow(specName, valueText)
              }

              OutlinedButton(
                onClick = { onRemove(product.id) },
                shape = CircleShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text("Remove", style = MaterialTheme.typography.labelSmall)
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FacetValuePickerSheet(
  facet: CatalogFacet,
  selectedValues: List<String>,
  onToggleValue: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = facet.unit?.takeIf { it.isNotBlank() }?.let { "${facet.label} ($it)" } ?: facet.label,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
        TextButton(onClick = onDismiss) {
          Text("Done")
        }
      }
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        facet.values.forEach { value ->
          BuildoseFilterPillChip(
            label = value,
            selected = value in selectedValues,
            onClick = { onToggleValue(value) },
          )
        }
      }
    }
  }
}

@Composable
private fun CompareFieldRow(label: String, value: String) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Preview(name = "Light", showBackground = true, showSystemUi = true)
@Preview(
  name = "Dark",
  showBackground = true,
  showSystemUi = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun CatalogScreenPreview() {
  BuildoseTheme {
    CatalogScreenContent(
      uiState = CatalogUiState.Success(
        categories = listOf(
          CatalogCategory(
            id = "c1",
            name = "Tiles & Stone",
            slug = "tiles-stone",
            isRoot = true,
            children = listOf(
              CatalogCategory("c1_1", "Vitrified Slabs", "vitrified-slabs", false),
            ),
          ),
        ),
        brands = listOf(BrandSummary("b1", "Kajaria Eternity", "kajaria", "Architectural Porcelain", true)),
        products = listOf(
          ProductItem(
            id = "p1",
            name = "Statuario Marmo Vitrified Slab",
            brandName = "Kajaria Eternity",
            categoryId = "c1",
            categoryName = "Tiles & Stone",
            shortDescription = "600 x 1200 mm architectural porcelain slab with R10 matte glaze.",
            startingPrice = "₹168",
            unit = "Sq.Ft",
            isAvailable = true,
            isFeatured = true,
            skus = listOf(
              ProductSkuOption(
                id = "s1",
                skuCode = "KAJ-ST-612",
                name = "Statuario White",
                variantLabel = "Statuario White",
                pricePerUnit = "₹168",
                unit = "Sq.Ft",
                isAvailable = true,
                swatchColorHex = "#F3F2EE",
              ),
            ),
            specifications = listOf(
              ProductSpecItem("Slip Rating", "R10"),
              ProductSpecItem("Thickness", "9", "mm"),
            ),
          ),
        ),
        totalCount = 1835,
        savedProductIds = setOf("p1"),
      ),
      onProductClick = {},
      onRetry = {},
      onSelectCategory = {},
      onSelectBrand = {},
      onSearchQueryChange = {},
      onResetFilters = {},
    )
  }
}
