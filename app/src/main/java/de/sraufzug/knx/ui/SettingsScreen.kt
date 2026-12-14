package de.sraufzug.knx.ui

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import de.sraufzug.knx.AppViewModel
import de.sraufzug.knx.data.AppConfig
import de.sraufzug.knx.knx.ConnectionState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: AppViewModel, config: AppConfig, connection: ConnectionState, onBack: () -> Unit) {
    val context = LocalContext.current
    var host by remember { mutableStateOf(config.host) }
    var portText by remember { mutableStateOf(config.port.toString()) }
    var natMode by remember { mutableStateOf(config.natMode) }
    var showImport by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf(false) }
    val port = portText.toIntOrNull()?.takeIf { it in 1..65535 }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Einstellungen") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Heading("KNX-IP-Schnittstelle")
            OutlinedTextField(
                value = host,
                onValueChange = { host = it.trim() },
                label = { Text("IP-Adresse, z. B. 192.168.178.50") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = portText,
                onValueChange = { portText = it.filter(Char::isDigit).take(5) },
                label = { Text("Port (Standard 3671)") },
                singleLine = true,
                isError = port == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("NAT-Modus")
                    Text(
                        "Einschalten, wenn die Verbindung über VPN nicht klappt",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = natMode, onCheckedChange = { natMode = it })
            }
            Button(
                enabled = host.isNotBlank() && port != null,
                onClick = { vm.updateConnection(host, port ?: 3671, natMode) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Speichern & verbinden") }

            val statusText = when (connection) {
                is ConnectionState.Connected -> "Verbunden – Tunnel-Adresse ${connection.individualAddress}"
                ConnectionState.Connecting -> "Verbinde …"
                is ConnectionState.Failed -> "Fehler: ${connection.message}"
                ConnectionState.Disconnected -> "Getrennt"
            }
            Text(statusText, color = MaterialTheme.colorScheme.onSurfaceVariant)

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Heading("Konfiguration sichern")
            Text(
                "Räume, Geräte und Gruppenadressen als Text exportieren (z. B. per Mail an dich selbst) " +
                    "oder auf einem anderen Handy wieder importieren.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "KNX Zuhause Konfiguration")
                            putExtra(Intent.EXTRA_TEXT, vm.exportJson())
                        }
                        context.startActivity(Intent.createChooser(send, "Konfiguration exportieren"))
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("Exportieren") }
                OutlinedButton(onClick = { showImport = true }, modifier = Modifier.weight(1f)) { Text("Importieren") }
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Heading("Von unterwegs steuern")
            Text(
                "Die App spricht direkt mit der Schnittstelle in deinem Heimnetz. Von unterwegs geht das über ein " +
                    "VPN zu deinem Router (z. B. FritzBox-VPN oder WireGuard). Den Port 3671 bitte nicht " +
                    "ins Internet freigeben.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Heading("Hinweis zu KNX Secure")
            Text(
                "Die App nutzt normales Tunneling ohne Secure. In der ETS muss beim MDT SCN-IP000.03 " +
                    "„Secure Tunneling“ ausgeschaltet sein. Data Secure auf den Gruppenadressen wird nicht unterstützt.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (showImport) {
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImport = false },
            title = { Text("Konfiguration importieren") },
            text = {
                Column {
                    Text("Exportierten Text hier einfügen. Die aktuelle Konfiguration wird ersetzt.")
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it; importError = false },
                        isError = importError,
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (importError) Text("Text konnte nicht gelesen werden", color = OfflineRed)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (vm.importJson(text)) {
                        showImport = false
                        onBack()
                    } else {
                        importError = true
                    }
                }) { Text("Importieren") }
            },
            dismissButton = { TextButton(onClick = { showImport = false }) { Text("Abbrechen") } },
        )
    }
}

@Composable
private fun Heading(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = Amber)
}
