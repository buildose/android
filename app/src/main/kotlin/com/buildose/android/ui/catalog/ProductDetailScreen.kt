package com.buildose.android.ui.catalog

import android.content.Intent
import android.content.res.Configuration
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.sp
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddToPhotos
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.material.icons.rounded.Close
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.mutableFloatStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.buildose.android.BuildConfig
import com.buildose.android.data.ProductAttachment
import com.buildose.android.data.ProductDealerItem
import com.buildose.android.data.ProductItem
import com.buildose.android.data.ProductSkuOption
import com.buildose.android.data.ProductSpecItem
import com.buildose.android.data.ProjectSummary
import com.buildose.android.data.RelatedFilterMode
import com.buildose.android.di.BuildoseApplication
import com.buildose.android.ui.components.BuildoseCircleIconButton
import com.buildose.android.ui.components.BuildoseErrorState
import com.buildose.android.ui.components.BuildoseFilterPillChip
import com.buildose.android.ui.components.BuildoseLoadingState
import com.buildose.android.ui.components.BuildoseMaterialThumbnail
import com.buildose.android.ui.components.BuildoseSectionHeader
import com.buildose.android.ui.components.BuildoseSpecCard
import com.buildose.android.ui.components.BuildoseStatusBadge
import com.buildose.android.ui.components.BuildoseSwatchDot
import com.buildose.android.ui.components.LocalAnimatedVisibilityScope
import com.buildose.android.ui.components.LocalSharedTransitionScope
import com.buildose.android.ui.components.MaterialPinCard
import com.buildose.android.ui.components.PinQuickActionSheet
import com.buildose.android.ui.components.SaveToBoardSheet
import com.buildose.android.ui.components.StatusTone
import com.buildose.android.ui.theme.BuildoseBandInk
import com.buildose.android.ui.theme.BuildoseBandMute
import com.buildose.android.ui.theme.BuildoseCharcoal
import com.buildose.android.ui.theme.BuildoseTerracotta
import com.buildose.android.ui.theme.BuildoseTheme
import kotlinx.coroutines.launch

