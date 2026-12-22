package com.buildose.android.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.serialization.NavKeySerializer
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Remembers a persistent [NavigationState] backed by [rememberNavBackStack] and [NavKeySerializer]
 * so each top-level tab preserves its own back stack across configuration changes and process death.
 */
@Composable
fun rememberBuildoseNavigationState(
  startRoute: NavKey,
  topLevelRoutes: Set<NavKey>,
): BuildoseNavigationState {
  val topLevelRoute = rememberSerializable(stateSerializer = NavKeySerializer()) {
    mutableStateOf(startRoute)
  }
  val backStacks = topLevelRoutes.associateWith { key -> rememberNavBackStack(key) }

  return remember(startRoute, topLevelRoutes) {
    BuildoseNavigationState(
      startRoute = startRoute,
      topLevelRoute = topLevelRoute,
      backStacks = backStacks,
    )
  }
}

class BuildoseNavigationState(
  val startRoute: NavKey,
  topLevelRoute: MutableState<NavKey>,
  val backStacks: Map<NavKey, NavBackStack<NavKey>>,
) {
  var topLevelRoute: NavKey by topLevelRoute

  val currentKey: NavKey?
    get() = backStacks[topLevelRoute]?.lastOrNull()

  @Composable
  fun toDecoratedEntries(
    entryProvider: (NavKey) -> NavEntry<NavKey>,
  ): List<NavEntry<NavKey>> {
    val routesInUse = getTopLevelRoutesInUse()
    return routesInUse.flatMap { topKey ->
      val stack = backStacks[topKey] ?: return@flatMap emptyList()
      val saveableDecorator = rememberSaveableStateHolderNavEntryDecorator<NavKey>()
      val viewModelDecorator = rememberViewModelStoreNavEntryDecorator<NavKey>()
      val decorators = remember(topKey, saveableDecorator, viewModelDecorator) {
        listOf(saveableDecorator, viewModelDecorator)
      }
      rememberDecoratedNavEntries(
        backStack = stack,
        entryDecorators = decorators,
        entryProvider = entryProvider,
      )
    }
  }

  private fun getTopLevelRoutesInUse(): List<NavKey> =
    if (topLevelRoute == startRoute) {
      listOf(startRoute)
    } else {
      listOf(startRoute, topLevelRoute)
    }
}

/**
 * Handles navigation commands for [BuildoseNavigationState], following Navigation 3's
 * multiple-back-stack and exit-through-start-route pattern.
 */
class BuildoseNavigator(val state: BuildoseNavigationState) {
  private val _reselectEvents = MutableSharedFlow<NavKey>(extraBufferCapacity = 1)
  val reselectEvents = _reselectEvents.asSharedFlow()

  fun navigate(route: NavKey) {
    if (route in state.backStacks.keys) {
      if (state.topLevelRoute == route) {
        _reselectEvents.tryEmit(route)
      } else {
        state.topLevelRoute = route
      }
    } else {
      val stack = state.backStacks[state.topLevelRoute] ?: return
      // Avoid stacking duplicate detail screens during rabbit-hole browsing.
      if (stack.lastOrNull() == route) return
      val existingIndex = stack.indexOf(route)
      if (existingIndex > 0) {
        while (stack.size > existingIndex + 1) {
          stack.removeLastOrNull()
        }
        return
      }
      stack.add(route)
      // Cap sub-route depth so deep exploration never grows ViewModel/SavedState memory unboundedly.
      while (stack.size > MAX_STACK_SIZE) {
        stack.removeAt(1)
      }
    }
  }

  companion object {
    /** 1 root tab entry + up to 6 detail entries (e.g. ProductDetail rabbit-hole). */
    const val MAX_STACK_SIZE = 7
  }

  fun goBack() {
    val currentStack = state.backStacks[state.topLevelRoute] ?: return
    val currentRoute = currentStack.lastOrNull() ?: return

    if (currentRoute == state.topLevelRoute) {
      if (state.topLevelRoute != state.startRoute) {
        state.topLevelRoute = state.startRoute
      }
    } else {
      currentStack.removeLastOrNull()
    }
  }

  fun popCurrentSubRouteIfMatches(route: NavKey) {
    val currentStack = state.backStacks[state.topLevelRoute] ?: return
    if (currentStack.lastOrNull() == route && currentStack.size > 1) {
      currentStack.removeLastOrNull()
    }
  }

  fun resetTo(route: NavKey) {
    state.backStacks.forEach { (topKey, stack) ->
      while (stack.size > 1) {
        stack.removeLastOrNull()
      }
      if (stack.isEmpty()) {
        stack.add(topKey)
      }
    }
    if (route in state.backStacks.keys) {
      state.topLevelRoute = route
    }
  }
}
