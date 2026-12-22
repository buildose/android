package com.buildose.android.ui.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow

@Composable
fun LoadMoreOnScroll(
  listState: LazyListState,
  enabled: Boolean,
  onLoadMore: () -> Unit,
  threshold: Int = 3,
) {
  LaunchedEffect(listState, enabled) {
    if (!enabled) return@LaunchedEffect
    snapshotFlow {
      val layoutInfo = listState.layoutInfo
      val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
      layoutInfo.totalItemsCount > 0 &&
        lastVisible >= layoutInfo.totalItemsCount - 1 - threshold
    }.collect { shouldLoadMore ->
      if (shouldLoadMore) onLoadMore()
    }
  }
}

@Composable
fun LoadMoreOnScroll(
  gridState: LazyStaggeredGridState,
  enabled: Boolean,
  onLoadMore: () -> Unit,
  threshold: Int = 4,
) {
  LaunchedEffect(gridState, enabled) {
    if (!enabled) return@LaunchedEffect
    snapshotFlow {
      val layoutInfo = gridState.layoutInfo
      val lastVisible = layoutInfo.visibleItemsInfo.maxOfOrNull { it.index } ?: -1
      layoutInfo.totalItemsCount > 0 &&
        lastVisible >= layoutInfo.totalItemsCount - 1 - threshold
    }.collect { shouldLoadMore ->
      if (shouldLoadMore) onLoadMore()
    }
  }
}
