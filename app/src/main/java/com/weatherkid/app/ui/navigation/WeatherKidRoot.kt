package com.weatherkid.app.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.weatherkid.app.ui.MainViewModel
import com.weatherkid.app.ui.child.ChildEditScreen
import com.weatherkid.app.ui.onboarding.OnboardingScreen
import com.weatherkid.app.ui.outfit.OutfitScreen
import com.weatherkid.app.ui.profile.NotificationsScreen
import com.weatherkid.app.ui.profile.PremiumScreen
import com.weatherkid.app.ui.profile.ProfileScreen
import com.weatherkid.app.ui.theme.Wk
import com.weatherkid.app.ui.today.TodayScreen
import com.weatherkid.app.ui.tomorrow.TomorrowScreen
import com.weatherkid.app.ui.wardrobe.ItemDetailScreen
import com.weatherkid.app.ui.wardrobe.ItemEditScreen
import com.weatherkid.app.ui.wardrobe.WardrobeScreen
import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable object OnboardingRoute
@Serializable object TodayRoute
@Serializable object WardrobeRoute
@Serializable object TomorrowRoute
@Serializable object ProfileRoute
@Serializable data class OutfitRoute(val epochDay: Long, val checklist: Boolean = false)
@Serializable data class ItemRoute(val id: Long)
@Serializable data class ItemEditRoute(val id: Long = 0L, val category: String? = null)
@Serializable data class ChildRoute(val id: Long = 0L)
@Serializable object PremiumRoute
@Serializable object NotificationsRoute

enum class Tab(val title: String, val icon: ImageVector, val route: Any) {
    TODAY("Сегодня", Icons.Rounded.WbSunny, TodayRoute),
    WARDROBE("Гардероб", Icons.Rounded.Checkroom, WardrobeRoute),
    TOMORROW("Завтра", Icons.Rounded.Bedtime, TomorrowRoute),
    PROFILE("Профиль", Icons.Rounded.Person, ProfileRoute),
}

/** Глобальный Snackbar: «Вещь отмечена как в стирке — Отменить». */
val LocalSnackbar = staticCompositionLocalOf { SnackbarHostState() }

