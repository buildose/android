package com.buildose.android.ui.rfqs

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
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RequestQuote
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.buildose.android.data.RfqSummary
import com.buildose.android.di.BuildoseApplication
import com.buildose.android.ui.components.BuildoseEmptyState
import com.buildose.android.ui.components.BuildoseErrorState
import com.buildose.android.ui.components.BuildoseLoadingState
import com.buildose.android.ui.components.BuildoseSpecCard
import com.buildose.android.ui.components.BuildoseStatusBadge
import com.buildose.android.ui.components.statusToneFor
import com.buildose.android.ui.theme.BuildoseTheme

@Composable
fun RfqsScreen(
  onRfqClick: (RfqSummary) -> Unit,
  modifier: Modifier = Modifier,
  contentBottomPadding: Dp = 0.dp,
  viewModel: RfqsViewModel = viewModel {
    RfqsViewModel(BuildoseApplication.getContainer().rfqsRepository)
  },
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  RfqsScreenContent(
    uiState = uiState,
    onRfqClick = onRfqClick,
    onRetry = { viewModel.loadRfqs() },
    contentBottomPadding = contentBottomPadding,
    modifier = modifier,
  )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RfqsScreenContent(
  uiState: RfqsUiState,
  onRfqClick: (RfqSummary) -> Unit,
  onRetry: () -> Unit,
  contentBottomPadding: Dp = 0.dp,
  modifier: Modifier = Modifier,
) {
  val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
  var selectedFilter by rememberSaveable { mutableStateOf("ALL") }
  val filters = listOf("ALL" to "All", "OPEN" to "Open", "AWARDED" to "Awarded")

  Scaffold(
    modifier = modifier
      .fillMaxSize()
      .nestedScroll(scrollBehavior.nestedScrollConnection),
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      LargeTopAppBar(
        title = {
          Text(
            text = "RFQs & Quotes",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        actions = {
          IconButton(onClick = onRetry) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = "Refresh RFQs",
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
          message = uiState.throwable.message ?: "Check your connection and try again.",
          onRetry = onRetry,
          modifier = Modifier
            .padding(innerPadding)
            .padding(bottom = contentBottomPadding),
        )
      }

      is RfqsUiState.Success -> {
        val filteredRfqs = if (selectedFilter == "ALL") {
          uiState.rfqs
        } else {
          uiState.rfqs.filter { it.status.equals(selectedFilter, ignoreCase = true) }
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
          item(key = "rfq_filter") {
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

          if (filteredRfqs.isEmpty()) {
            item(key = "empty_rfqs") {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(280.dp),
              ) {
                BuildoseEmptyState(
                  icon = Icons.Rounded.RequestQuote,
                  title = if (uiState.rfqs.isEmpty()) "No RFQs yet" else "No ${selectedFilter.lowercase()} RFQs",
                  subtitle = "Create an RFQ from your project BOQ to invite dealer quotes.",
                  actionLabel = if (uiState.rfqs.isEmpty()) "Refresh" else null,
                  onActionClick = if (uiState.rfqs.isEmpty()) onRetry else null,
                )
              }
            }
          } else {
            items(filteredRfqs, key = { it.id }) { rfq ->
              RfqCard(rfq = rfq, onClick = { onRfqClick(rfq) })
            }
          }
        }
      }
    }
  }
}

@Composable
private fun RfqCard(
  rfq: RfqSummary,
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
        BuildoseStatusBadge(
          label = rfq.status,
          tone = statusToneFor(rfq.status),
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(15.dp),
          )
          Text(
            text = rfq.closesAtLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = rfq.title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Apartment,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(15.dp),
          )
          Text(
            text = "${rfq.projectName} · ${rfq.lineCount} line items",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      val progress = (rfq.quotedDealers.toFloat() / rfq.invitedDealers.coerceAtLeast(1)).coerceIn(0f, 1f)
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "${rfq.quotedDealers} of ${rfq.invitedDealers} dealer quotes received",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          rfq.bestQuoteAmount?.let { best ->
            Text(
              text = "Best $best",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
          }
        }
        LinearProgressIndicator(
          progress = { progress },
          modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(50)),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Compare quotes",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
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
fun RfqsScreenPreview() {
  BuildoseTheme {
    RfqsScreenContent(
      uiState = RfqsUiState.Success(
        listOf(
          RfqSummary(
            id = "rfq_1",
            title = "Tower B Podium Steel & Cement",
            description = null,
            projectId = "p1",
            projectName = "Orion Tech Park",
            status = "OPEN",
            lineCount = 3,
            quotedDealers = 3,
            invitedDealers = 4,
            closesAtLabel = "Closes 2026-12-20",
            bestQuoteAmount = "₹18,42,500",
          ),
        ),
      ),
      onRfqClick = {},
      onRetry = {},
    )
  }
}
