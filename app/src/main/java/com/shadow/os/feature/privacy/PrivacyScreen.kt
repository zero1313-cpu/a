package com.shadow.os.feature.privacy

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shadow.os.ShadowApp
import com.google.gson.GsonBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as ShadowApp
    val scope = rememberCoroutineScope()
    val logs by app.container.audit.observeRecent(100).collectAsState(initial = emptyList())
    val memories by app.container.memories.observeAll().collectAsState(initial = emptyList())
    val reminders by app.container.reminders.observeAll().collectAsState(initial = emptyList())
    var status by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            status = "Exporting..."
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val payload = mapOf(
                        "exportedAt" to System.currentTimeMillis(),
                        "memories" to app.container.memories.getAllOnce(),
                        "reminders" to app.container.reminders.getActiveOnce(),
                        "auditCount" to app.container.audit.getAllOnce().size
                    )
                    val json = GsonBuilder().setPrettyPrinting().create().toJson(payload)
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) } ?: error("Cannot open output")
                }.isSuccess
            }
            status = if (ok) "Exported local backup JSON." else "Export failed."
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("Privacy Center") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back") } }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Your data stays on this device", fontWeight = FontWeight.SemiBold)
                        Text("• No cloud AI / no remote DB / no tracking")
                        Text("• Memories stored only when you save them")
                        Text("• Clipboard history saved only when you tap save (and consent is on)")
                        Text("• Audit log stored locally for transparency")
                        Text("Stored now: ${memories.size} memories, ${reminders.size} reminders, ${logs.size} recent audit entries.")
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { exportLauncher.launch("shadow-os-backup.json") }) { Text("Export JSON") }
                    OutlinedButton(onClick = { scope.launch { app.container.audit.clear(); status = "Audit log cleared." } }) { Text("Clear audit log") }
                }
                if (status.isNotBlank()) Text(status, color = MaterialTheme.colorScheme.primary)
            }
            item { Text("Local audit log", fontWeight = FontWeight.SemiBold) }
            if (logs.isEmpty()) item { Text("No audit entries yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(logs, key = { it.id }) { log ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp)) {
                        Text("${log.category} • ${log.action}", fontWeight = FontWeight.Medium)
                        Text(log.detail, style = MaterialTheme.typography.bodySmall)
                        Text(DateFormat.getDateTimeInstance().format(Date(log.timestamp)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
