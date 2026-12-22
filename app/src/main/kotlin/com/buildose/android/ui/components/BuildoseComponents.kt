package com.buildose.android.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.memory.MemoryCache
import coil.request.ImageRequest
import coil.size.Precision
import com.buildose.android.R
import com.buildose.android.ui.theme.BuildoseBandInk
import com.buildose.android.ui.theme.BuildoseBandSurface
import com.buildose.android.ui.theme.BuildoseBlueprintTeal
import com.buildose.android.ui.theme.BuildoseBlueprintTealDark
import com.buildose.android.ui.theme.BuildoseCharcoal
import com.buildose.android.ui.theme.BuildoseTerracotta
import com.buildose.android.ui.theme.statusInfoContainerDark
import com.buildose.android.ui.theme.statusInfoContainerLight
import com.buildose.android.ui.theme.statusOnInfoContainerDark
import com.buildose.android.ui.theme.statusOnInfoContainerLight
import com.buildose.android.ui.theme.statusOnSuccessContainerDark
import com.buildose.android.ui.theme.statusOnSuccessContainerLight
import com.buildose.android.ui.theme.statusOnWarningContainerDark
import com.buildose.android.ui.theme.statusOnWarningContainerLight
import com.buildose.android.ui.theme.statusSuccessContainerDark
import com.buildose.android.ui.theme.statusSuccessContainerLight
import com.buildose.android.ui.theme.statusWarningContainerDark
import com.buildose.android.ui.theme.statusWarningContainerLight

enum class StatusTone {
  PRIMARY,
  INFO,
  SUCCESS,
  WARNING,
  ERROR,
  NEUTRAL,
}

/**
 * Official Buildose squircle "B" badge mark.
 */
@Composable
fun BuildoseBrandMark(
  modifier: Modifier = Modifier,
  size: Dp = 32.dp,
) {
  Image(
    painter = painterResource(id = R.drawable.buildose_mark),
    contentDescription = "Buildose",
    contentScale = ContentScale.Fit,
    modifier = modifier.size(size),
  )
}

/**
 * Official Buildose horizontal squircle + wordmark lockup, adapting to light/dark backgrounds.
 */
@Composable
fun BuildoseWordmark(
  modifier: Modifier = Modifier,
  height: Dp = 24.dp,
  onDark: Boolean = isSystemInDarkTheme(),
) {
  Image(
    painter = painterResource(
      id = if (onDark) R.drawable.buildose_wordmark_dark else R.drawable.buildose_wordmark_light,
    ),
    contentDescription = "Buildose",
    contentScale = ContentScale.Fit,
    modifier = modifier.height(height),
  )
}

/**
 * Circular hairline-bordered icon button matching the Stitch UI chrome.
 */
@Composable
fun BuildoseCircleIconButton(
  icon: ImageVector,
  contentDescription: String?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  size: Dp = 36.dp,
  iconSize: Dp = 19.dp,
  containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
  iconTint: Color = MaterialTheme.colorScheme.onSurface,
  showDot: Boolean = false,
) {
  IconButton(
    onClick = onClick,
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .background(containerColor)
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
  ) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = iconTint,
        modifier = Modifier.size(iconSize),
      )
      if (showDot) {
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(top = 6.dp, end = 7.dp)
            .size(7.dp)
            .clip(CircleShape)
            .background(BuildoseTerracotta),
        )
      }
    }
  }
}

/**
 * Stitch pill filter chip: deep charcoal when selected in light mode, primary container in dark mode.
 */
@Composable
fun BuildoseFilterPillChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  leadingIcon: (@Composable () -> Unit)? = null,
) {
  val isDark = isSystemInDarkTheme()
  val containerColor = when {
    selected && isDark -> MaterialTheme.colorScheme.primary
    selected -> BuildoseCharcoal
    else -> MaterialTheme.colorScheme.surfaceContainer
  }
  val contentColor = when {
    selected -> MaterialTheme.colorScheme.onPrimary
    else -> MaterialTheme.colorScheme.onSurface
  }
  FilterChip(
    selected = selected,
    onClick = onClick,
    modifier = modifier,
    shape = CircleShape,
    label = {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    },
    leadingIcon = leadingIcon,
    colors = FilterChipDefaults.filterChipColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainer,
      labelColor = MaterialTheme.colorScheme.onSurface,
      iconColor = MaterialTheme.colorScheme.onSurface,
      selectedContainerColor = containerColor,
      selectedLabelColor = contentColor,
      selectedLeadingIconColor = contentColor,
    ),
  )
}

/**
 * Material image container with architectural specimen placeholder fallback when imageUrl is absent.
 */
