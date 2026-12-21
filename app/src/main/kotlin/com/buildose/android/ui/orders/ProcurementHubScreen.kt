package com.buildose.android.ui.orders

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RequestQuote
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.buildose.android.data.DealerQuoteSummary
import com.buildose.android.data.OrderFulfillmentSummary
import com.buildose.android.data.OrderSummary
import com.buildose.android.data.RfqSummary
import com.buildose.android.di.BuildoseApplication
import com.buildose.android.ui.components.BuildoseCircleIconButton
import com.buildose.android.ui.components.BuildoseEmptyState
import com.buildose.android.ui.components.BuildoseErrorState
import com.buildose.android.ui.components.BuildoseFilterPillChip
import com.buildose.android.ui.components.BuildoseLoadingState
import com.buildose.android.ui.components.BuildoseMaterialThumbnail
import com.buildose.android.ui.components.BuildoseSpecCard
import com.buildose.android.ui.rfqs.RfqsUiState
import com.buildose.android.ui.rfqs.RfqsViewModel
import com.buildose.android.ui.theme.BuildoseTerracotta
import com.buildose.android.ui.theme.BuildoseTheme
import com.buildose.android.ui.theme.statusApproved
import com.buildose.android.ui.theme.statusDispatched
import com.buildose.android.ui.theme.statusInfoContainerDark
import com.buildose.android.ui.theme.statusInfoContainerLight
import com.buildose.android.ui.theme.statusOnInfoContainerDark
import com.buildose.android.ui.theme.statusOnInfoContainerLight
import com.buildose.android.ui.theme.statusOnSuccessContainerDark
import com.buildose.android.ui.theme.statusOnSuccessContainerLight
import com.buildose.android.ui.theme.statusOnWarningContainerDark
import com.buildose.android.ui.theme.statusOnWarningContainerLight
import com.buildose.android.ui.theme.statusPending
import com.buildose.android.ui.theme.statusSuccessContainerDark
import com.buildose.android.ui.theme.statusSuccessContainerLight
import com.buildose.android.ui.theme.statusWarningContainerDark
import com.buildose.android.ui.theme.statusWarningContainerLight

enum class ProcurementTab {
  RFQS,
  ORDERS,
}

@Composable
fun ProcurementHubScreen(
  initialTab: ProcurementTab = ProcurementTab.RFQS,
  onRfqClick: (RfqSummary) -> Unit,
  onOrderClick: (OrderSummary) -> Unit,
  modifier: Modifier = Modifier,
  contentBottomPadding: Dp = 0.dp,
  requestedTab: ProcurementTab? = null,
  tabRequestNonce: Int = 0,
  onTabRequestConsumed: () -> Unit = {},
  rfqsViewModel: RfqsViewModel = viewModel {
    RfqsViewModel(BuildoseApplication.getContainer().rfqsRepository)
  },
  ordersViewModel: OrdersViewModel = viewModel {
    OrdersViewModel(BuildoseApplication.getContainer().ordersRepository)
  },
) {
  val rfqsState by rfqsViewModel.uiState.collectAsStateWithLifecycle()
  val ordersState by ordersViewModel.uiState.collectAsStateWithLifecycle()

  ProcurementHubContent(
    initialTab = initialTab,
    requestedTab = requestedTab,
    tabRequestNonce = tabRequestNonce,
    onTabRequestConsumed = onTabRequestConsumed,
    rfqsState = rfqsState,
    ordersState = ordersState,
    onRefreshRfqs = { rfqsViewModel.loadRfqs() },
    onRefreshOrders = { ordersViewModel.loadOrders() },
    onRfqClick = onRfqClick,
    onOrderClick = onOrderClick,
    contentBottomPadding = contentBottomPadding,
    modifier = modifier,
  )
}

