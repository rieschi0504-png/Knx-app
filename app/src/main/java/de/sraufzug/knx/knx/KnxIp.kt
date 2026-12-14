package de.sraufzug.knx.knx

import java.net.Inet4Address
import java.net.InetAddress

// KNXnet/IP Service-Typen
const val CONNECT_REQUEST = 0x0205
const val CONNECT_RESPONSE = 0x0206
const val CONNECTIONSTATE_REQUEST = 0x0207
const val CONNECTIONSTATE_RESPONSE = 0x0208
const val DISCONNECT_REQUEST = 0x0209
const val DISCONNECT_RESPONSE = 0x020A
const val TUNNELING_REQUEST = 0x0420
const val TUNNELING_ACK = 0x0421

fun u8(d: ByteArray, i: Int): Int = d[i].toInt() and 0xFF

fun u16(d: ByteArray, i: Int): Int = (u8(d, i) shl 8) or u8(d, i + 1)

/** Baut ein KNXnet/IP-Paket: 6 Byte Header + Body. */
fun knxFrame(service: Int, body: ByteArray): ByteArray {
    val len = 6 + body.size
    return byteArrayOf(
        0x06, 0x10,
        (service shr 8).toByte(), service.toByte(),
        (len shr 8).toByte(), len.toByte(),
    ) + body
}

/** Host Protocol Address Information (UDP). Ohne Adresse = NAT-Modus (0.0.0.0:0). */
fun hpai(address: InetAddress?, port: Int): ByteArray {
    val ip = (address as? Inet4Address)?.address ?: ByteArray(4)
    val p = if (address is Inet4Address) port else 0
    return byteArrayOf(0x08, 0x01) + ip + byteArrayOf((p shr 8).toByte(), p.toByte())
}

fun formatIndividualAddress(a: Int): String = "${a shr 12}.${(a shr 8) and 0x0F}.${a and 0xFF}"

fun connectErrorText(status: Int): String = when (status) {
    0x22 -> "Verbindungstyp wird nicht unterstützt (0x22)"
    0x23 -> "Verbindungsoption wird nicht unterstützt (0x23)"
    0x24 -> "Keine freie Tunnelverbindung (alle belegt) (0x24)"
    else -> "Verbindung abgelehnt (Code 0x%02X) – ist „Secure Tunneling“ aktiv?".format(status)
}
