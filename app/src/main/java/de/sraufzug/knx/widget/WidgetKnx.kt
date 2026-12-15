package de.sraufzug.knx.widget

import android.content.Context
import de.sraufzug.knx.data.AppConfig
import de.sraufzug.knx.data.ConfigRepository
import de.sraufzug.knx.data.Device
import de.sraufzug.knx.data.DeviceType
import de.sraufzug.knx.data.GaKey
import de.sraufzug.knx.knx.ConnectionState
import de.sraufzug.knx.knx.Dpt
import de.sraufzug.knx.knx.KnxTunnelClient
import de.sraufzug.knx.ui.Category
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap

/**
 * Führt Widget-Befehle aus: kurz mit der Schnittstelle verbinden, senden,
 * Status lesen und sauber wieder abmelden (damit kein Tunnel belegt bleibt).
 */
private const val READ_BACK_LIMIT = 8

object WidgetKnx {
    const val OP_TOGGLE = "toggle"
    const val OP_UP = "up"
    const val OP_DOWN = "down"
    const val OP_STOP = "stop"
    const val OP_PLUS = "plus"
    const val OP_MINUS = "minus"
    const val OP_SCENE = "scene"
    const val OP_REFRESH = "refresh"
    const val OP_ON = "on"
    const val OP_OFF = "off"

    /** Platzhalter für „alle Lichter“ / „alle Jalousien“ im ganzen Haus. */
    const val ALL_LIGHTS = "*light"
    const val ALL_BLINDS = "*blind"

    suspend fun perform(context: Context, deviceIds: List<String>, op: String) = withContext(Dispatchers.IO) {
        val config = ConfigRepository(context).load()
        val all = config.rooms.flatMap { it.devices }
        val devices = when (deviceIds) {
            listOf(ALL_LIGHTS) -> Category.LIGHT.devicesIn(all)
            listOf(ALL_BLINDS) -> Category.BLIND.devicesIn(all)
            else -> deviceIds.mapNotNull { id -> all.firstOrNull { it.id == id } }
        }
        if (devices.isEmpty()) return@withContext
        if (config.host.isBlank()) {
            WidgetStore.setError(context, "Keine Schnittstelle in der App eingetragen")
            return@withContext
        }
        val cached = ValueCache.all(context)
        val ok = withSession(context, config) { s ->
            if (op != OP_REFRESH) devices.forEach { execute(s, it, op, cached) }
            // Bei vielen Geräten (ganzes Haus) nicht alles zurücklesen – das dauert zu lange
            if (op != OP_REFRESH && devices.size > READ_BACK_LIMIT) return@withSession
            for (d in devices) {
                for (ga in statusAddresses(d)) {
                    s.client.groupRead(ga)
                    delay(60)
                }
            }
            delay(900) // Antworten der Aktoren abwarten
        }
        WidgetStore.setError(context, if (ok) null else "Keine Verbindung zur KNX-Schnittstelle")
    }

    private suspend fun execute(s: Session, d: Device, op: String, cached: Map<Int, ByteArray>) {
        when (op) {
            OP_TOGGLE -> {
                val statusGa = d.gaOf(GaKey.SWITCH_STATUS) ?: d.gaOf(GaKey.SWITCH)
                val current = Dpt.decodeBool(s.fresh(statusGa) ?: statusGa?.let { cached[it] })
                s.write(d.gaOf(GaKey.SWITCH), Dpt.bool(current != true), small = true, statusGa = d.gaOf(GaKey.SWITCH_STATUS))
            }
            OP_ON, OP_OFF -> s.write(d.gaOf(GaKey.SWITCH), Dpt.bool(op == OP_ON), small = true, statusGa = d.gaOf(GaKey.SWITCH_STATUS))
            OP_UP -> s.write(d.gaOf(GaKey.UP_DOWN), Dpt.bool(false), small = true)
            OP_DOWN -> s.write(d.gaOf(GaKey.UP_DOWN), Dpt.bool(true), small = true)
            OP_STOP -> s.write(d.gaOf(GaKey.STOP), Dpt.bool(true), small = true)
            OP_SCENE -> s.write(d.gaOf(GaKey.SCENE), Dpt.scene(d.sceneNumber), small = false)
            OP_PLUS, OP_MINUS -> {
                val statusGa = d.gaOf(GaKey.SETPOINT_STATUS) ?: d.gaOf(GaKey.SETPOINT)
                val current = Dpt.decodeFloat2(s.fresh(statusGa) ?: statusGa?.let { cached[it] }) ?: return
                val next = current + if (op == OP_PLUS) 0.5 else -0.5
                s.write(d.gaOf(GaKey.SETPOINT), Dpt.float2(next), small = false, statusGa = d.gaOf(GaKey.SETPOINT_STATUS))
            }
        }
    }

    fun statusAddresses(d: Device): List<Int> {
        val groups = when (d.type) {
            DeviceType.SWITCH -> listOf(listOf(GaKey.SWITCH_STATUS, GaKey.SWITCH))
            DeviceType.DIMMER -> listOf(listOf(GaKey.SWITCH_STATUS, GaKey.SWITCH), listOf(GaKey.VALUE_STATUS))
            DeviceType.BLIND -> listOf(listOf(GaKey.VALUE_STATUS), listOf(GaKey.UPPER_STATUS), listOf(GaKey.LOWER_STATUS))
            DeviceType.THERMOSTAT -> listOf(listOf(GaKey.ACTUAL), listOf(GaKey.SETPOINT_STATUS, GaKey.SETPOINT))
            DeviceType.VALUE -> listOf(listOf(GaKey.STATUS))
            DeviceType.SCENE -> emptyList()
        }
        return groups.mapNotNull { keys -> keys.firstNotNullOfOrNull { d.gaOf(it) } }.distinct()
    }

    private class Session(val client: KnxTunnelClient, val values: ConcurrentHashMap<Int, ByteArray>) {
        suspend fun write(ga: Int?, data: ByteArray, small: Boolean, statusGa: Int? = null) {
            if (ga == null) return
            if (client.groupWrite(ga, data, small)) {
                values[ga] = data
                if (statusGa != null) values[statusGa] = data
            }
        }

        /** Fragt eine Adresse ab und wartet kurz auf die Antwort. */
        suspend fun fresh(ga: Int?): ByteArray? {
            if (ga == null) return null
            values.remove(ga)
            client.groupRead(ga)
            repeat(16) {
                values[ga]?.let { return it }
                delay(50)
            }
            return null
        }
    }

    private suspend fun withSession(context: Context, config: AppConfig, block: suspend (Session) -> Unit): Boolean {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val client = KnxTunnelClient(scope)
        val values = ConcurrentHashMap<Int, ByteArray>()
        val collector = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            client.telegrams.collect { t -> if (t.hasValue) values[t.ga] = t.data }
        }
        return try {
            client.start(config.host, config.port, config.natMode)
            val connected = withTimeoutOrNull(6_000L) {
                client.state.first { it is ConnectionState.Connected }
            } != null
            if (connected) {
                block(Session(client, values))
                true
            } else {
                false
            }
        } finally {
            withContext(NonCancellable) { client.stopAndWait() }
            collector.cancel()
            scope.cancel()
            ValueCache.putAll(context, values)
        }
    }
}
