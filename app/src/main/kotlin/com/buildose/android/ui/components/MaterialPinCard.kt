package com.buildose.android.ui.components

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddToPhotos
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.buildose.android.data.IdeaBoard
import com.buildose.android.data.ProductItem
import com.buildose.android.ui.theme.BuildoseCharcoal
import com.buildose.android.ui.theme.BuildoseTerracotta
import kotlin.math.abs

/**
 * Deterministic masonry aspect ratio derived from [productId] so tiles vary organically
 * without shifting positions across recompositions or back-stack pops.
 */
fun pinAspectRatioFor(productId: String): Float {
  return when (abs(productId.hashCode()) % 4) {
    0 -> 0.78f // tall editorial slab
    1 -> 1.0f  // square swatch
    2 -> 0.88f // portrait detail
    else -> 1.12f // landscape install
  }
}

/**
 * Pinterest-inspired image-first Material Pin card for staggered masonry grids across
 * Discover (Home), Explore (Catalog), and "More Like This" (Product Detail).
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun MaterialPinCard(
  product: ProductItem,
  isSaved: Boolean,
  onClick: () -> Unit,
  onToggleSave: () -> Unit,
  modifier: Modifier = Modifier,
  onLongPress: (() -> Unit)? = null,
  onMoreClick: (() -> Unit)? = onLongPress,
  useSharedElement: Boolean = false,
  aspectRatio: Float = remember(product.id, product.primaryAspectRatio) {
    product.primaryAspectRatio?.takeIf { it.isFinite() && it > 0f }?.coerceIn(0.68f, 1.45f)
      ?: pinAspectRatioFor(product.id)
  },
) {
  val haptics = LocalHapticFeedback.current
  val heartScale by animateFloatAsState(
    targetValue = if (isSaved) 1.12f else 1f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium,
    ),
    label = "pin_save_scale",
  )

  val swatches = remember(product.skus) {
    product.skus.mapNotNull { it.swatchColorHex?.takeIf { h -> h.isNotBlank() } }.distinct().take(3)
  }
  val primaryImage = remember(product.imageUrls, product.skus) {
    product.imageUrls.firstOrNull() ?: product.skus.firstOrNull { it.imageUrls.isNotEmpty() }?.imageUrls?.firstOrNull()
  }

  val sharedScope = LocalSharedTransitionScope.current
  val animScope = LocalAnimatedVisibilityScope.current
  val imageSharedMod = if (useSharedElement && sharedScope != null && animScope != null) {
    with(sharedScope) {
      Modifier.sharedElement(
        sharedContentState = rememberSharedContentState(key = "product_hero_${product.id}"),
        animatedVisibilityScope = animScope,
      )
    }
  } else {
    Modifier
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .combinedClickable(
        onClick = onClick,
        onLongClick = if (onLongPress != null) {
          {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onLongPress()
          }
        } else {
          null
        },
      ),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(aspectRatio)
        .then(imageSharedMod)
        .clip(RoundedCornerShape(14.dp))
        .background(MaterialTheme.colorScheme.surfaceContainer),
    ) {
      BuildoseMaterialThumbnail(
        imageUrl = primaryImage,
        contentDescription = product.name,
        fallbackLabel = product.brandName,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.matchParentSize(),
      )

      if (swatches.isNotEmpty()) {
        Surface(
          shape = CircleShape,
          color = Color.Black.copy(alpha = 0.45f),
          modifier = Modifier
            .align(Alignment.TopStart)
            .padding(8.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            swatches.forEachIndexed { idx, hex ->
              BuildoseSwatchDot(
                hex = hex,
                fallbackIndex = idx,
                size = 11.dp,
                modifier = if (idx > 0) Modifier.offset(x = (-3 * idx).dp) else Modifier,
              )
            }
          }
        }
      }

      Surface(
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onToggleSave()
        },
        shape = CircleShape,
        color = if (isSaved) BuildoseTerracotta else Color.Black.copy(alpha = 0.42f),
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(6.dp)
          .size(34.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = if (isSaved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = if (isSaved) "Remove from saved" else "Save material",
            tint = Color.White,
            modifier = Modifier
              .size(18.dp)
              .scale(heartScale),
          )
        }
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 2.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = product.name,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${product.brandName} · ${product.startingPrice}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (onMoreClick != null) {
        IconButton(
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onMoreClick()
          },
          modifier = Modifier.size(28.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.MoreHoriz,
            contentDescription = "More actions for ${product.name}",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

/**
 * Long-press / overflow quick action sheet inspired by Pinterest's pin menu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PinQuickActionSheet(
  product: ProductItem,
  isSaved: Boolean,
  isCompared: Boolean = false,
  activeProjectName: String? = null,
  onDismiss: () -> Unit,
  onToggleSave: () -> Unit,
  onSaveToBoard: () -> Unit,
  onFindSimilar: () -> Unit,
  onToggleCompare: (() -> Unit)? = null,
  onQuickPinToBoq: (() -> Unit)? = null,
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
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        BuildoseMaterialThumbnail(
          imageUrl = product.imageUrls.firstOrNull(),
          contentDescription = product.name,
          fallbackLabel = product.brandName,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.size(56.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = product.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${product.brandName} · ${product.categoryName}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Spacer(modifier = Modifier.height(4.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      Spacer(modifier = Modifier.height(4.dp))

      QuickActionRow(
        icon = if (isSaved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
        label = if (isSaved) "Remove from Saved" else "Save Material",
        iconTint = if (isSaved) BuildoseTerracotta else MaterialTheme.colorScheme.onSurface,
        onClick = {
          onToggleSave()
          onDismiss()
        },
      )
      QuickActionRow(
        icon = Icons.Rounded.BookmarkBorder,
        label = "Save to Idea Board…",
        onClick = {
          onDismiss()
          onSaveToBoard()
        },
      )
      QuickActionRow(
        icon = Icons.Rounded.AutoAwesome,
        label = "More Like This",
        onClick = {
          onDismiss()
          onFindSimilar()
        },
      )
      if (onToggleCompare != null) {
        QuickActionRow(
          icon = Icons.AutoMirrored.Rounded.CompareArrows,
          label = if (isCompared) "Remove from Compare" else "Compare Specs",
          iconTint = if (isCompared) BuildoseTerracotta else MaterialTheme.colorScheme.onSurface,
          onClick = {
            onToggleCompare()
            onDismiss()
          },
        )
      }
      if (onQuickPinToBoq != null && !activeProjectName.isNullOrBlank()) {
        QuickActionRow(
          icon = Icons.Rounded.AddToPhotos,
          label = "Pin to $activeProjectName BOQ",
          iconTint = BuildoseTerracotta,
          onClick = {
            onQuickPinToBoq()
            onDismiss()
          },
        )
      }
    }
  }
}

@Composable
private fun QuickActionRow(
  icon: ImageVector,
  label: String,
  onClick: () -> Unit,
  iconTint: Color = MaterialTheme.colorScheme.onSurface,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = iconTint,
      modifier = Modifier.size(22.dp),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.bodyLarge,
      fontWeight = FontWeight.Medium,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

/**
 * Local Idea Board picker / creator sheet. Shows only user-created boards (no hardcoded defaults).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaveToBoardSheet(
  product: ProductItem,
  boards: List<IdeaBoard>,
  onDismiss: () -> Unit,
  onToggleBoard: (boardId: String) -> Unit,
  onCreateBoard: (name: String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var newBoardName by remember { mutableStateOf("") }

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
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "Save to Board",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = product.name,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (boards.isEmpty()) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "Create your first board below to group materials by room, mood, or project.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp),
          )
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          boards.forEach { board ->
            val inBoard = product.id in board.productIds
            Surface(
              onClick = { onToggleBoard(board.id) },
              shape = RoundedCornerShape(12.dp),
              color = if (inBoard) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
              else MaterialTheme.colorScheme.surfaceContainerLow,
              border = BorderStroke(
                width = if (inBoard) 1.5.dp else 1.dp,
                color = if (inBoard) BuildoseTerracotta else MaterialTheme.colorScheme.outlineVariant,
              ),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(
                    imageVector = if (inBoard) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = null,
                    tint = if (inBoard) BuildoseTerracotta else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                  )
                  Column {
                    Text(
                      text = board.name,
                      style = MaterialTheme.typography.titleSmall,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${board.productIds.size} saved",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                if (inBoard) {
                  Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "In board",
                    tint = BuildoseTerracotta,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedTextField(
          value = newBoardName,
          onValueChange = { newBoardName = it },
          label = { Text("New board name") },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(2.dp))
        Button(
          onClick = {
            val clean = newBoardName.trim()
            if (clean.isNotEmpty()) {
              onCreateBoard(clean)
              newBoardName = ""
            }
          },
          enabled = newBoardName.trim().isNotEmpty(),
          shape = CircleShape,
          modifier = Modifier.height(50.dp),
        ) {
          Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Create")
        }
      }
    }
  }
}
