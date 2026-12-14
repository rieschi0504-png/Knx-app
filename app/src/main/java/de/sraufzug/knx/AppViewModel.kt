package de.sraufzug.knx

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.sraufzug.knx.data.AppConfig
import de.sraufzug.knx.data.ConfigJson
import de.sraufzug.knx.data.ConfigRepository
import de.sraufzug.knx.data.Device
import de.sraufzug.knx.data.GaKey
import de.sraufzug.knx.data.Room
import de.sraufzug.knx.knx.ConnectionState
import de.sraufzug.knx.knx.Dpt
import de.sraufzug.knx.knx.KnxTunnelClient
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

    init {
        viewModelScope.launch {
            client.telegrams.collect { t -> _values.update { it + (t.ga to t.data) } }
        }
        viewModelScope.launch {
            client.state.collect { state ->
                if (state is ConnectionState.Connected) {
                    readJob?.cancel()
                    readJob = launch { readAllStatus() }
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
        client.stop()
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

    private fun write(ga: Int?, data: ByteArray, small: Boolean) {
        if (ga == null) {
            _message.value = "Für diese Funktion ist keine Gruppenadresse eingetragen"
            return
        }
        viewModelScope.launch {
            if (!client.groupWrite(ga, data, small)) _message.value = "Senden fehlgeschlagen – keine Verbindung"
        }
    }

    fun toggle(device: Device, currentlyOn: Boolean) =
        write(device.gaOf(GaKey.SWITCH), Dpt.bool(!currentlyOn), small = true)

    fun switch(device: Device, on: Boolean) = write(device.gaOf(GaKey.SWITCH), Dpt.bool(on), small = true)

    fun setLevel(device: Device, percent: Float) = write(device.gaOf(GaKey.VALUE), Dpt.percent(percent), small = false)

    fun blindMove(device: Device, down: Boolean) = write(device.gaOf(GaKey.UP_DOWN), Dpt.bool(down), small = true)

    fun blindStop(device: Device) = write(device.gaOf(GaKey.STOP), Dpt.bool(true), small = true)

    fun setSetpoint(device: Device, value: Double) =
        write(device.gaOf(GaKey.SETPOINT), Dpt.float2(value), small = false)

    fun triggerScene(device: Device) = write(device.gaOf(GaKey.SCENE), Dpt.scene(device.sceneNumber), small = false)

    private suspend fun readAllStatus() {
        val keys = listOf(
            listOf(GaKey.SWITCH_STATUS, GaKey.SWITCH),
            listOf(GaKey.VALUE_STATUS, GaKey.VALUE),
            listOf(GaKey.ACTUAL),
            listOf(GaKey.SETPOINT_STATUS, GaKey.SETPOINT),
            listOf(GaKey.STATUS),
        )
        val addresses = _config.value.rooms.flatMap { it.devices }.flatMap { d ->
            keys.mapNotNull { group -> group.firstNotNullOfOrNull { d.gaOf(it) } }
        }.distinct()
        for (ga in addresses) {
            if (!client.groupRead(ga)) return
            delay(60)
        }
    }

    // ---------- Bearbeiten ----------

    private fun save(newConfig: AppConfig) {
        _config.value = newConfig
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
