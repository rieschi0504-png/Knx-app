package de.sraufzug.knx.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.sraufzug.knx.AppViewModel
import de.sraufzug.knx.data.Device
import de.sraufzug.knx.data.DeviceType
import de.sraufzug.knx.data.GaKey
import de.sraufzug.knx.knx.Dpt
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ControlSheet(device: Device, values: Values, vm: AppViewModel, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color(0xFF0F1626), contentColor = TextBright) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column {
                Text(device.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    device.statusText(values),
                    color = if (device.isActive(values)) Amber else Muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            when (device.type) {
                DeviceType.SWITCH -> OnOffButtons(onOn = { vm.switch(device, true) }, onOff = { vm.switch(device, false) })
                DeviceType.DIMMER -> {
                    OnOffButtons(onOn = { vm.switch(device, true) }, onOff = { vm.switch(device, false) })
                    PercentSlider(
                        label = "Helligkeit",
                        current = device.level(values),
                        onSet = { vm.setLevel(device, it) },
                    )
                }
                DeviceType.BLIND -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        BigButton("Auf", Icons.Filled.KeyboardArrowUp, Modifier.weight(1f)) { vm.blindMove(device, down = false) }
                        if (device.gaOf(GaKey.STOP) != null) {
                            BigButton("Stopp", Icons.Filled.Stop, Modifier.weight(1f)) { vm.blindStop(device) }
                        }
                        BigButton("Ab", Icons.Filled.KeyboardArrowDown, Modifier.weight(1f)) { vm.blindMove(device, down = true) }
                    }
                    if (device.gaOf(GaKey.VALUE) != null) {
                        PercentSlider(
                            label = "Position (0 % = offen, 100 % = zu)",
                            current = device.level(values),
                            onSet = { vm.setLevel(device, it) },
                        )
                    }
                }
                DeviceType.THERMOSTAT -> ThermostatControl(device, values, vm)
                DeviceType.SCENE -> Button(onClick = { vm.triggerScene(device) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Szene ${device.sceneNumber} abrufen")
                }
                DeviceType.VALUE -> Unit
            }
        }
    }
}

@Composable
private fun OnOffButtons(onOn: () -> Unit, onOff: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        Key3D(onClick = onOn, style = KeyStyle.AMBER, height = 56.dp, corner = 18.dp, modifier = Modifier.weight(1f)) {
            Text("Ein", style = MaterialTheme.typography.titleMedium, color = KeyStyle.AMBER.text)
        }
        Key3D(onClick = onOff, style = KeyStyle.DARK, height = 56.dp, corner = 18.dp, modifier = Modifier.weight(1f)) {
            Text("Aus", style = MaterialTheme.typography.titleMedium, color = KeyStyle.DARK.text)
        }
    }
}

@Composable
private fun BigButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Key3D(onClick = onClick, style = KeyStyle.DARK, height = 72.dp, corner = 20.dp, modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = Cyan)
            Text(label, color = KeyStyle.DARK.text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun PercentSlider(label: String, current: Float?, onSet: (Float) -> Unit) {
    var dragging by remember { mutableStateOf<Float?>(null) }
    val shown = dragging ?: current ?: 0f
    Column {
        Row {
            Text(label, modifier = Modifier.weight(1f))
            Text("${shown.roundToInt()} %", fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = shown,
            onValueChange = { dragging = it },
            onValueChangeFinished = {
                dragging?.let(onSet)
                dragging = null
            },
            valueRange = 0f..100f,
        )
    }
}

@Composable
private fun ThermostatControl(device: Device, values: Values, vm: AppViewModel) {
    val actual = device.actualTemp(values)
    val target = device.setpoint(values)
    val canSet = device.gaOf(GaKey.SETPOINT) != null
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Dial3D(setpoint = target, modifier = Modifier.size(170.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    target?.let { "${Dpt.oneDecimal(it)}°" } ?: "–",
                    fontSize = 30.sp,
                    fontFamily = Grotesk,
                    fontWeight = FontWeight.SemiBold,
                )
                Text("Soll", color = Muted, style = MaterialTheme.typography.labelSmall)
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column {
                Text("IST-TEMPERATUR", color = Muted, style = MaterialTheme.typography.labelSmall, letterSpacing = 1.5.sp)
                Text(
                    actual?.let { "${Dpt.oneDecimal(it)} °C" } ?: "– °C",
                    fontSize = 30.sp,
                    fontFamily = Grotesk,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            if (canSet) {
                val base = target ?: 21.0
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Key3D(onClick = { vm.setSetpoint(device, base - 0.5) }, style = KeyStyle.DARK, height = 48.dp, modifier = Modifier.width(60.dp), contentDescription = "Kälter") {
                        Icon(Icons.Filled.Remove, contentDescription = "Kälter", tint = Cyan)
                    }
                    Key3D(onClick = { vm.setSetpoint(device, base + 0.5) }, style = KeyStyle.CYAN, height = 48.dp, modifier = Modifier.width(60.dp), contentDescription = "Wärmer") {
                        Icon(Icons.Filled.Add, contentDescription = "Wärmer", tint = KeyStyle.CYAN.text)
                    }
                }
            }
        }
    }
}
