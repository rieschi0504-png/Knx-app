package de.sraufzug.knx.knx

import java.util.Locale
import kotlin.math.roundToInt

/** Umwandlung der KNX-Datenpunkttypen. */
object Dpt {
    // DPT 1.x – Ein/Aus
    fun bool(on: Boolean): ByteArray = byteArrayOf((if (on) 1 else 0).toByte())

    fun decodeBool(d: ByteArray?): Boolean? =
        if (d == null || d.isEmpty()) null else (d[d.size - 1].toInt() and 0x01) == 1

    // DPT 5.001 – Prozent 0..100 %
    fun percent(p: Float): ByteArray =
        byteArrayOf((p.coerceIn(0f, 100f) * 255f / 100f).roundToInt().toByte())

    fun decodePercent(d: ByteArray?): Float? =
        if (d == null || d.isEmpty()) null else (d[d.size - 1].toInt() and 0xFF) * 100f / 255f

    // DPT 9.x – 2-Byte-Gleitkomma (Temperatur, Lux, …)
    fun float2(value: Double): ByteArray {
        var m = value * 100.0
        var e = 0
        while ((m > 2047.0 || m < -2048.0) && e < 15) {
            m /= 2.0
            e++
        }
        val mi = Math.round(m).toInt().coerceIn(-2048, 2047)
        val raw = (if (mi < 0) 0x8000 else 0) or (e shl 11) or (mi and 0x07FF)
        return byteArrayOf((raw shr 8).toByte(), raw.toByte())
    }

    fun decodeFloat2(d: ByteArray?): Double? {
        if (d == null || d.size < 2) return null
        val raw = u16(d, d.size - 2)
        if (raw == 0x7FFF) return null // ungültiger Wert
        var m = raw and 0x07FF
        if ((raw and 0x8000) != 0) m -= 2048
        val e = (raw shr 11) and 0x0F
        return m * (1 shl e) * 0.01
    }

    // DPT 17.001 – Szenennummer 1..64
    fun scene(number: Int): ByteArray = byteArrayOf((number - 1).coerceIn(0, 63).toByte())

    fun format(d: ByteArray?, dpt: String, unit: String): String {
        if (d == null) return "–"
        return when (dpt) {
            "1" -> if (decodeBool(d) == true) "Ein" else "Aus"
            "5.001" -> "${decodePercent(d)?.roundToInt() ?: "–"} %"
            else -> decodeFloat2(d)?.let { "${oneDecimal(it)} $unit".trim() } ?: "–"
        }
    }

    fun oneDecimal(v: Double): String = String.format(Locale.GERMANY, "%.1f", v)
}

/** Gruppenadressen: 3-stufig (1/2/3), 2-stufig (1/234) oder roh (2563). */
object GroupAddress {
    fun parse(text: String): Int? {
        val parts = text.trim().split("/")
        return try {
            val ga = when (parts.size) {
                3 -> {
                    val a = parts[0].toInt(); val b = parts[1].toInt(); val c = parts[2].toInt()
                    if (a in 0..31 && b in 0..7 && c in 0..255) (a shl 11) or (b shl 8) or c else null
                }
                2 -> {
                    val a = parts[0].toInt(); val b = parts[1].toInt()
                    if (a in 0..31 && b in 0..2047) (a shl 11) or b else null
                }
                1 -> parts[0].toInt().takeIf { it in 0..65535 }
                else -> null
            }
            ga?.takeIf { it != 0 }
        } catch (e: NumberFormatException) {
            null
        }
    }

    fun format(ga: Int): String = "${(ga shr 11) and 0x1F}/${(ga shr 8) and 0x07}/${ga and 0xFF}"
}
