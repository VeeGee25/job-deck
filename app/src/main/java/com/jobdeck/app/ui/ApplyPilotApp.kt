package com.jobdeck.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.jobdeck.app.R
import com.jobdeck.app.feature.agent.AiAgentRoute
import com.jobdeck.app.feature.history.GeneratedHistoryRoute
import com.jobdeck.app.feature.profile.ProfileRoute
import com.jobdeck.app.feature.quickcopy.QuickCopyRoute
import com.jobdeck.app.feature.resume.ResumeRoute
import com.jobdeck.app.ui.components.GLASS_PAGE_SCRIM_DARK
import com.jobdeck.app.ui.components.GLASS_PAGE_SCRIM_LIGHT
import com.jobdeck.app.ui.components.glassSurface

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

    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        Box(Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(R.drawable.liquid_glass_background),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier.fillMaxSize().background(
                    MaterialTheme.colorScheme.background.copy(
                        alpha = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) GLASS_PAGE_SCRIM_DARK else GLASS_PAGE_SCRIM_LIGHT,
                    )
                )
            )
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onBackground,
                bottomBar = {
                    NavigationBar(
                        modifier = Modifier.glassSurface(RectangleShape, intensity = 0.72f),
                        containerColor = Color.Transparent,
                        tonalElevation = 0.dp,
                    ) {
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
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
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
    }
}
