package app.yorsh.net

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.yorsh.ServerInfo
import app.yorsh.appVersion
import app.yorsh.data.YorshStore
import app.yorsh.deviceLabel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class SyncManager(private val store: YorshStore) {
    var serverRunning by mutableStateOf(false)
        private set
    var serverCode by mutableStateOf("")
        private set
    var serverPort by mutableStateOf(0)
        private set
    var serverHosts by mutableStateOf<List<String>>(emptyList())
        private set

    var connected by mutableStateOf(false)
        private set
    var connectedName by mutableStateOf<String?>(null)
        private set
    var status by mutableStateOf("")
    var busy by mutableStateOf(false)
        private set

    private var server: SyncServer? = null
    private var client: SyncClient? = null
    private var autoPullJob: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val syncMutex = Mutex()

    private val deviceName: String
        get() = "${deviceLabel()} · Yorsh"

    fun startServer(): Boolean {
        if (serverRunning) return true
        val code = store.ensureServerCode()
        val settings = store.data.settings
        return try {
            val candidate = SyncServer(store, code, settings.serverId, deviceName, settings.port)
            val port = candidate.start()
            server = candidate
            serverRunning = true
            serverPort = port
            serverCode = code
            serverHosts = LanDiscovery.localAddresses()
            status = "Servidor ativo"
            if (port != settings.port) store.updateSettings { it.copy(port = port) }
            true
        } catch (t: Throwable) {
            serverRunning = false
            status = "Não foi possível iniciar: ${t.message}"
            false
        }
    }

    fun stopServer() {
        server?.stop()
        server = null
        serverRunning = false
        status = "Servidor desligado"
    }

    fun restartServerIfRunning() {
        if (!serverRunning) return
        server?.stop()
        serverRunning = false
        startServer()
    }

    fun startServerIfConfigured() {
        val settings = store.data.settings
        if (settings.autoStartServer && !serverRunning) startServer()
    }

    suspend fun pair(code: String, manualHost: String = ""): Boolean {
        if (busy) return false
        val clean = code.filter { it.isDigit() }
        if (clean.length != 6) {
            status = "Digite os 6 dígitos do servidor."
            return false
        }
        busy = true
        status = "Procurando servidor na rede…"
        return try {
            val target = withContext(Dispatchers.IO) {
                if (manualHost.isNotBlank()) {
                    ServerInfo(
                        id = "",
                        name = "Servidor",
                        port = store.data.settings.port,
                        code = clean,
                        host = manualHost.trim()
                    )
                } else {
                    LanDiscovery.discover(3000).firstOrNull { it.code == clean }
                }
            } ?: run {
                status = "Nenhum servidor achou o código $clean. Verifique a rede."
                return false
            }

            status = "Pareando com ${target.name}…"
            val response = SyncClient.pair(target.host, target.port, clean)
            client?.close()
            client = SyncClient(target.host, target.port, response.token, response.serverId)
            connected = true
            connectedName = response.name
            store.updateSettings {
                it.copy(
                    lastServerId = response.serverId,
                    lastServerName = response.name,
                    lastServerHost = target.host,
                    serverToken = response.token,
                    port = target.port
                )
            }
            status = "Conectado a ${response.name}"
            runCatching { fullSyncInternal() }
                .onFailure { status = "Conectado, mas a sincronização falhou: ${it.message}" }
            startAutoPull()
            true
        } catch (t: Throwable) {
            status = "Falha ao conectar: ${t.message}"
            connected = false
            false
        } finally {
            busy = false
        }
    }

    suspend fun autoConnect(): Boolean {
        val settings = store.data.settings
        if (!settings.autoConnect) return false
        val id = settings.lastServerId ?: return false
        val token = settings.serverToken ?: return false
        if (connected || busy) return false
        busy = true
        status = "Reconectando ao último servidor…"
        return try {
            val candidates = withContext(Dispatchers.IO) {
                val found = LanDiscovery.discover(1200).filter { it.id == id }
                if (found.isNotEmpty()) found
                else settings.lastServerHost?.let {
                    listOf(ServerInfo(id, settings.lastServerName ?: "Servidor", settings.port, "", host = it))
                } ?: emptyList()
            }
            var active: SyncClient? = null
            var activeName: String? = null
            for (candidate in candidates) {
                val attempt = runCatching {
                    val c = SyncClient(candidate.host, candidate.port, token, id)
                    c.library()
                    c
                }.getOrNull()
                if (attempt != null) {
                    active = attempt
                    activeName = candidate.name
                    break
                }
            }
            if (active == null) {
                status = "Servidor anterior indisponível."
                return false
            }
            client?.close()
            client = active
            connected = true
            connectedName = activeName?.takeIf { it.isNotBlank() } ?: settings.lastServerName ?: "servidor"
            status = "Conectado a ${connectedName ?: "servidor"}"
            runCatching { fullSyncInternal() }
            startAutoPull()
            true
        } catch (t: Throwable) {
            status = "Falha ao reconectar: ${t.message}"
            false
        } finally {
            busy = false
        }
    }

    suspend fun fullSync() {
        if (busy) return
        if (client == null) {
            status = "Conecte a um servidor primeiro."
            return
        }
        busy = true
        try {
            status = "Sincronizando…"
            fullSyncInternal()
            status = "Tudo sincronizado · ${appVersion()}"
        } catch (t: Throwable) {
            status = "Erro ao sincronizar: ${t.message}"
        } finally {
            busy = false
        }
    }

    private suspend fun fullSyncInternal() {
        syncMutex.withLock {
            val c = client ?: throw IllegalStateException("Sem conexão")
            val snapshot = store.snapshot()
            val merged = c.merge(snapshot)
            var sent = 0
            for (id in merged.missing) {
                val track = store.track(id) ?: continue
                val file = store.audioFile(track)
                if (!file.exists()) continue
                sent++
                status = "Enviando faixa $sent/${merged.missing.size}…"
                val bytes = withContext(Dispatchers.IO) { file.readBytes() }
                c.upload(track.id, track.ext, bytes)
            }
            store.mergePayload(merged.library)
            val remote = c.library()
            store.mergePayload(remote)
            val missing = remote.tracks.filter { !store.hasLocalFile(it) }
            for ((index, track) in missing.withIndex()) {
                status = "Baixando ${index + 1}/${missing.size} · ${track.title}"
                val bytes = c.download(track.id)
                store.importDownloaded(track, bytes)
            }
            if (missing.isNotEmpty()) status = "Sincronizado · ${missing.size} faixa(s) recebida(s)"
        }
    }

    private fun startAutoPull() {
        autoPullJob?.cancel()
        autoPullJob = scope.launch {
            while (isActive) {
                delay(20000)
                if (connected && !busy) {
                    runCatching { pullOnly() }
                }
            }
        }
    }

    private suspend fun pullOnly() {
        syncMutex.withLock {
            val c = client ?: return
            val remote = c.library()
            store.mergePayload(remote)
            val missing = remote.tracks.filter { !store.hasLocalFile(it) }
            if (missing.isEmpty()) return
            for ((index, track) in missing.withIndex()) {
                status = "Recebendo ${index + 1}/${missing.size} · ${track.title}"
                val bytes = c.download(track.id)
                store.importDownloaded(track, bytes)
            }
            status = "Sincronizado · ${missing.size} faixa(s) recebida(s)"
        }
    }

    fun disconnect() {
        autoPullJob?.cancel()
        autoPullJob = null
        client?.close()
        client = null
        connected = false
        connectedName = null
        status = "Desconectado"
    }

    fun shutdown() {
        disconnect()
        stopServer()
    }
}
