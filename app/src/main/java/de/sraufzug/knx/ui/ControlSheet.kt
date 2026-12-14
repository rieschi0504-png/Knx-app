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
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Panel) {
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
        Button(
            onClick = onOn,
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Amber, contentColor = Night),
            modifier = Modifier.weight(1f).height(56.dp),
        ) { Text("Ein", style = MaterialTheme.typography.titleMedium) }
        OutlinedButton(
            onClick = onOff,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, PanelBorder),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextBright),
            modifier = Modifier.weight(1f).height(56.dp),
        ) { Text("Aus", style = MaterialTheme.typography.titleMedium) }
    }
}

@Composable
private fun BigButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, Cyan.copy(alpha = 0.45f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Cyan),
        modifier = modifier.height(76.dp),
    ) {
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
        Text("IST-TEMPERATUR", color = Muted, style = MaterialTheme.typography.labelMedium, letterSpacing = 1.5.sp)
        Text(
            actual?.let { "${Dpt.oneDecimal(it)} °C" } ?: "– °C",
            fontSize = 48.sp,
            fontFamily = Grotesk,
            fontWeight = FontWeight.SemiBold,
        )
        if (device.gaOf(GaKey.SETPOINT) != null) {
            Spacer(Modifier.height(16.dp))
            Text("SOLLWERT", color = Muted, style = MaterialTheme.typography.labelMedium, letterSpacing = 1.5.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                val base = target ?: 21.0
                OutlinedIconButton(
                    onClick = { vm.setSetpoint(device, base - 0.5) },
                    border = BorderStroke(1.dp, Cyan.copy(alpha = 0.5f)),
                    colors = IconButtonDefaults.outlinedIconButtonColors(contentColor = Cyan),
                    modifier = Modifier.size(56.dp),
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = "Kälter")
                }
                Text(
                    target?.let { "${Dpt.oneDecimal(it)} °C" } ?: "– °C",
                    fontSize = 36.sp,
                    fontFamily = Grotesk,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                OutlinedIconButton(
                    onClick = { vm.setSetpoint(device, base + 0.5) },
                    border = BorderStroke(1.dp, Cyan.copy(alpha = 0.5f)),
                    colors = IconButtonDefaults.outlinedIconButtonColors(contentColor = Cyan),
                    modifier = Modifier.size(56.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Wärmer")
                }
            }
        }
    }
}
