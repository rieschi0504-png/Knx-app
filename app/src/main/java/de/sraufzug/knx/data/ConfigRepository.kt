package de.sraufzug.knx.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Speichert die Konfiguration als JSON-Datei im App-Speicher. */
class ConfigRepository(context: Context) {
    private val file = File(context.filesDir, "config.json")

    fun load(): AppConfig = try {
        if (file.exists()) ConfigJson.fromJson(file.readText()) else defaultConfig()
    } catch (e: Exception) {
        defaultConfig()
    }

    fun save(config: AppConfig) {
        val tmp = File(file.parentFile, "config.json.tmp")
        tmp.writeText(ConfigJson.toJson(config))
        tmp.renameTo(file)
    }

    private fun defaultConfig() = AppConfig(rooms = listOf(Room(name = "Wohnzimmer")))
}

object ConfigJson {
    fun toJson(c: AppConfig): String {
        val rooms = JSONArray()
        c.rooms.forEach { r ->
            val devices = JSONArray()
            r.devices.forEach { d -> devices.put(deviceJson(d)) }
            val room = JSONObject()
                .put("id", r.id)
                .put("name", r.name)
                .put("devices", devices)
            r.tiles?.let { tiles ->
                val arr = JSONArray()
                tiles.forEach { t -> arr.put(JSONObject().put("category", t.category).put("title", t.title)) }
                room.put("tiles", arr)
            }
            rooms.put(room)
        }
        return JSONObject()
            .put("version", 1)
            .put("host", c.host)
            .put("port", c.port)
            .put("natMode", c.natMode)
            .put("pollSeconds", c.pollSeconds)
            .put("rooms", rooms)
            .toString(2)
    }

    private fun deviceJson(d: Device): JSONObject {
        val ga = JSONObject()
        d.ga.forEach { (k, v) -> ga.put(k, v) }
        return JSONObject()
            .put("id", d.id)
            .put("name", d.name)
            .put("type", d.type.name)
            .put("ga", ga)
            .put("sceneNumber", d.sceneNumber)
            .put("valueDpt", d.valueDpt)
            .put("unit", d.unit)
    }

    fun fromJson(text: String): AppConfig {
        val o = JSONObject(text)
        return AppConfig(
            host = o.optString("host"),
            port = o.optInt("port", 3671),
            natMode = o.optBoolean("natMode", false),
            pollSeconds = o.optInt("pollSeconds", 10),
            rooms = objects(o.optJSONArray("rooms")).map { r ->
                Room(
                    id = r.optString("id").ifBlank { newId() },
                    name = r.optString("name"),
                    devices = objects(r.optJSONArray("devices")).map { parseDevice(it) },
                    tiles = r.optJSONArray("tiles")?.let { arr ->
                        objects(arr).map { TileSetting(it.optString("category"), it.optString("title")) }
                    },
                )
            },
        )
    }

    private fun objects(a: JSONArray?): List<JSONObject> =
        if (a == null) emptyList() else (0 until a.length()).map { a.getJSONObject(it) }

    private fun parseDevice(o: JSONObject): Device {
        val gaObj = o.optJSONObject("ga")
        val ga = mutableMapOf<String, String>()
        if (gaObj != null) {
            val keys = gaObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                ga[k] = gaObj.optString(k)
            }
        }
        return Device(
            id = o.optString("id").ifBlank { newId() },
            name = o.optString("name"),
            type = runCatching { DeviceType.valueOf(o.optString("type")) }.getOrDefault(DeviceType.SWITCH),
            ga = ga,
            sceneNumber = o.optInt("sceneNumber", 1),
            valueDpt = o.optString("valueDpt", "9"),
            unit = o.optString("unit"),
        )
    }
}
