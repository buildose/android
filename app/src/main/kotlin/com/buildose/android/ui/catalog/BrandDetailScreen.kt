package com.buildose.android.ui.catalog

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.buildose.android.data.BrandDetailData
import com.buildose.android.data.ProductDealerItem
import com.buildose.android.data.ProductItem
import com.buildose.android.di.BuildoseApplication
import com.buildose.android.ui.components.BuildoseCircleIconButton
import com.buildose.android.ui.components.BuildoseEmptyState
import com.buildose.android.ui.components.BuildoseErrorState
import com.buildose.android.ui.components.BuildoseFilterPillChip
import com.buildose.android.ui.components.BuildoseLoadingState
import com.buildose.android.ui.components.BuildoseMaterialThumbnail
import com.buildose.android.ui.components.BuildoseSectionHeader
import com.buildose.android.ui.components.BuildoseStatusBadge
import com.buildose.android.ui.components.LoadMoreOnScroll
import com.buildose.android.ui.components.MaterialPinCard
import com.buildose.android.ui.components.PinQuickActionSheet
import com.buildose.android.ui.components.SaveToBoardSheet
import com.buildose.android.ui.components.StatusTone
import com.buildose.android.ui.theme.BuildoseBandInk
import com.buildose.android.ui.theme.BuildoseBandMute
import com.buildose.android.ui.theme.BuildoseCharcoal
import com.buildose.android.ui.theme.BuildoseTerracotta

