package com.shadow.os.feature.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shadow.os.ShadowApp
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as ShadowApp
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var step by remember { mutableIntStateOf(0) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        Text("SHADOW OS", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text("Your offline personal AI assistant.", style = MaterialTheme.typography.titleMedium)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Privacy-first. Offline-first.", fontWeight = FontWeight.SemiBold)
                Text("• No cloud AI, no accounts, no tracking")
                Text("• Your data stays on this device")
                Text("• AI actions run through controlled tools with permissions")
            }
        }

        if (step == 0) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Your name (optional)") }, modifier = Modifier.fillMaxWidth())
            Button(onClick = {
                scope.launch { app.container.settings.setUserName(name.trim()) }
                step = 1
            }, modifier = Modifier.fillMaxWidth()) { Text("Continue") }
        } else {
            Text("Permissions (optional, ask only when needed)", fontWeight = FontWeight.SemiBold)
            Text("You can grant these now or later. SHADOW OS works without them, but related features will be limited.")
            Button(onClick = {
                val perms = mutableListOf<String>()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) perms += Manifest.permission.POST_NOTIFICATIONS
                perms += Manifest.permission.RECORD_AUDIO
                if (perms.isNotEmpty()) permissionLauncher.launch(perms.toTypedArray())
            }, modifier = Modifier.fillMaxWidth()) { Text("Grant Microphone / Notifications") }
            OutlinedButton(onClick = {
                scope.launch {
                    app.container.audit.log("SYSTEM", "onboarding_complete", "Onboarding completed")
                    app.container.settings.setOnboardingDone(true)
                    onDone()
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Finish Setup") }
        }
        Spacer(Modifier.height(24.dp))
        Text("Tip: Import a local GGUF model in Model Manager for AI chat. Basic features work without it.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
