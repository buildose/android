package com.buildose.android

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import com.buildose.android.di.BuildoseApplication
import com.buildose.android.navigation.BuildoseNavigator
import com.buildose.android.navigation.rememberBuildoseNavigationState
import com.buildose.android.ui.account.AccountScreen
import com.buildose.android.ui.auth.LoginScreen
import com.buildose.android.ui.catalog.BrandDetailScreen
import com.buildose.android.ui.catalog.CatalogScreen
import com.buildose.android.ui.catalog.IdeaBoardsScreen
import com.buildose.android.ui.catalog.ProductDetailScreen
import com.buildose.android.ui.components.LocalAnimatedVisibilityScope
import com.buildose.android.ui.components.LocalSharedTransitionScope
import com.buildose.android.ui.home.HomeScreen
import com.buildose.android.ui.orders.OrderDetailScreen
import com.buildose.android.ui.orders.ProcurementHubScreen
import com.buildose.android.ui.orders.ProcurementTab
import com.buildose.android.ui.projects.ProjectDetailScreen
import com.buildose.android.ui.projects.ProjectsScreen
import com.buildose.android.ui.rfqs.RfqDetailScreen
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map

private data class TopLevelDestination(
  val route: NavKey,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private val TOP_LEVEL_DESTINATIONS = listOf(
  TopLevelDestination(
    route = Home,
    label = "Home",
    selectedIcon = Icons.Rounded.Home,
    unselectedIcon = Icons.Outlined.Home,
  ),
  TopLevelDestination(
    route = Catalog,
    label = "Catalog",
    selectedIcon = Icons.Rounded.Storefront,
    unselectedIcon = Icons.Outlined.Storefront,
  ),
  TopLevelDestination(
    route = Projects,
    label = "Projects",
    selectedIcon = Icons.Rounded.Apartment,
    unselectedIcon = Icons.Outlined.Apartment,
  ),
  TopLevelDestination(
    route = Orders,
    label = "Orders",
    selectedIcon = Icons.AutoMirrored.Rounded.ReceiptLong,
    unselectedIcon = Icons.AutoMirrored.Outlined.ReceiptLong,
  ),
)

private val TOP_LEVEL_KEYS: Set<NavKey> = TOP_LEVEL_DESTINATIONS.map { it.route }.toSet()

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun MainNavigation(
  isAuthenticated: Boolean,
  onLoginSuccess: () -> Unit,
  onLogout: () -> Unit = {},
) {
  val navigationState = rememberBuildoseNavigationState(
    startRoute = Home,
    topLevelRoutes = TOP_LEVEL_KEYS,
  )
  val navigator = remember(navigationState) { BuildoseNavigator(navigationState) }

  var requestedCategoryId by remember { mutableStateOf<String?>(null) }
  var requestedBrandId by remember { mutableStateOf<String?>(null) }
  var requestedSavedOnly by remember { mutableStateOf(false) }
  var catalogFilterNonce by remember { mutableIntStateOf(0) }
  var requestedProcurementTab by remember { mutableStateOf<ProcurementTab?>(null) }
  var procurementTabNonce by remember { mutableIntStateOf(0) }

  val currentKey = navigationState.currentKey
  val showNavigationChrome = currentKey in TOP_LEVEL_KEYS

  val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
  val useRail = windowSizeClass.isWidthAtLeastBreakpoint(600)

  LaunchedEffect(isAuthenticated, currentKey) {
    if (isAuthenticated && currentKey == Login) {
      navigator.popCurrentSubRouteIfMatches(Login)
    }
  }

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    bottomBar = {
      if (!useRail) {
        AnimatedVisibility(
          visible = showNavigationChrome,
          enter = slideInVertically { it },
          exit = slideOutVertically { it },
        ) {
          Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ShortNavigationBar(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            ) {
              TOP_LEVEL_DESTINATIONS.forEach { dest ->
                val selected = navigationState.topLevelRoute == dest.route
                ShortNavigationBarItem(
                  selected = selected,
                  onClick = { navigator.navigate(dest.route) },
                  colors = ShortNavigationBarItemDefaults.colors(
                    selectedIndicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColorTopIconPosition = MaterialTheme.colorScheme.onSurface,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  ),
                  icon = {
                    Icon(
                      imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                      contentDescription = dest.label,
                    )
                  },
                  label = {
                    Text(
                      text = dest.label,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  },
                )
              }
            }
          }
        }
      }
    },
  ) { innerPadding ->
    val bottomBarPadding = if (!useRail && showNavigationChrome) innerPadding.calculateBottomPadding() else 0.dp

    Row(modifier = Modifier.fillMaxSize()) {
      if (useRail && showNavigationChrome) {
        NavigationRail(
          modifier = Modifier
            .fillMaxHeight()
            .safeDrawingPadding(),
          containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
          Spacer(modifier = Modifier.weight(0.2f))
          TOP_LEVEL_DESTINATIONS.forEach { dest ->
            val selected = navigationState.topLevelRoute == dest.route
            NavigationRailItem(
              selected = selected,
              onClick = { navigator.navigate(dest.route) },
              icon = {
                Icon(
                  imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                  contentDescription = dest.label,
                )
              },
              label = { Text(dest.label, maxLines = 1) },
            )
          }
          Spacer(modifier = Modifier.weight(1f))
        }
        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      }

      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxSize(),
      ) {
        val pushSlideSpec = tween<IntOffset>(durationMillis = 180, easing = FastOutSlowInEasing)
        val popSlideSpec = tween<IntOffset>(durationMillis = 150, easing = FastOutSlowInEasing)
        val pushFadeSpec = tween<Float>(durationMillis = 140)
        val popFadeSpec = tween<Float>(durationMillis = 120)

        SharedTransitionLayout {
          CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            val entryProvider = entryProvider<NavKey> {
              entry<Login> {
                LoginScreen(
                  onBack = { navigator.goBack() },
                  onLoginSuccess = onLoginSuccess,
                )
              }
              entry<Home> {
                CompositionLocalProvider(
                  LocalAnimatedVisibilityScope provides LocalNavAnimatedContentScope.current,
                ) {
                  HomeScreen(
                    isAuthenticated = isAuthenticated,
                    contentBottomPadding = bottomBarPadding,
                    reselectEvents = remember(navigator) {
                      navigator.reselectEvents.filter { it == Home }.map { Unit }
                    },
                    onBrowseCatalog = { categoryId, brandId ->
                      requestedCategoryId = categoryId
                      requestedBrandId = brandId
                      requestedSavedOnly = false
                      if (categoryId != null || brandId != null) {
                        catalogFilterNonce++
                      }
                      navigator.navigate(Catalog)
                    },
                    onOpenSaved = {
                      navigator.navigate(IdeaBoards)
                    },
                    onOpenProjects = { navigator.navigate(Projects) },
                    onOpenRfqs = {
                      requestedProcurementTab = ProcurementTab.RFQS
                      procurementTabNonce++
                      navigator.navigate(Orders)
                    },
                    onOpenOrders = {
                      requestedProcurementTab = ProcurementTab.ORDERS
                      procurementTabNonce++
                      navigator.navigate(Orders)
                    },
                    onOpenProduct = { productId -> navigator.navigate(ProductDetail(productId)) },
                    onOpenProject = { projectId -> navigator.navigate(ProjectDetail(projectId)) },
                    onOpenAccount = { navigator.navigate(Account) },
                    onSignInClick = { navigator.navigate(Login) },
                  )
                }
              }
              entry<Catalog> {
                CompositionLocalProvider(
                  LocalAnimatedVisibilityScope provides LocalNavAnimatedContentScope.current,
                ) {
                  CatalogScreen(
                    isAuthenticated = isAuthenticated,
                    contentBottomPadding = bottomBarPadding,
                    requestedCategoryId = requestedCategoryId,
                    requestedBrandId = requestedBrandId,
                    requestedSavedOnly = requestedSavedOnly,
                    filterNonce = catalogFilterNonce,
                    reselectEvents = remember(navigator) {
                      navigator.reselectEvents.filter { it == Catalog }.map { Unit }
                    },
                    onFilterConsumed = {
                      requestedCategoryId = null
                      requestedBrandId = null
                      requestedSavedOnly = false
                    },
                    onProductClick = { product ->
                      navigator.navigate(ProductDetail(product.id))
                    },
                  )
                }
              }
              entry<Projects> {
                if (isAuthenticated) {
                  ProjectsScreen(
                    contentBottomPadding = bottomBarPadding,
                    onProjectClick = { project ->
                      navigator.navigate(ProjectDetail(project.id))
                    },
                  )
                } else {
                  LoginScreen(
                    headline = "Manage project BOQs, site spaces, and material schedules.",
                    promptTitle = "Sign in to view Projects",
                    promptBody = "Projects are tied to your Buildose organization. Browse Home or Catalog freely, or sign in to continue.",
                    contentBottomPadding = bottomBarPadding,
                    onLoginSuccess = onLoginSuccess,
                  )
                }
              }
              entry<Orders> {
                if (isAuthenticated) {
                  ProcurementHubScreen(
                    initialTab = ProcurementTab.ORDERS,
                    requestedTab = requestedProcurementTab,
                    tabRequestNonce = procurementTabNonce,
                    onTabRequestConsumed = { requestedProcurementTab = null },
                    contentBottomPadding = bottomBarPadding,
                    onRfqClick = { rfq ->
                      navigator.navigate(RfqDetail(rfq.id))
                    },
                    onOrderClick = { order ->
                      navigator.navigate(OrderDetail(order.id))
                    },
                  )
                } else {
                  LoginScreen(
                    headline = "Compare dealer quotes and track site dispatches.",
                    promptTitle = "Sign in to Procurement Hub",
                    promptBody = "Sign in with your Buildose account to manage RFQs, quotes, purchase orders, and deliveries.",
                    contentBottomPadding = bottomBarPadding,
                    onLoginSuccess = onLoginSuccess,
                  )
                }
              }
              entry<Account> {
                if (isAuthenticated) {
                  AccountScreen(
                    onBack = { navigator.goBack() },
                    onLogout = {
                      BuildoseApplication.getContainer().clearSessionCaches()
                      navigator.resetTo(Home)
                      onLogout()
                    },
                  )
                } else {
                  LoginScreen(
                    headline = "Connect your Buildose workspace.",
                    promptTitle = "Sign in to Account",
                    promptBody = "Access your builder profile, organization workspace, and OAuth session controls.",
                    onBack = { navigator.goBack() },
                    onLoginSuccess = onLoginSuccess,
                  )
                }
              }
              entry<ProjectDetail> { key ->
                if (isAuthenticated) {
                  ProjectDetailScreen(
                    projectId = key.projectId,
                    onBack = { navigator.goBack() },
                    onOpenRfq = { rfqId -> navigator.navigate(RfqDetail(rfqId)) },
                    onOpenOrder = { orderId -> navigator.navigate(OrderDetail(orderId)) },
                  )
                } else {
                  LoginScreen(onLoginSuccess = onLoginSuccess)
                }
              }
              entry<ProductDetail> { key ->
                CompositionLocalProvider(
                  LocalAnimatedVisibilityScope provides LocalNavAnimatedContentScope.current,
                ) {
                  ProductDetailScreen(
                    productId = key.productId,
                    isAuthenticated = isAuthenticated,
                    onBack = { navigator.goBack() },
                    onRequireAuth = { navigator.navigate(Login) },
                    onOpenProduct = { nextId -> navigator.navigate(ProductDetail(nextId)) },
                    onOpenBrand = { brandId -> navigator.navigate(BrandDetail(brandId)) },
                    onOpenCategory = { categoryId ->
                      requestedCategoryId = categoryId
                      requestedBrandId = null
                      requestedSavedOnly = false
                      catalogFilterNonce++
                      navigator.navigate(Catalog)
                    },
                  )
                }
              }
              entry<BrandDetail> { key ->
                CompositionLocalProvider(
                  LocalAnimatedVisibilityScope provides LocalNavAnimatedContentScope.current,
                ) {
                  BrandDetailScreen(
                    brandId = key.brandId,
                    isAuthenticated = isAuthenticated,
                    onBack = { navigator.goBack() },
                    onOpenProduct = { nextId -> navigator.navigate(ProductDetail(nextId)) },
                  )
                }
              }
              entry<IdeaBoards> {
                IdeaBoardsScreen(
                  isAuthenticated = isAuthenticated,
                  onBack = { navigator.goBack() },
                  onOpenProduct = { nextId -> navigator.navigate(ProductDetail(nextId)) },
                  onOpenAllSaved = {
                    requestedCategoryId = null
                    requestedBrandId = null
                    requestedSavedOnly = true
                    catalogFilterNonce++
                    navigator.navigate(Catalog)
                  },
                )
              }
              entry<RfqDetail> { key ->
                if (isAuthenticated) {
                  RfqDetailScreen(
                    rfqId = key.rfqId,
                    onBack = { navigator.goBack() },
                  )
                } else {
                  LoginScreen(onLoginSuccess = onLoginSuccess)
                }
              }
              entry<OrderDetail> { key ->
                if (isAuthenticated) {
                  OrderDetailScreen(
                    orderId = key.orderId,
                    onBack = { navigator.goBack() },
                  )
                } else {
                  LoginScreen(onLoginSuccess = onLoginSuccess)
                }
              }
            }

            NavDisplay(
              entries = navigationState.toDecoratedEntries(entryProvider),
              onBack = { navigator.goBack() },
              transitionSpec = {
                val isTabSwitch = initialState.key in TOP_LEVEL_KEYS && targetState.key in TOP_LEVEL_KEYS
                if (isTabSwitch) {
                  fadeIn(tween(90)) togetherWith fadeOut(tween(60))
                } else {
                  (slideInHorizontally(pushSlideSpec) { it / 8 } + fadeIn(pushFadeSpec)) togetherWith
                    (slideOutHorizontally(pushSlideSpec) { -it / 10 } + fadeOut(popFadeSpec))
                }
              },
              popTransitionSpec = {
                val isTabSwitch = initialState.key in TOP_LEVEL_KEYS && targetState.key in TOP_LEVEL_KEYS
                if (isTabSwitch) {
                  fadeIn(tween(90)) togetherWith fadeOut(tween(60))
                } else {
                  (slideInHorizontally(popSlideSpec) { -it / 10 } + fadeIn(pushFadeSpec)) togetherWith
                    (slideOutHorizontally(popSlideSpec) { it / 8 } + fadeOut(popFadeSpec))
                }
              },
              predictivePopTransitionSpec = {
                (slideInHorizontally(popSlideSpec) { -it / 10 } + fadeIn(pushFadeSpec)) togetherWith
                  (slideOutHorizontally(popSlideSpec) { it / 8 } + fadeOut(popFadeSpec))
              },
            )
          }
        }
      }
    }
  }
}
