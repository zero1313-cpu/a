package com.shadow.os.feature.reminders

import android.app.DatePickerDialog
import android.app.TimePickerDialog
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
import com.shadow.os.core.automation.ReminderScheduler
import com.shadow.os.domain.model.ReminderItem
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as ShadowApp
    val scope = rememberCoroutineScope()
    val reminders by app.container.reminders.observeAll().collectAsState(initial = emptyList())
    var title by remember { mutableStateOf("") }
    var selectedTime by remember { mutableStateOf<Long?>(null) }
    val context = LocalContext.current

    fun pickDateTime() {
        val cal = Calendar.getInstance()
        DatePickerDialog(context, { _, y, m, d ->
            TimePickerDialog(context, { _, h, min ->
                val c = Calendar.getInstance()
                c.set(y, m, d, h, min, 0)
                selectedTime = c.timeInMillis
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show()
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    Scaffold(topBar = { TopAppBar(title = { Text("Reminders") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back") } }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Create reminder", fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("What to remind") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { pickDateTime() }) { Text(if (selectedTime == null) "Pick date & time" else DateFormat.getDateTimeInstance().format(Date(selectedTime!!))) }
                        }
                        Button(onClick = {
                            val due = selectedTime ?: return@Button
                            if (title.isBlank()) return@Button
                            scope.launch {
                                val id = app.container.reminders.upsert(ReminderItem(title = title.trim(), dueAt = due))
                                ReminderScheduler(context).schedule(id, due, title.trim())
                                app.container.audit.log("REMINDER", "create", "Created reminder $id")
                                title = ""; selectedTime = null
                            }
                        }, enabled = title.isNotBlank() && selectedTime != null) { Text("Save reminder") }
                    }
                }
            }
            item { Text("Your reminders", fontWeight = FontWeight.SemiBold) }
            if (reminders.isEmpty()) item { Text("No reminders yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(reminders, key = { it.id }) { r ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(r.title, fontWeight = FontWeight.Medium)
                            Text(DateFormat.getDateTimeInstance().format(Date(r.dueAt)), style = MaterialTheme.typography.bodySmall)
                            if (r.completed) Text("Completed", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                        }
                        Row {
                            Checkbox(checked = r.completed, onCheckedChange = { checked -> scope.launch { app.container.reminders.setCompleted(r.id, checked) } })
                            IconButton(onClick = { scope.launch { ReminderScheduler(context).cancel(r.id); app.container.reminders.delete(r.id) } }) { Icon(Icons.Filled.Delete, "Delete") }
                        }
                    }
                }
            }
        }
    }
}
