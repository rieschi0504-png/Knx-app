package de.sraufzug.knx.knx

/** Art eines empfangenen Gruppentelegramms. SECURE = verschlüsselt (KNX Data Secure), Inhalt unlesbar. */
enum class TelegramKind { WRITE, RESPONSE, READ, SECURE }

/** Ein empfangenes Gruppentelegramm. */
class GroupTelegram(val ga: Int, val kind: TelegramKind, val data: ByteArray) {
    val isResponse: Boolean get() = kind == TelegramKind.RESPONSE
    val hasValue: Boolean get() = kind == TelegramKind.WRITE || kind == TelegramKind.RESPONSE
}

object Cemi {
    const val L_DATA_REQ = 0x11
    const val L_DATA_CON = 0x2E
    const val L_DATA_IND = 0x29

    private const val APCI_READ = 0x000
    private const val APCI_RESPONSE = 0x040
    private const val APCI_WRITE = 0x080
    private const val APCI_SECURE = 0x3F1

    /** L_Data.req GroupValueWrite. small = Wert passt in 6 Bit (DPT 1, 2, 3). */
    fun groupWrite(ga: Int, data: ByteArray, small: Boolean): ByteArray {
        val head = byteArrayOf(
            L_DATA_REQ.toByte(), 0x00,
            0xBC.toByte(), 0xE0.toByte(),
            0x00, 0x00,
            (ga shr 8).toByte(), ga.toByte(),
        )
        return if (small) {
            head + byteArrayOf(0x01, 0x00, (0x80 or (data[0].toInt() and 0x3F)).toByte())
        } else {
            head + byteArrayOf((data.size + 1).toByte(), 0x00, 0x80.toByte()) + data
        }
    }

    /** L_Data.req GroupValueRead. */
    fun groupRead(ga: Int): ByteArray = byteArrayOf(
        L_DATA_REQ.toByte(), 0x00,
        0xBC.toByte(), 0xE0.toByte(),
        0x00, 0x00,
        (ga shr 8).toByte(), ga.toByte(),
        0x01, 0x00, APCI_READ.toByte(),
    )

    /** Liest ein cEMI-Telegramm ab [offset]. Liefert nur Gruppen-Write/Response. */
    fun parse(d: ByteArray, offset: Int): GroupTelegram? {
        if (d.size < offset + 2) return null
        val msg = u8(d, offset)
        if (msg != L_DATA_IND && msg != L_DATA_CON) return null
        val p = offset + 2 + u8(d, offset + 1)
        if (d.size < p + 9) return null
        val ctrl1 = u8(d, p)
        val ctrl2 = u8(d, p + 1)
        if (msg == L_DATA_CON && (ctrl1 and 0x01) != 0) return null // Bestätigung mit Fehler
        if ((ctrl2 and 0x80) == 0) return null // keine Gruppenadresse
        val dst = u16(d, p + 4)
        val len = u8(d, p + 6)
        val tpci = u8(d, p + 7)
        val apciLow = u8(d, p + 8)
        val apciFull = ((tpci and 0x03) shl 8) or apciLow
        if (apciFull == APCI_SECURE) return GroupTelegram(dst, TelegramKind.SECURE, ByteArray(0))
        val kind = when (apciFull and 0x3C0) {
            APCI_RESPONSE -> TelegramKind.RESPONSE
            APCI_WRITE -> TelegramKind.WRITE
            APCI_READ -> return GroupTelegram(dst, TelegramKind.READ, ByteArray(0))
            else -> return null
        }
        val data = if (len <= 1) {
            byteArrayOf((apciLow and 0x3F).toByte())
        } else {
            val end = p + 9 + (len - 1)
            if (d.size < end) return null
            d.copyOfRange(p + 9, end)
        }
        return GroupTelegram(dst, kind, data)
    }
}
