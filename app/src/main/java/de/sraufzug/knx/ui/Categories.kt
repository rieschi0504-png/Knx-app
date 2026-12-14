package de.sraufzug.knx.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.ViewHeadline
import androidx.compose.ui.graphics.vector.ImageVector
import de.sraufzug.knx.data.Device
import de.sraufzug.knx.data.DeviceType
import de.sraufzug.knx.knx.Dpt
import kotlin.math.roundToInt

/** Die großen Kacheln je Raum. Darunter stehen die einzelnen Geräte der Kategorie. */
enum class Category(
    val title: String,
    val types: List<DeviceType>,
    val emptyText: String,
    val addLabel: String,
    val newTitle: String,
) {
    LIGHT(
        "Licht", listOf(DeviceType.SWITCH, DeviceType.DIMMER),
        "Noch keine Lichter in diesem Raum.", "Licht hinzufügen", "Neues Licht",
    ),
    BLIND(
        "Jalousie", listOf(DeviceType.BLIND),
        "Noch keine Jalousien oder Rollläden in diesem Raum.", "Jalousie hinzufügen", "Neue Jalousie",
    ),
    CLIMATE(
        "Temperatur", listOf(DeviceType.THERMOSTAT),
        "Noch keine Heizung oder Temperatur in diesem Raum.", "Temperatur hinzufügen", "Neue Temperatur",
    ),
    MORE(
        "Weitere", listOf(DeviceType.SCENE, DeviceType.VALUE),
        "Szenen und Statusanzeigen.", "Hinzufügen", "Neuer Eintrag",
    ),
    ;

    fun devicesIn(all: List<Device>): List<Device> = all.filter { it.type in types }

    val icon: ImageVector
        get() = when (this) {
            LIGHT -> Icons.Filled.Lightbulb
            BLIND -> Icons.Filled.ViewHeadline
            CLIMATE -> Icons.Filled.DeviceThermostat
            MORE -> Icons.Filled.AutoAwesome
        }

    fun isActive(devices: List<Device>, v: Values): Boolean = when (this) {
        LIGHT, BLIND -> devices.any { it.isActive(v) }
        CLIMATE, MORE -> false
    }

    fun summary(devices: List<Device>, v: Values): String {
        if (devices.isEmpty()) return "–"
        return when (this) {
            LIGHT -> {
                val on = devices.count { it.isActive(v) }
                if (on == 0) "Alle aus" else "$on von ${devices.size} an"
            }
            BLIND -> {
                val positions = devices.mapNotNull { it.level(v) }
                if (positions.isNotEmpty()) "Ø ${positions.average().roundToInt()} % zu"
                else if (devices.size == 1) "1 Jalousie" else "${devices.size} Jalousien"
            }
            CLIMATE -> devices.firstNotNullOfOrNull { it.actualTemp(v) }
                ?.let { "${Dpt.oneDecimal(it)} °C" } ?: "– °C"
            MORE -> if (devices.size == 1) "1 Eintrag" else "${devices.size} Einträge"
        }
    }
}
