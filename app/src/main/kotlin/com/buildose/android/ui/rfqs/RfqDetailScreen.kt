package com.buildose.android.ui.rfqs

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RequestQuote
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.buildose.android.data.DealerQuoteSummary
import com.buildose.android.data.RfqLineSummary
import com.buildose.android.data.RfqSummary
import com.buildose.android.di.BuildoseApplication
import com.buildose.android.ui.components.BuildoseCircleIconButton
import com.buildose.android.ui.components.BuildoseEmptyState
import com.buildose.android.ui.components.BuildoseErrorState
import com.buildose.android.ui.components.BuildoseHeroBand
import com.buildose.android.ui.components.BuildoseLoadingState
import com.buildose.android.ui.components.BuildoseSectionHeader
import com.buildose.android.ui.components.BuildoseSpecCard
import com.buildose.android.ui.components.BuildoseStatusBadge
import com.buildose.android.ui.components.StatusTone
import com.buildose.android.ui.components.statusToneFor
import com.buildose.android.ui.theme.BuildoseBandInk
import com.buildose.android.ui.theme.BuildoseBandMute
import com.buildose.android.ui.theme.BuildoseTheme

@Composable
fun RfqDetailScreen(
  rfqId: String,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
  viewModel: RfqDetailViewModel = viewModel(
    factory = RfqDetailViewModel.Factory(
      rfqId = rfqId,
      rfqsRepository = BuildoseApplication.getContainer().rfqsRepository,
    ),
  ),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  RfqDetailScreenContent(
    uiState = uiState,
    onBack = onBack,
    onRetry = { viewModel.loadRfq() },
    modifier = modifier,
  )
}

@Composable
internal fun RfqDetailScreenContent(
  uiState: RfqDetailUiState,
  onBack: () -> Unit,
  onRetry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  val title = (uiState as? RfqDetailUiState.Success)?.rfq?.title ?: "RFQ Details"

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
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
              text = title,
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
          }
          BuildoseCircleIconButton(
            icon = Icons.Rounded.Refresh,
            contentDescription = "Refresh RFQ",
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
  ) { innerPadding ->
    when (uiState) {
      is RfqDetailUiState.Loading -> {
        BuildoseLoadingState(
          message = "Loading RFQ and dealer quotes...",
          modifier = Modifier.padding(innerPadding),
        )
      }

      is RfqDetailUiState.Error -> {
        BuildoseErrorState(
          icon = Icons.Rounded.CloudOff,
          title = "Unable to load RFQ",
          message = uiState.throwable.message ?: "Check your connection and try again.",
          onRetry = onRetry,
          modifier = Modifier.padding(innerPadding),
        )
      }

      is RfqDetailUiState.Success -> {
        val rfq = uiState.rfq
        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .consumeWindowInsets(innerPadding),
          contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = innerPadding.calculateTopPadding() + 8.dp,
            bottom = innerPadding.calculateBottomPadding() + 28.dp,
          ),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          item(key = "rfq_summary") {
            BuildoseHeroBand {
              Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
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
                  Text(
                    text = rfq.closesAtLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = BuildoseBandMute,
                  )
                }
                Text(
                  text = rfq.projectName,
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = BuildoseBandInk,
                )
                Text(
                  text = "${rfq.lineCount} requested material lines · ${rfq.quotedDealers}/${rfq.invitedDealers} dealers responded",
                  style = MaterialTheme.typography.bodyMedium,
                  color = BuildoseBandMute,
                )
                rfq.awardedDealerName?.let { winner ->
                  Text(
                    text = "Awarded to $winner",
                    style = MaterialTheme.typography.labelLarge,
                    color = BuildoseBandInk,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }

          item(key = "lines_header") {
            BuildoseSectionHeader(title = "Requested Line Items")
          }

          items(rfq.lines, key = { it.id }, contentType = { "line" }) { line ->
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
                    text = line.productName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = "SKU ${line.skuCode}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  line.notes?.takeIf { it.isNotBlank() }?.let { note ->
                    Text(
                      text = note,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
                Text(
                  text = "${line.quantity} ${line.unit}",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }

          item(key = "quotes_header") {
            BuildoseSectionHeader(title = "Dealer Quote Responses")
          }

          if (rfq.quotes.isEmpty()) {
            item(key = "quotes_empty") {
              BuildoseEmptyState(
                icon = Icons.Rounded.RequestQuote,
                title = "Awaiting dealer responses",
                subtitle = "Submitted dealer quotes will appear here for side-by-side comparison.",
              )
            }
          } else {
            items(rfq.quotes, key = { it.id }, contentType = { "quote" }) { quote ->
              DealerQuoteCard(
                quote = quote,
                isAwarded = quote.status.equals("ACCEPTED", ignoreCase = true),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DealerQuoteCard(
  quote: DealerQuoteSummary,
  isAwarded: Boolean,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = if (isAwarded) {
      MaterialTheme.colorScheme.primaryContainer
    } else {
      MaterialTheme.colorScheme.surfaceContainerLowest
    },
    border = BorderStroke(
      width = if (isAwarded) 1.5.dp else 1.dp,
      color = if (isAwarded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
    ),
  ) {
    Column(
      modifier = Modifier.padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = quote.dealerName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "${quote.city} · Valid until ${quote.validUntil}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        BuildoseStatusBadge(
          label = if (isAwarded) "AWARDED" else quote.status,
          tone = if (isAwarded) StatusTone.SUCCESS else statusToneFor(quote.status),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        val deliverySummary = listOfNotNull(
          quote.deliveryDays?.let { "${it}d" },
          quote.deliveryTerms,
          quote.freightType?.let { "($it)" },
        ).joinToString(" · ")
        if (deliverySummary.isNotBlank()) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.LocalShipping,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = deliverySummary,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        quote.paymentTerms?.let { terms ->
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Payments,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = terms.replace('_', ' '),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Column {
        Text(
          text = quote.totalAmount,
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = "Total quoted amount",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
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
fun RfqDetailScreenPreview() {
  BuildoseTheme {
    RfqDetailScreenContent(
      uiState = RfqDetailUiState.Success(
        RfqSummary(
          id = "rfq_1",
          title = "Tower B Podium Steel & Cement",
          description = null,
          projectId = "p1",
          projectName = "Orion Tech Park",
          status = "OPEN",
          lineCount = 1,
          quotedDealers = 1,
          invitedDealers = 3,
          closesAtLabel = "Closes 2026-12-20",
          bestQuoteAmount = "₹18,42,500",
          lines = listOf(
            RfqLineSummary("l1", "Fe 550D Seismic TMT Rebar", "TT-550D-16MM", "18", "MT", "MTC required"),
          ),
          quotes = listOf(
            DealerQuoteSummary(
              id = "q1",
              dealerName = "Deccan Steel Co.",
              city = "Bengaluru",
              totalAmount = "₹18,42,500",
              deliveryDays = 2,
              freightType = "INCLUDED",
              paymentTerms = "CREDIT_30",
              deliveryTerms = "DDP",
              status = "SUBMITTED",
              validUntil = "2026-12-24",
            ),
          ),
        ),
      ),
      onBack = {},
      onRetry = {},
    )
  }
}
