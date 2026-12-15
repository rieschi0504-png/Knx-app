package de.sraufzug.knx.widget

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class WidgetKind { DEVICE, ROOM, FAVORITES, HOUSE }

enum class WidgetStyle(val label: String) {
    DARK("Dunkel"),
    TRANSPARENT("Transparent"),
    LIGHT("Hell"),
}

/** Einstellungen eines einzelnen Widgets auf dem Startbildschirm. */
data class WidgetConfig(
    val kind: WidgetKind,
    val deviceIds: List<String> = emptyList(),
    val roomId: String? = null,
    /** "ALL" oder Name einer [de.sraufzug.knx.ui.Category]. */
    val category: String = CATEGORY_ALL,
    val style: WidgetStyle = WidgetStyle.DARK,
    val showTitle: Boolean = true,
    val title: String = "",
) {
    companion object {
        const val CATEGORY_ALL = "ALL"
    }
}

object WidgetStore {
    private fun prefs(c: Context) = c.getSharedPreferences("widgets", Context.MODE_PRIVATE)

    fun load(c: Context, appWidgetId: Int): WidgetConfig? =
        prefs(c).getString("w$appWidgetId", null)?.let { runCatching { fromJson(it) }.getOrNull() }

    fun save(c: Context, appWidgetId: Int, config: WidgetConfig) {
        prefs(c).edit().putString("w$appWidgetId", toJson(config)).apply()
    }

    fun delete(c: Context, appWidgetId: Int) {
        prefs(c).edit().remove("w$appWidgetId").apply()
    }

    /** Letzter Fehler einer Widget-Aktion; wird eine Minute lang im Widget angezeigt. */
    fun setError(c: Context, message: String?) {
        prefs(c).edit().putString("error", message).putLong("errorAt", System.currentTimeMillis()).apply()
    }

    fun recentError(c: Context): String? {
        val p = prefs(c)
        val at = p.getLong("errorAt", 0L)
        return if (System.currentTimeMillis() - at < 60_000L) p.getString("error", null) else null
    }

    private fun toJson(w: WidgetConfig): String = JSONObject().apply {
        put("kind", w.kind.name)
        put("deviceIds", JSONArray(w.deviceIds))
        put("roomId", w.roomId ?: "")
        put("category", w.category)
        put("style", w.style.name)
        put("showTitle", w.showTitle)
        put("title", w.title)
    }.toString()

    private fun fromJson(text: String): WidgetConfig {
        val o = JSONObject(text)
        val ids = o.optJSONArray("deviceIds")
        return WidgetConfig(
            kind = runCatching { WidgetKind.valueOf(o.optString("kind")) }.getOrDefault(WidgetKind.DEVICE),
            deviceIds = if (ids == null) emptyList() else (0 until ids.length()).map { ids.getString(it) },
            roomId = o.optString("roomId").ifBlank { null },
            category = o.optString("category", WidgetConfig.CATEGORY_ALL),
            style = runCatching { WidgetStyle.valueOf(o.optString("style")) }.getOrDefault(WidgetStyle.DARK),
            showTitle = o.optBoolean("showTitle", true),
            title = o.optString("title"),
        )
    }
}

/** Zuletzt bekannte Werte je Gruppenadresse – gemeinsam für App und Widgets. */
object ValueCache {
    private fun prefs(c: Context) = c.getSharedPreferences("knx_values", Context.MODE_PRIVATE)

    fun all(c: Context): Map<Int, ByteArray> =
        prefs(c).all.mapNotNull { (key, value) ->
            val ga = key.toIntOrNull()
            val hex = value as? String
            if (ga == null || hex == null) null else ga to hexToBytes(hex)
        }.toMap()

    fun putAll(c: Context, values: Map<Int, ByteArray>) {
        if (values.isEmpty()) return
        val e = prefs(c).edit()
        values.forEach { (ga, data) -> e.putString(ga.toString(), bytesToHex(data)) }
        e.apply()
    }

    private fun bytesToHex(d: ByteArray): String = d.joinToString("") { "%02X".format(it.toInt() and 0xFF) }

    private fun hexToBytes(s: String): ByteArray =
        ByteArray(s.length / 2) { i -> s.substring(i * 2, i * 2 + 2).toInt(16).toByte() }
}
