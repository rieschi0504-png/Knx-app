package de.sraufzug.knx.knx

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress

sealed interface ConnectionState {
    data object Disconnected : ConnectionState
    data object Connecting : ConnectionState
    data class Connected(val individualAddress: String) : ConnectionState
    data class Failed(val message: String) : ConnectionState
}

/**
 * KNXnet/IP Tunneling-Client (ohne Secure) für IP-Schnittstellen wie MDT SCN-IP000.03.
 * Verbindet automatisch neu, wenn die Verbindung abreißt.
 */
class KnxTunnelClient(
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val _state = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val state: StateFlow<ConnectionState> = _state.asStateFlow()

    private val _telegrams = MutableSharedFlow<GroupTelegram>(extraBufferCapacity = 512)
    val telegrams: SharedFlow<GroupTelegram> = _telegrams.asSharedFlow()

    private var runJob: Job? = null
    @Volatile private var session: Session? = null
    private val sendMutex = Mutex()

    fun start(host: String, port: Int = 3671, natMode: Boolean = false) {
        runJob?.cancel()
        runJob = scope.launch(io) {
            while (isActive) {
                _state.value = ConnectionState.Connecting
                val reason = try {
                    runSession(host.trim(), port, natMode)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    e.message ?: e.javaClass.simpleName
                }
                _state.value = ConnectionState.Failed(reason)
                delay(RECONNECT_DELAY_MS)
            }
        }
    }

    fun stop() {
        runJob?.cancel()
        runJob = null
        _state.value = ConnectionState.Disconnected
    }

    /** Wie [stop], wartet aber, bis die Abmeldung an der Schnittstelle gesendet ist (für Widgets). */
    suspend fun stopAndWait() {
        val job = runJob
        runJob = null
        job?.cancelAndJoin()
        _state.value = ConnectionState.Disconnected
    }

    suspend fun groupWrite(ga: Int, data: ByteArray, small: Boolean): Boolean =
        sendCemi(Cemi.groupWrite(ga, data, small))

    suspend fun groupRead(ga: Int): Boolean = sendCemi(Cemi.groupRead(ga))

    private suspend fun sendCemi(cemi: ByteArray): Boolean = withContext(io) {
        sendMutex.withLock {
            val s = session ?: return@withLock false
            val seq = s.sendSeq
            repeat(2) {
                val waiter = CompletableDeferred<Int>()
                s.ackWaiter = seq to waiter
                try {
                    s.sendTo(
                        s.dataEndpoint,
                        knxFrame(TUNNELING_REQUEST, byteArrayOf(4, s.channel.toByte(), seq.toByte(), 0) + cemi),
                    )
                } catch (e: Exception) {
                    s.lost.complete("Sendefehler: ${e.message}")
                    return@withLock false
                }
                val status = withTimeoutOrNull(ACK_TIMEOUT_MS) { waiter.await() }
                if (status != null) {
                    s.sendSeq = (seq + 1) and 0xFF
                    s.ackWaiter = null
                    return@withLock status == 0
                }
            }
            s.ackWaiter = null
            s.lost.complete("Keine Bestätigung von der Schnittstelle")
            false
        }
    }

    private suspend fun runSession(host: String, port: Int, natMode: Boolean): String = coroutineScope {
        val control = InetSocketAddress(InetAddress.getByName(host), port)
        val localIp = if (natMode) null else DatagramSocket().use { probe ->
            probe.connect(control)
            probe.localAddress
        }
        val socket = DatagramSocket()
        val s = Session(socket, control, hpai(localIp, socket.localPort))
        val receiver = launch { s.receiveLoop() }
        try {
            val waiter = CompletableDeferred<ByteArray>()
            s.connectWaiter = waiter
            s.sendTo(control, knxFrame(CONNECT_REQUEST, s.hpai + s.hpai + byteArrayOf(4, 4, 2, 0)))
            val resp = withTimeoutOrNull(CONNECT_TIMEOUT_MS) { waiter.await() }
                ?: return@coroutineScope "Keine Antwort von $host:$port – IP-Adresse und Netzwerk prüfen"
            val status = u8(resp, 7)
            if (status != 0) return@coroutineScope connectErrorText(status)
            s.channel = u8(resp, 6)
            if (resp.size >= 16) {
                val ip = resp.copyOfRange(10, 14)
                val dataPort = u16(resp, 14)
                if (dataPort != 0 && !ip.all { it == 0.toByte() }) {
                    s.dataEndpoint = InetSocketAddress(InetAddress.getByAddress(ip), dataPort)
                }
            }
            val pa = if (resp.size >= 20) formatIndividualAddress(u16(resp, 18)) else "?"
            session = s
            _state.value = ConnectionState.Connected(pa)
            val heartbeat = launch { s.heartbeat() }
            try {
                s.lost.await()
            } finally {
                heartbeat.cancel()
            }
        } finally {
            if (session === s) session = null
            withContext(NonCancellable) {
                if (s.channel >= 0) {
                    runCatching {
                        s.sendTo(control, knxFrame(DISCONNECT_REQUEST, byteArrayOf(s.channel.toByte(), 0) + s.hpai))
                    }
                }
                socket.close()
            }
            receiver.cancel()
        }
    }

    /** Zustand einer einzelnen Tunnelverbindung. */
    private inner class Session(
        val socket: DatagramSocket,
        val control: InetSocketAddress,
        val hpai: ByteArray,
    ) {
        @Volatile var channel = -1
        @Volatile var dataEndpoint: InetSocketAddress = control
        @Volatile var sendSeq = 0
        @Volatile var lastRecvSeq = -1
        val lost = CompletableDeferred<String>()
        @Volatile var connectWaiter: CompletableDeferred<ByteArray>? = null
        @Volatile var stateWaiter: CompletableDeferred<Int>? = null
        @Volatile var ackWaiter: Pair<Int, CompletableDeferred<Int>>? = null

        fun sendTo(target: InetSocketAddress, data: ByteArray) {
            socket.send(DatagramPacket(data, data.size, target))
        }

        fun receiveLoop() {
            val buf = ByteArray(1024)
            while (!socket.isClosed) {
                val packet = DatagramPacket(buf, buf.size)
                try {
                    socket.receive(packet)
                } catch (e: Exception) {
                    break
                }
                val d = buf.copyOf(packet.length)
                try {
                    handle(d)
                } catch (_: Exception) {
                    // fehlerhaftes Paket ignorieren
                }
            }
        }

        private fun handle(d: ByteArray) {
            if (d.size < 6 || u8(d, 0) != 0x06 || u8(d, 1) != 0x10) return
            when (u16(d, 2)) {
                CONNECT_RESPONSE -> connectWaiter?.complete(d)
                CONNECTIONSTATE_RESPONSE ->
                    if (d.size >= 8 && u8(d, 6) == channel) stateWaiter?.complete(u8(d, 7))
                DISCONNECT_REQUEST ->
                    if (d.size >= 8 && u8(d, 6) == channel) {
                        runCatching { sendTo(control, knxFrame(DISCONNECT_RESPONSE, byteArrayOf(channel.toByte(), 0))) }
                        channel = -1
                        lost.complete("Die Schnittstelle hat die Verbindung beendet")
                    }
                TUNNELING_REQUEST -> handleTunneling(d)
                TUNNELING_ACK ->
                    if (d.size >= 10 && u8(d, 7) == channel) {
                        val w = ackWaiter
                        if (w != null && w.first == u8(d, 8)) w.second.complete(u8(d, 9))
                    }
            }
        }

        private fun handleTunneling(d: ByteArray) {
            if (d.size < 12 || u8(d, 7) != channel) return
            val seq = u8(d, 8)
            sendTo(dataEndpoint, knxFrame(TUNNELING_ACK, byteArrayOf(4, channel.toByte(), seq.toByte(), 0)))
            if (seq == lastRecvSeq) return // Wiederholung, schon verarbeitet
            lastRecvSeq = seq
            Cemi.parse(d, 10)?.let { _telegrams.tryEmit(it) }
        }

        suspend fun heartbeat() {
            while (true) {
                delay(HEARTBEAT_MS)
                var ok = false
                for (i in 0 until 3) {
                    val w = CompletableDeferred<Int>()
                    stateWaiter = w
                    sendTo(control, knxFrame(CONNECTIONSTATE_REQUEST, byteArrayOf(channel.toByte(), 0) + hpai))
                    if (withTimeoutOrNull(10_000) { w.await() } == 0) {
                        ok = true
                        break
                    }
                }
                if (!ok) {
                    lost.complete("Die Schnittstelle antwortet nicht mehr")
                    return
                }
            }
        }
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 5_000L
        const val ACK_TIMEOUT_MS = 1_000L
        const val HEARTBEAT_MS = 60_000L
        const val RECONNECT_DELAY_MS = 4_000L
    }
}
