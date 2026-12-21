package com.buildose.android.ui.projects

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RequestQuote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.buildose.android.data.OrderSummary
import com.buildose.android.data.ProductAttachment
import com.buildose.android.data.ProjectBoqSku
import com.buildose.android.data.ProjectDetailData
import com.buildose.android.data.ProjectSpaceItem
import com.buildose.android.data.ProjectSummary
import com.buildose.android.data.RfqSummary
import com.buildose.android.data.formatCurrencyAmount
import com.buildose.android.di.BuildoseApplication
import com.buildose.android.ui.components.BuildoseCircleIconButton
import com.buildose.android.ui.components.BuildoseEmptyState
import com.buildose.android.ui.components.BuildoseErrorState
import com.buildose.android.ui.components.BuildoseFilterPillChip
import com.buildose.android.ui.components.BuildoseLoadingState
import com.buildose.android.ui.components.BuildoseMaterialThumbnail
import com.buildose.android.ui.components.BuildoseSectionHeader
import com.buildose.android.ui.components.BuildoseSpecCard
import com.buildose.android.ui.components.BuildoseStatusBadge
import com.buildose.android.ui.components.statusToneFor
import com.buildose.android.ui.theme.BuildoseTerracotta
import com.buildose.android.ui.theme.BuildoseTheme
import com.buildose.android.ui.theme.statusApproved
import com.buildose.android.ui.theme.statusDispatched
import com.buildose.android.ui.theme.statusPending
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun ProjectDetailScreen(
  projectId: String,
  onBack: () -> Unit,
  onOpenRfq: (String) -> Unit,
  onOpenOrder: (String) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: ProjectDetailViewModel = viewModel(
    factory = ProjectDetailViewModel.Factory(
      projectId = projectId,
      projectsRepository = BuildoseApplication.getContainer().projectsRepository,
    ),
  ),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  ProjectDetailScreenContent(
    uiState = uiState,
    onBack = onBack,
    onRetry = { viewModel.loadProject() },
    onUpdateQuantity = { sku, delta -> viewModel.updateSkuQuantity(sku, delta) },
    onCreateRfq = { title, skus -> viewModel.createRfq(title, skus) },
    onClearFeedback = { viewModel.clearFeedback() },
    onOpenRfq = onOpenRfq,
    onOpenOrder = onOpenOrder,
    modifier = modifier,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProjectDetailScreenContent(
  uiState: ProjectDetailUiState,
  onBack: () -> Unit,
  onRetry: () -> Unit,
  onUpdateQuantity: (ProjectBoqSku, Int) -> Unit,
  onCreateRfq: (String, List<ProjectBoqSku>) -> Unit,
  onClearFeedback: () -> Unit,
  onOpenRfq: (String) -> Unit,
  onOpenOrder: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val snackbarHostState = remember { SnackbarHostState() }
  val uriHandler = LocalUriHandler.current
  val scope = rememberCoroutineScope()

  var selectedSpaceId by rememberSaveable { mutableStateOf<String?>(null) }
  var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
  var docFilter by rememberSaveable { mutableStateOf("ALL") }
  var showRfqDialog by remember { mutableStateOf(false) }

  val successState = uiState as? ProjectDetailUiState.Success
  val detail = successState?.detail

  var selectedSkuIds by rememberSaveable(detail?.skus?.map { it.id }) {
    mutableStateOf(detail?.skus?.map { it.id }?.toSet().orEmpty())
  }

  LaunchedEffect(successState?.actionFeedback) {
    val msg = successState?.actionFeedback ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    onClearFeedback()
  }

  if (showRfqDialog && detail != null) {
    val selectedSkus = detail.skus.filter { it.id in selectedSkuIds }
    var rfqTitle by rememberSaveable(detail.summary.id) {
      mutableStateOf("${detail.summary.name} — Material RFQ")
    }
    AlertDialog(
      onDismissRequest = { showRfqDialog = false },
      title = { Text("Request Quote (RFQ)") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(
            text = "Create an RFQ for ${selectedSkus.size} selected BOQ SKU${if (selectedSkus.size == 1) "" else "s"}.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = rfqTitle,
            onValueChange = { rfqTitle = it },
            label = { Text("RFQ Title") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            showRfqDialog = false
            onCreateRfq(rfqTitle.trim().ifBlank { "${detail.summary.name} RFQ" }, selectedSkus)
          },
          enabled = selectedSkus.isNotEmpty(),
          shape = CircleShape,
        ) {
          Text("Submit RFQ")
        }
      },
      dismissButton = {
        TextButton(onClick = { showRfqDialog = false }) {
          Text("Cancel")
        }
      },
    )
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    containerColor = MaterialTheme.colorScheme.background,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.statusBarsPadding()) {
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
                contentDescription = "Back to projects",
                onClick = onBack,
                size = 36.dp,
                iconSize = 20.dp,
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = detail?.summary?.name ?: "Project Workspace",
                  style = MaterialTheme.typography.titleLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                val sub = listOfNotNull(
                  detail?.summary?.city ?: detail?.summary?.organizationName,
                  detail?.summary?.pincode?.let { "PIN $it" },
                ).joinToString(" · ")
                if (sub.isNotBlank()) {
                  Text(
                    text = sub,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
            BuildoseCircleIconButton(
              icon = Icons.Rounded.Refresh,
              contentDescription = "Refresh project",
              onClick = onRetry,
              size = 36.dp,
              iconSize = 18.dp,
              containerColor = MaterialTheme.colorScheme.surfaceContainer,
            )
          }

          if (detail != null) {
            val computedBudget = detail.summary.estimatedBudget ?: computeBudgetString(detail.skus)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              SummaryMetricColumn(
                label = "Spaces",
                value = detail.spaces.size.toString(),
                modifier = Modifier.weight(1f),
              )
              VerticalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier
                  .fillMaxHeight()
                  .padding(vertical = 2.dp),
              )
              SummaryMetricColumn(
                label = "Total SKUs",
                value = detail.skus.size.toString(),
                modifier = Modifier
                  .weight(1f)
                  .padding(start = 12.dp),
              )
              VerticalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier
                  .fillMaxHeight()
                  .padding(vertical = 2.dp),
              )
              SummaryMetricColumn(
                label = "Est. Budget",
                value = computedBudget ?: "—",
                modifier = Modifier
                  .weight(1f)
                  .padding(start = 12.dp),
              )
            }
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
      }
    },
    bottomBar = {
      if (detail != null && detail.skus.isNotEmpty()) {
        val selectedSkus = detail.skus.filter { it.id in selectedSkuIds }
        val selectedTotal = computeBudgetString(selectedSkus) ?: "Quote pending"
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
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = "${selectedSkus.size} item${if (selectedSkus.size == 1) "" else "s"} selected",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = selectedTotal,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              Button(
                onClick = { showRfqDialog = true },
                enabled = selectedSkus.isNotEmpty() && !successState.isSubmitting,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
              ) {
                Text(
                  text = if (successState.isSubmitting) "Creating..." else "Request Quote (RFQ)",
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
      is ProjectDetailUiState.Loading -> {
        BuildoseLoadingState(
          message = "Loading project workspace...",
          modifier = Modifier.padding(innerPadding),
        )
      }

      is ProjectDetailUiState.Error -> {
        BuildoseErrorState(
          icon = Icons.Rounded.CloudOff,
          title = "Unable to load project",
          message = uiState.throwable.message ?: "Check your connection and try again.",
          onRetry = onRetry,
          modifier = Modifier.padding(innerPadding),
        )
      }

      is ProjectDetailUiState.Success -> {
        val loaded = uiState.detail
        val tabs = listOf(
          "Materials (${loaded.skus.size})",
          "Documents",
          "Notes",
          "RFQs (${loaded.rfqs.size + loaded.orders.size})",
        )

        val spaceDocs = loaded.spaces.flatMap { space ->
          space.documents.map { doc -> space to doc }
        }
        val notesEntries = loaded.skus.filter { !it.notes.isNullOrBlank() }

        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .consumeWindowInsets(innerPadding),
          contentPadding = PaddingValues(
            top = innerPadding.calculateTopPadding(),
            bottom = innerPadding.calculateBottomPadding() + 28.dp,
          ),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (loaded.spaces.isNotEmpty()) {
            item(key = "space_selector") {
              LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                item(key = "all_spaces") {
                  val haptics = LocalHapticFeedback.current
                  BuildoseFilterPillChip(
                    label = "All Spaces",
                    selected = selectedSpaceId == null,
                    onClick = {
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      selectedSpaceId = null
                    },
                  )
                }
                items(loaded.spaces, key = { it.id }, contentType = { "space" }) { space ->
                  val haptics = LocalHapticFeedback.current
                  BuildoseFilterPillChip(
                    label = space.name,
                    selected = selectedSpaceId == space.id,
                    onClick = {
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      selectedSpaceId = if (selectedSpaceId == space.id) null else space.id
                    },
                  )
                }
              }
            }
          }

          selectedSpaceId?.let { spaceId ->
            loaded.spaces.firstOrNull { it.id == spaceId }?.let { space ->
              item(key = "selected_space_card") {
                ProjectSpaceBannerCard(
                  space = space,
                  modifier = Modifier.padding(horizontal = 16.dp),
                )
              }
            }
          }

          item(key = "workspace_tabs") {
            Surface(
              color = MaterialTheme.colorScheme.surfaceContainerLowest,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column {
                Row(modifier = Modifier.fillMaxWidth()) {
                  tabs.forEachIndexed { index, label ->
                    val active = selectedTabIndex == index
                    Column(
                      modifier = Modifier
                        .weight(1f)
                        .clickable { selectedTabIndex = index },
                      horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                      Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) {
                          MaterialTheme.colorScheme.onSurface
                        } else {
                          MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                      )
                      Box(
                        modifier = Modifier
                          .fillMaxWidth()
                          .height(2.dp)
                          .background(
                            if (active) BuildoseTerracotta else androidx.compose.ui.graphics.Color.Transparent,
                          ),
                      )
                    }
                  }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              }
            }
          }

          when (selectedTabIndex) {
            0 -> {
              item(key = "materials_group_header") {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "Bill of Quantities",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "${loaded.skus.size} SKU${if (loaded.skus.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              if (loaded.skus.isEmpty()) {
                item(key = "boq_empty") {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(240.dp),
                  ) {
                    BuildoseEmptyState(
                      icon = Icons.Rounded.Inventory2,
                      title = "No BOQ SKUs yet",
                      subtitle = "Add materials from the Catalog to populate this project's BOQ.",
                    )
                  }
                }
              } else {
                items(loaded.skus, key = { it.id }, contentType = { "sku" }) { sku ->
                  BoqLineItemCard(
                    sku = sku,
                    selected = sku.id in selectedSkuIds,
                    onToggleSelect = { checked ->
                      selectedSkuIds = if (checked) {
                        selectedSkuIds + sku.id
                      } else {
                        selectedSkuIds - sku.id
                      }
                    },
                    onDecrement = { onUpdateQuantity(sku, -1) },
                    onIncrement = { onUpdateQuantity(sku, 1) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                  )
                }
              }
            }

            1 -> {
              item(key = "docs_filter") {
                Row(
                  modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  listOf("ALL" to "All Files", "SPACE" to "Space-scoped").forEach { (key, label) ->
                    val haptics = LocalHapticFeedback.current
                    BuildoseFilterPillChip(
                      label = label,
                      selected = docFilter == key,
                      onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        docFilter = key
                      },
                    )
                  }
                }
              }

              val filteredDocs = if (selectedSpaceId != null) {
                spaceDocs.filter { it.first.id == selectedSpaceId }
              } else {
                spaceDocs
              }

              if (filteredDocs.isEmpty()) {
                item(key = "docs_empty") {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(220.dp),
                  ) {
                    BuildoseEmptyState(
                      icon = Icons.Rounded.Description,
                      title = "No documents uploaded",
                      subtitle = "Elevations, BOQ sheets, and space drawings will appear here.",
                    )
                  }
                }
              } else {
                items(filteredDocs, key = { "${it.first.id}_${it.second.id}" }, contentType = { "doc" }) { (space, doc) ->
                  DocumentAttachmentCard(
                    spaceName = space.name,
                    doc = doc,
                    onClick = {
                      runCatching { uriHandler.openUri(doc.url) }.onFailure {
                        scope.launch { snackbarHostState.showSnackbar("File: ${doc.name}") }
                      }
                    },
                    modifier = Modifier.padding(horizontal = 16.dp),
                  )
                }
              }
            }

            2 -> {
              val projectDesc = loaded.summary.description?.takeIf { it.isNotBlank() }
              if (projectDesc != null) {
                item(key = "project_overview_note") {
                  BuildoseSpecCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Column(
                      modifier = Modifier.padding(16.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Text(
                          text = "Project Scope",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                          text = loaded.summary.organizationName,
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      Text(
                        text = projectDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                      )
                    }
                  }
                }
              }

              if (notesEntries.isEmpty() && projectDesc == null) {
                item(key = "notes_empty") {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(220.dp),
                  ) {
                    BuildoseEmptyState(
                      icon = Icons.Rounded.NoteAlt,
                      title = "No takeoff notes yet",
                      subtitle = "Notes added to BOQ SKUs or project spaces will appear here.",
                    )
                  }
                }
              } else {
                items(notesEntries, key = { "note_${it.id}" }, contentType = { "note" }) { sku ->
                  BuildoseSpecCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Column(
                      modifier = Modifier.padding(16.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Text(
                          text = sku.productName,
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.primary,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                          modifier = Modifier.weight(1f),
                        )
                        Text(
                          text = sku.skuCode,
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      Text(
                        text = sku.notes.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                      )
                    }
                  }
                }
              }
            }

            else -> {
              item(key = "rfqs_header") {
                BuildoseSectionHeader(
                  title = "RFQs (${loaded.rfqs.size})",
                  modifier = Modifier.padding(horizontal = 16.dp),
                )
              }
              if (loaded.rfqs.isEmpty()) {
                item(key = "rfqs_empty") {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(180.dp),
                  ) {
                    BuildoseEmptyState(
                      icon = Icons.Rounded.RequestQuote,
                      title = "No RFQs yet",
                      subtitle = "Select BOQ items and tap Request Quote (RFQ) below.",
                    )
                  }
                }
              } else {
                items(loaded.rfqs, key = { it.id }, contentType = { "rfq" }) { rfq ->
                  BuildoseSpecCard(
                    onClick = { onOpenRfq(rfq.id) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                  ) {
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                      ) {
                        Text(
                          text = rfq.title,
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                          text = "${rfq.quotedDealers}/${rfq.invitedDealers} dealers quoted · ${rfq.closesAtLabel}",
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      BuildoseStatusBadge(
                        label = rfq.status,
                        tone = statusToneFor(rfq.status),
                      )
                    }
                  }
                }
              }

              item(key = "orders_header") {
                BuildoseSectionHeader(
                  title = "Orders (${loaded.orders.size})",
                  modifier = Modifier.padding(horizontal = 16.dp),
                )
              }
              items(loaded.orders, key = { it.id }, contentType = { "order" }) { order ->
                BuildoseSpecCard(
                  onClick = { onOpenOrder(order.id) },
                  modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(
                      modifier = Modifier.weight(1f),
                      verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Text(
                        text = "${order.orderNumber} · ${order.dealerName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                      )
                      Text(
                        text = "${order.totalAmount} · ${order.expectedDelivery}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    BuildoseStatusBadge(
                      label = order.status,
                      tone = statusToneFor(order.status),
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
}

@Composable
private fun SummaryMetricColumn(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun BoqLineItemCard(
  sku: ProjectBoqSku,
  selected: Boolean,
  onToggleSelect: (Boolean) -> Unit,
  onDecrement: () -> Unit,
  onIncrement: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  val lineTotal = computeLineTotal(sku)
  val statusColor = when (sku.status.uppercase()) {
    "APPROVED", "ORDERED", "AWARDED" -> statusApproved
    "QUOTED", "RFQ_CREATED" -> statusDispatched
    else -> statusPending
  }

  BuildoseSpecCard(modifier = modifier) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
      ) {
        Checkbox(
          checked = selected,
          onCheckedChange = onToggleSelect,
          colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary),
          modifier = Modifier.size(24.dp),
        )

        BuildoseMaterialThumbnail(
          imageUrl = sku.imageUrl,
          contentDescription = sku.productName,
          fallbackIcon = Icons.Rounded.Layers,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.size(76.dp),
        )

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
          ) {
            Text(
              text = sku.productName,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = sku.status.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() },
              style = MaterialTheme.typography.labelSmall,
              color = statusColor,
              fontWeight = FontWeight.SemiBold,
            )
          }
          Text(
            text = "${sku.brandName} · ${sku.skuCode}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          sku.notes?.takeIf { it.isNotBlank() }?.let { note ->
            Text(
              text = note,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = lineTotal ?: "Rate on quote",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )

        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surfaceContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Surface(
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onDecrement()
              },
              modifier = Modifier.size(26.dp),
              shape = CircleShape,
              color = MaterialTheme.colorScheme.surfaceContainerLowest,
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Rounded.Remove,
                  contentDescription = "Decrease quantity",
                  modifier = Modifier.size(16.dp),
                )
              }
            }
            Text(
              text = "${sku.quantity} ${sku.unit}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = 4.dp),
            )
            Surface(
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onIncrement()
              },
              modifier = Modifier.size(26.dp),
              shape = CircleShape,
              color = MaterialTheme.colorScheme.surfaceContainerLowest,
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Rounded.Add,
                  contentDescription = "Increase quantity",
                  modifier = Modifier.size(16.dp),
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
private fun ProjectSpaceBannerCard(
  space: ProjectSpaceItem,
  modifier: Modifier = Modifier,
) {
  BuildoseSpecCard(
    modifier = modifier,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = space.name,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Floor: ${space.floor} · ${space.documents.size} document${if (space.documents.size == 1) "" else "s"}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
      ) {
        Text(
          text = space.area,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
      }
    }
  }
}

@Composable
private fun DocumentAttachmentCard(
  spaceName: String,
  doc: ProductAttachment,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isPdf = doc.contentType.contains("pdf", ignoreCase = true)
  BuildoseSpecCard(onClick = onClick, modifier = modifier) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        modifier = Modifier.size(40.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (isPdf) {
          MaterialTheme.colorScheme.surfaceContainer
        } else {
          MaterialTheme.colorScheme.primaryContainer
        },
        contentColor = if (isPdf) {
          MaterialTheme.colorScheme.onSurface
        } else {
          MaterialTheme.colorScheme.onPrimaryContainer
        },
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = if (isPdf) Icons.Rounded.PictureAsPdf else Icons.Rounded.Description,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
          )
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = doc.name,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val kb = (doc.byteSize / 1024).coerceAtLeast(1)
        Text(
          text = "${kb} KB · ${doc.contentType}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = spaceName,
        style = MaterialTheme.typography.labelSmall,
        color = statusDispatched,
      )
    }
  }
}

private fun computeLineTotal(sku: ProjectBoqSku): String? {
  val unitPrice = sku.unitPrice ?: return null
  val qty = sku.quantity.toDoubleOrNull() ?: return null
  val total = unitPrice * qty
  val nf = NumberFormat.getNumberInstance(Locale.Builder().setLanguage("en").setRegion("IN").build())
  nf.maximumFractionDigits = 0
  return formatCurrencyAmount(sku.currency, nf.format(total))
}

private fun computeBudgetString(skus: List<ProjectBoqSku>): String? {
  val sum = skus.sumOf { sku ->
    val q = sku.quantity.toDoubleOrNull() ?: 0.0
    val p = sku.unitPrice ?: 0.0
    q * p
  }
  if (sum <= 0.0) return null
  val currency = skus.firstOrNull()?.currency ?: "INR"
  val nf = NumberFormat.getNumberInstance(Locale.Builder().setLanguage("en").setRegion("IN").build())
  nf.maximumFractionDigits = 0
  return formatCurrencyAmount(currency, nf.format(sum))
}

@Preview(name = "Workspace Light", showBackground = true, showSystemUi = true)
@Preview(
  name = "Workspace Dark",
  showBackground = true,
  showSystemUi = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun ProjectDetailScreenPreview() {
  BuildoseTheme {
    ProjectDetailScreenContent(
      uiState = ProjectDetailUiState.Success(
        ProjectDetailData(
          summary = ProjectSummary(
            id = "1",
            name = "Villa 14 – Calicut",
            slug = "villa-14-calicut",
            description = "Verify tile batch shade number before dispatch to Chevayur site.",
            status = "ACTIVE",
            organizationName = "Residential",
            organizationSlug = "residential",
            addressLine1 = "Chevayur",
            city = "Kozhikode",
            state = "Kerala",
            pincode = "673014",
            estimatedBudget = "₹6,42,000",
          ),
          spaces = listOf(
            ProjectSpaceItem("sp1", "Living Room", "Ground", "420 sq.ft"),
            ProjectSpaceItem("sp2", "Master Bath", "First", "140 sq.ft"),
          ),
          skus = listOf(
            ProjectBoqSku(
              id = "ps1",
              productName = "Statuario Marmo Vitrified",
              skuCode = "KAJ-ST-612-M",
              brandName = "Kajaria Eternity",
              quantity = "420",
              unit = "Sq.Ft",
              status = "APPROVED",
              productSkuId = "sku1",
              unitPrice = 168.0,
              notes = "Main hall + foyer (10% wastage)",
            ),
            ProjectBoqSku(
              id = "ps2",
              productName = "Burma Teak Recon Veneer",
              skuCode = "CEN-TV-2440",
              brandName = "CenturyPly",
              quantity = "18",
              unit = "Sheets",
              status = "ADDED",
              productSkuId = "sku2",
              unitPrice = 2430.0,
              notes = "TV media wall paneling",
            ),
          ),
          rfqs = emptyList<RfqSummary>(),
          orders = emptyList<OrderSummary>(),
        ),
      ),
      onBack = {},
      onRetry = {},
      onUpdateQuantity = { _, _ -> },
      onCreateRfq = { _, _ -> },
      onClearFeedback = {},
      onOpenRfq = {},
      onOpenOrder = {},
    )
  }
}
