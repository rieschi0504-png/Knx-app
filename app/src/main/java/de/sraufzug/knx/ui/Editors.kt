package de.sraufzug.knx.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import de.sraufzug.knx.data.isValidGaInput
import de.sraufzug.knx.data.Device
import de.sraufzug.knx.data.DeviceType
import de.sraufzug.knx.data.fieldsFor
import de.sraufzug.knx.knx.GroupAddress

private val valueDpts = listOf(
    "1" to "Ein/Aus (DPT 1)",
    "5.001" to "Prozent (DPT 5.001)",
    "9" to "Messwert, z. B. Temperatur, Lux, Wind (DPT 9)",
)

@Composable
fun DeviceEditor(
    initial: Device,
    isNew: Boolean,
    onSave: (Device) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    allowedTypes: List<DeviceType> = DeviceType.entries,
    title: String? = null,
) {
    var name by remember { mutableStateOf(initial.name) }
    var type by remember { mutableStateOf(initial.type) }
    val ga = remember { mutableStateMapOf<String, String>().apply { putAll(initial.ga) } }
    var sceneText by remember { mutableStateOf(initial.sceneNumber.toString()) }
    var valueDpt by remember { mutableStateOf(initial.valueDpt) }
    var unit by remember { mutableStateOf(initial.unit) }
    var confirmDelete by remember { mutableStateOf(false) }

    val fields = fieldsFor(type)
    val gaValid = fields.all { f ->
        val v = ga[f.key].orEmpty()
        if (v.isBlank()) !f.required else isValidGaInput(f.key, v)
    }
    val sceneNumber = sceneText.toIntOrNull()
    val sceneValid = type != DeviceType.SCENE || (sceneNumber != null && sceneNumber in 1..64)
    val canSave = name.isNotBlank() && gaValid && sceneValid

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .imePadding(),
            ) {
                Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Abbrechen") }
                    Text(
                        title ?: if (isNew) "Neues Gerät" else "Gerät bearbeiten",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        enabled = canSave,
                        onClick = {
                            val keys = fields.map { it.key }.toSet()
                            onSave(
                                initial.copy(
                                    name = name.trim(),
                                    type = type,
                                    ga = ga.filter { it.key in keys && it.value.isNotBlank() }.mapValues { it.value.trim() },
                                    sceneNumber = sceneNumber ?: 1,
                                    valueDpt = valueDpt,
                                    unit = unit.trim(),
                                ),
                            )
                        },
                    ) { Text("Speichern") }
                }
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name, z. B. Deckenlicht") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (allowedTypes.size > 1) {
                        SectionTitle("Art")
                        allowedTypes.forEach { t ->
                            RadioRow(selected = t == type, label = t.label) { type = t }
                        }
                    }

                    SectionTitle("Gruppenadressen")
                    Text(
                        "Format wie in der ETS, z. B. 1/2/3",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    fields.forEach { f ->
                        val v = ga[f.key].orEmpty()
                        val error = v.isNotBlank() && !isValidGaInput(f.key, v)
                        OutlinedTextField(
                            value = v,
                            onValueChange = { ga[f.key] = it },
                            label = { Text(f.label + if (f.required) " *" else "") },
                            singleLine = true,
                            isError = error,
                            supportingText = { if (error) Text("Ungültige Gruppenadresse") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    if (type == DeviceType.SCENE) {
                        OutlinedTextField(
                            value = sceneText,
                            onValueChange = { sceneText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Szenennummer (1–64)") },
                            singleLine = true,
                            isError = !sceneValid,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    if (type == DeviceType.VALUE) {
                        SectionTitle("Datentyp")
                        valueDpts.forEach { (dpt, label) ->
                            RadioRow(selected = valueDpt == dpt, label = label) { valueDpt = dpt }
                        }
                        if (valueDpt == "9") {
                            OutlinedTextField(
                                value = unit,
                                onValueChange = { unit = it.take(8) },
                                label = { Text("Einheit, z. B. °C, lx, m/s") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    if (!isNew) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { confirmDelete = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = OfflineRed),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Gerät löschen")
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Gerät löschen?") },
            text = { Text("„${initial.name}“ wird aus der App entfernt.") },
            confirmButton = { TextButton(onClick = onDelete) { Text("Löschen", color = OfflineRed) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Abbrechen") } },
        )
    }
}

@Composable
fun RoomDialog(
    initialName: String,
    isNew: Boolean,
    onSave: (String) -> Unit,
    onDelete: () -> Unit,
    onMove: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var confirmDelete by remember { mutableStateOf(false) }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Raum löschen?") },
            text = { Text("„$initialName“ und alle Geräte darin werden entfernt.") },
            confirmButton = { TextButton(onClick = onDelete) { Text("Löschen", color = OfflineRed) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Abbrechen") } },
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "Neuer Raum" else "Raum bearbeiten") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                )
                if (!isNew) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Reihenfolge", modifier = Modifier.weight(1f))
                        IconButton(onClick = { onMove(-1) }) {
                            Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "Nach links")
                        }
                        IconButton(onClick = { onMove(1) }) {
                            Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "Nach rechts")
                        }
                    }
                    TextButton(onClick = { confirmDelete = true }) {
                        Text("Raum löschen", color = OfflineRed)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onSave(name) }) { Text("Speichern") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } },
    )
}

@Composable
fun TileDialog(
    title: String,
    defaultTitle: String,
    deviceCount: Int,
    onSave: (String) -> Unit,
    onMove: (Int) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(title) }
    var confirmDelete by remember { mutableStateOf(false) }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Kachel löschen?") },
            text = {
                Text(
                    if (deviceCount > 0) "Die Kachel „$title“ und ihre $deviceCount Geräte werden gelöscht."
                    else "Die Kachel „$title“ wird entfernt. Über „+“ kannst du sie wieder hinzufügen.",
                )
            },
            confirmButton = { TextButton(onClick = onDelete) { Text("Löschen", color = OfflineRed) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Abbrechen") } },
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kachel bearbeiten") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name, Standard: $defaultTitle") },
                    singleLine = true,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Reihenfolge", modifier = Modifier.weight(1f))
                    IconButton(onClick = { onMove(-1) }) {
                        Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "Nach links")
                    }
                    IconButton(onClick = { onMove(1) }) {
                        Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "Nach rechts")
                    }
                }
                TextButton(onClick = { confirmDelete = true }) {
                    Text("Kachel löschen", color = OfflineRed)
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onSave(name) }) { Text("Speichern") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } },
    )
}

@Composable
fun AddTileDialog(options: List<Category>, onAdd: (Category) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kachel hinzufügen") },
        text = {
            Column {
                options.forEach { c ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectable(selected = false, onClick = { onAdd(c) }, role = Role.Button)
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(c.icon, contentDescription = null, tint = Amber)
                        Spacer(Modifier.width(16.dp))
                        Text(c.title)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } },
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = Amber,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun RadioRow(selected: Boolean, label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(8.dp))
        Text(label)
    }
}
