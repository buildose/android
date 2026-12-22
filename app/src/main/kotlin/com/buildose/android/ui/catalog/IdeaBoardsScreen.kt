package com.buildose.android.ui.catalog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buildose.android.data.IdeaBoard
import com.buildose.android.data.ProductItem
import com.buildose.android.data.Result
import com.buildose.android.di.BuildoseApplication
import com.buildose.android.ui.components.BuildoseCircleIconButton
import com.buildose.android.ui.components.BuildoseEmptyState
import com.buildose.android.ui.components.BuildoseMaterialThumbnail
import com.buildose.android.ui.components.MaterialPinCard
import com.buildose.android.ui.theme.BuildoseTerracotta

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdeaBoardsScreen(
  isAuthenticated: Boolean,
  onBack: () -> Unit,
  onOpenProduct: (String) -> Unit,
  onOpenAllSaved: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val container = remember { BuildoseApplication.getContainer() }
  val savedRepo = container.savedProductsRepository
  val catalogRepo = container.catalogRepository

  val boards by savedRepo.ideaBoards.collectAsStateWithLifecycle()
  val savedIds by savedRepo.savedIds.collectAsStateWithLifecycle()

  var productsById by remember { mutableStateOf<Map<String, ProductItem>>(emptyMap()) }
  var selectedBoardId by remember { mutableStateOf<String?>(null) }
  var showCreateDialog by remember { mutableStateOf(false) }
  var renameTarget by remember { mutableStateOf<IdeaBoard?>(null) }
  var deleteTarget by remember { mutableStateOf<IdeaBoard?>(null) }
  var nameDraft by remember { mutableStateOf("") }

  LaunchedEffect(isAuthenticated) {
    savedRepo.syncWithServer(isAuthenticated)
  }

  val allNeededIds = remember(boards, savedIds) {
    (savedIds + boards.flatMap { it.productIds }).distinct()
  }

  LaunchedEffect(allNeededIds) {
    if (allNeededIds.isEmpty()) {
      productsById = emptyMap()
      return@LaunchedEffect
    }
    val cached = allNeededIds.mapNotNull { id -> catalogRepo.getCachedProduct(id)?.let { id to it } }.toMap()
    if (cached.isNotEmpty()) {
      productsById = cached
    }
    val missing = allNeededIds.filterNot { it in cached }
    if (missing.isNotEmpty()) {
      val result = catalogRepo.getProductsByIds(missing)
      if (result is Result.Success) {
        productsById = productsById + result.data.associateBy { it.id }
      }
    }
  }

  val selectedBoard = boards.firstOrNull { it.id == selectedBoardId }

  if (showCreateDialog) {
    AlertDialog(
      onDismissRequest = { showCreateDialog = false },
      title = { Text("New Idea Board") },
      text = {
        OutlinedTextField(
          value = nameDraft,
          onValueChange = { nameDraft = it },
          label = { Text("Board name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          enabled = nameDraft.trim().isNotEmpty(),
          onClick = {
            savedRepo.createBoard(name = nameDraft.trim(), isAuthenticated = isAuthenticated)
            nameDraft = ""
            showCreateDialog = false
          },
        ) {
          Text("Create")
        }
      },
      dismissButton = {
        TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
      },
    )
  }

  renameTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { renameTarget = null },
      title = { Text("Rename Board") },
      text = {
        OutlinedTextField(
          value = nameDraft,
          onValueChange = { nameDraft = it },
          label = { Text("Board name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          enabled = nameDraft.trim().isNotEmpty(),
          onClick = {
            savedRepo.renameBoard(target.id, nameDraft.trim(), isAuthenticated)
            nameDraft = ""
            renameTarget = null
          },
        ) {
          Text("Save")
        }
      },
      dismissButton = {
        TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
      },
    )
  }

  deleteTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text("Delete \"${target.name}\"?") },
      text = { Text("Products stay in your saved list; only the board folder is removed.") },
      confirmButton = {
        Button(
          onClick = {
            if (selectedBoardId == target.id) selectedBoardId = null
            savedRepo.deleteBoard(target.id, isAuthenticated)
            deleteTarget = null
          },
        ) {
          Text("Delete")
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
      },
    )
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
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
          Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            BuildoseCircleIconButton(
              icon = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "Go back",
              onClick = {
                if (selectedBoard != null) selectedBoardId = null else onBack()
              },
              size = 38.dp,
              iconSize = 19.dp,
            )
            Column {
              Text(
                text = selectedBoard?.name ?: "Idea Boards",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = if (selectedBoard != null) {
                  "${selectedBoard.productIds.size} saved materials"
                } else {
                  "${boards.size} boards · ${savedIds.size} saved"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          if (selectedBoard == null) {
            BuildoseCircleIconButton(
              icon = Icons.Rounded.Add,
              contentDescription = "Create board",
              onClick = {
                nameDraft = ""
                showCreateDialog = true
              },
              size = 38.dp,
              iconSize = 20.dp,
            )
          }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      }
    },
  ) { innerPadding ->
    if (selectedBoard != null) {
      val itemsInBoard = selectedBoard.productIds.mapNotNull { productsById[it] }
      if (itemsInBoard.isEmpty()) {
        BuildoseEmptyState(
          icon = Icons.Rounded.BookmarkBorder,
          title = "No materials in this board",
          subtitle = "Long-press any material card in Discover or Catalog to pin it here.",
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        )
      } else {
        val rows = itemsInBoard.chunked(2)
        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .consumeWindowInsets(innerPadding),
          contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = innerPadding.calculateTopPadding() + 14.dp,
            bottom = innerPadding.calculateBottomPadding() + 28.dp,
          ),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          items(rows, key = { pair -> "board_row_${pair.joinToString("_") { it.id }}" }) { pair ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.Top,
            ) {
              pair.forEach { product ->
                MaterialPinCard(
                  product = product,
                  isSaved = product.id in savedIds || product.isFavorited,
                  onClick = { onOpenProduct(product.id) },
                  onToggleSave = { savedRepo.toggleSaved(product.id, isAuthenticated) },
                  modifier = Modifier.weight(1f),
                )
              }
              if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .consumeWindowInsets(innerPadding),
        contentPadding = PaddingValues(
          start = 16.dp,
          end = 16.dp,
          top = innerPadding.calculateTopPadding() + 14.dp,
          bottom = innerPadding.calculateBottomPadding() + 28.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        if (savedIds.isNotEmpty()) {
          item(key = "all_saved_card") {
            val covers = savedIds.mapNotNull { productsById[it]?.thumbnailUrls?.firstOrNull() ?: productsById[it]?.imageUrls?.firstOrNull() }.take(3)
            BoardCollageCard(
              title = "All Saved Materials",
              countLabel = "${savedIds.size} saved",
              coverUrls = covers,
              onClick = onOpenAllSaved,
            )
          }
        }

        if (boards.isEmpty()) {
          item(key = "boards_empty") {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(260.dp),
            ) {
              BuildoseEmptyState(
                icon = Icons.Rounded.BookmarkBorder,
                title = "No idea boards yet",
                subtitle = "Create moodboards to group tiles, stone, lighting, and finishes by room or project.",
                actionLabel = "Create Board",
                onActionClick = {
                  nameDraft = ""
                  showCreateDialog = true
                },
              )
            }
          }
        } else {
          items(boards, key = { it.id }) { board ->
            val covers = board.productIds.mapNotNull { id ->
              productsById[id]?.thumbnailUrls?.firstOrNull() ?: productsById[id]?.imageUrls?.firstOrNull()
            }.take(3)
            BoardCollageCard(
              title = board.name,
              countLabel = "${board.productIds.size} saved",
              coverUrls = covers,
              onClick = { selectedBoardId = board.id },
              onRename = {
                nameDraft = board.name
                renameTarget = board
              },
              onDelete = { deleteTarget = board },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun BoardCollageCard(
  title: String,
  countLabel: String,
  coverUrls: List<String>,
  onClick: () -> Unit,
  onRename: (() -> Unit)? = null,
  onDelete: (() -> Unit)? = null,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick),
  ) {
    Column {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(140.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        BuildoseMaterialThumbnail(
          imageUrl = coverUrls.getOrNull(0),
          contentDescription = title,
          fallbackLabel = title,
          shape = RoundedCornerShape(0.dp),
          modifier = Modifier
            .weight(1.4f)
            .fillMaxHeight(),
        )
        Column(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          BuildoseMaterialThumbnail(
            imageUrl = coverUrls.getOrNull(1),
            contentDescription = null,
            shape = RoundedCornerShape(0.dp),
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
          )
          BuildoseMaterialThumbnail(
            imageUrl = coverUrls.getOrNull(2),
            contentDescription = null,
            shape = RoundedCornerShape(0.dp),
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
          )
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = countLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (onRename != null || onDelete != null) {
          Row {
            if (onRename != null) {
              IconButton(onClick = onRename, modifier = Modifier.size(36.dp)) {
                Icon(
                  imageVector = Icons.Rounded.Edit,
                  contentDescription = "Rename board",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
            if (onDelete != null) {
              IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(
                  imageVector = Icons.Rounded.DeleteOutline,
                  contentDescription = "Delete board",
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
}
