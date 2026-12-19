package com.shadow.os.feature.voice

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.shadow.os.ShadowApp
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun VoiceScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as ShadowApp
    val scope = rememberCoroutineScope()
    var listening by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Push-to-talk. Offline recognition depends on device support.") }
    var transcript by remember { mutableStateOf("") }
    var response by remember { mutableStateOf("") }
    val speechAvailable = remember { SpeechRecognizer.isRecognitionAvailable(context) }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    val voiceSpeed by app.container.settings.voiceSpeed.collectAsState(initial = 1.0f)
    val voicePitch by app.container.settings.voicePitch.collectAsState(initial = 1.0f)

    DisposableEffect(Unit) {
        val engine = TextToSpeech(context) { s ->
            status = if (s == TextToSpeech.SUCCESS) status else "TTS init failed on this device."
        }
        tts = engine
        onDispose { engine.stop(); engine.shutdown() }
    }

    val recognizer = remember {
        if (speechAvailable) SpeechRecognizer.createSpeechRecognizer(context) else null
    }
    DisposableEffect(recognizer) {
        onDispose { recognizer?.destroy() }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        status = if (granted) "Microphone permission granted. Tap mic to speak." else "Microphone permission denied."
    }

    fun speak(text: String) {
        val engine = tts ?: return
        engine.setSpeechRate(voiceSpeed)
        engine.setPitch(voicePitch)
        engine.language = Locale.getDefault()
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "shadow-tts")
    }

    fun startListening() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (!granted) { permLauncher.launch(Manifest.permission.RECORD_AUDIO); return }
        val sr = recognizer ?: run { status = "Speech recognition not available on this device."; return }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to SHADOW OS")
        }
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { status = "Listening..." }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { listening = false; status = "Processing..." }
            override fun onError(error: Int) { listening = false; status = "Speech error ($error). Try again or use text chat." }
            override fun onResults(results: Bundle?) {
                listening = false
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                transcript = text
                if (text.isNotBlank()) {
                    scope.launch {
                        val reply = app.container.assistantEngine.handle(text)
                        response = reply.text
                        speak(reply.text)
                        status = "Done."
                    }
                } else status = "No speech detected."
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val t = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (t.isNotBlank()) transcript = t
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        listening = true
        sr.startListening(intent)
    }

    Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Voice Assistant", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Push-to-talk mode. No continuous background listening.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Status", fontWeight = FontWeight.SemiBold)
                Text(status)
                Text("Speech recognizer: ${if (speechAvailable) "Available" else "Not available on device"}")
                Text("TTS: local Android TextToSpeech")
            }
        }
        FilledIconButton(onClick = {
            if (listening) { recognizer?.stopListening(); listening = false; status = "Stopped." } else startListening()
        }, modifier = Modifier.size(96.dp)) {
            Icon(if (listening) Icons.Filled.Stop else Icons.Filled.Mic, contentDescription = "Mic", modifier = Modifier.size(40.dp))
        }
        Text(if (listening) "Tap to stop" else "Tap to speak")
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("You said", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Text(transcript.ifBlank { "—" })
            }
        }
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("SHADOW response", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    IconButton(onClick = { if (response.isNotBlank()) speak(response) }) { Icon(Icons.Filled.VolumeUp, contentDescription = "Speak") }
                }
                Text(response.ifBlank { "—" })
            }
        }
        Text("Wake word is not enabled. Continuous listening is intentionally disabled for privacy and Android policy compliance.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
