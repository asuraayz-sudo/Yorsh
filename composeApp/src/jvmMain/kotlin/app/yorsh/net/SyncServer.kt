package app.yorsh.net

import app.yorsh.LibraryPayload
import app.yorsh.MergeResponse
import app.yorsh.PairRequest
import app.yorsh.PairResponse
import app.yorsh.ServerInfo
import app.yorsh.appVersion
import app.yorsh.data.YorshStore
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.call
import io.ktor.server.cio.CIO
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.request.receive
import io.ktor.server.request.receiveText
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.routing
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class SyncServer(
    private val store: YorshStore,
    private val code: String,
    private val serverId: String,
    private val name: String,
    private val basePort: Int
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val token = LanDiscovery.tokenFor(serverId, code)
    private var engine: EmbeddedServer<*, *>? = null
    private var beacon: BeaconSender? = null

    var running = false
        private set

    var actualPort = basePort
        private set

    fun start(): Int {
        var attempt = 0
        while (attempt < 12) {
            val port = basePort + attempt
            val candidate = runCatching {
                embeddedServer(CIO, port = port, host = "0.0.0.0") { module(port) }
            }.getOrNull()
            if (candidate != null) {
                val started = runCatching { candidate.start(wait = false) }.isSuccess
                if (started) {
                    engine = candidate
                    actualPort = port
                    running = true
                    BeaconSender(ServerInfo(serverId, name, port, code, appVersion())).also {
                        it.start()
                        beacon = it
                    }
                    return port
                }
            }
            attempt++
        }
        throw IllegalStateException("Não foi possível abrir a porta do servidor")
    }

    fun stop() {
        beacon?.stop()
        beacon = null
        runCatching { engine?.stop(300, 1200) }
        engine = null
        running = false
    }

    private fun ApplicationCall.authed(): Boolean =
        request.headers["X-Yorsh-Token"] == token

    private fun Application.module(port: Int) {
        routing {
            get("/api/ping") {
                call.respondText(
                    json.encodeToString(ServerInfo(serverId, name, port, "", host = "")),
                    ContentType.Application.Json
                )
            }

            post("/api/pair") {
                val body = runCatching { call.receiveText() }.getOrDefault("")
                val request = runCatching { json.decodeFromString<PairRequest>(body) }.getOrNull()
                if (request == null || request.code.trim() != code) {
                    call.respondText("Código inválido", status = HttpStatusCode.Forbidden)
                    return@post
                }
                call.respondText(
                    json.encodeToString(PairResponse(token, serverId, name, port)),
                    ContentType.Application.Json
                )
            }

            get("/api/library") {
                if (!call.authed()) {
                    call.respond(HttpStatusCode.Unauthorized)
                    return@get
                }
                call.respondText(
                    json.encodeToString(store.libraryForServer()),
                    ContentType.Application.Json
                )
            }

            post("/api/merge") {
                if (!call.authed()) {
                    call.respond(HttpStatusCode.Unauthorized)
                    return@post
                }
                val body = runCatching { call.receiveText() }.getOrDefault("")
                val payload = runCatching { json.decodeFromString<LibraryPayload>(body) }.getOrNull()
                if (payload == null) {
                    call.respondText("Biblioteca inválida", status = HttpStatusCode.BadRequest)
                    return@post
                }
                store.mergePayload(payload)
                val library = store.libraryForServer()
                val missing = library.tracks.filter { !store.hasLocalFile(it) }.map { it.id }
                call.respondText(
                    json.encodeToString(MergeResponse(missing, library)),
                    ContentType.Application.Json
                )
            }

            put("/api/track/{id}") {
                if (!call.authed()) {
                    call.respond(HttpStatusCode.Unauthorized)
                    return@put
                }
                val id = call.parameters["id"] ?: run {
                    call.respondText("Requisição inválida", status = HttpStatusCode.BadRequest)
                    return@put
                }
                val ext = call.request.queryParameters["ext"] ?: "mp3"
                val bytes = runCatching { call.receive<ByteArray>() }.getOrNull()
                if (bytes == null || bytes.isEmpty()) {
                    call.respondText("Arquivo vazio", status = HttpStatusCode.BadRequest)
                    return@put
                }
                store.saveUploaded(id, bytes, ext)
                call.respondText("""{"ok":true}""", ContentType.Application.Json)
            }

            get("/api/track/{id}") {
                if (!call.authed()) {
                    call.respond(HttpStatusCode.Unauthorized)
                    return@get
                }
                val id = call.parameters["id"] ?: run {
                    call.respondText("Requisição inválida", status = HttpStatusCode.BadRequest)
                    return@get
                }
                val file = store.trackFile(id)
                if (file == null || !file.exists()) {
                    call.respond(HttpStatusCode.NotFound)
                    return@get
                }
                call.respondBytes(file.readBytes(), ContentType.Application.OctetStream)
            }
        }
    }
}