@Composable
fun ProductDetailScreen(
  productId: String,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
  isAuthenticated: Boolean = true,
  onRequireAuth: () -> Unit = {},
  onOpenProduct: (String) -> Unit = {},
  onOpenBrand: (String) -> Unit = {},
  onOpenCategory: (String) -> Unit = {},
  viewModel: ProductDetailViewModel = viewModel(
    factory = ProductDetailViewModel.Factory(
      productId = productId,
      catalogRepository = BuildoseApplication.getContainer().catalogRepository,
      projectsRepository = BuildoseApplication.getContainer().projectsRepository,
      savedProductsRepository = BuildoseApplication.getContainer().savedProductsRepository,
    ),
  ),
) {
  LaunchedEffect(isAuthenticated) {
    viewModel.setAuthenticated(isAuthenticated)
  }
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  ProductDetailScreenContent(
    uiState = uiState,
    isAuthenticated = isAuthenticated,
    onBack = onBack,
    onRetry = { viewModel.loadProduct() },
    onRequireAuth = onRequireAuth,
    onToggleSave = { viewModel.toggleSaved() },
    onToggleSaveProduct = { targetId -> viewModel.toggleSaved(targetId) },
    onToggleProductInBoard = { boardId, targetId -> viewModel.toggleProductInBoard(boardId, targetId) },
    onCreateBoardAndSave = { name, targetId -> viewModel.createBoardAndSave(name, targetId) },
    onSelectRelatedMode = { mode -> viewModel.selectRelatedMode(mode) },
    onOpenProduct = onOpenProduct,
    onOpenBrand = onOpenBrand,
    onOpenCategory = onOpenCategory,
    onAddToBoq = { project, sku, quantity, notes ->
      viewModel.addToProjectBoq(
        project = project,
        skuId = sku.id,
        quantity = quantity,
        unit = sku.unit,
        notes = notes,
      )
    },
    onClearFeedback = { viewModel.clearFeedback() },
    modifier = modifier,
  )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun ProductDetailScreenContent(
  uiState: ProductDetailUiState,
  isAuthenticated: Boolean,
  onBack: () -> Unit,
  onRetry: () -> Unit,
  onRequireAuth: () -> Unit,
  onToggleSave: () -> Unit,
  onAddToBoq: (ProjectSummary, ProductSkuOption, String, String?) -> Unit,
  onClearFeedback: () -> Unit,
  modifier: Modifier = Modifier,
  onToggleSaveProduct: (String) -> Unit = { onToggleSave() },
  onToggleProductInBoard: (String, String) -> Unit = { _, _ -> },
  onCreateBoardAndSave: (String, String) -> Unit = { _, _ -> },
  onSelectRelatedMode: (RelatedFilterMode) -> Unit = {},
  onOpenProduct: (String) -> Unit = {},
  onOpenBrand: (String) -> Unit = {},
  onOpenCategory: (String) -> Unit = {},
) {
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val uriHandler = LocalUriHandler.current
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  var selectedSkuIndex by rememberSaveable { mutableIntStateOf(0) }
  var showAddToProjectSheet by remember { mutableStateOf(false) }
  var showZoomDialog by remember { mutableStateOf(false) }
  var quickActionProduct by remember { mutableStateOf<ProductItem?>(null) }
  var boardPickerProduct by remember { mutableStateOf<ProductItem?>(null) }

  val successState = uiState as? ProductDetailUiState.Success
  val product = successState?.product
  val isSaved = successState?.isSaved == true
  val selectedSku = product?.skus?.getOrElse(selectedSkuIndex) { product.skus.firstOrNull() }
  val activeImages = remember(product, selectedSku) {
    selectedSku?.imageUrls?.takeIf { it.isNotEmpty() } ?: product?.imageUrls.orEmpty()
  }
  val activePlaceholders = remember(product) {
    product?.thumbnailUrls.orEmpty()
  }
  // Capture the very first image URL seen when entering the screen (warm from listing cache)
  // synchronously on frame 1 so upgrading from thumbnailUrl -> full-res url never flashes blank.
  val initialPlaceholderUrl = remember(product?.id) {
    activePlaceholders.firstOrNull() ?: activeImages.firstOrNull()
  }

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
      onToggleSave = { onToggleSaveProduct(target.id) },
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

  if (showZoomDialog && product != null) {
    FullScreenImageViewerDialog(
      imageUrls = activeImages,
      title = product.name,
      onDismiss = { showZoomDialog = false },
    )
  }

  if (showAddToProjectSheet && successState != null && selectedSku != null) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedProjectId by rememberSaveable(successState.projects) {
      mutableStateOf(successState.projects.firstOrNull()?.id)
    }
    var quantityText by rememberSaveable(selectedSku.id) {
      mutableStateOf("1")
    }
    var noteText by rememberSaveable { mutableStateOf("") }

    ModalBottomSheet(
      onDismissRequest = { showAddToProjectSheet = false },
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
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "Add to Project",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "${selectedSku.name} · ${selectedSku.skuCode}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Select Project",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (successState.projects.isEmpty()) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceContainer,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = "No projects found in your workspace yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(14.dp),
              )
            }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              successState.projects.forEach { project ->
                val isSelected = project.id == selectedProjectId
                BuildoseSpecCard(
                  onClick = { selectedProjectId = project.id },
                  borderColor = if (isSelected) BuildoseTerracotta else MaterialTheme.colorScheme.outlineVariant,
                  borderWidth = if (isSelected) 1.5.dp else 1.dp,
                  containerColor = if (isSelected) {
                    MaterialTheme.colorScheme.surfaceContainerLow
                  } else {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                  },
                  shape = RoundedCornerShape(12.dp),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = project.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                      )
                      Text(
                        text = listOfNotNull(project.city, project.pincode).joinToString(" · ")
                          .ifBlank { project.organizationName },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    if (isSelected) {
                      Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = BuildoseTerracotta,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedTextField(
            value = quantityText,
            onValueChange = { value ->
              if (value.all { it.isDigit() || it == '.' }) {
                quantityText = value
              }
            },
            label = { Text("Quantity (${selectedSku.unit})") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f),
          )
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
              .weight(1f)
              .padding(top = 6.dp)
              .height(54.dp),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 12.dp),
              verticalArrangement = Arrangement.Center,
            ) {
              Text(
                text = "Unit",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = selectedSku.unit,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }

        OutlinedTextField(
          value = noteText,
          onValueChange = { noteText = it },
          label = { Text("Takeoff Note (optional)") },
          placeholder = { Text("e.g. Main hall + foyer (10% wastage)") },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        Button(
          onClick = {
            val targetProject = successState.projects.firstOrNull { it.id == selectedProjectId }
            val qty = quantityText.trim().ifBlank { "1" }
            if (targetProject != null) {
              showAddToProjectSheet = false
              onAddToBoq(targetProject, selectedSku, qty, noteText.trim().ifBlank { null })
            }
          },
          enabled = successState.projects.isNotEmpty() && !successState.isSubmittingBoq,
          shape = CircleShape,
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        ) {
          Text(
            text = if (successState.isSubmittingBoq) "Adding..." else "Confirm & Add SKU",
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    containerColor = MaterialTheme.colorScheme.background,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    bottomBar = {
      if (product != null && selectedSku != null) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLowest,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              OutlinedButton(
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                  onToggleSave()
                },
                shape = CircleShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(
                  containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                  contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
              ) {
                Icon(
                  imageVector = if (isSaved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                  contentDescription = null,
                  tint = if (isSaved) BuildoseTerracotta else MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                  text = if (isSaved) "Saved" else "Save",
                  style = MaterialTheme.typography.labelLarge,
                )
              }

              Button(
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  if (!isAuthenticated) {
                    onRequireAuth()
                  } else {
                    showAddToProjectSheet = true
                  }
                },
                enabled = !successState.isSubmittingBoq,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 13.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(
                  imageVector = Icons.Rounded.AddToPhotos,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                  text = when {
                    !isAuthenticated -> "Sign in to Add"
                    successState.isSubmittingBoq -> "Adding..."
                    else -> "Add to Project"
                  },
                  style = MaterialTheme.typography.labelLarge,
                )
              }
            }
          }
        }
      }
    },
  ) { innerPadding ->
    when (uiState) {
      is ProductDetailUiState.Loading -> {
        BuildoseLoadingState(
          message = "Loading material specification...",
          modifier = Modifier.padding(innerPadding),
        )
      }

      is ProductDetailUiState.Error -> {
        BuildoseErrorState(
          icon = Icons.Rounded.CloudOff,
          title = "Unable to load product",
          message = uiState.throwable.message ?: "Check your connection and try again.",
          onRetry = onRetry,
          modifier = Modifier.padding(innerPadding),
        )
      }

      is ProductDetailUiState.Success -> {
        val loaded = uiState.product
        val activeSku = loaded.skus.getOrElse(selectedSkuIndex) { loaded.skus.firstOrNull() }
        val effectiveSpecs = remember(loaded.specifications, activeSku) {
          resolveEffectiveSpecs(loaded.specifications, activeSku)
        }

        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .consumeWindowInsets(innerPadding),
          contentPadding = PaddingValues(
            bottom = innerPadding.calculateBottomPadding() + 24.dp,
          ),
          verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
          item(key = "gallery") {
            ProductHeroGallery(
              product = loaded,
              images = activeImages,
              placeholderUrls = activePlaceholders,
              initialPlaceholderUrl = initialPlaceholderUrl,
              activeSkuId = activeSku?.id,
              isSaved = isSaved,
              onBack = onBack,
              onShare = {
                val baseUrl = BuildConfig.GRAPHQL_ENDPOINT.substringBefore("/graphql").trimEnd('/')
                val productPath = loaded.slug?.takeIf { it.isNotBlank() } ?: loaded.id
                val productUrl = "$baseUrl/products/$productPath"
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                  type = "text/plain"
                  putExtra(
                    Intent.EXTRA_TEXT,
                    "${loaded.name} by ${loaded.brandName} — ${loaded.startingPrice} / ${loaded.unit}\n$productUrl",
                  )
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share Material"))
              },
              onToggleSave = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggleSave()
              },
              onZoomClick = { showZoomDialog = true },
            )
          }

          item(key = "header_pricing") {
            Column(
              modifier = Modifier.padding(horizontal = 16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(2.dp),
                  modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(enabled = loaded.brandId != null) {
                      loaded.brandId?.let(onOpenBrand)
                    }
                    .padding(vertical = 2.dp),
                ) {
                  Text(
                    text = loaded.brandName,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  if (loaded.brandId != null) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                      contentDescription = "Open brand page",
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
                if (activeSku != null) {
                  Text(
                    text = "SKU ${activeSku.skuCode}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              Text(
                text = loaded.name,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )

              if (loaded.shortDescription.isNotBlank() && loaded.shortDescription != loaded.brandName) {
                Text(
                  text = loaded.shortDescription,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              if (activeSku != null) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                      Text(
                        text = buildAnnotatedString {
                          withStyle(
                            SpanStyle(
                              fontWeight = FontWeight.Bold,
                              fontSize = MaterialTheme.typography.headlineLarge.fontSize,
                            ),
                          ) {
                            append(activeSku.pricePerUnit)
                          }
                          withStyle(
                            SpanStyle(
                              color = MaterialTheme.colorScheme.onSurfaceVariant,
                              fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                            ),
                          ) {
                            append(" / ${activeSku.unit}")
                          }
                        },
                      )
                      val stockLabel = if (activeSku.isAvailable) "Ready to quote" else "Currently unavailable"
                      Text(
                        text = stockLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }

                    Surface(
                      shape = CircleShape,
                      color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                      Text(
                        text = loaded.categoryName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                      )
                    }
                  }
                  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
              }
            }
          }

          if (loaded.skus.isNotEmpty() && activeSku != null) {
            item(key = "variants") {
              val variantAxes = remember(loaded.skus) { buildVariantAxes(loaded.skus) }
              val activeAxisValues = remember(activeSku) { skuAxisValueMap(activeSku) }

              Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "SPECIFICATIONS & OPTIONS",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  if (activeSku.skuCode.isNotBlank()) {
                    Text(
                      text = "SKU: ${activeSku.skuCode}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }

                if (variantAxes.isNotEmpty()) {
                  variantAxes.forEach { axis ->
                    val selectedValue = activeAxisValues[axis.key]
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Text(
                          text = axis.label.uppercase(),
                          style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.5.sp),
                          fontWeight = FontWeight.SemiBold,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (!selectedValue.isNullOrBlank()) {
                          Text(
                            text = selectedValue,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                          )
                        }
                      }

                      FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        axis.options.forEach { option ->
                          val isSelected = selectedValue.equals(option.value, ignoreCase = true)
                          val isCompatible = isAxisOptionCompatible(
                            skus = loaded.skus,
                            axisKey = axis.key,
                            optionValue = option.value,
                            currentSku = activeSku,
                          )
                          VariantAxisOptionChip(
                            label = option.value,
                            swatchHex = option.swatchColorHex,
                            selected = isSelected,
                            compatible = isCompatible,
                            onClick = {
                              val nextIndex = findBestSkuIndexForAxis(
                                skus = loaded.skus,
                                axisKey = axis.key,
                                optionValue = option.value,
                                currentSku = activeSku,
                              )
                              if (nextIndex != null) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedSkuIndex = nextIndex
                              }
                            },
                          )
                        }
                      }
                    }
                  }
                } else {
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    loaded.skus.forEachIndexed { index, sku ->
                      val selected = selectedSkuIndex == index
                      VariantAxisOptionChip(
                        label = sku.variantLabel,
                        swatchHex = sku.swatchColorHex,
                        selected = selected,
                        compatible = sku.isAvailable,
                        onClick = {
                          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                          selectedSkuIndex = index
                        },
                      )
                    }
                  }
                }
              }
            }
          }

          if (effectiveSpecs.isNotEmpty() || loaded.documents.isNotEmpty()) {
            item(key = "specs_docs") {
              Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                if (effectiveSpecs.isNotEmpty()) {
                  Text(
                    text = "Technical Specifications",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                  val rows = effectiveSpecs.chunked(2)
                  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    rows.forEach { pair ->
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                      ) {
                        pair.forEach { spec ->
                          Column(modifier = Modifier.weight(1f)) {
                            Text(
                              text = spec.name,
                              style = MaterialTheme.typography.bodySmall,
                              color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                              text = listOfNotNull(spec.value, spec.unit).joinToString(" "),
                              style = MaterialTheme.typography.titleSmall,
                              fontWeight = FontWeight.SemiBold,
                              color = MaterialTheme.colorScheme.onSurface,
                            )
                          }
                        }
                        if (pair.size == 1) {
                          Spacer(modifier = Modifier.weight(1f))
                        }
                      }
                    }
                  }
                  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                if (loaded.documents.isNotEmpty()) {
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    loaded.documents.forEach { doc ->
                      DocumentChip(
                        doc = doc,
                        onClick = {
                          runCatching { uriHandler.openUri(doc.url) }.onFailure {
                            scope.launch {
                              snackbarHostState.showSnackbar("Document: ${doc.name}")
                            }
                          }
                        },
                      )
                    }
                  }
                }
              }
            }
          }

          if (loaded.dealers.isNotEmpty()) {
            item(key = "dealers_strip") {
              Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Surface(
                  shape = RoundedCornerShape(16.dp),
                  color = MaterialTheme.colorScheme.surfaceContainer,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(
                      modifier = Modifier.weight(1f),
                      horizontalArrangement = Arrangement.spacedBy(12.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Storefront,
                        contentDescription = null,
                        tint = BuildoseTerracotta,
                        modifier = Modifier.size(22.dp),
                      )
                      Column {
                        Text(
                          text = "Authorized Dealers (${loaded.dealers.size})",
                          style = MaterialTheme.typography.titleSmall,
                          color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                          text = loaded.dealers.take(2).joinToString(" · ") { "${it.name} (${it.city})" },
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                    }
                      BuildoseStatusBadge(label = "Verified", tone = StatusTone.INFO)
                    }
                  }
                }
              }
            }

            item(key = "explore_tags") {
              Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text = "Explore Similar",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  BuildoseFilterPillChip(
                    label = loaded.categoryName,
                    selected = false,
                    onClick = { loaded.categoryId?.let(onOpenCategory) },
                  )
                  BuildoseFilterPillChip(
                    label = loaded.brandName,
                    selected = false,
                    onClick = { loaded.brandId?.let(onOpenBrand) },
                  )
                  effectiveSpecs
                    .filter { it.value.isNotBlank() && it.value.length <= 24 }
                    .take(4)
                    .forEach { spec ->
                      BuildoseFilterPillChip(
                        label = listOfNotNull(spec.value, spec.unit).joinToString(" "),
                        selected = false,
                        onClick = { loaded.categoryId?.let(onOpenCategory) },
                      )
                    }
                }
              }
            }

            if (uiState.brandProducts.isNotEmpty()) {
              item(key = "more_from_brand") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                  BuildoseSectionHeader(
                    title = "More from ${loaded.brandName}",
                    actionLabel = if (loaded.brandId != null) "View all" else null,
                    onActionClick = loaded.brandId?.let { bid -> { onOpenBrand(bid) } },
                    modifier = Modifier.padding(horizontal = 16.dp),
                  )
                  LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    items(uiState.brandProducts, key = { "brand_${it.id}" }, contentType = { "brand_pin" }) { item ->
                      val itemSaved = item.id in uiState.savedProductIds || item.isFavorited
                      MaterialPinCard(
                        product = item,
                        isSaved = itemSaved,
                        onClick = { onOpenProduct(item.id) },
                        onToggleSave = { onToggleSaveProduct(item.id) },
                        onLongPress = { quickActionProduct = item },
                        modifier = Modifier.size(width = 164.dp, height = 240.dp),
                        aspectRatio = 0.92f,
                      )
                    }
                  }
                }
              }
            }

            if (uiState.isLoadingRelated || uiState.relatedProducts.isNotEmpty()) {
              item(key = "more_like_this_header") {
                Column(
                  modifier = Modifier.padding(horizontal = 16.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                  Spacer(modifier = Modifier.height(2.dp))
                  BuildoseSectionHeader(title = "More Like This")
                  Text(
                    text = "Tap any material to keep exploring",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    items(RelatedFilterMode.entries) { mode ->
                      BuildoseFilterPillChip(
                        label = mode.label,
                        selected = uiState.relatedMode == mode,
                        onClick = {
                          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                          onSelectRelatedMode(mode)
                        },
                      )
                    }
                  }
                  if (uiState.isLoadingRelated) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                  }
                }
              }

              if (uiState.relatedProducts.isNotEmpty()) {
                val relatedRows = uiState.relatedProducts.chunked(2)
                items(
                  items = relatedRows,
                  key = { pair -> "rel_row_${pair.joinToString("_") { it.id }}" },
                  contentType = { "related_pin_row" },
                ) { pair ->
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                  ) {
                    pair.forEach { item ->
                      val itemSaved = item.id in uiState.savedProductIds || item.isFavorited
                      MaterialPinCard(
                        product = item,
                        isSaved = itemSaved,
                        onClick = { onOpenProduct(item.id) },
                        onToggleSave = { onToggleSaveProduct(item.id) },
                        onLongPress = { quickActionProduct = item },
                        modifier = Modifier.weight(1f),
                      )
                    }
                    if (pair.size == 1) {
                      Spacer(modifier = Modifier.weight(1f))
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

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun ProductHeroGallery(
  product: ProductItem,
  images: List<String>,
  placeholderUrls: List<String> = emptyList(),
  initialPlaceholderUrl: String? = null,
  activeSkuId: String?,
  isSaved: Boolean,
  onBack: () -> Unit,
  onShare: () -> Unit,
  onToggleSave: () -> Unit,
  onZoomClick: () -> Unit,
) {
  val pageCount = images.size.coerceAtLeast(1)
  // Key only by product.id so upgrading from cached thumbnail (1 image) to full gallery (N images)
  // does NOT tear down and recreate the HorizontalPager mid-transition.
  val pagerState = key(product.id) {
    rememberPagerState(pageCount = { pageCount })
  }
  LaunchedEffect(activeSkuId) {
    if (pagerState.currentPage != 0) {
      pagerState.scrollToPage(0)
    }
  }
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

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(340.dp)
      .then(heroSharedMod)
      .background(MaterialTheme.colorScheme.surfaceContainer),
  ) {
    if (images.isNotEmpty()) {
      HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
      ) { page ->
        val pagePlaceholder = placeholderUrls.getOrNull(page)
          ?: if (page == 0) initialPlaceholderUrl else null
        BuildoseMaterialThumbnail(
          imageUrl = images[page],
          placeholderUrl = pagePlaceholder,
          contentDescription = product.name,
          shape = RoundedCornerShape(0.dp),
          modifier = Modifier.fillMaxSize(),
        )
      }
    } else {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(BuildoseCharcoal)
          .padding(horizontal = 20.dp, vertical = 56.dp),
        contentAlignment = Alignment.CenterStart,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BuildoseStatusBadge(label = product.categoryName, tone = StatusTone.PRIMARY)
            BuildoseStatusBadge(
              label = if (product.isAvailable) "Available" else "Unavailable",
              tone = if (product.isAvailable) StatusTone.SUCCESS else StatusTone.WARNING,
            )
          }
          Text(
            text = product.brandName,
            style = MaterialTheme.typography.labelLarge,
            color = BuildoseBandMute,
          )
          Text(
            text = product.name,
            style = MaterialTheme.typography.headlineLarge,
            color = BuildoseBandInk,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 16.dp, vertical = 12.dp),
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
        BuildoseCircleIconButton(
          icon = Icons.Rounded.Share,
          contentDescription = "Share product",
          onClick = onShare,
          size = 40.dp,
          iconSize = 20.dp,
        )
        BuildoseCircleIconButton(
          icon = if (isSaved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
          contentDescription = "Save to wishlist",
          onClick = onToggleSave,
          size = 40.dp,
          iconSize = 20.dp,
          iconTint = if (isSaved) BuildoseTerracotta else MaterialTheme.colorScheme.onSurface,
        )
      }
    }

    Row(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        shape = CircleShape,
        color = BuildoseCharcoal,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          repeat(pageCount.coerceAtMost(5)) { idx ->
            val active = idx == pagerState.currentPage
            Box(
              modifier = Modifier
                .size(if (active) 8.dp else 6.dp)
                .clip(CircleShape)
                .background(if (active) BuildoseTerracotta else MaterialTheme.colorScheme.outline),
            )
          }
          Text(
            text = "${pagerState.currentPage + 1} / $pageCount",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(start = 4.dp),
          )
        }
      }

      Surface(
        onClick = onZoomClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.ZoomIn,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "Texture",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}

@Composable
private fun DocumentChip(
  doc: ProductAttachment,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Description,
        contentDescription = null,
        tint = BuildoseTerracotta,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = doc.name,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

private val KNOWN_SPEC_UNITS = listOf("mm", "cm", "m", "kg", "g", "l", "ml", "kv", "w", "hz", "bar", "psi")

private fun normalizeSpecKey(raw: String): String =
  raw.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')

private fun splitKeyAndUnit(rawKey: String): Pair<String, String?> {
  val norm = normalizeSpecKey(rawKey)
  val parts = norm.split('_')
  if (parts.size >= 2 && parts.last() in KNOWN_SPEC_UNITS) {
    val unit = parts.last()
    val base = parts.dropLast(1).joinToString("_")
    return base to unit
  }
  return norm to null
}

private fun humanizeSpecKey(normBase: String): String =
  normBase.split('_')
    .filter { it.isNotBlank() }
    .joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }

internal fun resolveEffectiveSpecs(
  baseSpecs: List<ProductSpecItem>,
  activeSku: ProductSkuOption?,
): List<ProductSpecItem> {
  if (activeSku == null) return baseSpecs

  val result = baseSpecs.toMutableList()

  fun upsertSpec(name: String, value: String, unit: String?, key: String?) {
    val (normBase, inferredUnit) = splitKeyAndUnit(key ?: name)
    val fullNorm = normalizeSpecKey(key ?: name)
    val existingIndex = result.indexOfFirst { existing ->
      val existingKeyNorm = existing.key?.let(::normalizeSpecKey)
      val existingNameNorm = normalizeSpecKey(existing.name)
      existingKeyNorm == fullNorm ||
        existingKeyNorm == normBase ||
        existingNameNorm == fullNorm ||
        existingNameNorm == normBase
    }
    if (existingIndex >= 0) {
      val current = result[existingIndex]
      result[existingIndex] = current.copy(
        value = value,
        unit = unit ?: current.unit ?: inferredUnit,
      )
    } else {
      result.add(
        ProductSpecItem(
          name = name,
          value = value,
          unit = unit ?: inferredUnit,
          key = key,
        ),
      )
    }
  }

  activeSku.variantSpecs.forEach { variantSpec ->
    upsertSpec(
      name = variantSpec.name,
      value = variantSpec.value,
      unit = variantSpec.unit,
      key = variantSpec.key,
    )
  }

  activeSku.specOverrides.forEach { (rawKey, overrideValue) ->
    val (normBase, inferredUnit) = splitKeyAndUnit(rawKey)
    upsertSpec(
      name = humanizeSpecKey(normBase),
      value = overrideValue,
      unit = inferredUnit,
      key = rawKey,
    )
  }

  return result
}


private data class VariantAxisOption(
  val axisKey: String,
  val value: String,
  val swatchColorHex: String? = null,
)

private data class VariantAxisGroup(
  val key: String,
  val label: String,
  val options: List<VariantAxisOption>,
)

private fun normalizedAxisInfo(spec: ProductSpecItem): Pair<String, String> {
  var label = spec.name.trim().replace('_', ' ')
  val colonIdx = label.indexOf(':')
  if (colonIdx > 0) {
    val prefix = label.substring(0, colonIdx).trim()
    if (prefix.isNotEmpty()) label = prefix
  }
  if (label.isEmpty()) label = "Option"
  val explicitKey = spec.key?.trim()
  val key = if (!explicitKey.isNullOrEmpty() && !explicitKey.contains(':')) {
    explicitKey.lowercase()
  } else {
    label.lowercase()
  }
  return key to label
}

private fun skuAxisValueMap(sku: ProductSkuOption): Map<String, String> {
  val map = linkedMapOf<String, String>()
  sku.variantSpecs.forEach { spec ->
    val (key, _) = normalizedAxisInfo(spec)
    val value = spec.value.trim()
    if (key.isNotEmpty() && value.isNotEmpty()) {
      map[key] = value
    }
  }
  return map
}

private fun buildVariantAxes(skus: List<ProductSkuOption>): List<VariantAxisGroup> {
  val axisOrder = mutableListOf<String>()
  val axisLabels = mutableMapOf<String, String>()
  val axisValues = mutableMapOf<String, MutableList<VariantAxisOption>>()
  val seenValues = mutableMapOf<String, MutableSet<String>>()

  skus.forEach { sku ->
    sku.variantSpecs.forEach { spec ->
      val rawValue = spec.value.trim()
      if (rawValue.isEmpty()) return@forEach
      val (axisKey, rawLabel) = normalizedAxisInfo(spec)
      if (axisKey.isEmpty()) return@forEach

      if (axisKey !in axisLabels) {
        axisOrder.add(axisKey)
        axisLabels[axisKey] = rawLabel.ifEmpty { axisKey.replaceFirstChar { it.uppercase() } }
        axisValues[axisKey] = mutableListOf()
        seenValues[axisKey] = mutableSetOf()
      }

      val normalizedValue = rawValue.lowercase()
      if (seenValues[axisKey]?.add(normalizedValue) == true) {
        val swatch = if (
          axisKey.contains("color") ||
          axisKey.contains("colour") ||
          axisKey.contains("shade") ||
          axisKey.contains("finish")
        ) {
          sku.swatchColorHex
        } else {
          null
        }
        axisValues[axisKey]?.add(
          VariantAxisOption(axisKey = axisKey, value = rawValue, swatchColorHex = swatch),
        )
      }
    }
  }

  return axisOrder.mapNotNull { key ->
    val label = axisLabels[key] ?: return@mapNotNull null
    val options = axisValues[key] ?: return@mapNotNull null
    if (options.isEmpty()) null else VariantAxisGroup(key = key, label = label, options = options)
  }
}

private fun isAxisOptionCompatible(
  skus: List<ProductSkuOption>,
  axisKey: String,
  optionValue: String,
  currentSku: ProductSkuOption,
): Boolean {
  val currentMap = skuAxisValueMap(currentSku)
  return skus.any { sku ->
    val skuMap = skuAxisValueMap(sku)
    if (!skuMap[axisKey].equals(optionValue, ignoreCase = true)) return@any false
    currentMap.all { (otherKey, otherVal) ->
      otherKey == axisKey || skuMap[otherKey].equals(otherVal, ignoreCase = true)
    }
  }
}

private fun findBestSkuIndexForAxis(
  skus: List<ProductSkuOption>,
  axisKey: String,
  optionValue: String,
  currentSku: ProductSkuOption,
): Int? {
  val currentMap = skuAxisValueMap(currentSku)
  var bestIndex: Int? = null
  var bestScore = -1

  skus.forEachIndexed { index, sku ->
    val skuMap = skuAxisValueMap(sku)
    if (!skuMap[axisKey].equals(optionValue, ignoreCase = true)) return@forEachIndexed
    var score = if (sku.isAvailable) 1 else 0
    currentMap.forEach { (otherKey, otherVal) ->
      if (otherKey != axisKey && skuMap[otherKey].equals(otherVal, ignoreCase = true)) {
        score += 10
      }
    }
    if (score > bestScore) {
      bestScore = score
      bestIndex = index
    }
  }
  return bestIndex
}

@Composable
private fun VariantAxisOptionChip(
  label: String,
  swatchHex: String?,
  selected: Boolean,
  compatible: Boolean,
  onClick: () -> Unit,
) {
  val shape = RoundedCornerShape(8.dp)
  val borderColor = when {
    selected -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.outlineVariant
  }
  val backgroundColor = when {
    selected || compatible -> MaterialTheme.colorScheme.surfaceContainerLowest
    else -> MaterialTheme.colorScheme.surfaceContainerLow
  }
  val contentColor = when {
    selected || compatible -> MaterialTheme.colorScheme.onSurface
    else -> MaterialTheme.colorScheme.onSurfaceVariant
  }

  Surface(
    shape = shape,
    color = backgroundColor,
    border = if (selected || compatible) {
      BorderStroke(if (selected) 1.75.dp else 1.dp, borderColor)
    } else {
      null
    },
    modifier = Modifier
      .then(
        if (!selected && !compatible) {
          Modifier.drawBehind {
            val strokePx = 1.dp.toPx()
            val radiusPx = 8.dp.toPx()
            drawRoundRect(
              color = borderColor,
              style = Stroke(
                width = strokePx,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
              ),
              cornerRadius = CornerRadius(radiusPx, radiusPx),
            )
          }
        } else {
          Modifier
        },
      )
      .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(7.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (!swatchHex.isNullOrBlank()) {
        BuildoseSwatchDot(
          hex = swatchHex,
          fallbackIndex = 0,
          size = 12.dp,
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        color = contentColor,
        maxLines = 1,
      )
    }
  }
}


@Composable
private fun FullScreenImageViewerDialog(
  imageUrls: List<String>,
  title: String,
  onDismiss: () -> Unit,
) {
  val pagerState = rememberPagerState(pageCount = { imageUrls.size.coerceAtLeast(1) })

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false,
    ),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black),
    ) {
      if (imageUrls.isEmpty()) {
        Text(
          text = "No images available",
          color = Color.White.copy(alpha = 0.75f),
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.align(Alignment.Center),
        )
      } else {
        HorizontalPager(
          state = pagerState,
          modifier = Modifier.fillMaxSize(),
        ) { page ->
          var scale by remember(page) { mutableFloatStateOf(1f) }
          var offset by remember(page) { mutableStateOf(Offset.Zero) }

          Box(
            modifier = Modifier
              .fillMaxSize()
              .pointerInput(page) {
                detectTapGestures(
                  onDoubleTap = {
                    if (scale > 1.05f) {
                      scale = 1f
                      offset = Offset.Zero
                    } else {
                      scale = 2.5f
                    }
                  },
                )
              }
              .pointerInput(page) {
                detectTransformGestures { _, pan, zoom, _ ->
                  val newScale = (scale * zoom).coerceIn(1f, 4f)
                  scale = newScale
                  offset = if (newScale > 1.05f) offset + pan else Offset.Zero
                }
              },
            contentAlignment = Alignment.Center,
          ) {
            coil.compose.AsyncImage(
              model = imageUrls[page],
              contentDescription = "$title image ${page + 1}",
              contentScale = androidx.compose.ui.layout.ContentScale.Fit,
              modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                  scaleX = scale,
                  scaleY = scale,
                  translationX = offset.x,
                  translationY = offset.y,
                ),
            )
          }
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .statusBarsPadding()
          .padding(horizontal = 12.dp, vertical = 12.dp)
          .align(Alignment.TopCenter),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .size(48.dp)
            .background(Color.Black.copy(alpha = 0.55f), CircleShape),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Close full-screen image",
            tint = Color.White,
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (imageUrls.isNotEmpty()) {
            Text(
              text = "${pagerState.currentPage + 1} / ${imageUrls.size}",
              color = Color.White.copy(alpha = 0.8f),
              style = MaterialTheme.typography.labelSmall,
            )
          }
        }
      }
    }
  }
}

