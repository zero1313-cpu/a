package com.shadow.os.feature.modelmanager

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shadow.os.ShadowApp
import com.shadow.os.domain.model.ModelInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelManagerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as ShadowApp
    val scope = rememberCoroutineScope()
    val models by app.container.models.observeAll().collectAsState(initial = emptyList())
    val active by app.container.models.observeActive().collectAsState(initial = null)
    val engineState by app.container.llmEngine.state.collectAsState()
    var status by remember { mutableStateOf("No model bundled. Import a GGUF model file you trust.") }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            status = "Importing model..."
            val result = withContext(Dispatchers.IO) { importModel(context, uri) }
            result.onSuccess { model ->
                app.container.models.upsert(model, active = false)
                app.container.audit.log("MODEL", "import", "Imported ${model.name}")
                status = "Imported ${model.name}. ${model.compatibilityNote}"
            }.onFailure { status = "Import failed: ${it.message}" }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("AI Model Manager") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back") } }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Local model", fontWeight = FontWeight.SemiBold)
                        Text("Active: ${active?.name ?: "None (rule-based fallback active)"}")
                        Text("Engine: ${engineState.backend}", style = MaterialTheme.typography.bodySmall)
                        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { importLauncher.launch(arrayOf("*/*")) }) { Text("Import GGUF") }
                            OutlinedButton(onClick = { scope.launch { app.container.llmEngine.unload(); status = "Model unloaded." } }) { Text("Unload") }
                        }
                    }
                }
            }
            item { Text("Imported models", fontWeight = FontWeight.SemiBold) }
            if (models.isEmpty()) item { Text("No models imported. The app still works for reminders/notes/files/automations.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(models, key = { it.id }) { m ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(m.name, fontWeight = FontWeight.Medium)
                        Text("Format: ${m.format} • Size: ${formatSize(m.sizeBytes)} • Est. RAM: ${m.estimatedRamMb} MB")
                        Text(m.compatibilityNote, style = MaterialTheme.typography.bodySmall, color = if (m.compatible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                scope.launch {
                                    app.container.models.setActive(m.id)
                                    val r = app.container.llmEngine.loadModel(m, threads = 4, contextLength = 2048)
                                    status = r.fold({ "Model activated: ${m.name}" }, { "Load failed: ${it.message}" })
                                    app.container.audit.log("MODEL", "load", status, r.isSuccess)
                                }
                            }, enabled = m.compatible) { Text(if (active?.id == m.id) "Active" else "Load") }
                            OutlinedButton(onClick = {
                                scope.launch {
                                    withContext(Dispatchers.IO) { runCatching { File(m.path).takeIf { it.exists() && it.parentFile?.name == "models" }?.delete() } }
                                    app.container.models.delete(m.id)
                                    if (active?.id == m.id) app.container.llmEngine.unload()
                                    status = "Deleted ${m.name}"
                                }
                            }) { Icon(Icons.Filled.Delete, null); Spacer(Modifier.width(4.dp)); Text("Delete") }
                        }
                    }
                }
            }
            item {
                Text("Compatibility note: GGUF files vary by architecture/quantization. This app validates format/size and provides a safe fallback. For real token generation, bundle a llama.cpp JNI backend matching your ABI.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun importModel(context: android.content.Context, uri: Uri): Result<ModelInfo> = runCatching {
    val cr = context.contentResolver
    val name = cr.query(uri, null, null, null, null)?.use { c ->
        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (c.moveToFirst() && idx >= 0) c.getString(idx) else "model.gguf"
    } ?: "model.gguf"
    val size = cr.query(uri, null, null, null, null)?.use { c ->
        val idx = c.getColumnIndex(OpenableColumns.SIZE)
        if (c.moveToFirst() && idx >= 0) c.getLong(idx) else -1L
    } ?: -1L
    val modelsDir = File(context.filesDir, "models").apply { mkdirs() }
    val dest = File(modelsDir, name.replace(Regex("[^A-Za-z0-9._-]"), "_"))
    cr.openInputStream(uri)?.use { input -> FileOutputStream(dest).use { out -> input.copyTo(out) } } ?: error("Cannot open selected file")
    val finalSize = if (size > 0) size else dest.length()
    val isGguf = name.lowercase().endsWith(".gguf")
    val estimatedRam = (finalSize / (1024 * 1024) * 1.4).toLong() + 512
    val compatible = isGguf
    val note = when {
        !isGguf -> "Not a .gguf file. Import blocked for inference; choose a GGUF model."
        estimatedRam > 4096 -> "Large model (~${estimatedRam}MB RAM est.). May be unstable on low-RAM devices."
        else -> "GGUF format detected. RAM estimate ~${estimatedRam}MB. Real inference needs a compatible llama.cpp JNI backend."
    }
    ModelInfo(name = name, path = dest.absolutePath, sizeBytes = finalSize, format = if (isGguf) "GGUF" else "UNKNOWN", compatible = compatible, compatibilityNote = note, estimatedRamMb = estimatedRam)
}

private fun formatSize(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb < 1024) "%.1f MB".format(mb) else "%.2f GB".format(mb / 1024.0)
}
