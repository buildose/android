package com.buildose.android.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
private data class StoredIdeaBoard(
  val id: String,
  val name: String,
  val productIds: List<String> = emptyList(),
  val projectId: String? = null,
)

private val Context.buildosePreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "buildose_architect_prefs",
)

/**
 * Persists saved/bookmarked product IDs, recent search queries, and the active project workspace ID,
 * syncing bookmarks with the backend when authenticated.
 */
class SavedProductsRepository(
  private val context: Context,
  private val catalogRepository: CatalogRepository,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val savedIdsKey = stringSetPreferencesKey("saved_product_ids")
  private val recentSearchesKey = stringPreferencesKey("recent_searches")
  private val activeProjectIdKey = stringPreferencesKey("active_project_id")
  private val ideaBoardsKey = stringPreferencesKey("idea_boards_json")
  private val recentlyViewedKey = stringPreferencesKey("recently_viewed_ids")

  private val json = Json { ignoreUnknownKeys = true }

  private val _savedIds = MutableStateFlow<Set<String>>(emptySet())
  val savedIds: StateFlow<Set<String>> = _savedIds.asStateFlow()

  private val _recentSearches = MutableStateFlow<List<String>>(emptyList())
  val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

  private val _activeProjectId = MutableStateFlow<String?>(null)
  val activeProjectId: StateFlow<String?> = _activeProjectId.asStateFlow()

  private val _ideaBoards = MutableStateFlow<List<IdeaBoard>>(emptyList())
  val ideaBoards: StateFlow<List<IdeaBoard>> = _ideaBoards.asStateFlow()

  private val _recentlyViewedIds = MutableStateFlow<List<String>>(emptyList())
  val recentlyViewedIds: StateFlow<List<String>> = _recentlyViewedIds.asStateFlow()

  init {
    scope.launch {
      val prefs = context.buildosePreferencesDataStore.data.first()
      _savedIds.value = prefs[savedIdsKey] ?: emptySet()
      _recentSearches.value = prefs[recentSearchesKey]
        ?.split("\u001F")
        ?.filter { it.isNotBlank() }
        .orEmpty()
      _activeProjectId.value = prefs[activeProjectIdKey]
      _ideaBoards.value = prefs[ideaBoardsKey]?.let { raw ->
        runCatching {
          json.decodeFromString<List<StoredIdeaBoard>>(raw).map {
            IdeaBoard(id = it.id, name = it.name, productIds = it.productIds, projectId = it.projectId)
          }
        }.getOrDefault(emptyList())
      }.orEmpty()
      _recentlyViewedIds.value = prefs[recentlyViewedKey]
        ?.split("\u001F")
        ?.filter { it.isNotBlank() }
        .orEmpty()
    }
  }

  suspend fun syncWithServer(isAuthenticated: Boolean) {
    if (!isAuthenticated) return
    val result = catalogRepository.getFavoriteProductIds()
    if (result is Result.Success) {
      val merged = _savedIds.value + result.data
      _savedIds.value = merged
      persistSavedIds(merged)
    }
    val boardsResult = catalogRepository.getIdeaBoards()
    if (boardsResult is Result.Success) {
      _ideaBoards.value = boardsResult.data
      persistBoards(boardsResult.data)
    }
  }

  fun toggleSaved(productId: String, isAuthenticated: Boolean) {
    val wasSaved = productId in _savedIds.value
    val next = if (wasSaved) _savedIds.value - productId else _savedIds.value + productId
    _savedIds.value = next

    scope.launch {
      persistSavedIds(next)
      if (isAuthenticated) {
        when (val result = catalogRepository.toggleFavoriteProduct(productId)) {
          is Result.Success -> {
            val serverAdjusted = if (result.data) _savedIds.value + productId else _savedIds.value - productId
            _savedIds.value = serverAdjusted
            persistSavedIds(serverAdjusted)
          }
          is Result.Failure -> {
            // Roll back the optimistic toggle so local bookmarks match the server.
            val reverted = if (wasSaved) _savedIds.value + productId else _savedIds.value - productId
            _savedIds.value = reverted
            persistSavedIds(reverted)
          }
        }
      }
    }
  }

  fun recordSearch(query: String) {
    val clean = query.trim()
    if (clean.length < 2) return
    val updated = (listOf(clean) + _recentSearches.value.filterNot { it.equals(clean, ignoreCase = true) })
      .take(6)
    _recentSearches.value = updated
    scope.launch {
      context.buildosePreferencesDataStore.edit { prefs ->
        prefs[recentSearchesKey] = updated.joinToString("\u001F")
      }
    }
  }

  fun clearRecentSearches() {
    _recentSearches.value = emptyList()
    scope.launch {
      context.buildosePreferencesDataStore.edit { prefs ->
        prefs.remove(recentSearchesKey)
      }
    }
  }

  fun setActiveProjectId(projectId: String) {
    _activeProjectId.value = projectId
    scope.launch {
      context.buildosePreferencesDataStore.edit { prefs ->
        prefs[activeProjectIdKey] = projectId
      }
    }
  }

  fun recordViewed(productId: String) {
    if (productId.isBlank()) return
    val updated = (listOf(productId) + _recentlyViewedIds.value.filterNot { it == productId }).take(20)
    _recentlyViewedIds.value = updated
    scope.launch {
      context.buildosePreferencesDataStore.edit { prefs ->
        prefs[recentlyViewedKey] = updated.joinToString("\u001F")
      }
    }
  }

  fun createBoard(name: String, projectId: String? = null, initialProductId: String? = null, isAuthenticated: Boolean = false): IdeaBoard? {
    val clean = name.trim()
    if (clean.isEmpty()) return null
    val tempId = UUID.randomUUID().toString()
    val optimistic = IdeaBoard(
      id = tempId,
      name = clean,
      productIds = listOfNotNull(initialProductId),
      projectId = projectId,
    )
    val updated = listOf(optimistic) + _ideaBoards.value
    _ideaBoards.value = updated
    scope.launch {
      persistBoards(updated)
      if (isAuthenticated) {
        when (val created = catalogRepository.createIdeaBoard(name = clean, projectId = projectId)) {
          is Result.Success -> {
            var serverBoard = created.data
            if (initialProductId != null) {
              val added = catalogRepository.addProductToBoard(serverBoard.id, initialProductId)
              if (added is Result.Success) {
                serverBoard = added.data
              }
            }
            val reconciled = _ideaBoards.value.map { if (it.id == tempId) serverBoard else it }
            _ideaBoards.value = reconciled
            persistBoards(reconciled)
          }
          is Result.Failure -> {
            // Keep optimistic board locally if offline or server rejects temporarily.
          }
        }
      }
    }
    if (initialProductId != null && initialProductId !in _savedIds.value) {
      toggleSaved(initialProductId, isAuthenticated)
    }
    return optimistic
  }

  fun toggleProductInBoard(boardId: String, productId: String, isAuthenticated: Boolean = false) {
    var added = false
    val updated = _ideaBoards.value.map { board ->
      if (board.id != boardId) {
        board
      } else if (productId in board.productIds) {
        board.copy(productIds = board.productIds - productId)
      } else {
        added = true
        board.copy(productIds = listOf(productId) + board.productIds)
      }
    }
    _ideaBoards.value = updated
    scope.launch {
      persistBoards(updated)
      if (isAuthenticated) {
        val result = if (added) {
          catalogRepository.addProductToBoard(boardId, productId)
        } else {
          catalogRepository.removeProductFromBoard(boardId, productId)
        }
        if (result is Result.Success) {
          val reconciled = _ideaBoards.value.map { if (it.id == boardId) result.data else it }
          _ideaBoards.value = reconciled
          persistBoards(reconciled)
        }
      }
    }
    if (added && productId !in _savedIds.value) {
      toggleSaved(productId, isAuthenticated)
    }
  }

  fun renameBoard(boardId: String, newName: String, isAuthenticated: Boolean = false) {
    val clean = newName.trim()
    if (clean.isEmpty()) return
    val updated = _ideaBoards.value.map { board ->
      if (board.id == boardId) board.copy(name = clean) else board
    }
    _ideaBoards.value = updated
    scope.launch {
      persistBoards(updated)
      if (isAuthenticated) {
        val res = catalogRepository.renameIdeaBoard(boardId, clean)
        if (res is Result.Success) {
          val reconciled = _ideaBoards.value.map { if (it.id == boardId) res.data else it }
          _ideaBoards.value = reconciled
          persistBoards(reconciled)
        }
      }
    }
  }

  fun deleteBoard(boardId: String, isAuthenticated: Boolean = false) {
    val updated = _ideaBoards.value.filterNot { it.id == boardId }
    _ideaBoards.value = updated
    scope.launch {
      persistBoards(updated)
      if (isAuthenticated) {
        catalogRepository.deleteIdeaBoard(boardId)
      }
    }
  }

  fun boardsContaining(productId: String): List<IdeaBoard> =
    _ideaBoards.value.filter { productId in it.productIds }

  private suspend fun persistBoards(boards: List<IdeaBoard>) {
    val stored = boards.map {
      StoredIdeaBoard(id = it.id, name = it.name, productIds = it.productIds, projectId = it.projectId)
    }
    context.buildosePreferencesDataStore.edit { prefs ->
      prefs[ideaBoardsKey] = json.encodeToString(stored)
    }
  }

  private suspend fun persistSavedIds(ids: Set<String>) {
    context.buildosePreferencesDataStore.edit { prefs ->
      prefs[savedIdsKey] = ids
    }
  }
}
