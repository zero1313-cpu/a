package com.shadow.os.feature.automations

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shadow.os.ShadowApp
import com.shadow.os.core.automation.AutomationEngine
import com.shadow.os.domain.model.AutomationRule
import kotlinx.coroutines.launch

@Composable
fun AutomationsScreen() {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as ShadowApp
    val scope = rememberCoroutineScope()
    val rules by app.container.automations.observeAll().collectAsState(initial = emptyList())
    var name by remember { mutableStateOf("") }
    var triggerType by remember { mutableStateOf("BATTERY_BELOW") }
    var triggerValue by remember { mutableStateOf("20") }
    var actionValue by remember { mutableStateOf("Battery is low. Consider enabling battery saver.") }
    var runResult by remember { mutableStateOf("") }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Automations", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Local rule engine. Only supported Android actions are executed.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Create rule", fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(name, { name = it }, label = { Text("Rule name") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("BATTERY_BELOW", "CHARGING", "TIME").forEach { t ->
                            FilterChip(selected = triggerType == t, onClick = { triggerType = t }, label = { Text(t.replace('_', ' ').lowercase().replaceFirstChar { c -> c.uppercase() }) })
                        }
                    }
                    OutlinedTextField(triggerValue, { triggerValue = it }, label = { Text(if (triggerType == "TIME") "Time (e.g. 22:00 or 7:30pm)" else "Value (e.g. 20)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(actionValue, { actionValue = it }, label = { Text("Notification message") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            scope.launch {
                                app.container.automations.upsert(AutomationRule(name = name.ifBlank { "$triggerType rule" }, triggerType = triggerType, triggerValue = triggerValue, actionType = "NOTIFY", actionValue = actionValue))
                                app.container.audit.log("AUTOMATION", "create", "Created rule $name")
                                name = ""
                            }
                        }) { Text("Save rule") }
                        OutlinedButton(onClick = {
                            scope.launch {
                                val fired = AutomationEngine(app, app.container.automations, app.container.audit).evaluateNow()
                                runResult = if (fired.isEmpty()) "No rules triggered right now." else "Triggered: ${fired.joinToString()}"
                            }
                        }) { Icon(Icons.Filled.PlayArrow, null); Spacer(Modifier.width(4.dp)); Text("Run check") }
                    }
                    if (runResult.isNotBlank()) Text(runResult, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        item { Text("Rules", fontWeight = FontWeight.SemiBold) }
        if (rules.isEmpty()) item { Text("No automations yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(rules, key = { it.id }) { rule ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(rule.name, fontWeight = FontWeight.Medium)
                        Text("When: ${rule.triggerType} ${rule.triggerValue}", style = MaterialTheme.typography.bodySmall)
                        Text("Do: ${rule.actionType} - ${rule.actionValue.take(60)}", style = MaterialTheme.typography.bodySmall)
                        Text(if (rule.enabled) "Enabled" else "Paused", color = if (rule.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                    Switch(checked = rule.enabled, onCheckedChange = { checked -> scope.launch { app.container.automations.upsert(rule.copy(enabled = checked)) } })
                    IconButton(onClick = { scope.launch { app.container.automations.delete(rule.id) } }) { Icon(Icons.Filled.Delete, "Delete") }
                }
            }
        }
    }
}
