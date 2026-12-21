package com.buildose.android.ui.orders

import android.content.res.Configuration
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.buildose.android.data.OrderFulfillmentSummary
import com.buildose.android.data.OrderItemSummary
import com.buildose.android.data.OrderSummary
import com.buildose.android.di.BuildoseApplication
import com.buildose.android.ui.components.BuildoseCircleIconButton
import com.buildose.android.ui.components.BuildoseErrorState
import com.buildose.android.ui.components.BuildoseHeroBand
import com.buildose.android.ui.components.BuildoseLoadingState
import com.buildose.android.ui.components.BuildoseSectionHeader
import com.buildose.android.ui.components.BuildoseSpecCard
import com.buildose.android.ui.components.BuildoseStatusBadge
import com.buildose.android.ui.components.statusToneFor
import com.buildose.android.ui.theme.BuildoseAccentDecorative
import com.buildose.android.ui.theme.BuildoseBandInk
import com.buildose.android.ui.theme.BuildoseBandMute
import com.buildose.android.ui.theme.BuildoseCharcoal
import com.buildose.android.ui.theme.BuildoseTheme

@Composable
fun OrderDetailScreen(
  orderId: String,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
  viewModel: OrderDetailViewModel = viewModel(
    factory = OrderDetailViewModel.Factory(
      orderId = orderId,
      ordersRepository = BuildoseApplication.getContainer().ordersRepository,
    ),
  ),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  OrderDetailScreenContent(
    uiState = uiState,
    onBack = onBack,
    onRetry = { viewModel.loadOrder() },
    onApproveOrder = { viewModel.approveOrder() },
    onCancelOrder = { viewModel.cancelOrder() },
    onClearFeedback = { viewModel.clearFeedback() },
    modifier = modifier,
  )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun OrderDetailScreenContent(
  uiState: OrderDetailUiState,
  onBack: () -> Unit,
  onRetry: () -> Unit,
  onApproveOrder: () -> Unit,
  onCancelOrder: () -> Unit,
  onClearFeedback: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val snackbarHostState = remember { SnackbarHostState() }
  var menuExpanded by remember { mutableStateOf(false) }

  val successState = uiState as? OrderDetailUiState.Success
  val order = successState?.order

  LaunchedEffect(successState?.actionFeedback) {
    val msg = successState?.actionFeedback ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    onClearFeedback()
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      val haptics = LocalHapticFeedback.current
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.surfaceContainerLowest)
          .statusBarsPadding(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            BuildoseCircleIconButton(
              icon = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "Back",
              onClick = onBack,
              size = 38.dp,
              iconSize = 19.dp,
              containerColor = MaterialTheme.colorScheme.surfaceContainer,
            )
            Text(
              text = order?.orderNumber ?: "Order Details",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
          }
          BuildoseCircleIconButton(
            icon = Icons.Rounded.Refresh,
            contentDescription = "Refresh order",
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onRetry()
            },
            size = 38.dp,
            iconSize = 19.dp,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
          )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      }
    },
    bottomBar = {
      if (order != null) {
        Surface(
          tonalElevation = 3.dp,
          color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .navigationBarsPadding()
              .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column {
              Text(
                text = order.totalAmount,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = "${order.paymentStatus} · ${order.paymentMethod.replace('_', ' ')}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            if (order.status != "CANCELLED" && order.status != "DELIVERED") {
              Box {
                SplitButtonLayout(
                  leadingButton = {
                    SplitButtonDefaults.LeadingButton(
                      enabled = successState.isUpdating.not(),
                      onClick = onApproveOrder,
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(SplitButtonDefaults.LeadingIconSize),
                      )
                      Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                      Text(if (successState.isUpdating) "Updating..." else "Approve Order")
                    }
                  },
                  trailingButton = {
                    SplitButtonDefaults.TrailingButton(
                      checked = menuExpanded,
                      onCheckedChange = { menuExpanded = it },
                      modifier = Modifier.semantics {
                        stateDescription = if (menuExpanded) "Expanded" else "Collapsed"
                        contentDescription = "Order actions"
                      },
                    ) {
                      val rotation by animateFloatAsState(
                        targetValue = if (menuExpanded) 180f else 0f,
                        label = "OrderSplitArrow",
                      )
                      Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "More actions",
                        modifier = Modifier
                          .size(SplitButtonDefaults.TrailingIconSize)
                          .graphicsLayer { rotationZ = rotation },
                      )
                    }
                  },
                )

                DropdownMenu(
                  expanded = menuExpanded,
                  onDismissRequest = { menuExpanded = false },
                ) {
                  DropdownMenuItem(
                    leadingIcon = { Icon(Icons.Rounded.Cancel, contentDescription = null) },
                    text = { Text("Cancel order") },
                    onClick = {
                      menuExpanded = false
                      onCancelOrder()
                    },
                  )
                }
              }
            }
          }
        }
      }
    },
  ) { innerPadding ->
    when (uiState) {
      is OrderDetailUiState.Loading -> {
        BuildoseLoadingState(
          message = "Loading order & dispatch...",
          modifier = Modifier.padding(innerPadding),
        )
      }

      is OrderDetailUiState.Error -> {
        BuildoseErrorState(
          icon = Icons.Rounded.CloudOff,
          title = "Unable to load order",
          message = uiState.throwable.message ?: "Check your connection and try again.",
          onRetry = onRetry,
          modifier = Modifier.padding(innerPadding),
        )
      }

      is OrderDetailUiState.Success -> {
        val loaded = uiState.order
        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .consumeWindowInsets(innerPadding),
          contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = innerPadding.calculateTopPadding() + 8.dp,
            bottom = innerPadding.calculateBottomPadding() + 24.dp,
          ),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          item(key = "order_hero") {
            BuildoseHeroBand {
              Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  BuildoseStatusBadge(
                    label = loaded.status,
                    tone = statusToneFor(loaded.status),
                  )
                  Text(
                    text = loaded.expectedDelivery,
                    style = MaterialTheme.typography.labelMedium,
                    color = BuildoseBandMute,
                  )
                }

                Text(
                  text = loaded.projectName,
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = BuildoseBandInk,
                )
                Text(
                  text = loaded.shippingAddressDetail ?: "${loaded.dealerName} · ${loaded.shippingCity}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = BuildoseBandMute,
                )

                OrderStageStepper(currentStatus = loaded.status)
              }
            }
          }

          if (loaded.fulfillments.isNotEmpty()) {
            item(key = "dispatch_header") {
              BuildoseSectionHeader(title = "Dispatch & Fulfillment")
            }

            items(loaded.fulfillments, key = { it.id }, contentType = { "fulfillment" }) { fulfillment ->
              BuildoseSpecCard {
                Column(
                  modifier = Modifier.padding(18.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.LocalShipping,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                      )
                      Text(
                        text = fulfillment.dealerName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                    BuildoseStatusBadge(
                      label = fulfillment.status,
                      tone = statusToneFor(fulfillment.status),
                    )
                  }

                  val metaParts = listOfNotNull(
                    fulfillment.vehicleType?.let { "Vehicle: $it" },
                    fulfillment.vehicleNumber,
                    fulfillment.driverName?.let { "Driver: $it" },
                    fulfillment.trackingNumber?.let { "Ref: $it" },
                  )
                  if (metaParts.isNotEmpty()) {
                    Text(
                      text = metaParts.joinToString(" · "),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  fulfillment.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                    Text(
                      text = notes,
                      style = MaterialTheme.typography.bodyMedium,
                    )
                  }
                }
              }
            }
          }

          item(key = "items_header") {
            BuildoseSectionHeader(title = "Order Line Items")
          }

          items(loaded.items, key = { it.id }, contentType = { "order_item" }) { item ->
            BuildoseSpecCard {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  Text(
                    text = item.productName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = "${item.quantity} ${item.unit} × ${item.unitPrice} (${item.deliveryTerms})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text = item.totalPrice,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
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
private fun OrderStageStepper(currentStatus: String) {
  val stages = listOf("PLACED", "CONFIRMED", "SHIPPED", "DELIVERED")
  val activeIndex = stages.indexOfFirst { it.equals(currentStatus, ignoreCase = true) }
    .let { if (it == -1) 0 else it }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    stages.forEachIndexed { index, stage ->
      val reached = index <= activeIndex
      Surface(
        modifier = Modifier.weight(1f),
        shape = CircleShape,
        color = if (reached) {
          BuildoseAccentDecorative
        } else {
          Color.White.copy(alpha = 0.12f)
        },
        contentColor = if (reached) {
          BuildoseCharcoal
        } else {
          BuildoseBandMute
        },
      ) {
        Text(
          text = stage.lowercase().replaceFirstChar { it.uppercase() },
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
        )
      }
    }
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
fun OrderDetailScreenPreview() {
  BuildoseTheme {
    OrderDetailScreenContent(
      uiState = OrderDetailUiState.Success(
        OrderSummary(
          id = "o1",
          orderNumber = "BO-2026-0842",
          projectId = "p1",
          projectName = "Orion Tech Park",
          dealerName = "Deccan Steel Co.",
          status = "SHIPPED",
          paymentStatus = "PAID",
          paymentMethod = "BANK_TRANSFER",
          totalAmount = "₹9,84,000",
          expectedDelivery = "ETA 2026-12-18",
          shippingCity = "Bengaluru, Karnataka",
          items = listOf(
            OrderItemSummary("i1", "Fe 550D Seismic TMT Rebar", "TT-550D-16MM", "12", "MT", "₹63,800", "₹7,65,600", "DDP"),
          ),
          fulfillments = listOf(
            OrderFulfillmentSummary("f1", "Deccan Steel Co.", "SHIPPED", "LARGE", "KA-01-AG-4492", "Ramesh", "TRK-882410", null),
          ),
        ),
      ),
      onBack = {},
      onRetry = {},
      onApproveOrder = {},
      onCancelOrder = {},
      onClearFeedback = {},
    )
  }
}
