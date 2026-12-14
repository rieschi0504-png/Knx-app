package de.sraufzug.knx.ui

import androidx.compose.foundation.layout.*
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
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(device.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text(device.statusText(values), color = MaterialTheme.colorScheme.onSurfaceVariant)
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
        Button(onClick = onOn, modifier = Modifier.weight(1f).height(56.dp)) { Text("Ein") }
        FilledTonalButton(onClick = onOff, modifier = Modifier.weight(1f).height(56.dp)) { Text("Aus") }
    }
}

@Composable
private fun BigButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    FilledTonalButton(onClick = onClick, modifier = modifier.height(72.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null)
            Text(label)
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
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text("Ist-Temperatur", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            actual?.let { "${Dpt.oneDecimal(it)} °C" } ?: "– °C",
            fontSize = 44.sp,
            fontWeight = FontWeight.Light,
        )
        if (device.gaOf(GaKey.SETPOINT) != null) {
            Spacer(Modifier.height(16.dp))
            Text("Sollwert", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                val base = target ?: 21.0
                FilledTonalIconButton(onClick = { vm.setSetpoint(device, base - 0.5) }, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Filled.Remove, contentDescription = "Kälter")
                }
                Text(
                    target?.let { "${Dpt.oneDecimal(it)} °C" } ?: "– °C",
                    fontSize = 28.sp,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                FilledTonalIconButton(onClick = { vm.setSetpoint(device, base + 0.5) }, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Filled.Add, contentDescription = "Wärmer")
                }
            }
        }
    }
}
