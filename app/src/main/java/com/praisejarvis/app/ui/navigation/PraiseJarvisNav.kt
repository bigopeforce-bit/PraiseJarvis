package com.praisejarvis.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.praisejarvis.app.ui.screens.AvatarScreen
import com.praisejarvis.app.ui.screens.DashboardScreen
import com.praisejarvis.app.ui.screens.SettingsScreen
import com.praisejarvis.app.ui.screens.TasksScreen
import com.praisejarvis.app.ui.screens.VoiceScreen
import com.praisejarvis.app.ui.theme.ArcCyan
import com.praisejarvis.app.ui.theme.ArcCyanDim
import com.praisejarvis.app.ui.theme.JarvisBlackRaised
import com.praisejarvis.app.ui.theme.TextMuted
import com.praisejarvis.app.ui.theme.TextPrimary

enum class PraiseDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    Dashboard("dashboard", "Dashboard", Icons.Filled.Home),
    Avatar("avatar", "Avatar", Icons.Filled.Memory),
    Voice("voice", "Voice", Icons.Filled.GraphicEq),
    Tasks("tasks", "Tasks", Icons.AutoMirrored.Filled.ListAlt),
    Settings("settings", "Settings", Icons.Filled.Settings)
}

@Composable
fun PraiseJarvisRoot() {
    val navController = rememberNavController()
    val destinations = PraiseDestination.entries

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        bottomBar = {
            NavigationBar(
                containerColor = JarvisBlackRaised,
                contentColor = TextPrimary
            ) {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                destinations.forEach { destination ->
                    val selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(destination.icon, contentDescription = destination.label) },
                        label = { Text(destination.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = ArcCyan,
                            selectedTextColor = ArcCyan,
                            indicatorColor = ArcCyanDim,
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = PraiseDestination.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(PraiseDestination.Dashboard.route) { DashboardScreen(onNavigate = { navController.navigate(it.route) }) }
            composable(PraiseDestination.Avatar.route) { AvatarScreen() }
            composable(PraiseDestination.Voice.route) { VoiceScreen() }
            composable(PraiseDestination.Tasks.route) { TasksScreen() }
            composable(PraiseDestination.Settings.route) { SettingsScreen() }
        }
    }
}
