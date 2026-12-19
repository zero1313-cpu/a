package com.shadow.os.feature.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shadow.os.ShadowApp
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(onOpenModels: () -> Unit, onOpenPrivacy: () -> Unit, onOpenNotifications: () -> Unit = {}) {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as ShadowApp
    val scope = rememberCoroutineScope()
    val userName by app.container.settings.userName.collectAsState(initial = "")
    val voiceSpeed by app.container.settings.voiceSpeed.collectAsState(initial = 1.0f)
    val voicePitch by app.container.settings.voicePitch.collectAsState(initial = 1.0f)
    val lightweight by app.container.settings.lightweightMode.collectAsState(initial = false)
    var name by remember(userName) { mutableStateOf(userName) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Settings", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Profile", fontWeight = FontWeight.SemiBold)
                OutlinedTextField(name, { name = it }, label = { Text("Your name") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = { scope.launch { app.container.settings.setUserName(name.trim()) } }) { Text("Save name") }
            }
        }

        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("AI & Models", fontWeight = FontWeight.SemiBold)
                Text("Local GGUF model import, compatibility check, load/unload.", style = MaterialTheme.typography.bodySmall)
                Button(onClick = onOpenModels) { Text("Open Model Manager") }
            }
        }

        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Voice", fontWeight = FontWeight.SemiBold)
                Text("Speech speed: ${"%.2f".format(voiceSpeed)}")
                Slider(value = voiceSpeed, onValueChange = { scope.launch { app.container.settings.setVoiceSpeed(it) } }, valueRange = 0.5f..1.5f)
                Text("Pitch: ${"%.2f".format(voicePitch)}")
                Slider(value = voicePitch, onValueChange = { scope.launch { app.container.settings.setVoicePitch(it) } }, valueRange = 0.5f..1.5f)
                Text("Uses device offline TTS voices when available. Push-to-talk mode only.", style = MaterialTheme.typography.bodySmall)
            }
        }

        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Performance", fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("Lightweight mode")
                        Text("Reduces background work and keeps responses simple.", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = lightweight, onCheckedChange = { v -> scope.launch { app.container.settings.setLightweightMode(v) } })
                }
            }
        }

        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Privacy & Security", fontWeight = FontWeight.SemiBold)
                Text("All data is local. No cloud. No tracking.", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onOpenPrivacy) { Text("Privacy Center") }
                    OutlinedButton(onClick = onOpenNotifications) { Text("Notification Access") }
                }
            }
        }

        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("About SHADOW OS", fontWeight = FontWeight.SemiBold)
                Text("Version 1.0.0")
                Text("Offline personal AI assistant for Android. Core features work without internet and without an AI model.")
                Text("Limitations: real GGUF inference requires a compatible llama.cpp JNI backend; speech quality depends on device on-device recognizer; Android restricts background clipboard and cross-app control.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
