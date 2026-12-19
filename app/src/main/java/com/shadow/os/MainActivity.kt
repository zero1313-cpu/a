package com.shadow.os

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.shadow.os.designsystem.ShadowTheme
import com.shadow.os.feature.apps.AppsScreen
import com.shadow.os.feature.automations.AutomationsScreen
import com.shadow.os.feature.chat.ChatScreen
import com.shadow.os.feature.clipboard.ClipboardScreen
import com.shadow.os.feature.dashboard.DashboardScreen
import com.shadow.os.feature.files.FilesScreen
import com.shadow.os.feature.memory.MemoryScreen
import com.shadow.os.feature.modelmanager.ModelManagerScreen
import com.shadow.os.feature.notifications.NotificationAssistantScreen
import com.shadow.os.feature.onboarding.OnboardingScreen
import com.shadow.os.feature.privacy.PrivacyScreen
import com.shadow.os.feature.reminders.RemindersScreen
import com.shadow.os.feature.settings.SettingsScreen
import com.shadow.os.feature.voice.VoiceScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val open = intent?.getStringExtra("open")
        setContent { ShadowAppRoot(startTab = open) }
    }
}

sealed class Dest(val route: String, val label: String, val icon: ImageVector) {
    data object Dashboard : Dest("dashboard", "Home", Icons.Filled.Home)
    data object Chat : Dest("chat", "Chat", Icons.Filled.ChatBubble)
    data object Voice : Dest("voice", "Voice", Icons.Filled.Mic)
    data object Automations : Dest("automations", "Auto", Icons.Filled.AutoAwesome)
    data object Settings : Dest("settings", "Settings", Icons.Filled.Settings)
}

private val bottomDests = listOf(Dest.Dashboard, Dest.Chat, Dest.Voice, Dest.Automations, Dest.Settings)

@Composable
fun ShadowAppRoot(startTab: String? = null) {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as ShadowApp
    val onboardingDone by app.container.settings.onboardingDone.collectAsState(initial = false)
    val nav = rememberNavController()
    val start = when {
        !onboardingDone -> "onboarding"
        startTab == "reminders" -> "reminders"
        else -> "main"
    }

    ShadowTheme {
        NavHost(navController = nav, startDestination = start) {
            composable("onboarding") {
                OnboardingScreen(onDone = {
                    nav.navigate("main") { popUpTo("onboarding") { inclusive = true } }
                })
            }
            composable("main") { MainScaffold(app = app, rootNav = nav) }
            composable("reminders") { RemindersScreen(onBack = { nav.popBackStack() }) }
            composable("memory") { MemoryScreen(onBack = { nav.popBackStack() }) }
            composable("files") { FilesScreen(onBack = { nav.popBackStack() }) }
            composable("clipboard") { ClipboardScreen(onBack = { nav.popBackStack() }) }
            composable("models") { ModelManagerScreen(onBack = { nav.popBackStack() }) }
            composable("privacy") { PrivacyScreen(onBack = { nav.popBackStack() }) }
            composable("apps") { AppsScreen(onBack = { nav.popBackStack() }) }
            composable("notifications") { NotificationAssistantScreen(onBack = { nav.popBackStack() }) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScaffold(app: ShadowApp, rootNav: androidx.navigation.NavHostController) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                bottomDests.forEach { dest ->
                    val selected = currentRoute == dest.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            nav.navigate(dest.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                        label = { Text(dest.label) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(navController = nav, startDestination = Dest.Dashboard.route, modifier = Modifier.padding(padding)) {
            composable(Dest.Dashboard.route) {
                DashboardScreen(
                    onOpenReminders = { rootNav.navigate("reminders") },
                    onOpenMemory = { rootNav.navigate("memory") },
                    onOpenFiles = { rootNav.navigate("files") },
                    onOpenModels = { rootNav.navigate("models") },
                    onOpenPrivacy = { rootNav.navigate("privacy") },
                    onOpenApps = { rootNav.navigate("apps") },
                    onOpenClipboard = { rootNav.navigate("clipboard") },
                    onOpenChat = { nav.navigate(Dest.Chat.route) }
                )
            }
            composable(Dest.Chat.route) { ChatScreen() }
            composable(Dest.Voice.route) { VoiceScreen() }
            composable(Dest.Automations.route) { AutomationsScreen() }
            composable(Dest.Settings.route) { SettingsScreen(onOpenModels = { rootNav.navigate("models") }, onOpenPrivacy = { rootNav.navigate("privacy") }, onOpenNotifications = { rootNav.navigate("notifications") }) }
        }
    }
}
