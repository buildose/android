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
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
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
import com.buildose.android.data.FacetBucket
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
    onApplyAllFilters = { categoryId, subcategoryId, brandId, sort, specFilters, swatchColors ->
      viewModel.applyAllFilters(categoryId, subcategoryId, brandId, sort, specFilters, swatchColors)
    },
    onToggleSavedOnly = { viewModel.toggleSavedOnly() },
    onToggleSaved = { viewModel.toggleSaved(it) },
    onToggleViewMode = { viewModel.toggleViewMode() },
    onToggleSpecFilterValue = { key, value -> viewModel.toggleSpecFilterValue(key, value) },
    onToggleSwatchColor = { hex -> viewModel.toggleSwatchColor(hex) },
    onToggleProductInBoard = { boardId, productId -> viewModel.toggleProductInBoard(boardId, productId) },
    onCreateBoardAndSave = { name, productId -> viewModel.createBoardAndSave(name, productId) },
    onToggleCompare = { viewModel.toggleCompare(it) },
    onSelectCompareSku = { productId, skuId -> viewModel.selectCompareSku(productId, skuId) },
    onOpenCompare = { viewModel.refreshCompareDetails() },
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
  onApplyAllFilters: (
    categoryId: String?,
    subcategoryId: String?,
    brandId: String?,
    sortBy: ProductSortOption,
    specFilters: Map<String, List<String>>,
    swatchColors: List<String>,
  ) -> Unit = { _, _, _, _, _, _ -> },
  onToggleSavedOnly: () -> Unit = {},
  onToggleSaved: (String) -> Unit = {},
  onToggleViewMode: () -> Unit = {},
  onToggleSpecFilterValue: (String, String) -> Unit = { _, _ -> },
  onToggleSwatchColor: (String) -> Unit = {},
  onToggleProductInBoard: (String, String) -> Unit = { _, _ -> },
  onCreateBoardAndSave: (String, String) -> Unit = { _, _ -> },
  onToggleCompare: (String) -> Unit = {},
  onSelectCompareSku: (String, String) -> Unit = { _, _ -> },
  onOpenCompare: () -> Unit = {},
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
  val compareProducts = remember(
    successState?.products,
    successState?.compareProductIds,
    successState?.compareProductDetails,
  ) {
    if (successState == null) emptyList()
    else successState.compareProductIds.mapNotNull { id ->
      successState.compareProductDetails[id] ?: successState.products.firstOrNull { it.id == id }
    }
  }

  LaunchedEffect(successState?.actionFeedback) {
    val msg = successState?.actionFeedback ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    onClearFeedback()
  }

  if (showFilterSheet && successState != null) {
    CatalogFilterSortSheet(
      state = successState,
      onDismiss = { showFilterSheet = false },
      onApply = { categoryId, subcategoryId, brandId, sort, specFilters, swatchColors ->
        onApplyAllFilters(categoryId, subcategoryId, brandId, sort, specFilters, swatchColors)
        showFilterSheet = false
      },
      onReset = {
        onResetFilters()
        showFilterSheet = false
      },
    )
  }

  if (showCompareSheet && compareProducts.isNotEmpty() && successState != null) {
    MaterialComparisonSheet(
      products = compareProducts,
      selectedSkuIds = successState.compareSkuSelections,
      isLoadingDetails = successState.isLoadingCompareDetails,
      onSelectSku = onSelectCompareSku,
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
          val activeSpecCount = uiState.selectedSpecFilters.values.sumOf { it.size }
          val activeFilterCount = listOfNotNull(
            uiState.selectedCategoryId,
            uiState.selectedSubcategoryId,
            uiState.selectedBrandId,
          ).size +
            (if (uiState.sortBy != ProductSortOption.RELEVANCE) 1 else 0) +
            activeSpecCount +
            uiState.selectedSwatchColors.size
          val hasActiveFilter = activeFilterCount > 0 ||
            uiState.searchQuery.isNotBlank() ||
            uiState.savedOnly
          val hasSheetOverrides = activeFilterCount > 0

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
                          label = "All Materials",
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
                  val selectedBrandName = remember(uiState.brands, uiState.selectedBrandId) {
                    uiState.brands.firstOrNull { it.id == uiState.selectedBrandId }?.name
                  }
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Surface(
                      onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showFilterSheet = true
                      },
                      shape = CircleShape,
                      color = if (activeFilterCount > 0) {
                        MaterialTheme.colorScheme.primaryContainer
                      } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                      },
                      border = BorderStroke(
                        width = 1.dp,
                        color = if (activeFilterCount > 0) {
                          MaterialTheme.colorScheme.primary
                        } else {
                          MaterialTheme.colorScheme.outlineVariant
                        },
                      ),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.Tune,
                          contentDescription = "Filters",
                          tint = if (activeFilterCount > 0) {
                            MaterialTheme.colorScheme.primary
                          } else {
                            MaterialTheme.colorScheme.onSurface
                          },
                          modifier = Modifier.size(16.dp),
                        )
                        Text(
                          text = if (activeFilterCount > 0) "Filters ($activeFilterCount)" else "Filters",
                          style = MaterialTheme.typography.labelMedium,
                          fontWeight = FontWeight.SemiBold,
                          color = if (activeFilterCount > 0) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                          } else {
                            MaterialTheme.colorScheme.onSurface
                          },
                        )
                      }
                    }
                    LazyRow(
                      modifier = Modifier.weight(1f),
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      if (uiState.sortBy != ProductSortOption.RELEVANCE) {
                        item(key = "active_sort") {
                          BuildoseFilterPillChip(
                            label = uiState.sortBy.label,
                            selected = true,
                            onClick = {
                              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                              showFilterSheet = true
                            },
                          )
                        }
                      }
                      if (selectedBrandName != null) {
                        item(key = "active_brand") {
                          BuildoseFilterPillChip(
                            label = selectedBrandName,
                            selected = true,
                            onClick = {
                              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                              onSelectBrand(null)
                            },
                          )
                        }
                      }
                      uiState.selectedSpecFilters.forEach { (key, values) ->
                        values.forEach { value ->
                          item(key = "active_spec_${key}_$value") {
                            BuildoseFilterPillChip(
                              label = value,
                              selected = true,
                              onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleSpecFilterValue(key, value)
                              },
                            )
                          }
                        }
                      }
                      if (uiState.facets.isNotEmpty() && activeSpecCount == 0 && selectedBrandName == null && uiState.sortBy == ProductSortOption.RELEVANCE) {
                        items(uiState.facets.take(4), key = { "quick_facet_${it.key}" }) { facet ->
                          BuildoseFilterPillChip(
                            label = facet.label,
                            selected = false,
                            onClick = {
                              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                              activeFacetSheet = facet
                            },
                          )
                        }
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
                onOpenCompare()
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
  state: CatalogUiState.Success,
  onDismiss: () -> Unit,
  onApply: (
    categoryId: String?,
    subcategoryId: String?,
    brandId: String?,
    sortBy: ProductSortOption,
    specFilters: Map<String, List<String>>,
    swatchColors: List<String>,
  ) -> Unit,
  onReset: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedCategoryId by remember { mutableStateOf(state.selectedCategoryId) }
  var selectedSubcategoryId by remember { mutableStateOf(state.selectedSubcategoryId) }
  var selectedBrandId by remember { mutableStateOf(state.selectedBrandId) }
  var selectedSort by remember { mutableStateOf(state.sortBy) }
  var selectedSpecFilters by remember { mutableStateOf(state.selectedSpecFilters) }
  var selectedSwatchColors by remember { mutableStateOf(state.selectedSwatchColors) }

  var categoryExpanded by remember { mutableStateOf(true) }
  var expandedParentIds by remember {
    mutableStateOf(
      setOfNotNull(state.selectedCategoryId ?: state.categories.firstOrNull()?.id),
    )
  }
  var colorExpanded by remember { mutableStateOf(true) }
  var brandExpanded by remember { mutableStateOf(state.selectedBrandId != null) }
  var sortExpanded by remember { mutableStateOf(state.sortBy != ProductSortOption.RELEVANCE) }
  var expandedFacetKeys by remember {
    mutableStateOf(
      state.facets.take(2).map { it.key }.toSet() + state.selectedSpecFilters.keys,
    )
  }

  val colorFacet = remember(state.facets) {
    state.facets.firstOrNull { facet ->
      facet.key.equals("color", ignoreCase = true) ||
        facet.key.equals("colour", ignoreCase = true) ||
        facet.label.equals("color", ignoreCase = true) ||
        facet.label.equals("colour", ignoreCase = true)
    }
  }
  val otherFacets = remember(state.facets, colorFacet) {
    state.facets.filterNot { it.key == colorFacet?.key }
  }

  fun toggleSpecValue(key: String, value: String) {
    val existing = selectedSpecFilters[key].orEmpty()
    val nextValues = if (value in existing) existing - value else existing + value
    selectedSpecFilters = if (nextValues.isEmpty()) {
      selectedSpecFilters - key
    } else {
      selectedSpecFilters + (key to nextValues)
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    dragHandle = null,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding(),
    ) {
      // Web-style header: tinted filter icon + "Filters" + close X
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(36.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
            }
          }
          Text(
            text = "Filters",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Close filters",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

      Column(
        modifier = Modifier
          .weight(1f, fill = false)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // CATEGORY hierarchical accordion tree
        if (state.categories.isNotEmpty()) {
          FilterAccordionSection(
            title = "CATEGORY",
            expanded = categoryExpanded,
            onToggle = { categoryExpanded = !categoryExpanded },
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              state.categories.forEach { parent ->
                val isParentSelected = selectedCategoryId == parent.id
                val isExpanded = parent.id in expandedParentIds
                Surface(
                  onClick = {
                    if (parent.children.isNotEmpty()) {
                      expandedParentIds = if (isExpanded) {
                        expandedParentIds - parent.id
                      } else {
                        expandedParentIds + parent.id
                      }
                    } else {
                      val next = if (isParentSelected && selectedSubcategoryId == null) null else parent.id
                      if (next != selectedCategoryId) selectedSpecFilters = emptyMap()
                      selectedCategoryId = next
                      selectedSubcategoryId = null
                    }
                  },
                  shape = RoundedCornerShape(10.dp),
                  color = if (isParentSelected && selectedSubcategoryId == null) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                  } else {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                  },
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = parent.name,
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = if (isParentSelected) FontWeight.SemiBold else FontWeight.Medium,
                      color = if (isParentSelected) {
                        MaterialTheme.colorScheme.primary
                      } else {
                        MaterialTheme.colorScheme.onSurface
                      },
                      modifier = Modifier.weight(1f),
                    )
                    if (parent.children.isNotEmpty()) {
                      Icon(
                        imageVector = if (isExpanded) {
                          Icons.Rounded.KeyboardArrowUp
                        } else {
                          Icons.Rounded.KeyboardArrowDown
                        },
                        contentDescription = null,
                        tint = if (isParentSelected) {
                          MaterialTheme.colorScheme.primary
                        } else {
                          MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                }

                AnimatedVisibility(visible = parent.children.isNotEmpty() && isExpanded) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(IntrinsicSize.Min)
                      .padding(start = 14.dp, top = 2.dp, bottom = 6.dp),
                  ) {
                    Box(
                      modifier = Modifier
                        .width(1.5.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.outlineVariant),
                    )
                    Column(
                      modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp),
                      verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                      val allSelected = isParentSelected && selectedSubcategoryId == null
                      FilterTreeItemRow(
                        label = "All ${parent.name}",
                        selected = allSelected,
                        accentText = true,
                        onClick = {
                          if (selectedCategoryId != parent.id) selectedSpecFilters = emptyMap()
                          selectedCategoryId = parent.id
                          selectedSubcategoryId = null
                        },
                      )
                      parent.children.forEach { child ->
                        val childSelected = selectedSubcategoryId == child.id
                        FilterTreeItemRow(
                          label = child.name,
                          selected = childSelected,
                          onClick = {
                            if (selectedCategoryId != parent.id) selectedSpecFilters = emptyMap()
                            selectedCategoryId = parent.id
                            selectedSubcategoryId = if (childSelected) null else child.id
                          },
                        )
                      }
                    }
                  }
                }
              }
            }
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        }

        // COLOR accordion (prefers named facet buckets with counts; falls back to swatch dots)
        if (colorFacet != null || state.availableSwatchColors.isNotEmpty()) {
          FilterAccordionSection(
            title = colorFacet?.label?.uppercase() ?: "COLOR",
            expanded = colorExpanded,
            onToggle = { colorExpanded = !colorExpanded },
          ) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (colorFacet != null) {
                val selectedColors = selectedSpecFilters[colorFacet.key].orEmpty()
                val entries = if (colorFacet.buckets.isNotEmpty()) {
                  colorFacet.buckets
                } else {
                  colorFacet.values.map { FacetBucket(it, 0) }
                }
                entries.forEach { bucket ->
                  val isSelected = bucket.value in selectedColors
                  val label = if (bucket.count > 0) "${bucket.value} (${bucket.count})" else bucket.value
                  Surface(
                    onClick = { toggleSpecValue(colorFacet.key, bucket.value) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) {
                      MaterialTheme.colorScheme.primaryContainer
                    } else {
                      MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    border = BorderStroke(
                      width = 1.dp,
                      color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                      } else {
                        MaterialTheme.colorScheme.outlineVariant
                      },
                    ),
                  ) {
                    Text(
                      text = label,
                      style = MaterialTheme.typography.bodySmall,
                      fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                      color = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                      } else {
                        MaterialTheme.colorScheme.onSurface
                      },
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                  }
                }
              } else {
                state.availableSwatchColors.forEachIndexed { idx, hex ->
                  val isSelected = hex in selectedSwatchColors
                  Surface(
                    onClick = {
                      selectedSwatchColors = if (isSelected) {
                        selectedSwatchColors - hex
                      } else {
                        selectedSwatchColors + hex
                      }
                    },
                    shape = CircleShape,
                    color = if (isSelected) {
                      MaterialTheme.colorScheme.primaryContainer
                    } else {
                      MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    border = BorderStroke(
                      width = if (isSelected) 1.5.dp else 1.dp,
                      color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                      } else {
                        MaterialTheme.colorScheme.outlineVariant
                      },
                    ),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      BuildoseSwatchDot(hex = hex, fallbackIndex = idx, size = 14.dp)
                      if (isSelected) {
                        Icon(
                          imageVector = Icons.Rounded.Check,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.size(14.dp),
                        )
                      }
                    }
                  }
                }
              }
            }
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        }

        // Dynamic spec facet accordions (FINISH, THICKNESS, MATERIAL, etc.)
        otherFacets.forEach { facet ->
          val isExpanded = facet.key in expandedFacetKeys
          val selectedValues = selectedSpecFilters[facet.key].orEmpty()
          val title = facet.unit?.takeIf { it.isNotBlank() }
            ?.let { "${facet.label} ($it)" }
            ?: facet.label
          FilterAccordionSection(
            title = title.uppercase(),
            expanded = isExpanded,
            badgeCount = selectedValues.size,
            onToggle = {
              expandedFacetKeys = if (isExpanded) {
                expandedFacetKeys - facet.key
              } else {
                expandedFacetKeys + facet.key
              }
            },
          ) {
            val entries = if (facet.buckets.isNotEmpty()) {
              facet.buckets
            } else {
              facet.values.map { FacetBucket(it, 0) }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              entries.forEach { bucket ->
                val isSelected = bucket.value in selectedValues
                FilterFacetValueRow(
                  label = bucket.value,
                  count = bucket.count.takeIf { it > 0 },
                  selected = isSelected,
                  onClick = { toggleSpecValue(facet.key, bucket.value) },
                )
              }
            }
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        }

        // BRAND accordion (all brands, not truncated)
        if (state.brands.isNotEmpty()) {
          FilterAccordionSection(
            title = "BRAND",
            expanded = brandExpanded,
            badgeCount = if (selectedBrandId != null) 1 else 0,
            onToggle = { brandExpanded = !brandExpanded },
          ) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              BuildoseFilterPillChip(
                label = "All Brands",
                selected = selectedBrandId == null,
                onClick = { selectedBrandId = null },
              )
              state.brands.forEach { brand ->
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
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        }

        // SORT BY accordion
        FilterAccordionSection(
          title = "SORT BY",
          expanded = sortExpanded,
          onToggle = { sortExpanded = !sortExpanded },
        ) {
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
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedButton(
          onClick = onReset,
          shape = CircleShape,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Text("Reset", style = MaterialTheme.typography.labelLarge)
        }
        Button(
          onClick = {
            onApply(
              selectedCategoryId,
              selectedSubcategoryId,
              selectedBrandId,
              selectedSort,
              selectedSpecFilters,
              selectedSwatchColors,
            )
          },
          shape = CircleShape,
          modifier = Modifier.weight(1f),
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
}

@Composable
private fun FilterAccordionSection(
  title: String,
  expanded: Boolean,
  onToggle: () -> Unit,
  badgeCount: Int = 0,
  content: @Composable () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Surface(
      onClick = onToggle,
      color = MaterialTheme.colorScheme.surfaceContainerLowest,
      shape = RoundedCornerShape(8.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (badgeCount > 0) {
            Text(
              text = "($badgeCount)",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
        Icon(
          imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
      }
    }
    AnimatedVisibility(
      visible = expanded,
      enter = expandVertically() + fadeIn(),
      exit = shrinkVertically() + fadeOut(),
    ) {
      Box(modifier = Modifier.padding(bottom = 4.dp)) {
        content()
      }
    }
  }
}

@Composable
private fun FilterTreeItemRow(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  accentText: Boolean = false,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(8.dp),
    color = if (selected) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
    } else {
      MaterialTheme.colorScheme.surfaceContainerLowest
    },
    modifier = Modifier.fillMaxWidth(),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = if (selected || accentText) FontWeight.SemiBold else FontWeight.Normal,
      color = if (selected || accentText) {
        MaterialTheme.colorScheme.primary
      } else {
        MaterialTheme.colorScheme.onSurface
      },
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
    )
  }
}

@Composable
private fun FilterFacetValueRow(
  label: String,
  count: Int?,
  selected: Boolean,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(8.dp),
    color = if (selected) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
    } else {
      MaterialTheme.colorScheme.surfaceContainerLowest
    },
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        color = if (selected) {
          MaterialTheme.colorScheme.primary
        } else {
          MaterialTheme.colorScheme.onSurface
        },
        modifier = Modifier.weight(1f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (count != null) {
        Text(
          text = "($count)",
          style = MaterialTheme.typography.bodySmall,
          color = if (selected) {
            MaterialTheme.colorScheme.primary
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
          modifier = Modifier.padding(start = 8.dp),
        )
      }
    }
  }
}

internal data class CompareProductColumn(
  val product: ProductItem,
  val activeSku: ProductSkuOption?,
  val effectiveSpecs: List<ProductSpecItem>,
)

internal fun resolveCompareColumns(
  products: List<ProductItem>,
  selectedSkuIds: Map<String, String>,
): List<CompareProductColumn> = products.map { product ->
  val selectedId = selectedSkuIds[product.id]
  val activeSku = product.skus.firstOrNull { it.id == selectedId } ?: product.skus.firstOrNull()
  CompareProductColumn(
    product = product,
    activeSku = activeSku,
    effectiveSpecs = resolveEffectiveSpecs(product.specifications, activeSku),
  )
}

internal fun resolveCompareSpecKeys(columns: List<CompareProductColumn>): List<String> =
  columns.flatMap { col -> col.effectiveSpecs.map { it.name } }.distinct()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MaterialComparisonSheet(
  products: List<ProductItem>,
  selectedSkuIds: Map<String, String>,
  isLoadingDetails: Boolean,
  onSelectSku: (productId: String, skuId: String) -> Unit,
  onDismiss: () -> Unit,
  onRemove: (String) -> Unit,
  onOpenProduct: (ProductItem) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val haptics = LocalHapticFeedback.current
  val columns = remember(products, selectedSkuIds) {
    resolveCompareColumns(products, selectedSkuIds)
  }
  val specKeys = remember(columns) {
    resolveCompareSpecKeys(columns)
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
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Side-by-Side Spec Comparison",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "${products.size} architectural material${if (products.size == 1) "" else "s"} · Select variant SKU per item",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (isLoadingDetails) {
          LinearProgressIndicator(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 4.dp),
          )
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        columns.forEach { column ->
          val product = column.product
          val activeSku = column.activeSku
          val effectiveSpecs = column.effectiveSpecs
          val displayImage = activeSku?.imageUrls?.firstOrNull() ?: product.imageUrls.firstOrNull()
          val displayPrice = activeSku?.let { "${it.pricePerUnit} / ${it.unit}" }
            ?: "${product.startingPrice} / ${product.unit}"
          val displayAvailable = activeSku?.isAvailable ?: product.isAvailable

          BuildoseSpecCard(
            onClick = { onOpenProduct(product) },
            modifier = Modifier.width(232.dp),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              BuildoseMaterialThumbnail(
                imageUrl = displayImage,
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

              if (product.skus.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Text(
                    text = if (product.skus.size > 1) "Variant SKU (${product.skus.size})" else "Variant SKU",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    product.skus.forEachIndexed { idx, sku ->
                      val isSelected = sku.id == activeSku?.id
                      val label = sku.variantLabel.ifBlank { sku.skuCode }
                      Surface(
                        onClick = {
                          if (!isSelected) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectSku(product.id, sku.id)
                          }
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) {
                          MaterialTheme.colorScheme.primaryContainer
                        } else {
                          MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                          width = if (isSelected) 1.5.dp else 1.dp,
                          color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                          } else {
                            MaterialTheme.colorScheme.outlineVariant
                          },
                        ),
                      ) {
                        Row(
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                          if (!sku.swatchColorHex.isNullOrBlank()) {
                            BuildoseSwatchDot(
                              hex = sku.swatchColorHex,
                              fallbackIndex = idx,
                              size = 10.dp,
                            )
                          }
                          Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) {
                              MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                              MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                      }
                    }
                  }
                }
              }

              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              CompareFieldRow("SKU Code", activeSku?.skuCode ?: "—")
              CompareFieldRow("Price", displayPrice)
              CompareFieldRow("Variants", "${product.skus.size}")
              CompareFieldRow("Status", if (displayAvailable) "Ready" else "Lead Time")

              specKeys.forEach { specName ->
                val spec = effectiveSpecs.firstOrNull { it.name == specName }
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
      val entries = remember(facet) {
        if (facet.buckets.isNotEmpty()) facet.buckets else facet.values.map { FacetBucket(it, 0) }
      }
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        entries.forEach { bucket ->
          FilterFacetValueRow(
            label = bucket.value,
            count = bucket.count.takeIf { it > 0 },
            selected = bucket.value in selectedValues,
            onClick = { onToggleValue(bucket.value) },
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
