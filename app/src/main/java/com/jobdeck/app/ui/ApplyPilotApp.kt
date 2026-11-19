package com.jobdeck.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.jobdeck.app.feature.quickcopy.QuickCopyRoute
import com.jobdeck.app.feature.profile.ProfileRoute
import com.jobdeck.app.feature.resume.ResumeRoute
import com.jobdeck.app.ui.components.PilotCard

private enum class Destination(val route: String, val label: String, val icon: ImageVector) {
    Home("home", "Home", Icons.Outlined.Home),
    Agent("agent", "AI Agent", Icons.Outlined.AutoAwesome),
    QuickCopy("quick_copy", "Quick Copy", Icons.Outlined.ContentCopy),
    Profile("profile", "Profile", Icons.Outlined.Person),
}

private const val RESUMES_ROUTE = "resumes"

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
            startDestination = Destination.Home.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Destination.Home.route) {
                HomeScreen(
                    onOpenQuickCopy = { navController.navigate(Destination.QuickCopy.route) },
                    onOpenResumes = { navController.navigate(RESUMES_ROUTE) },
                )
            }
            composable(Destination.Agent.route) { ComingSoonScreen() }
            composable(Destination.QuickCopy.route) { QuickCopyRoute() }
            composable(Destination.Profile.route) {
                ProfileRoute(onOpenResumes = { navController.navigate(RESUMES_ROUTE) })
            }
            composable(RESUMES_ROUTE) { ResumeRoute(onBack = navController::popBackStack) }
        }
    }
}

@Composable
private fun HomeScreen(onOpenQuickCopy: () -> Unit, onOpenResumes: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Text("Good day", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
        Text("Move your job search forward.", style = MaterialTheme.typography.headlineLarge)
        Text(
            "Your application workspace is ready.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
        )
        PilotCard(onClick = onOpenQuickCopy, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Icon(Icons.Outlined.ContentCopy, null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Quick Copy", style = MaterialTheme.typography.titleMedium)
                    Text("Keep application details one tap away", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        PilotCard(onClick = onOpenResumes, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(20.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Icon(Icons.Outlined.WorkOutline, null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text("Résumé library", style = MaterialTheme.typography.titleMedium)
                    Text("Import and manage versions locally", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        PilotCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(20.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Icon(Icons.Outlined.WorkOutline, null, tint = MaterialTheme.colorScheme.secondary)
                Column {
                    Text("Application agent", style = MaterialTheme.typography.titleMedium)
                    Text("Secure AI workflow planned for Phase 3", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ComingSoonScreen() {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Outlined.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(16.dp))
            Text("AI Agent", style = MaterialTheme.typography.headlineSmall)
            Text("Secure AI integration is planned for a later phase.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
