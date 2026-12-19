package com.shadow.os.feature.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shadow.os.ShadowApp
import com.shadow.os.domain.model.ChatMessage
import kotlinx.coroutines.launch

@Composable
fun ChatScreen() {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as ShadowApp
    val scope = rememberCoroutineScope()
    val messages by app.container.conversations.observeAll().collectAsState(initial = emptyList())
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("SHADOW Chat", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Offline assistant • controlled tools", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = { scope.launch { app.container.conversations.clear() } }) { Text("Clear") }
        }
        LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (messages.isEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Try saying:", fontWeight = FontWeight.SemiBold)
                            Text("• Remind me tomorrow at 7 AM to study physics")
                            Text("• Find file physics notes")
                            Text("• Open settings")
                            Text("• Save memory: my exam is on Monday")
                            Text("• What's my device status?")
                        }
                    }
                }
            }
            items(messages) { msg -> MessageBubble(msg) }
        }
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Ask or command... (Hindi/English/Hinglish)") },
                maxLines = 4
            )
            Spacer(Modifier.width(8.dp))
            FilledIconButton(
                enabled = input.isNotBlank() && !busy,
                onClick = {
                    val text = input.trim()
                    input = ""
                    scope.launch {
                        busy = true
                        try { app.container.assistantEngine.handle(text) } finally { busy = false }
                    }
                }
            ) { Icon(Icons.Filled.Send, contentDescription = "Send") }
        }
    }
}

@Composable
private fun MessageBubble(msg: ChatMessage) {
    val isUser = msg.role == "user"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
            ),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(Modifier.padding(12.dp)) {
                Text(msg.content, color = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}
