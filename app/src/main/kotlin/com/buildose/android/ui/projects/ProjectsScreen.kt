package com.buildose.android.ui.projects

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.buildose.android.data.ProjectSummary
import com.buildose.android.di.BuildoseApplication
import com.buildose.android.ui.components.BuildoseCircleIconButton
import com.buildose.android.ui.components.BuildoseEmptyState
import com.buildose.android.ui.components.BuildoseErrorState
import com.buildose.android.ui.components.BuildoseFilterPillChip
import com.buildose.android.ui.components.BuildoseMaterialThumbnail
import com.buildose.android.ui.components.BuildoseProjectsSkeleton
import com.buildose.android.ui.components.BuildoseSpecCard
import com.buildose.android.ui.theme.BuildoseTheme
import com.buildose.android.ui.theme.statusApproved
import com.buildose.android.ui.theme.statusDispatched
import com.buildose.android.ui.theme.statusPending

@Composable
fun ProjectsScreen(
  modifier: Modifier = Modifier,
  viewModel: ProjectsViewModel = viewModel {
    ProjectsViewModel(BuildoseApplication.getContainer().projectsRepository)
  },
  contentBottomPadding: Dp = 0.dp,
  onProjectClick: (ProjectSummary) -> Unit,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  ProjectsScreenContent(
    uiState = uiState,
    onProjectClick = onProjectClick,
    onRetry = { viewModel.loadProjects() },
    contentBottomPadding = contentBottomPadding,
    modifier = modifier,
  )
}

