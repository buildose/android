package com.buildose.android.ui.orders

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.buildose.android.data.OrderSummary
import com.buildose.android.di.BuildoseApplication
import com.buildose.android.ui.components.BuildoseEmptyState
import com.buildose.android.ui.components.BuildoseErrorState
import com.buildose.android.ui.components.BuildoseLoadingState
import com.buildose.android.ui.components.BuildoseSpecCard
import com.buildose.android.ui.components.BuildoseStatusBadge
import com.buildose.android.ui.components.statusToneFor
import com.buildose.android.ui.theme.BuildoseTheme

@Composable
fun OrdersScreen(
  onOrderClick: (OrderSummary) -> Unit,
  modifier: Modifier = Modifier,
  contentBottomPadding: Dp = 0.dp,
  viewModel: OrdersViewModel = viewModel {
    OrdersViewModel(BuildoseApplication.getContainer().ordersRepository)
  },
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  OrdersScreenContent(
    uiState = uiState,
    onOrderClick = onOrderClick,
    onRetry = { viewModel.loadOrders() },
    contentBottomPadding = contentBottomPadding,
    modifier = modifier,
  )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun OrdersScreenContent(
  uiState: OrdersUiState,
  onOrderClick: (OrderSummary) -> Unit,
  onRetry: () -> Unit,
  contentBottomPadding: Dp = 0.dp,
  modifier: Modifier = Modifier,
) {
  val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
  var selectedFilter by rememberSaveable { mutableStateOf("ALL") }
  val filters = listOf("ALL" to "All", "ACTIVE" to "In Transit", "DELIVERED" to "Delivered")

  Scaffold(
    modifier = modifier
      .fillMaxSize()
      .nestedScroll(scrollBehavior.nestedScrollConnection),
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      LargeTopAppBar(
        title = {
          Text(
            text = "Orders & Dispatch",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        actions = {
          IconButton(onClick = onRetry) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = "Refresh orders",
            )
          }
        },
        scrollBehavior = scrollBehavior,
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
          scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
      )
    },
  ) { innerPadding ->
    when (uiState) {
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
          message = uiState.throwable.message ?: "Check your connection and try again.",
          onRetry = onRetry,
          modifier = Modifier
            .padding(innerPadding)
            .padding(bottom = contentBottomPadding),
        )
      }

      is OrdersUiState.Success -> {
        val filteredOrders = when (selectedFilter) {
          "ACTIVE" -> uiState.orders.filter { it.status != "DELIVERED" && it.status != "CANCELLED" }
          "DELIVERED" -> uiState.orders.filter { it.status == "DELIVERED" }
          else -> uiState.orders
        }

        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .consumeWindowInsets(innerPadding),
          contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = innerPadding.calculateTopPadding() + 8.dp,
            bottom = innerPadding.calculateBottomPadding() + contentBottomPadding + 24.dp,
          ),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          item(key = "order_filters") {
            ButtonGroup(
              modifier = Modifier.fillMaxWidth(),
              overflowIndicator = { menuState ->
                ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
              },
            ) {
              filters.forEach { (key, label) ->
                toggleableItem(
                  weight = 1f,
                  checked = selectedFilter == key,
                  onCheckedChange = { if (it) selectedFilter = key },
                  label = label,
                )
              }
            }
          }

          if (filteredOrders.isEmpty()) {
            item(key = "empty_orders") {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(280.dp),
              ) {
                BuildoseEmptyState(
                  icon = Icons.Rounded.LocalShipping,
                  title = if (uiState.orders.isEmpty()) "No orders yet" else "No orders in this view",
                  subtitle = "Orders placed from your projects will appear here with dispatch tracking.",
                  actionLabel = if (uiState.orders.isEmpty()) "Refresh" else null,
                  onActionClick = if (uiState.orders.isEmpty()) onRetry else null,
                )
              }
            }
          } else {
            items(filteredOrders, key = { it.id }) { order ->
              OrderCard(order = order, onClick = { onOrderClick(order) })
            }
          }
        }
      }
    }
  }
}

@Composable
private fun OrderCard(
  order: OrderSummary,
  onClick: () -> Unit,
) {
  BuildoseSpecCard(onClick = onClick) {
    Column(
      modifier = Modifier.padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          BuildoseStatusBadge(
            label = order.status,
            tone = statusToneFor(order.status),
          )
          BuildoseStatusBadge(
            label = order.paymentStatus,
            tone = statusToneFor(order.paymentStatus),
          )
        }
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
          contentDescription = "View order",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = order.orderNumber,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = order.projectName,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
          modifier = Modifier.weight(1f, fill = false),
        ) {
          Icon(
            imageVector = Icons.Rounded.Storefront,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = order.dealerName,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.LocationOn,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = order.shippingCity,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = order.expectedDelivery,
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "${order.itemCount} line items · ${order.paymentMethod.replace('_', ' ')}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Text(
            text = order.totalAmount,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
        }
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
fun OrdersScreenPreview() {
  BuildoseTheme {
    OrdersScreenContent(
      uiState = OrdersUiState.Success(
        listOf(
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
            itemCount = 2,
          ),
        ),
      ),
      onOrderClick = {},
      onRetry = {},
    )
  }
}
