package de.sraufzug.knx.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.ViewHeadline
import androidx.compose.ui.graphics.vector.ImageVector
import de.sraufzug.knx.data.Device
import de.sraufzug.knx.data.DeviceType
import de.sraufzug.knx.data.GaKey
import de.sraufzug.knx.knx.Dpt
import kotlin.math.roundToInt

typealias Values = Map<Int, ByteArray>

/** Wert der ersten eingetragenen Adresse aus [keys] (Status hat Vorrang vor Schalten). */
private fun Device.read(values: Values, vararg keys: String): ByteArray? {
    for (k in keys) {
        val ga = gaOf(k) ?: continue
        return values[ga]
    }
    return null
}

fun Device.isOn(v: Values): Boolean? = Dpt.decodeBool(read(v, GaKey.SWITCH_STATUS, GaKey.SWITCH))

fun Device.level(v: Values): Float? = Dpt.decodePercent(read(v, GaKey.VALUE_STATUS, GaKey.VALUE))

fun Device.actualTemp(v: Values): Double? = Dpt.decodeFloat2(read(v, GaKey.ACTUAL))

fun Device.setpoint(v: Values): Double? = Dpt.decodeFloat2(read(v, GaKey.SETPOINT_STATUS, GaKey.SETPOINT))

fun Device.isActive(v: Values): Boolean = when (type) {
    DeviceType.SWITCH -> isOn(v) == true
    DeviceType.DIMMER -> isOn(v) ?: ((level(v) ?: 0f) > 0.5f)
    DeviceType.BLIND -> (level(v) ?: 0f) > 0.5f
    DeviceType.VALUE -> valueDpt == "1" && Dpt.decodeBool(read(v, GaKey.STATUS)) == true
    DeviceType.THERMOSTAT, DeviceType.SCENE -> false
}

fun Device.statusText(v: Values): String = when (type) {
    DeviceType.SWITCH -> when (isOn(v)) {
        true -> "Ein"
        false -> "Aus"
        null -> "–"
    }
    DeviceType.DIMMER -> {
        val l = level(v)
        val on = isOn(v) ?: (l != null && l > 0.5f)
        if (!on) "Aus" else if (l != null) "Ein · ${l.roundToInt()} %" else "Ein"
    }
    DeviceType.BLIND -> level(v)?.let { "Geschlossen ${it.roundToInt()} %" } ?: "Tippen zum Steuern"
    DeviceType.THERMOSTAT -> {
        val ist = actualTemp(v)?.let { "${Dpt.oneDecimal(it)} °C" } ?: "– °C"
        val soll = setpoint(v)?.let { " · Soll ${Dpt.oneDecimal(it)} °C" } ?: ""
        ist + soll
    }
    DeviceType.SCENE -> "Szene $sceneNumber"
    DeviceType.VALUE -> Dpt.format(read(v, GaKey.STATUS), valueDpt, unit)
}

fun iconFor(type: DeviceType): ImageVector = when (type) {
    DeviceType.SWITCH -> Icons.Filled.Lightbulb
    DeviceType.DIMMER -> Icons.Filled.Lightbulb
    DeviceType.BLIND -> Icons.Filled.ViewHeadline
    DeviceType.THERMOSTAT -> Icons.Filled.DeviceThermostat
    DeviceType.SCENE -> Icons.Filled.AutoAwesome
    DeviceType.VALUE -> Icons.Filled.Info
}
