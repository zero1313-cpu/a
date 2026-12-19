package com.shadow.os.feature.clipboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shadow.os.ShadowApp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClipboardScreen(onBack: () -> Unit) {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as ShadowApp
    val scope = rememberCoroutineScope()
    val items by app.container.clipboard.observeAll().collectAsState(initial = emptyList())
    val consent by app.container.settings.clipboardConsent.collectAsState(initial = false)
    val clipboard = LocalClipboardManager.current
    var manual by remember { mutableStateOf("") }

    Scaffold(topBar = { TopAppBar(title = { Text("Smart Clipboard") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back") } }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Clipboard history (user-controlled)", fontWeight = FontWeight.SemiBold)
                        Text("SHADOW OS does not secretly monitor clipboard in background. You choose what to save.", style = MaterialTheme.typography.bodySmall)
                        Row { Checkbox(checked = consent, onCheckedChange = { v -> scope.launch { app.container.settings.setClipboardConsent(v) } }); Text("I allow local clipboard history storage") }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                val text = clipboard.getText()?.text.orEmpty()
                                if (text.isNotBlank() && consent) scope.launch { app.container.clipboard.add(text) }
                            }, enabled = consent) { Icon(Icons.Filled.ContentPaste, null); Spacer(Modifier.width(4.dp)); Text("Save current clipboard") }
                            OutlinedButton(onClick = { scope.launch { app.container.clipboard.clear() } }) { Text("Clear") }
                        }
                        OutlinedTextField(manual, { manual = it }, label = { Text("Or paste/type text to save") }, modifier = Modifier.fillMaxWidth())
                        Button(onClick = { if (manual.isNotBlank() && consent) scope.launch { app.container.clipboard.add(manual.trim()); manual = "" } }, enabled = consent && manual.isNotBlank()) { Text("Save text") }
                    }
                }
            }
            if (items.isEmpty()) item { Text("No clipboard history yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(items, key = { it.id }) { e ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(e.content.take(200), style = MaterialTheme.typography.bodyMedium)
                            Text(e.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { scope.launch { app.container.clipboard.delete(e.id) } }) { Icon(Icons.Filled.Delete, "Delete") }
                    }
                }
            }
        }
    }
}
