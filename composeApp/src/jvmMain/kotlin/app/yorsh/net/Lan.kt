package app.yorsh.net

import app.yorsh.Beacon
import app.yorsh.ServerInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.SocketTimeoutException
import java.security.MessageDigest

object LanDiscovery {
    const val DISCOVERY_PORT = 47824
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun discover(timeoutMs: Long = 2400): List<ServerInfo> {
        val found = LinkedHashMap<String, ServerInfo>()
        val socket = runCatching {
            DatagramSocket(null).apply {
                reuseAddress = true
                bind(InetSocketAddress(DISCOVERY_PORT))
                soTimeout = 350
            }
        }.getOrNull() ?: return emptyList()
        try {
            val deadline = System.currentTimeMillis() + timeoutMs
            val buffer = ByteArray(4096)
            while (System.currentTimeMillis() < deadline) {
                try {
                    val packet = DatagramPacket(buffer, buffer.size)
                    socket.receive(packet)
                    val text = String(packet.data, 0, packet.length, Charsets.UTF_8)
                    val beacon = runCatching { json.decodeFromString<Beacon>(text) }.getOrNull() ?: continue
                    val host = packet.address?.hostAddress ?: continue
                    found[beacon.id] = ServerInfo(
                        id = beacon.id,
                        name = beacon.name,
                        port = beacon.port,
                        code = beacon.code,
                        host = host
                    )
                } catch (_: SocketTimeoutException) {
                } catch (_: Exception) {
                }
            }
        } finally {
            runCatching { socket.close() }
        }
        return found.values.toList()
    }

    fun localAddresses(): List<String> = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .filter { !it.isLoopbackAddress }
            .mapNotNull { it.hostAddress }
            .filter { it.startsWith("192.") || it.startsWith("10.") || it.startsWith("172.") }
            .distinct()
    }.getOrElse { emptyList() }

    fun tokenFor(serverId: String, code: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$serverId|$code|yorsh-v1".toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}

class BeaconSender(private val info: ServerInfo) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var socket: DatagramSocket? = null
    private var job: Job? = null

    fun start() {
        stop()
        val s = runCatching { DatagramSocket().apply { broadcast = true } }.getOrNull() ?: return
        socket = s
        job = scope.launch {
            val payload = Json.encodeToString(
                Beacon(info.id, info.name, info.port, info.code)
            ).toByteArray()
            val target = runCatching { InetAddress.getByName("255.255.255.255") }.getOrNull() ?: return@launch
            while (isActive) {
                runCatching {
                    s.send(DatagramPacket(payload, payload.size, target, LanDiscovery.DISCOVERY_PORT))
                }
                delay(1500)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        runCatching { socket?.close() }
        socket = null
    }
}
