package com.buildose.android.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.buildose.android.Catalog
import com.buildose.android.Home
import com.buildose.android.ProductDetail
import com.buildose.android.Projects
import org.junit.Assert.assertEquals
import org.junit.Test

class BuildoseNavigatorTest {

  private fun createNavigator(): BuildoseNavigator {
    val backStacks = mapOf<NavKey, NavBackStack<NavKey>>(
      Home to NavBackStack(Home),
      Catalog to NavBackStack(Catalog),
      Projects to NavBackStack(Projects),
    )
    val state = BuildoseNavigationState(
      startRoute = Home,
      topLevelRoute = mutableStateOf<NavKey>(Home),
      backStacks = backStacks,
    )
    return BuildoseNavigator(state)
  }

  @Test
  fun navigate_switchesTopLevelAndPushesSubRoute() {
    val navigator = createNavigator()

    navigator.navigate(Catalog)
    assertEquals(Catalog, navigator.state.topLevelRoute)
    assertEquals(Catalog, navigator.state.currentKey)

    navigator.navigate(ProductDetail("prod_1"))
    assertEquals(Catalog, navigator.state.topLevelRoute)
    assertEquals(ProductDetail("prod_1"), navigator.state.currentKey)
  }

  @Test
  fun goBack_popsSubRouteThenExitsThroughStartRoute() {
    val navigator = createNavigator()

    navigator.navigate(Catalog)
    navigator.navigate(ProductDetail("prod_1"))

    navigator.goBack()
    assertEquals(Catalog, navigator.state.currentKey)
    assertEquals(Catalog, navigator.state.topLevelRoute)

    navigator.goBack()
    assertEquals(Home, navigator.state.topLevelRoute)
    assertEquals(Home, navigator.state.currentKey)
  }

  @Test
  fun popCurrentSubRouteIfMatches_onlyPopsMatchingSubRoute() {
    val navigator = createNavigator()

    navigator.navigate(Catalog)
    navigator.navigate(ProductDetail("prod_1"))

    navigator.popCurrentSubRouteIfMatches(ProductDetail("other"))
    assertEquals(ProductDetail("prod_1"), navigator.state.currentKey)

    navigator.popCurrentSubRouteIfMatches(ProductDetail("prod_1"))
    assertEquals(Catalog, navigator.state.currentKey)
  }

  @Test
  fun navigate_keepsIndependentBackStacksPerTab() {
    val navigator = createNavigator()

    navigator.navigate(Catalog)
    navigator.navigate(ProductDetail("prod_1"))
    navigator.navigate(Projects)

    assertEquals(Projects, navigator.state.currentKey)
    navigator.navigate(Catalog)
    assertEquals(ProductDetail("prod_1"), navigator.state.currentKey)
  }

  @Test
  fun resetTo_clearsSubRoutesAndSelectsTargetTab() {
    val navigator = createNavigator()

    navigator.navigate(Catalog)
    navigator.navigate(ProductDetail("prod_1"))
    navigator.resetTo(Home)

    assertEquals(Home, navigator.state.topLevelRoute)
    assertEquals(listOf<NavKey>(Catalog), navigator.state.backStacks[Catalog]?.toList())
  }

  @Test
  fun navigate_deduplicatesExistingSubRouteOnStack() {
    val navigator = createNavigator()

    navigator.navigate(Catalog)
    navigator.navigate(ProductDetail("p1"))
    navigator.navigate(ProductDetail("p2"))
    navigator.navigate(ProductDetail("p3"))
    navigator.navigate(ProductDetail("p1"))

    assertEquals(
      listOf<NavKey>(Catalog, ProductDetail("p1")),
      navigator.state.backStacks[Catalog]?.toList(),
    )
  }

  @Test
  fun navigate_capsSubRouteDepthToMaxStackSize() {
    val navigator = createNavigator()

    navigator.navigate(Home)
    repeat(10) { idx ->
      navigator.navigate(ProductDetail("p$idx"))
    }

    val stack = navigator.state.backStacks[Home]?.toList().orEmpty()
    assertEquals(BuildoseNavigator.MAX_STACK_SIZE, stack.size)
    assertEquals(Home, stack.first())
    assertEquals(ProductDetail("p9"), stack.last())
  }
}