@Composable
fun BrandDetailScreen(
  brandId: String,
  onBack: () -> Unit,
  onOpenProduct: (String) -> Unit,
  modifier: Modifier = Modifier,
  isAuthenticated: Boolean = true,
  viewModel: BrandDetailViewModel = viewModel(
    key = "brand_$brandId",
    factory = BrandDetailViewModel.Factory(
      brandId = brandId,
      catalogRepository = BuildoseApplication.getContainer().catalogRepository,
      savedProductsRepository = BuildoseApplication.getContainer().savedProductsRepository,
    ),
  ),
) {
  LaunchedEffect(isAuthenticated) {
    viewModel.setAuthenticated(isAuthenticated)
  }
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  BrandDetailScreenContent(
    uiState = uiState,
    onBack = onBack,
    onRetry = { viewModel.loadBrand() },
    onLoadMore = { viewModel.loadMore() },
    onSelectCategory = { viewModel.selectCategory(it) },
    onOpenProduct = onOpenProduct,
    onToggleSave = { viewModel.toggleSaved(it) },
    onToggleProductInBoard = { boardId, productId -> viewModel.toggleProductInBoard(boardId, productId) },
    onCreateBoardAndSave = { name, productId -> viewModel.createBoardAndSave(name, productId) },
    onClearFeedback = { viewModel.clearFeedback() },
    modifier = modifier,
  )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BrandDetailScreenContent(
  uiState: BrandDetailUiState,
  onBack: () -> Unit,
  onRetry: () -> Unit,
  onLoadMore: () -> Unit,
  onSelectCategory: (String?) -> Unit,
  onOpenProduct: (String) -> Unit,
  onToggleSave: (String) -> Unit,
  onToggleProductInBoard: (String, String) -> Unit,
  onCreateBoardAndSave: (String, String) -> Unit,
  onClearFeedback: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val uriHandler = LocalUriHandler.current
  val snackbarHostState = remember { SnackbarHostState() }
  val gridState = rememberLazyStaggeredGridState()

  var quickActionProduct by remember { mutableStateOf<ProductItem?>(null) }
  var boardPickerProduct by remember { mutableStateOf<ProductItem?>(null) }

  val successState = uiState as? BrandDetailUiState.Success

  LaunchedEffect(successState?.actionFeedback) {
    val msg = successState?.actionFeedback ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    onClearFeedback()
  }

  quickActionProduct?.let { target ->
    val targetSaved = target.id in (successState?.savedProductIds ?: emptySet()) || target.isFavorited
    PinQuickActionSheet(
      product = target,
      isSaved = targetSaved,
      onDismiss = { quickActionProduct = null },
      onToggleSave = { onToggleSave(target.id) },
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

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
  ) { innerPadding ->
    when (uiState) {
      is BrandDetailUiState.Loading -> {
        BuildoseLoadingState(
          message = "Loading brand house...",
          modifier = Modifier.padding(innerPadding),
        )
      }

      is BrandDetailUiState.Error -> {
        BuildoseErrorState(
          icon = Icons.Rounded.CloudOff,
          title = "Unable to load brand",
          message = uiState.throwable.message ?: "Check your connection and try again.",
          onRetry = onRetry,
          modifier = Modifier.padding(innerPadding),
        )
      }

      is BrandDetailUiState.Success -> {
        val brand = uiState.brand
        val availableCategories = remember(brand.products) {
          brand.products
            .mapNotNull { p -> p.categoryId?.let { it to p.categoryName } }
            .distinctBy { it.first }
        }
        val visibleProducts = remember(brand.products, uiState.selectedCategoryId) {
          if (uiState.selectedCategoryId == null) {
            brand.products
          } else {
            brand.products.filter { it.categoryId == uiState.selectedCategoryId }
          }
        }

        LoadMoreOnScroll(
          gridState = gridState,
          enabled = brand.hasNextPage && !uiState.isLoadingMore && brand.products.isNotEmpty(),
          onLoadMore = onLoadMore,
        )

        LazyVerticalStaggeredGrid(
          state = gridState,
          columns = StaggeredGridCells.Adaptive(minSize = 160.dp),
          modifier = Modifier
            .fillMaxSize()
            .consumeWindowInsets(innerPadding),
          contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            bottom = innerPadding.calculateBottomPadding() + 32.dp,
          ),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalItemSpacing = 16.dp,
        ) {
          item(key = "brand_hero", span = StaggeredGridItemSpan.FullLine) {
            BrandHeroHeader(
              brand = brand,
              onBack = onBack,
              onShare = {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                  type = "text/plain"
                  putExtra(
                    Intent.EXTRA_TEXT,
                    listOfNotNull(brand.name, brand.description, brand.website).joinToString(" — "),
                  )
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share Brand"))
              },
              onOpenWebsite = brand.website?.let { url ->
                {
                  val normalized = if (url.startsWith("http")) url else "https://$url"
                  try {
                    uriHandler.openUri(normalized)
                  } catch (_: Exception) {
                    // Ignore invalid or unhandled external URLs.
                  }
                }
              },
            )
          }

          if (availableCategories.size > 1) {
            item(key = "brand_categories", span = StaggeredGridItemSpan.FullLine) {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "cat_all") {
                  BuildoseFilterPillChip(
                    label = "All (${brand.products.size})",
                    selected = uiState.selectedCategoryId == null,
                    onClick = {
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      onSelectCategory(null)
                    },
                  )
                }
                items(availableCategories, key = { it.first }) { (catId, catName) ->
                  BuildoseFilterPillChip(
                    label = catName,
                    selected = uiState.selectedCategoryId == catId,
                    onClick = {
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      onSelectCategory(catId)
                    },
                  )
                }
              }
            }
          }

          item(key = "brand_products_header", span = StaggeredGridItemSpan.FullLine) {
            BuildoseSectionHeader(
              title = "Materials by ${brand.name} (${visibleProducts.size})",
            )
          }

          if (visibleProducts.isEmpty()) {
            item(key = "brand_products_empty", span = StaggeredGridItemSpan.FullLine) {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(200.dp),
              ) {
                BuildoseEmptyState(
                  icon = Icons.Rounded.Inventory2,
                  title = "No materials yet",
                  subtitle = "Products from ${brand.name} will appear here once published.",
                  actionLabel = if (uiState.selectedCategoryId != null) "Show All" else null,
                  onActionClick = if (uiState.selectedCategoryId != null) {
                    { onSelectCategory(null) }
                  } else {
                    null
                  },
                )
              }
            }
          } else {
            staggeredItems(visibleProducts, key = { it.id }, contentType = { "brand_product_pin" }) { product ->
              val isSaved = product.id in uiState.savedProductIds || product.isFavorited
              MaterialPinCard(
                product = product,
                isSaved = isSaved,
                onClick = { onOpenProduct(product.id) },
                onToggleSave = { onToggleSave(product.id) },
                onLongPress = { quickActionProduct = product },
                useSharedElement = true,
              )
            }
            if (uiState.isLoadingMore) {
              item(key = "brand_loading_more", span = StaggeredGridItemSpan.FullLine) {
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

          if (brand.dealers.isNotEmpty()) {
            item(key = "brand_dealers", span = StaggeredGridItemSpan.FullLine) {
              Column(
                modifier = Modifier.padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                BuildoseSectionHeader(title = "Authorized Dealers (${brand.dealers.size})")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  items(brand.dealers, key = { it.id }) { dealer ->
                    BrandDealerCard(dealer = dealer)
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
private fun BrandHeroHeader(
  brand: BrandDetailData,
  onBack: () -> Unit,
  onShare: () -> Unit,
  onOpenWebsite: (() -> Unit)?,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 0.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(210.dp)
        .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
        .background(BuildoseCharcoal),
    ) {
      if (!brand.coverImageUrl.isNullOrBlank()) {
        BuildoseMaterialThumbnail(
          imageUrl = brand.coverImageUrl,
          contentDescription = brand.name,
          shape = RoundedCornerShape(0.dp),
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(
                  Color.Black.copy(alpha = 0.35f),
                  Color.Black.copy(alpha = 0.72f),
                ),
              ),
            ),
        )
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .statusBarsPadding()
          .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        BuildoseCircleIconButton(
          icon = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = "Go back",
          onClick = onBack,
          size = 40.dp,
          iconSize = 20.dp,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (onOpenWebsite != null) {
            BuildoseCircleIconButton(
              icon = Icons.Rounded.Language,
              contentDescription = "Open brand website",
              onClick = onOpenWebsite,
              size = 40.dp,
              iconSize = 20.dp,
            )
          }
          BuildoseCircleIconButton(
            icon = Icons.Rounded.Share,
            contentDescription = "Share brand",
            onClick = onShare,
            size = 40.dp,
            iconSize = 20.dp,
          )
        }
      }

      Row(
        modifier = Modifier
          .align(Alignment.BottomStart)
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (!brand.logoUrl.isNullOrBlank()) {
          Surface(
            shape = CircleShape,
            color = Color.White,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
            modifier = Modifier.size(56.dp),
          ) {
            BuildoseMaterialThumbnail(
              imageUrl = brand.logoUrl,
              contentDescription = "${brand.name} logo",
              shape = CircleShape,
              modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            )
          }
        }
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = brand.name,
              style = MaterialTheme.typography.headlineMedium,
              fontWeight = FontWeight.Bold,
              color = BuildoseBandInk,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (brand.isVerified) {
              Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = "Verified brand",
                tint = BuildoseTerracotta,
                modifier = Modifier.size(20.dp),
              )
            }
          }
          if (brand.isVerified) {
            Text(
              text = "Verified Brand House",
              style = MaterialTheme.typography.labelMedium,
              color = BuildoseBandMute,
            )
          }
        }
      }
    }

    if (!brand.description.isNullOrBlank()) {
      Text(
        text = brand.description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      BuildoseStatusBadge(
        label = "${brand.products.size} products",
        tone = StatusTone.PRIMARY,
      )
      if (brand.dealers.isNotEmpty()) {
        BuildoseStatusBadge(
          label = "${brand.dealers.size} authorized dealers",
          tone = StatusTone.INFO,
        )
      }
    }
  }
}

@Composable
private fun BrandDealerCard(dealer: ProductDealerItem) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.width(220.dp),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Storefront,
        contentDescription = null,
        tint = BuildoseTerracotta,
        modifier = Modifier.size(20.dp),
      )
      Column {
        Text(
          text = dealer.name,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val location = listOf(dealer.city, dealer.state).filter { it.isNotBlank() }.joinToString(", ")
        if (location.isNotBlank()) {
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = location,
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
