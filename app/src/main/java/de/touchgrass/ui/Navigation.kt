package de.touchgrass.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import de.touchgrass.AppContainer
import de.touchgrass.ui.achievements.AchievementsScreen
import de.touchgrass.ui.achievements.AchievementsViewModel
import de.touchgrass.ui.activities.ActivityDetailScreen
import de.touchgrass.ui.activities.ActivityDetailViewModel
import de.touchgrass.ui.activities.HistoryPanel
import de.touchgrass.ui.activities.HistoryViewModel
import de.touchgrass.ui.components.PullUpPanel
import de.touchgrass.ui.friends.FriendsScreen
import de.touchgrass.ui.friends.FriendsViewModel
import de.touchgrass.ui.map.MapScreen
import de.touchgrass.ui.map.MapViewModel
import de.touchgrass.ui.profile.PasswordScreen
import de.touchgrass.ui.profile.ProfileScreen
import de.touchgrass.ui.profile.ProfileViewModel
import de.touchgrass.ui.profile.SettingsScreen
import de.touchgrass.ui.profile.SettingsViewModel
import de.touchgrass.ui.profile.WeeklyGoalScreen
import de.touchgrass.ui.profile.WeightScreen
import de.touchgrass.ui.record.RecordScreen
import de.touchgrass.ui.record.RecordViewModel
import de.touchgrass.ui.record.TimerScreen
import de.touchgrass.ui.record.TimerTabLabel
import de.touchgrass.ui.record.TimerViewModel
import de.touchgrass.ui.stats.StatsScreen
import de.touchgrass.ui.stats.StatsViewModel
import de.touchgrass.ui.status.ServerStatusCard
import kotlinx.serialization.Serializable

@Serializable object MapRoute
@Serializable object RecordGraph
@Serializable object TimerRoute
@Serializable data class RecordFormRoute(val fromTimer: Boolean)
@Serializable object AchievementsRoute
@Serializable object ProfileGraph
@Serializable object ProfileRoute
@Serializable object FriendsRoute
@Serializable object SettingsGraph
@Serializable object SettingsRoute
@Serializable object WeeklyGoalRoute
@Serializable object WeightRoute
@Serializable object PasswordRoute
@Serializable object StatsRoute
@Serializable data class ActivityDetailRoute(val id: Long)

private data class Tab<T : Any>(val route: T, val emoji: String, val label: String)

private val tabs = listOf(
    Tab(MapRoute, "🗺️", "Karte"),
    Tab(RecordGraph, "➕", "Aktivität"),
    Tab(AchievementsRoute, "🏆", "Erfolge"),
    Tab(ProfileGraph, "👤", "Profil"),
)

// Beim Wechsel zeichnet NavHost einige Frames lang beide Screens übereinander. Ohne eigenen Hintergrund scheint dabei der untere durch.
internal inline fun <reified T : Any> NavGraphBuilder.screen(noinline content: @Composable (NavBackStackEntry) -> Unit) {
    composable<T> { entry ->
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { content(entry) }
    }
}

// Übersicht und Unterseiten teilen sich ein ViewModel am Eintrag des Graphen: Die Übersicht zeigt gespeicherte Werte ohne neues Laden.
@Composable
private fun settingsViewModel(navController: NavController, container: AppContainer, entry: NavBackStackEntry): SettingsViewModel {
    val graphEntry = remember(entry) { navController.getBackStackEntry<SettingsGraph>() }
    return viewModel(graphEntry) { SettingsViewModel(container.api, container.session) }
}

