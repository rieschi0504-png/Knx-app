package de.sraufzug.knx.knx

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketAddress
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

/** Testet den Client gegen eine simulierte KNX-IP-Schnittstelle auf localhost. */
class KnxTunnelClientTest {
    private fun bytes(vararg v: Int) = ByteArray(v.size) { v[it].toByte() }

    @Test
    fun connectWriteAndReceive() = runBlocking {
        val server = DatagramSocket(0, InetAddress.getByName("127.0.0.1"))
        server.soTimeout = 5000
        val sentCemis = CopyOnWriteArrayList<ByteArray>()
        val acks = CopyOnWriteArrayList<ByteArray>()

        val gateway = thread {
            val buf = ByteArray(512)
            fun recv(): Pair<ByteArray, SocketAddress> {
                val p = DatagramPacket(buf, buf.size)
                server.receive(p)
                return buf.copyOf(p.length) to p.socketAddress
            }
            fun send(d: ByteArray, to: SocketAddress) = server.send(DatagramPacket(d, d.size, to))

            // 1. CONNECT_REQUEST -> CONNECT_RESPONSE (Kanal 7, Adresse 1.1.5)
            val (connect, client) = recv()
            check(u16(connect, 2) == CONNECT_REQUEST)
            val noHpai = bytes(0x08, 0x01, 0, 0, 0, 0, 0, 0)
            send(knxFrame(CONNECT_RESPONSE, bytes(7, 0) + noHpai + bytes(4, 4, 0x11, 0x05)), client)

            // 2. TUNNELING_REQUEST (Schreiben) -> ACK
            val (tunnel, _) = recv()
            check(u16(tunnel, 2) == TUNNELING_REQUEST)
            sentCemis += tunnel.copyOfRange(10, tunnel.size)
            send(knxFrame(TUNNELING_ACK, bytes(4, 7, u8(tunnel, 8), 0)), client)

            // 3. Telegramm vom Bus: 1/2/4 = 21,5 °C
            val ind = bytes(0x29, 0x00, 0xBC, 0xE0, 0x11, 0x01, 0x0A, 0x04, 0x03, 0x00, 0x80, 0x0C, 0x33)
            send(knxFrame(TUNNELING_REQUEST, bytes(4, 7, 0, 0) + ind), client)
            val (ack, _) = recv()
            acks += ack
        }

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val client = KnxTunnelClient(scope)
        try {
            client.start("127.0.0.1", server.localPort, natMode = false)
            withTimeout(5000) { client.state.first { it is ConnectionState.Connected } }
            assertEquals(ConnectionState.Connected("1.1.5"), client.state.value)

            val incoming = async(start = CoroutineStart.UNDISPATCHED) {
                withTimeout(5000) { client.telegrams.first() }
            }
            assertTrue(client.groupWrite(0x0A03, Dpt.bool(true), small = true))

            val telegram = incoming.await()
            assertEquals(0x0A04, telegram.ga)
            assertEquals(21.5, Dpt.decodeFloat2(telegram.data)!!, 0.001)

            gateway.join(5000)
            assertArrayEquals(bytes(0x11, 0x00, 0xBC, 0xE0, 0x00, 0x00, 0x0A, 0x03, 0x01, 0x00, 0x81), sentCemis[0])
            val ack = acks[0]
            assertEquals(TUNNELING_ACK, u16(ack, 2))
            assertEquals(7, u8(ack, 7))
            assertEquals(0, u8(ack, 8))
        } finally {
            client.stop()
            scope.cancel()
            server.close()
        }
    }
}