@Preview(name = "PDP Light", showBackground = true, showSystemUi = true)
@Preview(
  name = "PDP Dark",
  showBackground = true,
  showSystemUi = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun ProductDetailScreenPreview() {
  BuildoseTheme {
    ProductDetailScreenContent(
      uiState = ProductDetailUiState.Success(
        product = ProductItem(
          id = "p1",
          name = "Statuario Marmo Vitrified Slab",
          brandName = "Kajaria Eternity",
          categoryId = "c1",
          categoryName = "Vitrified Tiles",
          shortDescription = "600 × 1200 mm architectural porcelain slab with R10 matte glaze.",
          startingPrice = "₹168",
          unit = "Sq.Ft",
          isAvailable = true,
          isFeatured = true,
          skus = listOf(
            ProductSkuOption("s1", "KAJ-ST-612-M", "Statuario White", "Statuario White", "₹168", "Sq.Ft", true),
            ProductSkuOption("s2", "KAJ-CH-612-M", "Matte Charcoal", "Matte Charcoal", "₹182", "Sq.Ft", true),
          ),
          specifications = listOf(
            ProductSpecItem("Slip Rating", "R10 Matte"),
            ProductSpecItem("Water Absorption", "< 0.5%"),
            ProductSpecItem("Thickness", "9", "mm"),
            ProductSpecItem("Application", "Floor & Wall"),
          ),
          dealers = listOf(ProductDealerItem("d1", "Malabar Ceramics Pvt Ltd", "Kozhikode", "Kerala")),
        ),
      ),
      isAuthenticated = true,
      onBack = {},
      onRetry = {},
      onRequireAuth = {},
      onToggleSave = {},
      onAddToBoq = { _, _, _, _ -> },
      onClearFeedback = {},
    )
  }
}