@Composable
fun TouchGrassNavigation(container: AppContainer, openTimer: Boolean = false, onTimerOpened: () -> Unit = {}) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    // Liegt hier und nicht im Timer, damit ein Tipp auf einen Tab oder die Benachrichtigung immer den Timer ohne Verlauf zeigt.
    var historyOpen by rememberSaveable { mutableStateOf(false) }
    // Ein Tipp auf die Benachrichtigung wirkt wie ein Tipp auf „➕ Aktivität“ und nimmt dort alles über dem Timer vom Stapel.
    LaunchedEffect(openTimer) {
        if (openTimer) {
            historyOpen = false
            navController.navigate(RecordGraph) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
            navController.popBackStack<TimerRoute>(inclusive = false)
            onTimerOpened()
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentDestination?.hierarchy?.any { it.hasRoute(tab.route::class) } == true,
                        onClick = {
                            historyOpen = false
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Text(tab.emoji) },
                        label = {
                            if (tab.route == RecordGraph) TimerTabLabel(container.timerStore, tab.label) else Text(tab.label)
                        },
                    )
                }
            }
        },
    ) { innerPadding ->
        // Ohne eigene Übergänge blendet Navigation Compose 0,7 Sekunden über, dann liegen beide Screens halb durchsichtig übereinander.
        NavHost(
            navController = navController,
            startDestination = MapRoute,
            modifier = Modifier.padding(innerPadding),
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
        ) {
            screen<MapRoute> {
                MapScreen(viewModel = viewModel { MapViewModel(container.api) })
            }
            navigation<RecordGraph>(startDestination = TimerRoute) {
                screen<TimerRoute> {
                    PullUpPanel(
                        open = historyOpen,
                        onOpenChange = { historyOpen = it },
                        openLabel = "Verlauf öffnen",
                        closeLabel = "Verlauf schließen",
                        panel = {
                            HistoryPanel(
                                viewModel = viewModel { HistoryViewModel(container.api) },
                                onOpen = { id -> navController.navigate(ActivityDetailRoute(id)) },
                            )
                        },
                    ) {
                        TimerScreen(
                            viewModel = viewModel { TimerViewModel(container.api, container.timerStore, container.trackStore, container.recorder) },
                            onOpenForm = { navController.navigate(RecordFormRoute(fromTimer = true)) },
                            onRecordManually = { navController.navigate(RecordFormRoute(fromTimer = false)) },
                        )
                    }
                }
                screen<ActivityDetailRoute> { entry ->
                    val id = entry.toRoute<ActivityDetailRoute>().id
                    ActivityDetailScreen(
                        viewModel = viewModel { ActivityDetailViewModel(container.api, id, container.photoPreparer, container.pendingPhotos) },
                        onBack = { navController.popBackStack() },
                    )
                }
                screen<RecordFormRoute> { entry ->
                    val fromTimer = entry.toRoute<RecordFormRoute>().fromTimer
                    RecordScreen(
                        viewModel = viewModel {
                            RecordViewModel(
                                container.api,
                                container.timerStore,
                                fromTimer,
                                container.photoPreparer,
                                container.pendingPhotos,
                                container.trackStore,
                                createSavedStateHandle(),
                            )
                        },
                        onBack = { navController.popBackStack() },
                    )
                }
            }
            screen<AchievementsRoute> {
                AchievementsScreen(viewModel = viewModel { AchievementsViewModel(container.api) })
            }
            navigation<ProfileGraph>(startDestination = ProfileRoute) {
                screen<ProfileRoute> {
                    ProfileScreen(
                        viewModel = viewModel { ProfileViewModel(container.api) },
                        onOpenFriends = { navController.navigate(FriendsRoute) },
                        onOpenStats = { navController.navigate(StatsRoute) },
                        onOpenSettings = { navController.navigate(SettingsGraph) },
                        extra = { ServerStatusCard(container.api) },
                    )
                }
                screen<FriendsRoute> {
                    FriendsScreen(
                        viewModel = viewModel { FriendsViewModel(container.api) },
                        onBack = { navController.popBackStack() },
                    )
                }
                screen<StatsRoute> {
                    StatsScreen(
                        viewModel = viewModel { StatsViewModel(container.api) },
                        onBack = { navController.popBackStack() },
                    )
                }
                navigation<SettingsGraph>(startDestination = SettingsRoute) {
                    screen<SettingsRoute> { entry ->
                        SettingsScreen(
                            viewModel = settingsViewModel(navController, container, entry),
                            onBack = { navController.popBackStack() },
                            onOpenGoal = { navController.navigate(WeeklyGoalRoute) },
                            onOpenWeight = { navController.navigate(WeightRoute) },
                            onOpenPassword = { navController.navigate(PasswordRoute) },
                        )
                    }
                    screen<WeeklyGoalRoute> { entry ->
                        WeeklyGoalScreen(
                            viewModel = settingsViewModel(navController, container, entry),
                            onBack = { navController.popBackStack() },
                        )
                    }
                    screen<WeightRoute> { entry ->
                        WeightScreen(
                            viewModel = settingsViewModel(navController, container, entry),
                            onBack = { navController.popBackStack() },
                        )
                    }
                    screen<PasswordRoute> { entry ->
                        PasswordScreen(
                            viewModel = settingsViewModel(navController, container, entry),
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            }
        }
    }
}
