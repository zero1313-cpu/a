package com.shadow.os.feature.apps

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shadow.os.ShadowApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppsScreen(onBack: () -> Unit) {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as ShadowApp
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var apps by remember { mutableStateOf(listOf<com.shadow.os.domain.model.AppEntry>()) }
    var status by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { app.container.appLauncher.listLaunchableApps() }
    }

    val filtered = remember(query, apps) { if (query.isBlank()) apps else apps.filter { it.label.contains(query, true) || it.packageName.contains(query, true) } }

    Scaffold(topBar = { TopAppBar(title = { Text("App Control Center") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back") } }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Text("Launch installed apps via Android intents. No internal UI control.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(query, { query = it }, label = { Text("Search apps") }, modifier = Modifier.fillMaxWidth())
                if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            items(filtered, key = { it.packageName }) { a ->
                Card(
                    onClick = {
                        scope.launch {
                            val r = withContext(Dispatchers.IO) { app.container.appLauncher.launchPackage(a.packageName, a.label) }
                            status = r.message
                            app.container.audit.log("APP", "launch", "${a.label}: ${r.message}", r.ok)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(a.label, fontWeight = FontWeight.Medium)
                        Text(a.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