@Composable
internal fun ProcurementHubContent(
  initialTab: ProcurementTab,
  rfqsState: RfqsUiState,
  ordersState: OrdersUiState,
  onRefreshRfqs: () -> Unit,
  onRefreshOrders: () -> Unit,
  onRfqClick: (RfqSummary) -> Unit,
  onOrderClick: (OrderSummary) -> Unit,
  contentBottomPadding: Dp = 0.dp,
  requestedTab: ProcurementTab? = null,
  tabRequestNonce: Int = 0,
  onTabRequestConsumed: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  var selectedTab by rememberSaveable(initialTab) { mutableStateOf(initialTab) }
  androidx.compose.runtime.LaunchedEffect(tabRequestNonce) {
    if (tabRequestNonce > 0 && requestedTab != null) {
      selectedTab = requestedTab
      onTabRequestConsumed()
    }
  }
  var selectedOrderFilter by rememberSaveable { mutableStateOf("ALL") }

  val orderFilters = listOf(
    "ALL" to "All",
    "PENDING" to "Pending Approval",
    "IN_TRANSIT" to "In Transit",
    "DELIVERED" to "Delivered",
  )

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.background)
          .statusBarsPadding()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Procurement Hub",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          BuildoseCircleIconButton(
            icon = Icons.Rounded.Refresh,
            contentDescription = "Refresh hub",
            onClick = {
              if (selectedTab == ProcurementTab.RFQS) onRefreshRfqs() else onRefreshOrders()
            },
            size = 36.dp,
            iconSize = 18.dp,
          )
        }

        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surfaceContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            HubSegmentButton(
              label = "Quotations (RFQs)",
              icon = Icons.Rounded.RequestQuote,
              selected = selectedTab == ProcurementTab.RFQS,
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                selectedTab = ProcurementTab.RFQS
              },
              modifier = Modifier.weight(1f),
            )
            HubSegmentButton(
              label = "Orders",
              icon = Icons.Rounded.LocalShipping,
              selected = selectedTab == ProcurementTab.ORDERS,
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                selectedTab = ProcurementTab.ORDERS
              },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    },
  ) { innerPadding ->
    when (selectedTab) {
      ProcurementTab.RFQS -> {
        when (rfqsState) {
          is RfqsUiState.Loading -> {
            BuildoseLoadingState(
              message = "Loading RFQs across projects...",
              modifier = Modifier
                .padding(innerPadding)
                .padding(bottom = contentBottomPadding),
            )
          }

          is RfqsUiState.Error -> {
            BuildoseErrorState(
              icon = Icons.Rounded.CloudOff,
              title = "Unable to load RFQs",
              message = rfqsState.throwable.message ?: "Check your connection and try again.",
              onRetry = onRefreshRfqs,
              modifier = Modifier
                .padding(innerPadding)
                .padding(bottom = contentBottomPadding),
            )
          }

          is RfqsUiState.Success -> {
            if (rfqsState.rfqs.isEmpty()) {
              BuildoseEmptyState(
                icon = Icons.Rounded.RequestQuote,
                title = "No RFQs yet",
                subtitle = "Create an RFQ from your project workspace BOQ to invite dealer quotes.",
                actionLabel = "Refresh",
                onActionClick = onRefreshRfqs,
                modifier = Modifier
                  .padding(innerPadding)
                  .padding(bottom = contentBottomPadding),
              )
            } else {
              LazyColumn(
                modifier = Modifier
                  .fillMaxSize()
                  .consumeWindowInsets(innerPadding),
                contentPadding = PaddingValues(
                  start = 16.dp,
                  end = 16.dp,
                  top = innerPadding.calculateTopPadding() + 4.dp,
                  bottom = innerPadding.calculateBottomPadding() + contentBottomPadding + 28.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                items(rfqsState.rfqs, key = { it.id }, contentType = { "rfq" }) { rfq ->
                  RfqHubBasketCard(
                    rfq = rfq,
                    onClick = { onRfqClick(rfq) },
                  )
                }
              }
            }
          }
        }
      }

      ProcurementTab.ORDERS -> {
        when (ordersState) {
          is OrdersUiState.Loading -> {
            BuildoseLoadingState(
              message = "Loading workspace orders...",
              modifier = Modifier
                .padding(innerPadding)
                .padding(bottom = contentBottomPadding),
            )
          }

          is OrdersUiState.Error -> {
            BuildoseErrorState(
              icon = Icons.Rounded.CloudOff,
              title = "Unable to load orders",
              message = ordersState.throwable.message ?: "Check your connection and try again.",
              onRetry = onRefreshOrders,
              modifier = Modifier
                .padding(innerPadding)
                .padding(bottom = contentBottomPadding),
            )
          }

          is OrdersUiState.Success -> {
            val filteredOrders = when (selectedOrderFilter) {
              "PENDING" -> ordersState.orders.filter {
                it.status.equals("PENDING", ignoreCase = true) ||
                  it.status.equals("DRAFT", ignoreCase = true)
              }
              "IN_TRANSIT" -> ordersState.orders.filter {
                it.status != "DELIVERED" && it.status != "CANCELLED" && it.status != "PENDING"
              }
              "DELIVERED" -> ordersState.orders.filter {
                it.status.equals("DELIVERED", ignoreCase = true)
              }
              else -> ordersState.orders
            }

            LazyColumn(
              modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding),
              contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 4.dp,
                bottom = innerPadding.calculateBottomPadding() + contentBottomPadding + 28.dp,
              ),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              item(key = "order_filter_pills") {
                LazyRow(
                  contentPadding = PaddingValues(horizontal = 16.dp),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  items(orderFilters, key = { it.first }, contentType = { "filter" }) { (key, label) ->
                    BuildoseFilterPillChip(
                      label = label,
                      selected = selectedOrderFilter == key,
                      onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedOrderFilter = key
                      },
                    )
                  }
                }
              }

              if (filteredOrders.isEmpty()) {
                item(key = "orders_empty") {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(260.dp),
                  ) {
                    BuildoseEmptyState(
                      icon = Icons.Rounded.LocalShipping,
                      title = if (ordersState.orders.isEmpty()) "No orders yet" else "No orders in this filter",
                      subtitle = "Orders placed from your projects will appear here with dispatch tracking.",
                      actionLabel = if (ordersState.orders.isEmpty()) "Refresh" else "Show All",
                      onActionClick = {
                        if (ordersState.orders.isEmpty()) onRefreshOrders() else selectedOrderFilter = "ALL"
                      },
                    )
                  }
                }
              } else {
                items(filteredOrders, key = { it.id }, contentType = { "order" }) { order ->
                  OrderHubCard(
                    order = order,
                    onClick = { onOrderClick(order) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                  )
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
private fun HubSegmentButton(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    modifier = modifier,
    shape = CircleShape,
    color = if (selected) MaterialTheme.colorScheme.surfaceContainerLowest else Color.Transparent,
    shadowElevation = if (selected) 1.dp else 0.dp,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (selected) BuildoseTerracotta else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = 6.dp),
      )
    }
  }
}

@Composable
private fun RfqHubBasketCard(
  rfq: RfqSummary,
  onClick: () -> Unit,
) {
  val isDark = isSystemInDarkTheme()
  val hasQuotes = rfq.quotedDealers > 0
  val badgeBg = when {
    hasQuotes && isDark -> statusInfoContainerDark
    hasQuotes -> statusInfoContainerLight
    isDark -> statusWarningContainerDark
    else -> statusWarningContainerLight
  }
  val badgeFg = when {
    hasQuotes && isDark -> statusOnInfoContainerDark
    hasQuotes -> statusOnInfoContainerLight
    isDark -> statusOnWarningContainerDark
    else -> statusOnWarningContainerLight
  }
  val badgeText = if (hasQuotes) {
    "${rfq.quotedDealers} Quote${if (rfq.quotedDealers == 1) "" else "s"}"
  } else {
    rfq.status.lowercase().replaceFirstChar { it.uppercase() }
  }

  BuildoseSpecCard(onClick = onClick) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${rfq.title} · ${rfq.closesAtLabel}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = rfq.projectName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Surface(
          shape = CircleShape,
          color = badgeBg,
          contentColor = badgeFg,
        ) {
          Text(
            text = badgeText,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      if (rfq.thumbnailUrls.isNotEmpty()) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          rfq.thumbnailUrls.take(3).forEach { url ->
            BuildoseMaterialThumbnail(
              imageUrl = url,
              contentDescription = null,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.size(56.dp),
            )
          }
          Text(
            text = "${rfq.lineCount} SKU${if (rfq.lineCount == 1) "" else "s"} · ${rfq.invitedDealers} dealers",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        Text(
          text = "${rfq.lineCount} SKU${if (rfq.lineCount == 1) "" else "s"} · Sent to ${rfq.invitedDealers} dealer${if (rfq.invitedDealers == 1) "" else "s"}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (rfq.quotes.isNotEmpty()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Dealer Quote Comparison",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )

          rfq.quotes.firstOrNull()?.let { best ->
            HighlightedDealerQuoteCard(quote = best, onActionClick = onClick)
          }
          rfq.quotes.drop(1).take(2).forEach { quote ->
            SecondaryDealerQuoteRow(quote = quote, onClick = onClick)
          }
        }
      }
    }
  }
}

@Composable
private fun HighlightedDealerQuoteCard(
  quote: DealerQuoteSummary,
  onActionClick: () -> Unit,
) {
  BuildoseSpecCard(
    onClick = onActionClick,
    borderColor = BuildoseTerracotta,
    borderWidth = 1.5.dp,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(12.dp),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = quote.dealerName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          val lead = quote.deliveryDays?.let { "Lead time $it days · " }.orEmpty()
          Text(
            text = "${lead}Valid ${quote.validUntil}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = "Lowest",
          style = MaterialTheme.typography.labelSmall,
          color = statusApproved,
          fontWeight = FontWeight.SemiBold,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Basket Total",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = quote.totalAmount,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Delivery / Freight",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          val terms = listOfNotNull(
            quote.freightType?.replace('_', ' '),
            quote.deliveryTerms?.replace('_', ' '),
          ).joinToString(" · ").ifBlank { "Standard" }
          Text(
            text = terms,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      quote.paymentTerms?.let { pay ->
        Text(
          text = "Payment terms: ${pay.replace('_', ' ')}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Button(
        onClick = onActionClick,
        shape = CircleShape,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = "Compare & Accept Quote",
          style = MaterialTheme.typography.labelMedium,
        )
      }
    }
  }
}

@Composable
private fun SecondaryDealerQuoteRow(
  quote: DealerQuoteSummary,
  onClick: () -> Unit,
) {
  BuildoseSpecCard(
    onClick = onClick,
    shape = RoundedCornerShape(12.dp),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = quote.dealerName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
          val lead = quote.deliveryDays?.let { "Lead time $it days · " }.orEmpty()
          Text(
            text = "${lead}Valid ${quote.validUntil}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = quote.totalAmount,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
      }
      val meta = listOfNotNull(
        quote.freightType?.replace('_', ' '),
        quote.paymentTerms?.replace('_', ' '),
      ).joinToString(" · ")
      if (meta.isNotBlank()) {
        Text(
          text = meta,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OrderHubCard(
  order: OrderSummary,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isDelivered = order.status.equals("DELIVERED", ignoreCase = true)
  val progress = when (order.status.uppercase()) {
    "DELIVERED" -> 1f
    "SHIPPED", "IN_TRANSIT" -> 0.67f
    "CONFIRMED", "PROCESSING" -> 0.35f
    else -> 0.18f
  }
  val barColor = when (order.status.uppercase()) {
    "DELIVERED" -> statusApproved
    "PENDING", "DRAFT" -> statusPending
    else -> statusDispatched
  }

  BuildoseSpecCard(onClick = onClick, modifier = modifier) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = order.orderNumber,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = order.projectName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Text(
          text = order.totalAmount,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      if (order.thumbnailUrls.isNotEmpty()) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          order.thumbnailUrls.take(2).forEach { url ->
            BuildoseMaterialThumbnail(
              imageUrl = url,
              contentDescription = null,
              fallbackIcon = Icons.Rounded.Layers,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.size(56.dp),
            )
          }
          val extra = (order.itemCount - 2).coerceAtLeast(0)
          Text(
            text = if (extra > 0) "+ $extra more items" else "${order.itemCount} line items",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (order.fulfillments.isNotEmpty()) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          order.fulfillments.forEach { fulfillment ->
            FulfillmentChip(fulfillment = fulfillment)
          }
        }
      } else {
        FulfillmentChip(
          fulfillment = OrderFulfillmentSummary(
            id = "primary",
            dealerName = order.dealerName,
            status = order.status,
            vehicleType = null,
            vehicleNumber = null,
            driverName = null,
            trackingNumber = null,
            notes = null,
          ),
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainer),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth(progress)
              .fillMaxHeight()
              .clip(CircleShape)
              .background(barColor),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${order.status.replace('_', ' ')} · ${order.shippingCity}",
            style = MaterialTheme.typography.bodySmall,
            color = if (isDelivered) statusApproved else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Text(
            text = order.expectedDelivery,
            style = MaterialTheme.typography.labelSmall,
            color = if (isDelivered) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }
  }
}

@Composable
private fun FulfillmentChip(fulfillment: OrderFulfillmentSummary) {
  val isDark = isSystemInDarkTheme()
  val (bg, fg) = when (fulfillment.status.uppercase()) {
    "DELIVERED" -> if (isDark) {
      statusSuccessContainerDark to statusOnSuccessContainerDark
    } else {
      statusSuccessContainerLight to statusOnSuccessContainerLight
    }
    "SHIPPED", "IN_TRANSIT" -> if (isDark) {
      statusInfoContainerDark to statusOnInfoContainerDark
    } else {
      statusInfoContainerLight to statusOnInfoContainerLight
    }
    else -> if (isDark) {
      statusWarningContainerDark to statusOnWarningContainerDark
    } else {
      statusWarningContainerLight to statusOnWarningContainerLight
    }
  }
  Surface(
    shape = RoundedCornerShape(4.dp),
    color = bg,
    contentColor = fg,
  ) {
    Text(
      text = "${fulfillment.dealerName}: ${fulfillment.status.lowercase().replaceFirstChar { it.uppercase() }}",
      style = MaterialTheme.typography.labelSmall,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}

@Preview(name = "Procurement Hub RFQs", showBackground = true, showSystemUi = true)
@Preview(
  name = "Procurement Hub Dark",
  showBackground = true,
  showSystemUi = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun ProcurementHubPreview() {
  BuildoseTheme {
    ProcurementHubContent(
      initialTab = ProcurementTab.RFQS,
      rfqsState = RfqsUiState.Success(
        listOf(
          RfqSummary(
            id = "rfq_1",
            title = "RFQ-2026-0842",
            description = null,
            projectId = "p1",
            projectName = "Villa 14 – Calicut",
            status = "OPEN",
            lineCount = 3,
            quotedDealers = 2,
            invitedDealers = 3,
            closesAtLabel = "Closes 28 Dec",
            bestQuoteAmount = "₹1,36,400",
            quotes = listOf(
              DealerQuoteSummary(
                id = "q1",
                dealerName = "Malabar Ceramics Pvt Ltd",
                city = "Kozhikode",
                totalAmount = "₹1,36,400",
                deliveryDays = 5,
                freightType = "FREE_ABOVE_THRESHOLD",
                paymentTerms = "ADVANCE_30_DELIVERY_70",
                deliveryTerms = "SITE_DELIVERY",
                status = "SUBMITTED",
                validUntil = "2026-12-28",
              ),
              DealerQuoteSummary(
                id = "q2",
                dealerName = "Calicut Stone Depot",
                city = "Kozhikode",
                totalAmount = "₹1,44,900",
                deliveryDays = 3,
                freightType = "FLAT_RATE",
                paymentTerms = "ADVANCE_50",
                deliveryTerms = "SITE_DELIVERY",
                status = "SUBMITTED",
                validUntil = "2026-12-24",
              ),
            ),
          ),
        ),
      ),
      ordersState = OrdersUiState.Success(
        listOf(
          OrderSummary(
            id = "o1",
            orderNumber = "ORD-BLD-9041",
            projectId = "p1",
            projectName = "Villa 14 – Calicut",
            dealerName = "Malabar Ceramics",
            status = "SHIPPED",
            paymentStatus = "PAID",
            paymentMethod = "BANK_TRANSFER",
            totalAmount = "₹2,18,400",
            expectedDelivery = "ETA 19 Dec",
            shippingCity = "Kozhikode",
            itemCount = 4,
            fulfillments = listOf(
              OrderFulfillmentSummary("f1", "Malabar Ceramics", "SHIPPED", null, null, null, null, null),
              OrderFulfillmentSummary("f2", "Artize Hub", "PROCESSING", null, null, null, null, null),
            ),
          ),
        ),
      ),
      onRefreshRfqs = {},
      onRefreshOrders = {},
      onRfqClick = {},
      onOrderClick = {},
    )
  }
}