@Composable
fun WeatherKidRoot(main: MainViewModel) {
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val settings by main.settings.collectAsStateWithLifecycle()
    val entry by nav.currentBackStackEntryAsState()
    val destination = entry?.destination
    val currentTab = Tab.entries.firstOrNull { tab -> destination?.hasRoute(tab.route::class) == true }
    var todayRequest by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        main.deepLinks.collect { dest ->
            if (!settings.onboarded) return@collect
            when (dest) {
                "tomorrow" -> nav.selectTab(Tab.TOMORROW)
                "outfit" -> nav.navigate(OutfitRoute(LocalDate.now().toEpochDay()))
                "feedback" -> {
                    nav.selectTab(Tab.TODAY); todayRequest = "feedback"
                }
                else -> nav.selectTab(Tab.TODAY)
            }
        }
    }

    CompositionLocalProvider(LocalSnackbar provides snackbar) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Wk.colors.paper),
        ) {
            NavHost(
                navController = nav,
                startDestination = if (settings.onboarded) TodayRoute else OnboardingRoute,
                enterTransition = { fadeIn() + slideInHorizontally { it / 6 } },
                exitTransition = { fadeOut() },
                popEnterTransition = { fadeIn() },
                popExitTransition = { fadeOut() + slideOutHorizontally { it / 6 } },
            ) {
                composable<OnboardingRoute> {
                    OnboardingScreen(onDone = {
                        nav.navigate(TodayRoute) { popUpTo(OnboardingRoute) { inclusive = true } }
                    })
                }
                composable<TodayRoute>(enterTransition = { fadeIn() }, exitTransition = { fadeOut() }) {
                    TodayScreen(
                        request = todayRequest,
                        onRequestHandled = { todayRequest = null },
                        onOpenOutfit = { date, checklist -> nav.navigate(OutfitRoute(date.toEpochDay(), checklist)) },
                        onAddItem = { nav.navigate(ItemEditRoute()) },
                        onAddChild = { nav.navigate(ChildRoute()) },
                        onPremium = { nav.navigate(PremiumRoute) },
                        onNotifications = { nav.navigate(NotificationsRoute) },
                    )
                }
                composable<WardrobeRoute>(enterTransition = { fadeIn() }, exitTransition = { fadeOut() }) {
                    WardrobeScreen(
                        onOpenItem = { nav.navigate(ItemRoute(it)) },
                        onAddItem = { nav.navigate(ItemEditRoute()) },
                        onPremium = { nav.navigate(PremiumRoute) },
                    )
                }
                composable<TomorrowRoute>(enterTransition = { fadeIn() }, exitTransition = { fadeOut() }) {
                    TomorrowScreen(onOpenOutfit = { nav.navigate(OutfitRoute(it.toEpochDay())) })
                }
                composable<ProfileRoute>(enterTransition = { fadeIn() }, exitTransition = { fadeOut() }) {
                    ProfileScreen(
                        onOpenChild = { nav.navigate(ChildRoute(it)) },
                        onAddChild = { nav.navigate(ChildRoute()) },
                        onPremium = { nav.navigate(PremiumRoute) },
                        onNotifications = { nav.navigate(NotificationsRoute) },
                    )
                }
                composable<OutfitRoute> { back ->
                    val route = back.toRoute<OutfitRoute>()
                    OutfitScreen(
                        date = LocalDate.ofEpochDay(route.epochDay),
                        startInChecklist = route.checklist,
                        onBack = { nav.popBackStack() },
                        onOpenItem = { nav.navigate(ItemRoute(it)) },
                        onAddItem = { category -> nav.navigate(ItemEditRoute(category = category)) },
                    )
                }
                composable<ItemRoute> { back ->
                    ItemDetailScreen(
                        id = back.toRoute<ItemRoute>().id,
                        onBack = { nav.popBackStack() },
                        onEdit = { nav.navigate(ItemEditRoute(it)) },
                    )
                }
                composable<ItemEditRoute>(
                    enterTransition = { slideInVertically { it / 4 } + fadeIn() },
                    popExitTransition = { slideOutVertically { it / 4 } + fadeOut() },
                ) { back ->
                    val route = back.toRoute<ItemEditRoute>()
                    ItemEditScreen(id = route.id, presetCategory = route.category, onDone = { nav.popBackStack() }, onPremium = { nav.navigate(PremiumRoute) })
                }
                composable<ChildRoute> { back ->
                    ChildEditScreen(id = back.toRoute<ChildRoute>().id, onDone = { nav.popBackStack() }, onPremium = { nav.navigate(PremiumRoute) })
                }
                composable<PremiumRoute>(
                    enterTransition = { slideInVertically { it / 3 } + fadeIn() },
                    popExitTransition = { slideOutVertically { it / 3 } + fadeOut() },
                ) {
                    PremiumScreen(onBack = { nav.popBackStack() })
                }
                composable<NotificationsRoute> {
                    NotificationsScreen(onBack = { nav.popBackStack() })
                }
            }

            AnimatedVisibility(
                visible = currentTab != null,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                FloatingNavBar(current = currentTab ?: Tab.TODAY, onSelect = { nav.selectTab(it) })
            }

            SnackbarHost(
                snackbar,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (currentTab != null) 92.dp else 88.dp),
            ) { data ->
                WkSnackbar(data.visuals.message, data.visuals.actionLabel, onAction = { data.performAction() })
            }
        }
    }
}

private fun NavHostController.selectTab(tab: Tab) {
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun FloatingNavBar(current: Tab, onSelect: (Tab) -> Unit) {
    val c = Wk.colors
    Row(
        Modifier
            .navigationBarsPadding()
            .padding(start = 18.dp, end = 18.dp, bottom = 10.dp)
            .fillMaxWidth()
            .height(68.dp)
            .shadow(24.dp, RoundedCornerShape(26.dp), ambientColor = Color(0x551E1C33), spotColor = Color(0x661E1C33))
            .clip(RoundedCornerShape(26.dp))
            .background(c.nav)
            .padding(7.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Tab.entries.forEach { tab ->
            val selected = tab == current
            val weight by animateFloatAsState(if (selected) 1.75f else 1f, spring(dampingRatio = 0.8f, stiffness = 500f), label = "tab")
            Row(
                Modifier
                    .weight(weight)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (selected) c.onNav else Color.Transparent)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(tab) },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(tab.icon, tab.title, tint = if (selected) c.nav else c.onNav.copy(alpha = 0.62f), modifier = Modifier.size(23.dp))
                AnimatedVisibility(selected) {
                    Row {
                        Spacer(Modifier.width(7.dp))
                        Text(tab.title, style = MaterialTheme.typography.labelMedium, color = c.nav, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun WkSnackbar(message: String, action: String?, onAction: () -> Unit) {
    val c = Wk.colors
    Row(
        Modifier
            .padding(horizontal = 18.dp)
            .fillMaxWidth()
            .shadow(16.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.inverseSurface)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.CheckCircle, null, tint = c.mint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.inverseOnSurface, modifier = Modifier.weight(1f))
        if (action != null) {
            Text(
                action,
                style = MaterialTheme.typography.labelLarge,
                color = c.sun,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}
