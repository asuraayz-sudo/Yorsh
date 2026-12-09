package app.yorsh.net

import app.yorsh.LibraryPayload
import app.yorsh.MergeResponse
import app.yorsh.PairRequest
import app.yorsh.PairResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class SyncClient(
    private val host: String,
    private val port: Int,
    private val token: String,
    private val serverId: String
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val client = HttpClient(CIO) {
        install(HttpTimeout) {
            requestTimeoutMillis = 600000
            connectTimeoutMillis = 8000
            socketTimeoutMillis = 600000
        }
    }

    private fun url(path: String) = "http://$host:$port$path"

    private suspend fun ensureOk(response: io.ktor.client.statement.HttpResponse) {
        val status = response.status.value
        if (status !in 200..299) {
            throw IllegalStateException("Servidor respondeu $status")
        }
    }

    suspend fun library(): LibraryPayload = withContext(Dispatchers.IO) {
        val response = client.get(url("/api/library")) {
            header("X-Yorsh-Token", token)
        }
        ensureOk(response)
        json.decodeFromString<LibraryPayload>(response.bodyAsText())
    }

    suspend fun merge(payload: LibraryPayload): MergeResponse = withContext(Dispatchers.IO) {
        val response = client.post(url("/api/merge")) {
            header("X-Yorsh-Token", token)
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(payload))
        }
        ensureOk(response)
        json.decodeFromString<MergeResponse>(response.bodyAsText())
    }

    suspend fun upload(trackId: String, ext: String, bytes: ByteArray) = withContext(Dispatchers.IO) {
        val response = client.put(url("/api/track/$trackId?ext=$ext")) {
            header("X-Yorsh-Token", token)
            contentType(ContentType.Application.OctetStream)
            setBody(bytes)
        }
        ensureOk(response)
    }

    suspend fun download(trackId: String): ByteArray = withContext(Dispatchers.IO) {
        val response = client.get(url("/api/track/$trackId")) {
            header("X-Yorsh-Token", token)
        }
        ensureOk(response)
        response.body<ByteArray>()
    }

    fun close() {
        client.close()
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        suspend fun pair(host: String, port: Int, code: String): PairResponse = withContext(Dispatchers.IO) {
            val client = HttpClient(CIO) {
                install(HttpTimeout) {
                    requestTimeoutMillis = 15000
                    connectTimeoutMillis = 6000
                }
            }
            try {
                val response = client.post("http://$host:$port/api/pair") {
                    contentType(ContentType.Application.Json)
                    setBody(json.encodeToString(PairRequest(code)))
                }
                if (response.status.value !in 200..299) {
                    throw IllegalStateException("Código recusado")
                }
                json.decodeFromString<PairResponse>(response.bodyAsText())
            } finally {
                client.close()
            }
        }
    }
}
