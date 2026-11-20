package com.jobdeck.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.jobdeck.app.feature.quickcopy.QuickCopyRoute
import com.jobdeck.app.feature.profile.ProfileRoute
import com.jobdeck.app.feature.resume.ResumeRoute
import com.jobdeck.app.feature.agent.AiAgentRoute
import com.jobdeck.app.feature.history.GeneratedHistoryRoute

private enum class Destination(val route: String, val label: String, val icon: ImageVector) {
    Agent("agent", "AI Agent", Icons.Outlined.AutoAwesome),
    QuickCopy("quick_copy", "Links", Icons.Outlined.Link),
    Profile("profile", "Profile", Icons.Outlined.Person),
}

private const val RESUMES_ROUTE = "resumes"
private const val GENERATED_HISTORY_ROUTE = "generated_history"

@Composable
fun ApplyPilotApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                Destination.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = currentRoute == destination.route,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(destination.icon, destination.label) },
                        label = { Text(destination.label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Destination.Agent.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Destination.Agent.route) {
                AiAgentRoute(
                    onOpenHistory = { navController.navigate(GENERATED_HISTORY_ROUTE) },
                    onOpenProfile = { navController.navigate(Destination.Profile.route) },
                    onOpenLinks = { navController.navigate(Destination.QuickCopy.route) },
                )
            }
            composable(Destination.QuickCopy.route) { QuickCopyRoute() }
            composable(Destination.Profile.route) {
                ProfileRoute(onOpenResumes = { navController.navigate(RESUMES_ROUTE) })
            }
            composable(RESUMES_ROUTE) { ResumeRoute(onBack = navController::popBackStack) }
            composable(GENERATED_HISTORY_ROUTE) {
                GeneratedHistoryRoute(onBack = navController::popBackStack)
            }
        }
    }
}