@Composable
internal fun ProjectsScreenContent(
  uiState: ProjectsUiState,
  onProjectClick: (ProjectSummary) -> Unit,
  onRetry: () -> Unit = {},
  contentBottomPadding: Dp = 0.dp,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  var selectedFilter by rememberSaveable { mutableStateOf("ALL") }
  var showSearch by rememberSaveable { mutableStateOf(false) }
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var showNewProjectInfo by rememberSaveable { mutableStateOf(false) }

  val filterOptions = listOf(
    "ALL" to "All",
    "ACTIVE" to "Active",
    "DRAFT" to "Draft",
    "COMPLETED" to "Completed",
  )

  val projectCount = (uiState as? ProjectsUiState.Success)?.projects?.size ?: 0

  if (showNewProjectInfo) {
    AlertDialog(
      onDismissRequest = { showNewProjectInfo = false },
      title = { Text("Create a New Project") },
      text = {
        Text(
          "Projects and site addresses are provisioned from your Buildose organization workspace. Once created on buildose.com, tap Refresh to sync it here.",
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showNewProjectInfo = false
            onRetry()
          },
        ) {
          Text("Refresh Projects")
        }
      },
      dismissButton = {
        TextButton(onClick = { showNewProjectInfo = false }) {
          Text("Close")
        }
      },
    )
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.background)
          .statusBarsPadding(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "My Projects",
              style = MaterialTheme.typography.headlineLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "$projectCount active sites · Material takeoffs & RFQs",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BuildoseCircleIconButton(
              icon = if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
              contentDescription = "Search projects",
              onClick = {
                showSearch = !showSearch
                if (!showSearch) searchQuery = ""
              },
              size = 40.dp,
              iconSize = 20.dp,
            )
            BuildoseCircleIconButton(
              icon = Icons.Rounded.Refresh,
              contentDescription = "Refresh projects",
              onClick = onRetry,
              size = 40.dp,
              iconSize = 20.dp,
            )
          }
        }

        AnimatedVisibility(visible = showSearch) {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search by project name, city, or PIN...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { searchQuery = "" }) {
                  Icon(Icons.Rounded.Close, contentDescription = "Clear")
                }
              }
            },
            singleLine = true,
            shape = CircleShape,
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp)
              .padding(bottom = 10.dp),
          )
        }

        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.padding(bottom = 12.dp),
        ) {
          items(filterOptions, key = { it.first }) { (key, label) ->
            BuildoseFilterPillChip(
              label = label,
              selected = selectedFilter == key,
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                selectedFilter = key
              },
            )
          }
        }
      }
    },
    floatingActionButton = {
      ExtendedFloatingActionButton(
        onClick = { showNewProjectInfo = true },
        shape = CircleShape,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
        text = { Text("New Project", style = MaterialTheme.typography.labelLarge) },
        modifier = Modifier.padding(bottom = contentBottomPadding),
      )
    },
  ) { innerPadding ->
    when (val state = uiState) {
      is ProjectsUiState.Loading -> {
        BuildoseProjectsSkeleton(
          modifier = Modifier
            .padding(innerPadding)
            .padding(bottom = contentBottomPadding),
        )
      }

      is ProjectsUiState.Error -> {
        BuildoseErrorState(
          icon = Icons.Rounded.CloudOff,
          title = "Unable to load projects",
          message = state.throwable.message ?: "Check your connection and try again.",
          onRetry = onRetry,
          modifier = Modifier
            .padding(innerPadding)
            .padding(bottom = contentBottomPadding),
        )
      }

      is ProjectsUiState.Success -> {
        val q = searchQuery.trim().lowercase()
        val filteredProjects = state.projects.filter { project ->
          val matchesStatus = selectedFilter == "ALL" || project.status.equals(selectedFilter, ignoreCase = true)
          val matchesQuery = q.isEmpty() ||
            project.name.lowercase().contains(q) ||
            (project.city?.lowercase()?.contains(q) == true) ||
            (project.pincode?.lowercase()?.contains(q) == true) ||
            project.organizationName.lowercase().contains(q)
          matchesStatus && matchesQuery
        }

        if (state.projects.isEmpty()) {
          BuildoseEmptyState(
            icon = Icons.Rounded.HomeWork,
            title = "No projects yet",
            subtitle = "Create a construction project on Buildose to manage BOQ materials, RFQs, and deliveries.",
            actionLabel = "Refresh",
            onActionClick = onRetry,
            modifier = Modifier
              .padding(innerPadding)
              .padding(bottom = contentBottomPadding),
          )
        } else if (filteredProjects.isEmpty()) {
          BuildoseEmptyState(
            icon = Icons.Rounded.Apartment,
            title = "No matching projects",
            subtitle = "Adjust your status filter or search query.",
            actionLabel = "Show All",
            onActionClick = {
              selectedFilter = "ALL"
              searchQuery = ""
            },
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
              bottom = innerPadding.calculateBottomPadding() + contentBottomPadding + 88.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            itemsIndexed(filteredProjects, key = { _, p -> p.id }) { index, project ->
              if (index == 0) {
                FeaturedProjectMoodboardCard(
                  project = project,
                  onClick = { onProjectClick(project) },
                )
              } else {
                CompactProjectCard(
                  project = project,
                  onClick = { onProjectClick(project) },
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
private fun FeaturedProjectMoodboardCard(
  project: ProjectSummary,
  onClick: () -> Unit,
) {
  BuildoseSpecCard(onClick = onClick) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(96.dp),
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      val thumbs = project.thumbnailUrls
      repeat(3) { slot ->
        BuildoseMaterialThumbnail(
          imageUrl = thumbs.getOrNull(slot),
          contentDescription = project.name,
          fallbackIcon = Icons.Rounded.Layers,
          shape = RoundedCornerShape(0.dp),
          modifier = Modifier
            .weight(1f)
            .fillMaxSize(),
        )
      }
    }

    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          val meta = listOfNotNull(
            project.organizationName.takeIf { it.isNotBlank() },
            project.pincode?.let { "PIN $it" } ?: project.city,
          ).joinToString(" · ")
          if (meta.isNotBlank()) {
            Text(
              text = meta,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Text(
            text = project.name,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Spacer(modifier = Modifier.size(8.dp))

        val pillLabel = if (project.activeRfqCount > 0) {
          "${project.activeRfqCount} Active RFQ${if (project.activeRfqCount == 1) "" else "s"}"
        } else {
          project.status.replace('_', ' ')
        }
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
          contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
          Text(
            text = pillLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "${project.spaceCount} Spaces · ${project.skuCount} SKUs",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = project.estimatedBudget?.let { "$it est." } ?: project.city.orEmpty(),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }
  }
}

@Composable
private fun CompactProjectCard(
  project: ProjectSummary,
  onClick: () -> Unit,
) {
  BuildoseSpecCard(onClick = onClick) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      BuildoseMaterialThumbnail(
        imageUrl = project.thumbnailUrls.firstOrNull(),
        contentDescription = project.name,
        fallbackIcon = Icons.Rounded.Apartment,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.size(80.dp),
      )

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          val loc = listOfNotNull(
            project.organizationName.takeIf { it.isNotBlank() },
            project.pincode ?: project.city,
          ).joinToString(" · ")
          Text(
            text = loc,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          val statusColor = when (project.status.uppercase()) {
            "ACTIVE", "COMPLETED" -> statusApproved
            "DRAFT" -> statusPending
            else -> statusDispatched
          }
          val statusLabel = if (project.activeRfqCount > 0) {
            "${project.activeRfqCount} RFQ${if (project.activeRfqCount == 1) "" else "s"}"
          } else {
            project.status.lowercase().replaceFirstChar { it.uppercase() }
          }
          Text(
            text = statusLabel,
            style = MaterialTheme.typography.labelSmall,
            color = if (project.activeRfqCount > 0) statusDispatched else statusColor,
            fontWeight = FontWeight.SemiBold,
          )
        }

        Text(
          text = project.name,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )

        val stats = buildString {
          append("${project.spaceCount} Spaces · ${project.skuCount} SKUs")
          project.estimatedBudget?.let { append(" · $it") }
        }
        Text(
          text = stats,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Preview(name = "Projects Light", showBackground = true, showSystemUi = true)
@Preview(
  name = "Projects Dark",
  showBackground = true,
  showSystemUi = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun ProjectsScreenPreview() {
  BuildoseTheme {
    ProjectsScreenContent(
      uiState = ProjectsUiState.Success(
        listOf(
          ProjectSummary(
            id = "1",
            name = "Villa 14 – Calicut",
            slug = "villa-14-calicut",
            description = "Coastal contemporary residence",
            status = "ACTIVE",
            organizationName = "Residential",
            organizationSlug = "residential",
            addressLine1 = "Chevayur",
            city = "Kozhikode",
            state = "Kerala",
            pincode = "673014",
            spaceCount = 6,
            skuCount = 24,
            activeRfqCount = 2,
            estimatedBudget = "₹6,42,000",
          ),
          ProjectSummary(
            id = "2",
            name = "Studio 100ft – Indiranagar",
            slug = "studio-100ft",
            description = "Commercial studio",
            status = "ACTIVE",
            organizationName = "Commercial",
            organizationSlug = "commercial",
            addressLine1 = "100ft Road",
            city = "Bengaluru",
            state = "Karnataka",
            pincode = "560038",
            spaceCount = 4,
            skuCount = 16,
            activeRfqCount = 1,
            estimatedBudget = "₹4,20,000",
          ),
        ),
      ),
      onProjectClick = {},
    )
  }
}
