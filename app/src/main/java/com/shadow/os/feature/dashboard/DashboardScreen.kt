package com.shadow.os.feature.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shadow.os.ShadowApp
import com.shadow.os.core.system.DeviceStatus
import java.text.DateFormat
import java.util.Date

@Composable
fun DashboardScreen(
    onOpenReminders: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenFiles: () -> Unit,
    onOpenModels: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenClipboard: () -> Unit,
    onOpenChat: () -> Unit,
) {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as ShadowApp
    val reminders by app.container.reminders.observeActive().collectAsState(initial = emptyList())
    val memories by app.container.memories.observeAll().collectAsState(initial = emptyList())
    val automations by app.container.automations.observeAll().collectAsState(initial = emptyList())
    val model by app.container.models.observeActive().collectAsState(initial = null)
    val name by app.container.settings.userName.collectAsState(initial = "")
    val status = remember { DeviceStatus(app).getStatus() }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("SHADOW OS", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(if (name.isBlank()) "Offline personal assistant" else "Hello, $name — your offline assistant", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("System status", fontWeight = FontWeight.SemiBold)
                    Text(status, style = MaterialTheme.typography.bodyMedium)
                    Text("AI model: ${model?.name ?: "None loaded (fallback mode active)"}", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard("Reminders", reminders.size.toString(), Modifier.weight(1f), onOpenReminders)
                StatCard("Memories", memories.size.toString(), Modifier.weight(1f), onOpenMemory)
                StatCard("Automations", automations.count { it.enabled }.toString(), Modifier.weight(1f)) {}
            }
        }
        item {
            Text("Quick actions", fontWeight = FontWeight.SemiBold)
        }
        item {
            QuickActions(
                onOpenChat = onOpenChat,
                onOpenReminders = onOpenReminders,
                onOpenFiles = onOpenFiles,
                onOpenApps = onOpenApps,
                onOpenModels = onOpenModels,
                onOpenClipboard = onOpenClipboard,
                onOpenPrivacy = onOpenPrivacy
            )
        }
        item { Text("Upcoming reminders", fontWeight = FontWeight.SemiBold) }
        if (reminders.isEmpty()) {
            item { Text("No active reminders. Create one from Chat or Reminders.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(reminders.take(5).size) { i ->
                val r = reminders[i]
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(r.title, fontWeight = FontWeight.Medium)
                        Text(DateFormat.getDateTimeInstance().format(Date(r.dueAt)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, modifier: Modifier, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(title, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun QuickActions(
    onOpenChat: () -> Unit, onOpenReminders: () -> Unit, onOpenFiles: () -> Unit,
    onOpenApps: () -> Unit, onOpenModels: () -> Unit, onOpenClipboard: () -> Unit, onOpenPrivacy: () -> Unit
) {
    val items = listOf(
        Triple("Chat", Icons.Filled.ChatBubble, onOpenChat),
        Triple("Reminders", Icons.Filled.Alarm, onOpenReminders),
        Triple("Files", Icons.Filled.Folder, onOpenFiles),
        Triple("Apps", Icons.Filled.Apps, onOpenApps),
        Triple("Models", Icons.Filled.Memory, onOpenModels),
        Triple("Clipboard", Icons.Filled.ContentPaste, onOpenClipboard),
        Triple("Privacy", Icons.Filled.Shield, onOpenPrivacy),
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { (label, icon, action) ->
                    OutlinedCard(onClick = action, modifier = Modifier.weight(1f)) {
                        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(4.dp))
                            Text(label, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
