package com.vx7.callguard.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.vx7.callguard.feature.about.AboutScreen
import com.vx7.callguard.feature.analytics.AnalyticsScreen
import com.vx7.callguard.feature.conference.ConferenceDetailScreen
import com.vx7.callguard.feature.dashboard.DashboardScreen
import com.vx7.callguard.feature.diagnostics.*
import com.vx7.callguard.feature.history.HistoryScreen
import com.vx7.callguard.feature.history.TimelineScreen
import com.vx7.callguard.feature.monitoring.LiveScreen
import com.vx7.callguard.feature.notifications.NotificationsScreen
import com.vx7.callguard.feature.onboarding.OnboardingScreen
import com.vx7.callguard.feature.onboarding.PermissionSetupScreen
import com.vx7.callguard.feature.participants.ParticipantsScreen
import com.vx7.callguard.feature.privacy.PrivacyScreen
import com.vx7.callguard.feature.settings.SettingsScreen
import com.vx7.callguard.feature.settings.SettingsViewModel

object Routes {
    const val ONBOARDING = "onboarding"
    const val PERMISSIONS = "permissions"
    const val DASHBOARD = "dashboard"
    const val LIVE = "live"
    const val PARTICIPANTS = "participants"
    const val HISTORY = "history"
    const val NOTIFICATIONS = "notifications"
    const val ANALYTICS = "analytics"
    const val SIM = "sim"
    const val COMPATIBILITY = "compatibility"
    const val DIAGNOSTICS = "diagnostics"
    const val PRIVACY = "privacy"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val CONFERENCE = "conference/{sessionId}"
    const val TIMELINE = "timeline/{sessionId}"
    fun conference(id: Long) = "conference/$id"
    fun timeline(id: Long) = "timeline/$id"
}

private val tabs = listOf(
    Triple(Routes.DASHBOARD, "Dashboard", Icons.Outlined.Dashboard),
    Triple(Routes.HISTORY, "History", Icons.Outlined.History),
    Triple(Routes.ANALYTICS, "Analytics", Icons.Outlined.BarChart),
    Triple(Routes.SETTINGS, "Settings", Icons.Outlined.Settings)
)

@Composable
fun CallGuardNavHost(startOnboarding: Boolean, requestedSession: Long?, onSessionOpened: () -> Unit) {
    val nav = rememberNavController()
    val settings: SettingsViewModel = hiltViewModel()
    val current = nav.currentBackStackEntryAsState().value?.destination?.route
    val open: (String) -> Unit = { nav.navigate(it) { launchSingleTop = true } }
    val back: () -> Unit = { nav.popBackStack() }
    val finishSetup: () -> Unit = {
        settings.update { it.copy(onboardingDone = true) }
        nav.navigate(Routes.DASHBOARD) { popUpTo(nav.graph.id) { inclusive = true } }
    }
    val sessionArg = listOf(navArgument("sessionId") { type = NavType.LongType })

    Scaffold(
        bottomBar = {
            if (tabs.any { it.first == current }) {
                NavigationBar {
                    tabs.forEach { (route, label, icon) ->
                        NavigationBarItem(
                            selected = current == route,
                            onClick = {
                                nav.navigate(route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(icon, null) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(nav, if (startOnboarding) Routes.ONBOARDING else Routes.DASHBOARD, Modifier.padding(bottom = padding.calculateBottomPadding())) {
            composable(Routes.ONBOARDING) { OnboardingScreen { nav.navigate(Routes.PERMISSIONS) } }
            composable(Routes.PERMISSIONS) { PermissionSetupScreen(finishSetup, back) }
            composable(Routes.DASHBOARD) { DashboardScreen(open) }
            composable(Routes.LIVE) { LiveScreen(back) }
            composable(Routes.PARTICIPANTS) { ParticipantsScreen(back) }
            composable(Routes.HISTORY) { HistoryScreen({ open(Routes.conference(it)) }) }
            composable(Routes.NOTIFICATIONS) { NotificationsScreen(back, { open(Routes.conference(it)) }) }
            composable(Routes.ANALYTICS) { AnalyticsScreen(open) }
            composable(Routes.SIM) { SimScreen(back) }
            composable(Routes.COMPATIBILITY) { CompatibilityScreen(back) }
            composable(Routes.DIAGNOSTICS) { DiagnosticsScreen(back, { open(Routes.PERMISSIONS) }) }
            composable(Routes.PRIVACY) { PrivacyScreen(back) }
            composable(Routes.SETTINGS) { SettingsScreen(open) }
            composable(Routes.ABOUT) { AboutScreen(back) }
            composable(Routes.CONFERENCE, sessionArg) { entry ->
                val id = entry.arguments?.getLong("sessionId") ?: 0L
                ConferenceDetailScreen(back, { open(Routes.timeline(id)) })
            }
            composable(Routes.TIMELINE, sessionArg) { TimelineScreen(back) }
        }
        // Declared after NavHost so the graph exists before navigating from a notification.
        LaunchedEffect(requestedSession) {
            if (requestedSession != null) {
                nav.navigate(Routes.conference(requestedSession))
                onSessionOpened()
            }
        }
    }
}
