package de.sraufzug.knx

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.sraufzug.knx.data.AppConfig
import de.sraufzug.knx.data.ConfigJson
import de.sraufzug.knx.data.ConfigRepository
import de.sraufzug.knx.data.Device
import de.sraufzug.knx.data.DeviceType
import de.sraufzug.knx.data.GaKey
import de.sraufzug.knx.data.Room
import de.sraufzug.knx.data.TileSetting
import de.sraufzug.knx.ui.Category
import de.sraufzug.knx.ui.tileSettings
import de.sraufzug.knx.knx.ConnectionState
import de.sraufzug.knx.knx.Dpt
import de.sraufzug.knx.knx.GroupAddress
import de.sraufzug.knx.knx.GroupTelegram
import de.sraufzug.knx.knx.KnxTunnelClient
import de.sraufzug.knx.knx.TelegramKind
import de.sraufzug.knx.widget.ValueCache
import de.sraufzug.knx.widget.WidgetUpdater
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = ConfigRepository(app)
    private val client = KnxTunnelClient(viewModelScope)

    private val _config = MutableStateFlow(repo.load())
    val config: StateFlow<AppConfig> = _config.asStateFlow()

    val connection: StateFlow<ConnectionState> = client.state

    /** Letzter bekannter Wert je Gruppenadresse. */
    private val _values = MutableStateFlow<Map<Int, ByteArray>>(emptyMap())
    val values: StateFlow<Map<Int, ByteArray>> = _values.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private var foreground = false
    private var readJob: Job? = null

    /** Letzte empfangene Telegramme (neueste zuerst) für den Busmonitor. */
    private val _monitor = MutableStateFlow<List<MonitorEntry>>(emptyList())
    val monitor: StateFlow<List<MonitorEntry>> = _monitor.asStateFlow()

    private var secureHintShown = false

    init {
        viewModelScope.launch {
            client.telegrams.collect { t ->
                if (t.hasValue) {
                    // Zentralbefehl (z. B. „Alles aus“) auf die betroffenen Lichter übertragen
                    val changes = mapOf(t.ga to t.data) +
                        centralTargets(t.ga).associateWith { t.data } +
                        (if (t.kind == TelegramKind.WRITE) followingStatus(t.ga) else emptyList()).associateWith { t.data }
                    _values.update { it + changes }
                    shareWithWidgets(changes)
                    if (t.kind == TelegramKind.WRITE && t.data.size == 1 && !isLightAddress(t.ga)) {
                        scheduleLightRefresh()
                    }
                }
                _monitor.update { (listOf(MonitorEntry(System.currentTimeMillis(), t)) + it).take(MONITOR_SIZE) }
                if (t.kind == TelegramKind.SECURE && !secureHintShown && isKnownAddress(t.ga)) {
                    secureHintShown = true
                    _message.value = "Gruppenadresse ${GroupAddress.format(t.ga)} ist verschlüsselt (KNX Data Secure). " +
                        "Die App kann den Status nicht lesen – in der ETS bei dieser Gruppenadresse „Secure“ auf „Aus“ stellen."
                }
            }
        }
        viewModelScope.launch {
            client.state.collect { state ->
                if (state is ConnectionState.Connected) {
                    readJob?.cancel()
                    readJob = launch { readAllStatus() }
                    startPolling()
                } else {
                    pollJob?.cancel()
                }
            }
        }
    }

    fun onForeground() {
        foreground = true
        connect()
    }

    fun onBackground() {
        foreground = false
        pollJob?.cancel()
        client.stop()
    }

    // ---------- Status regelmäßig abfragen ----------

    private var pollJob: Job? = null

    private fun startPolling() {
        pollJob?.cancel()
        val seconds = _config.value.pollSeconds
        if (seconds <= 0) return
        pollJob = viewModelScope.launch {
            while (true) {
                delay(seconds * 1000L)
                if (client.state.value !is ConnectionState.Connected) break
                if (readJob?.isActive == true) continue
                readAllStatus()
            }
        }
    }

    fun setPollSeconds(seconds: Int) {
        save(_config.value.copy(pollSeconds = seconds))
        if (client.state.value is ConnectionState.Connected) startPolling() else pollJob?.cancel()
    }

    fun reconnect() = connect()

    private fun connect() {
        val c = _config.value
        if (foreground && c.host.isNotBlank()) client.start(c.host, c.port, c.natMode) else client.stop()
    }

    fun clearMessage() {
        _message.value = null
    }

    // ---------- Steuern ----------

    /**
     * Sendet einen Wert. Nach erfolgreichem Senden wird der Wert sofort lokal übernommen
     * (auch für die Status-Adresse), damit die Kachel gleich umspringt und das nächste
     * Antippen das Gegenteil schickt. Danach wird der echte Status beim Aktor nachgefragt.
     */
    private fun write(ga: Int?, data: ByteArray, small: Boolean, statusGa: Int? = null) {
        if (ga == null) {
            _message.value = "Für diese Funktion ist keine Gruppenadresse eingetragen"
            return
        }
        viewModelScope.launch {
            if (!client.groupWrite(ga, data, small)) {
                _message.value = "Senden fehlgeschlagen – keine Verbindung"
                return@launch
            }
            _values.update { values ->
                val withWrite = values + (ga to data)
                if (statusGa != null) withWrite + (statusGa to data) else withWrite
            }
            shareWithWidgets(if (statusGa != null) mapOf(ga to data, statusGa to data) else mapOf(ga to data))
            if (statusGa != null && statusGa != ga) {
                delay(STATUS_REREAD_DELAY_MS)
                client.groupRead(statusGa)
            }
        }
    }

    fun toggle(device: Device, currentlyOn: Boolean) = switch(device, !currentlyOn)

    fun switch(device: Device, on: Boolean) =
        write(device.gaOf(GaKey.SWITCH), Dpt.bool(on), small = true, statusGa = device.gaOf(GaKey.SWITCH_STATUS))

    fun setLevel(device: Device, percent: Float) =
        write(device.gaOf(GaKey.VALUE), Dpt.percent(percent), small = false, statusGa = device.gaOf(GaKey.VALUE_STATUS))

    fun blindMove(device: Device, down: Boolean) = write(device.gaOf(GaKey.UP_DOWN), Dpt.bool(down), small = true)

    fun blindStop(device: Device) = write(device.gaOf(GaKey.STOP), Dpt.bool(true), small = true)

    fun setSetpoint(device: Device, value: Double) =
        write(device.gaOf(GaKey.SETPOINT), Dpt.float2(value), small = false, statusGa = device.gaOf(GaKey.SETPOINT_STATUS))

    /** Liest alle Statuswerte neu (Knopf „Status aktualisieren“). */
    fun refreshStatus() {
        if (client.state.value !is ConnectionState.Connected) {
            _message.value = "Keine Verbindung zur Schnittstelle"
            return
        }
        readJob?.cancel()
        readJob = viewModelScope.launch { readAllStatus() }
    }

    // ---------- Widgets ----------

    private val pendingForWidgets = mutableMapOf<Int, ByteArray>()
    private var widgetJob: Job? = null

    /** Sammelt Werte kurz und gibt sie dann an die Widgets weiter (Startbildschirm aktualisieren). */
    private fun shareWithWidgets(values: Map<Int, ByteArray>) {
        pendingForWidgets.putAll(values)
        if (widgetJob?.isActive == true) return
        widgetJob = viewModelScope.launch {
            delay(WIDGET_REFRESH_DELAY_MS)
            val snapshot = pendingForWidgets.toMap()
            pendingForWidgets.clear()
            val app = getApplication<Application>()
            try {
                ValueCache.putAll(app, snapshot)
                WidgetUpdater.updateAll(app)
            } catch (e: Exception) {
                // Widgets sind optional – Fehler hier nicht in die App tragen
            }
        }
    }

    fun clearMonitor() {
        _monitor.value = emptyList()
    }

    private fun isKnownAddress(ga: Int): Boolean =
        _config.value.rooms.any { r -> r.devices.any { d -> ga in d.allAddresses() } }

    private fun lights(): List<Device> = _config.value.rooms.flatMap { it.devices }
        .filter { it.type == DeviceType.SWITCH || it.type == DeviceType.DIMMER }

    /** Schalt- und Status-Adressen aller Lichter, die einen Zentralbefehl auf [ga] mithören. */
    private fun centralTargets(ga: Int): List<Int> = lights()
        .filter { ga in it.centralAddresses() }
        .flatMap { listOfNotNull(it.gaOf(GaKey.SWITCH), it.gaOf(GaKey.SWITCH_STATUS)) }

    /**
     * Ein Taster schaltet auf der Schalt-Adresse. Damit die Kachel sofort umspringt – auch wenn der
     * Aktor keine Rückmeldung schickt – wird der Wert vorläufig auch als Status übernommen.
     * Die echte Rückmeldung bzw. die nächste Abfrage überschreibt ihn.
     */
    private fun followingStatus(ga: Int): List<Int> = _config.value.rooms.flatMap { it.devices }.flatMap { d ->
        listOf(
            GaKey.SWITCH to GaKey.SWITCH_STATUS,
            GaKey.VALUE to GaKey.VALUE_STATUS,
            GaKey.SETPOINT to GaKey.SETPOINT_STATUS,
        ).mapNotNull { (write, status) ->
            if (d.type != DeviceType.BLIND && d.gaOf(write) == ga) d.gaOf(status) else null
        }
    }

    private fun isLightAddress(ga: Int): Boolean =
        lights().any { ga == it.gaOf(GaKey.SWITCH) || ga == it.gaOf(GaKey.SWITCH_STATUS) }

    private var lightRefreshJob: Job? = null
    private var lastLightRefresh = 0L

    /**
     * Nach einem Schaltbefehl auf einer fremden Adresse (typisch: Zentral ein/aus am Taster)
     * kurz warten und den Status aller Lichter neu lesen. Höchstens alle 5 Sekunden.
     */
    private fun scheduleLightRefresh() {
        if (lightRefreshJob?.isActive == true) return
        val sinceLast = System.currentTimeMillis() - lastLightRefresh
        val wait = maxOf(LIGHT_REFRESH_DELAY_MS, LIGHT_REFRESH_MIN_GAP_MS - sinceLast)
        lightRefreshJob = viewModelScope.launch {
            delay(wait)
            lastLightRefresh = System.currentTimeMillis()
            val addresses = lights().mapNotNull { it.gaOf(GaKey.SWITCH_STATUS) }.distinct()
            for (ga in addresses) {
                if (client.state.value !is ConnectionState.Connected) return@launch
                client.groupRead(ga)
                delay(READ_SPACING_MS)
            }
        }
    }

    fun triggerScene(device: Device) = write(device.gaOf(GaKey.SCENE), Dpt.scene(device.sceneNumber), small = false)

    private suspend fun readAllStatus() {
        val keys = listOf(
            listOf(GaKey.SWITCH_STATUS, GaKey.SWITCH),
            listOf(GaKey.VALUE_STATUS, GaKey.VALUE),
            listOf(GaKey.ACTUAL),
            listOf(GaKey.SETPOINT_STATUS, GaKey.SETPOINT),
            listOf(GaKey.STATUS),
            listOf(GaKey.UPPER_STATUS),
            listOf(GaKey.LOWER_STATUS),
        )
        val addresses = _config.value.rooms.flatMap { it.devices }.flatMap { d ->
            keys.mapNotNull { group -> group.firstNotNullOfOrNull { d.gaOf(it) } }
        }.distinct()
        // Einzelne Fehler nicht abbrechen lassen – nur aufhören, wenn die Verbindung weg ist.
        for (ga in addresses) {
            if (client.state.value !is ConnectionState.Connected) return
            client.groupRead(ga)
            delay(READ_SPACING_MS)
        }
    }

    // ---------- Bearbeiten ----------

    private fun save(newConfig: AppConfig) {
        _config.value = newConfig
        shareWithWidgets(emptyMap())
        try {
            repo.save(newConfig)
        } catch (e: Exception) {
            _message.value = "Speichern fehlgeschlagen: ${e.message}"
        }
    }

    fun updateConnection(host: String, port: Int, natMode: Boolean) {
        save(_config.value.copy(host = host.trim(), port = port, natMode = natMode))
        connect()
    }

    fun addRoom(name: String) = save(_config.value.let { it.copy(rooms = it.rooms + Room(name = name.trim())) })

    fun renameRoom(roomId: String, name: String) = updateRooms { rooms ->
        rooms.map { if (it.id == roomId) it.copy(name = name.trim()) else it }
    }

    fun deleteRoom(roomId: String) = updateRooms { rooms -> rooms.filterNot { it.id == roomId } }

    fun moveRoom(roomId: String, delta: Int) = updateRooms { rooms -> rooms.moved({ it.id == roomId }, delta) }

    fun upsertDevice(roomId: String, device: Device) {
        updateRooms { rooms ->
            rooms.map { r ->
                if (r.id != roomId) r
                else if (r.devices.any { it.id == device.id }) r.copy(devices = r.devices.map { if (it.id == device.id) device else it })
                else r.copy(devices = r.devices + device)
            }
        }
        if (client.state.value is ConnectionState.Connected) {
            readJob?.cancel()
            readJob = viewModelScope.launch { readAllStatus() }
        }
    }

    fun deleteDevice(roomId: String, deviceId: String) = updateRooms { rooms ->
        rooms.map { r -> if (r.id == roomId) r.copy(devices = r.devices.filterNot { it.id == deviceId }) else r }
    }

    fun moveDevice(roomId: String, deviceId: String, delta: Int) = updateRooms { rooms ->
        rooms.map { r -> if (r.id == roomId) r.copy(devices = r.devices.moved({ it.id == deviceId }, delta)) else r }
    }

    /** Tauscht die Reihenfolge zweier Geräte (für Verschieben innerhalb einer Kategorie). */
    fun swapDevices(roomId: String, firstId: String, secondId: String) = updateRooms { rooms ->
        rooms.map { r ->
            if (r.id != roomId) return@map r
            val a = r.devices.indexOfFirst { it.id == firstId }
            val b = r.devices.indexOfFirst { it.id == secondId }
            if (a < 0 || b < 0) return@map r
            val list = r.devices.toMutableList()
            list[a] = r.devices[b]
            list[b] = r.devices[a]
            r.copy(devices = list)
        }
    }

    // ---------- Große Kacheln je Raum ----------

    private fun updateTiles(roomId: String, change: (List<TileSetting>) -> List<TileSetting>) = updateRooms { rooms ->
        rooms.map { r -> if (r.id == roomId) r.copy(tiles = change(r.tileSettings())) else r }
    }

    fun renameTile(roomId: String, category: Category, title: String) = updateTiles(roomId) { list ->
        val t = title.trim()
        list.map { if (it.category == category.name) it.copy(title = if (t == category.title) "" else t) else it }
    }

    fun moveTile(roomId: String, category: Category, delta: Int) = updateTiles(roomId) { list ->
        list.moved({ it.category == category.name }, delta)
    }

    fun addTile(roomId: String, category: Category) = updateTiles(roomId) { list ->
        if (list.any { it.category == category.name }) list else list + TileSetting(category.name)
    }

    /** Löscht die Kachel und alle Geräte dieser Kategorie im Raum. */
    fun deleteTile(roomId: String, category: Category) = updateRooms { rooms ->
        rooms.map { r ->
            if (r.id != roomId) r
            else r.copy(
                tiles = r.tileSettings().filterNot { it.category == category.name },
                devices = r.devices.filterNot { it.type in category.types },
            )
        }
    }

    private fun updateRooms(change: (List<Room>) -> List<Room>) {
        save(_config.value.let { it.copy(rooms = change(it.rooms)) })
    }

    fun exportJson(): String = ConfigJson.toJson(_config.value)

    fun importJson(text: String): Boolean = try {
        val imported = ConfigJson.fromJson(text)
        save(imported)
        connect()
        true
    } catch (e: Exception) {
        false
    }
}

class MonitorEntry(val time: Long, val telegram: GroupTelegram)

private const val MONITOR_SIZE = 40
private const val WIDGET_REFRESH_DELAY_MS = 1_500L
private const val LIGHT_REFRESH_DELAY_MS = 1_000L
private const val LIGHT_REFRESH_MIN_GAP_MS = 5_000L
private const val STATUS_REREAD_DELAY_MS = 700L
private const val READ_SPACING_MS = 100L

private fun <T> List<T>.moved(match: (T) -> Boolean, delta: Int): List<T> {
    val from = indexOfFirst(match)
    if (from < 0) return this
    val to = (from + delta).coerceIn(0, size - 1)
    if (from == to) return this
    val list = toMutableList()
    val item = list.removeAt(from)
    list.add(to, item)
    return list
}
