package com.shadow.os.feature.memory

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shadow.os.ShadowApp
import com.shadow.os.domain.model.MemoryItem
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoryScreen(onBack: () -> Unit) {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as ShadowApp
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    val items by (if (query.isBlank()) app.container.memories.observeAll() else app.container.memories.search(query)).collectAsState(initial = emptyList())
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }

    Scaffold(topBar = {
        TopAppBar(title = { Text("Memory & Notes") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back") } })
    }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Save a memory (local, user-approved)", fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("What should SHADOW remember?") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                if (content.isBlank()) return@Button
                                scope.launch {
                                    app.container.memories.upsert(MemoryItem(title = title.ifBlank { content.take(30) }, content = content.trim(), isUserApproved = true))
                                    app.container.audit.log("MEMORY", "save", "Memory saved: ${title.ifBlank { content.take(30) }}")
                                    title = ""; content = ""
                                }
                            }) { Text("Save") }
                            OutlinedButton(onClick = { scope.launch { app.container.memories.clear() } }) { Text("Clear all") }
                        }
                    }
                }
            }
            item { OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Search memories") }, modifier = Modifier.fillMaxWidth()) }
            if (items.isEmpty()) item { Text("No memories found.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(items, key = { it.id }) { m ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(m.title, fontWeight = FontWeight.Medium)
                            Text(m.content, style = MaterialTheme.typography.bodySmall)
                            Text(m.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { scope.launch { app.container.memories.delete(m.id) } }) { Icon(Icons.Filled.Delete, "Delete") }
                    }
                }
            }
        }
    }
}
