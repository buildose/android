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

  private val _savedIds = MutableStateFlow<Set<String>>(emptySet())
  val savedIds: StateFlow<Set<String>> = _savedIds.asStateFlow()

  private val _recentSearches = MutableStateFlow<List<String>>(emptyList())
  val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

  private val _activeProjectId = MutableStateFlow<String?>(null)
  val activeProjectId: StateFlow<String?> = _activeProjectId.asStateFlow()

  init {
    scope.launch {
      val prefs = context.buildosePreferencesDataStore.data.first()
      _savedIds.value = prefs[savedIdsKey] ?: emptySet()
      _recentSearches.value = prefs[recentSearchesKey]
        ?.split("\u001F")
        ?.filter { it.isNotBlank() }
        .orEmpty()
      _activeProjectId.value = prefs[activeProjectIdKey]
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

  private suspend fun persistSavedIds(ids: Set<String>) {
    context.buildosePreferencesDataStore.edit { prefs ->
      prefs[savedIdsKey] = ids
    }
  }
}
