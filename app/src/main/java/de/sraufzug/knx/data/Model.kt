package de.sraufzug.knx.data

import de.sraufzug.knx.knx.GroupAddress
import java.util.UUID

enum class DeviceType(val label: String) {
    SWITCH("Schalter / Licht"),
    DIMMER("Dimmer"),
    BLIND("Rollladen / Jalousie"),
    THERMOSTAT("Heizung / Thermostat"),
    SCENE("Szene"),
    VALUE("Statusanzeige"),
}

/** Schlüssel für die Gruppenadressen eines Geräts. */
object GaKey {
    const val SWITCH = "switch"
    const val SWITCH_STATUS = "switchStatus"
    const val VALUE = "value"
    const val VALUE_STATUS = "valueStatus"
    const val UP_DOWN = "upDown"
    const val STOP = "stop"
    const val ACTUAL = "actual"
    const val SETPOINT = "setpoint"
    const val SETPOINT_STATUS = "setpointStatus"
    const val SCENE = "scene"
    const val STATUS = "status"
    const val UPPER_STATUS = "upperStatus"
    const val LOWER_STATUS = "lowerStatus"
    /** Zusätzliche Adressen, auf die das Licht hört (z. B. Zentral „Alles aus“), mehrere mit Komma. */
    const val CENTRAL = "central"
}

/** Prüft eine Eingabe im Editor. Bei Zentral-Adressen sind mehrere mit Komma erlaubt. */
fun isValidGaInput(key: String, text: String): Boolean =
    if (key == GaKey.CENTRAL) {
        text.split(",").map { it.trim() }.filter { it.isNotEmpty() }.let { parts ->
            parts.isNotEmpty() && parts.all { GroupAddress.parse(it) != null }
        }
    } else {
        GroupAddress.parse(text) != null
    }

data class GaField(val key: String, val label: String, val required: Boolean)

fun fieldsFor(type: DeviceType): List<GaField> = when (type) {
    DeviceType.SWITCH -> listOf(
        GaField(GaKey.SWITCH, "Schalten (DPT 1.001)", true),
        GaField(GaKey.SWITCH_STATUS, "Status Ein/Aus (optional)", false),
        GaField(GaKey.CENTRAL, "Zentral Ein/Aus, z. B. Alles aus (optional, mehrere mit Komma)", false),
    )
    DeviceType.DIMMER -> listOf(
        GaField(GaKey.SWITCH, "Schalten (DPT 1.001)", true),
        GaField(GaKey.SWITCH_STATUS, "Status Ein/Aus (optional)", false),
        GaField(GaKey.VALUE, "Helligkeit setzen (DPT 5.001)", true),
        GaField(GaKey.VALUE_STATUS, "Status Helligkeit (optional)", false),
        GaField(GaKey.CENTRAL, "Zentral Ein/Aus, z. B. Alles aus (optional, mehrere mit Komma)", false),
    )
    DeviceType.BLIND -> listOf(
        GaField(GaKey.UP_DOWN, "Auf/Ab (DPT 1.008)", true),
        GaField(GaKey.STOP, "Stopp/Lamelle (DPT 1.007)", false),
        GaField(GaKey.VALUE, "Position setzen (DPT 5.001, optional)", false),
        GaField(GaKey.VALUE_STATUS, "Status Position (optional)", false),
        GaField(GaKey.UPPER_STATUS, "Status obere Endlage (DPT 1, optional)", false),
        GaField(GaKey.LOWER_STATUS, "Status untere Endlage (DPT 1, optional)", false),
    )
    DeviceType.THERMOSTAT -> listOf(
        GaField(GaKey.ACTUAL, "Ist-Temperatur (DPT 9.001)", true),
        GaField(GaKey.SETPOINT, "Sollwert setzen (DPT 9.001, optional)", false),
        GaField(GaKey.SETPOINT_STATUS, "Status Sollwert (optional)", false),
    )
    DeviceType.SCENE -> listOf(
        GaField(GaKey.SCENE, "Szene (DPT 17.001)", true),
    )
    DeviceType.VALUE -> listOf(
        GaField(GaKey.STATUS, "Status-Adresse", true),
    )
}

data class Device(
    val id: String = newId(),
    val name: String = "",
    val type: DeviceType = DeviceType.SWITCH,
    val ga: Map<String, String> = emptyMap(),
    val sceneNumber: Int = 1,
    val valueDpt: String = "9",
    val unit: String = "",
) {
    fun gaOf(key: String): Int? = ga[key]?.takeIf { it.isNotBlank() }?.let { GroupAddress.parse(it) }

    /** Alle Zentral-Adressen dieses Geräts. */
    fun centralAddresses(): List<Int> =
        ga[GaKey.CENTRAL].orEmpty().split(",").mapNotNull { GroupAddress.parse(it.trim()) }

    /** Alle Adressen des Geräts (für die Prüfung „gehört zu einem Gerät“). */
    fun allAddresses(): List<Int> =
        ga.filterKeys { it != GaKey.CENTRAL }.values.mapNotNull { GroupAddress.parse(it) } + centralAddresses()
}

data class Room(
    val id: String = newId(),
    val name: String,
    val devices: List<Device> = emptyList(),
    /** Große Kacheln des Raums (Licht, Jalousie, …) in eigener Reihenfolge; null = Standard. */
    val tiles: List<TileSetting>? = null,
)

/** Eine große Kachel im Raum: Kategorie (Name der ui.Category) und optional eigener Titel. */
data class TileSetting(val category: String, val title: String = "")

data class AppConfig(
    val host: String = "",
    val port: Int = 3671,
    val natMode: Boolean = false,
    /** Status automatisch abfragen alle n Sekunden (0 = aus). */
    val pollSeconds: Int = 10,
    val rooms: List<Room> = emptyList(),
)

fun newId(): String = UUID.randomUUID().toString()