@Composable
fun BuildoseMaterialThumbnail(
  imageUrl: String?,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  placeholderUrl: String? = null,
  fallbackIcon: ImageVector = Icons.Rounded.Layers,
  fallbackLabel: String? = null,
  shape: RoundedCornerShape = RoundedCornerShape(12.dp),
) {
  Box(
    modifier = modifier
      .clip(shape)
      .background(MaterialTheme.colorScheme.surfaceContainer),
    contentAlignment = Alignment.Center,
  ) {
    if (!imageUrl.isNullOrBlank()) {
      val context = LocalContext.current
      val usePlaceholder = !placeholderUrl.isNullOrBlank() && placeholderUrl != imageUrl
      var fullImageLoaded by remember(imageUrl) { mutableStateOf(!usePlaceholder) }
      val imageRequest = remember(context, imageUrl, placeholderUrl) {
        ImageRequest.Builder(context)
          .data(imageUrl)
          .precision(Precision.INEXACT)
          .allowRgb565(true)
          .apply {
            if (usePlaceholder) {
              // Keep the warm listing thumbnail visible while full-res loads (no blank gap).
              placeholderMemoryCacheKey(MemoryCache.Key(placeholderUrl))
              crossfade(false)
            } else {
              crossfade(80)
            }
          }
          .build()
      }
      if (usePlaceholder && !fullImageLoaded) {
        val placeholderRequest = remember(context, placeholderUrl) {
          ImageRequest.Builder(context)
            .data(placeholderUrl)
            .precision(Precision.INEXACT)
            .allowRgb565(true)
            .crossfade(false)
            .build()
        }
        AsyncImage(
          model = placeholderRequest,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
      AsyncImage(
        model = imageRequest,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        onSuccess = { fullImageLoaded = true },
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(8.dp),
      ) {
        Icon(
          imageVector = fallbackIcon,
          contentDescription = contentDescription,
          tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
          modifier = Modifier.size(22.dp),
        )
        if (!fallbackLabel.isNullOrBlank()) {
          Text(
            text = fallbackLabel.take(10),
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

/**
 * Parses a hex color string (e.g. "#F26323") or falls back to a neutral architectural swatch.
 */
@Composable
fun BuildoseSwatchDot(
  hex: String?,
  fallbackIndex: Int = 0,
  size: Dp = 12.dp,
  modifier: Modifier = Modifier,
) {
  val parsedColor = remember(hex) {
    hex?.trim()?.takeIf { it.startsWith("#") && (it.length == 7 || it.length == 9) }?.let {
      runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull()
    }
  } ?: when (fallbackIndex % 3) {
    0 -> Color.White
    1 -> MaterialTheme.colorScheme.surfaceContainerHigh
    else -> BuildoseCharcoal
  }

  Surface(
    modifier = modifier.size(size),
    shape = CircleShape,
    color = parsedColor,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
  ) {}
}

/**
 * Technical specification chip using Buildose's Mineral Blueprint Teal accent.
 */
@Composable
fun BuildoseTechSpecChip(
  label: String,
  modifier: Modifier = Modifier,
) {
  val isDark = isSystemInDarkTheme()
  val accent = if (isDark) BuildoseBlueprintTealDark else BuildoseBlueprintTeal
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(6.dp),
    color = accent.copy(alpha = 0.10f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = accent,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
    )
  }
}

/**
 * Architectural hairline specification sheet card (pure white on warm alabaster in light mode,
 * matte charcoal surface in dark mode, 1px hairline border, spring press micro-motion).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BuildoseSpecCard(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
  borderWidth: Dp = 1.dp,
  containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
  shape: RoundedCornerShape = RoundedCornerShape(16.dp),
  content: @Composable ColumnScope.() -> Unit,
) {
  val border = BorderStroke(borderWidth, borderColor)

  if (onClick != null) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
      targetValue = if (pressed) 0.982f else 1f,
      animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
      label = "CardPressScale",
    )
    Surface(
      onClick = onClick,
      interactionSource = interactionSource,
      modifier = modifier
        .fillMaxWidth()
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        },
      shape = shape,
      color = containerColor,
      border = border,
    ) {
      Column(content = content)
    }
  } else {
    Surface(
      modifier = modifier.fillMaxWidth(),
      shape = shape,
      color = containerColor,
      border = border,
    ) {
      Column(content = content)
    }
  }
}

@Composable
fun BuildoseShimmerBox(
  modifier: Modifier = Modifier,
  shape: RoundedCornerShape = RoundedCornerShape(12.dp),
) {
  val transition = rememberInfiniteTransition(label = "Shimmer")
  val shift by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1000f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1150, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "ShimmerShift",
  )
  val base = MaterialTheme.colorScheme.surfaceContainer
  val highlight = MaterialTheme.colorScheme.surfaceContainerHigh
  val brush = Brush.linearGradient(
    colors = listOf(base, highlight, base),
    start = Offset(shift - 300f, shift - 300f),
    end = Offset(shift, shift),
  )
  Box(
    modifier = modifier
      .clip(shape)
      .background(brush),
  )
}

@Composable
fun BuildoseHomeSkeleton(modifier: Modifier = Modifier) {
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(20.dp),
    userScrollEnabled = false,
  ) {
    item {
      BuildoseShimmerBox(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(256.dp),
      )
    }
    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), userScrollEnabled = false) {
        items(5) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            BuildoseShimmerBox(shape = RoundedCornerShape(16.dp), modifier = Modifier.size(80.dp))
            BuildoseShimmerBox(shape = RoundedCornerShape(6.dp), modifier = Modifier.width(68.dp).height(12.dp))
          }
        }
      }
    }
    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), userScrollEnabled = false) {
        items(3) {
          BuildoseShimmerBox(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .width(208.dp)
              .height(260.dp),
          )
        }
      }
    }
  }
}

@Composable
fun BuildoseCatalogSkeleton(modifier: Modifier = Modifier) {
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    userScrollEnabled = false,
  ) {
    item {
      BuildoseShimmerBox(shape = CircleShape, modifier = Modifier.fillMaxWidth().height(52.dp))
    }
    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), userScrollEnabled = false) {
        items(4) {
          BuildoseShimmerBox(shape = CircleShape, modifier = Modifier.width(96.dp).height(34.dp))
        }
      }
    }
    items(4) {
      BuildoseShimmerBox(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().height(112.dp))
    }
  }
}

@Composable
fun BuildoseProjectsSkeleton(modifier: Modifier = Modifier) {
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    userScrollEnabled = false,
  ) {
    item {
      BuildoseShimmerBox(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().height(206.dp))
    }
    items(3) {
      BuildoseShimmerBox(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().height(112.dp))
    }
  }
}

/**
 * Matte charcoal architectural hero band (#141416 / #18181B) matching Buildose's dark hero bands.
 */
@Composable
fun BuildoseHeroBand(
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  val isDark = isSystemInDarkTheme()
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = if (isDark) BuildoseBandSurface else BuildoseCharcoal,
    contentColor = BuildoseBandInk,
    border = if (isDark) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
  ) {
    Column(content = content)
  }
}

@Composable
fun BuildoseStatusBadge(
  label: String,
  tone: StatusTone = StatusTone.PRIMARY,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
) {
  val isDark = isSystemInDarkTheme()
  val (containerColor, contentColor) = when (tone) {
    StatusTone.PRIMARY -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    StatusTone.INFO -> if (isDark) {
      statusInfoContainerDark to statusOnInfoContainerDark
    } else {
      statusInfoContainerLight to statusOnInfoContainerLight
    }
    StatusTone.SUCCESS -> if (isDark) {
      statusSuccessContainerDark to statusOnSuccessContainerDark
    } else {
      statusSuccessContainerLight to statusOnSuccessContainerLight
    }
    StatusTone.WARNING -> if (isDark) {
      statusWarningContainerDark to statusOnWarningContainerDark
    } else {
      statusWarningContainerLight to statusOnWarningContainerLight
    }
    StatusTone.ERROR -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    StatusTone.NEUTRAL -> MaterialTheme.colorScheme.surfaceContainer to MaterialTheme.colorScheme.onSurfaceVariant
  }

  Surface(
    modifier = modifier,
    shape = CircleShape,
    color = containerColor,
    contentColor = contentColor,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          modifier = Modifier.size(13.dp),
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

fun statusToneFor(rawStatus: String): StatusTone {
  return when (rawStatus.uppercase()) {
    "ACTIVE", "APPROVED", "VERIFIED", "AWARDED", "DELIVERED", "PAID", "ACCEPTED", "RECEIVED" -> StatusTone.SUCCESS
    "OPEN", "CONFIRMED", "PROCESSING", "SHIPPED", "IN_TRANSIT", "QUOTED", "SUBMITTED", "RESPONDED", "RFQ_CREATED" -> StatusTone.INFO
    "PENDING", "DRAFT", "PARTIAL", "ON_HOLD", "SENT", "REVISED", "ADDED" -> StatusTone.WARNING
    "CANCELLED", "REJECTED", "FAILED", "EXPIRED", "SUSPENDED" -> StatusTone.ERROR
    else -> StatusTone.NEUTRAL
  }
}

@Composable
fun BuildoseSectionHeader(
  title: String,
  modifier: Modifier = Modifier,
  actionLabel: String? = null,
  onActionClick: (() -> Unit)? = null,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    if (actionLabel != null && onActionClick != null) {
      TextButton(onClick = onActionClick) {
        Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
      }
    }
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BuildoseLoadingState(
  message: String,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
      modifier = Modifier.padding(24.dp),
    ) {
      ContainedLoadingIndicator()
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
fun BuildoseEmptyState(
  icon: ImageVector,
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
  actionLabel: String? = null,
  onActionClick: (() -> Unit)? = null,
) {
  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 32.dp, vertical = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        modifier = Modifier.size(68.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(32.dp),
          )
        }
      }
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      if (actionLabel != null && onActionClick != null) {
        Spacer(modifier = Modifier.height(4.dp))
        FilledTonalButton(onClick = onActionClick) {
          Text(text = actionLabel)
        }
      }
    }
  }
}

@Composable
fun BuildoseErrorState(
  icon: ImageVector,
  title: String,
  message: String,
  onRetry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 32.dp, vertical = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        modifier = Modifier.size(68.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(32.dp),
          )
        }
      }
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(4.dp))
      FilledTonalButton(onClick = onRetry) {
        Icon(
          imageVector = Icons.Rounded.Refresh,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.size(8.dp))
        Text("Retry")
      }
    }
  }
}
