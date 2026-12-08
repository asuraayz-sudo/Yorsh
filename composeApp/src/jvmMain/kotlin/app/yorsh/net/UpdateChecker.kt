package app.yorsh.net

import app.yorsh.appVersion
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

@Serializable
data class GhAsset(
    val name: String = "",
    val browser_download_url: String = ""
)

@Serializable
data class GhRelease(
    val tag_name: String = "",
    val body: String? = null,
    val html_url: String = "",
    val assets: List<GhAsset> = emptyList()
)

data class UpdateInfo(
    val version: String,
    val notes: String,
    val apkUrl: String?,
    val pageUrl: String
)

object UpdateChecker {
    const val REPO = "asuraayz-sudo/Yorsh"
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun check(): UpdateInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val client = HttpClient(CIO) {
                install(HttpTimeout) { requestTimeoutMillis = 15000 }
            }
            try {
                val text = client.get("https://api.github.com/repos/$REPO/releases/latest") {
                    header("User-Agent", "Yorsh")
                    header("Accept", "application/vnd.github+json")
                }.bodyAsText()
                val release = json.decodeFromString<GhRelease>(text)
                val version = release.tag_name.removePrefix("v").trim()
                if (version.isBlank() || !isNewer(version, appVersion())) return@runCatching null
                val apk = release.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                    ?.browser_download_url
                    ?.ifBlank { null }
                    ?: "https://github.com/$REPO/releases/download/v$version/Yorsh.apk"
                UpdateInfo(
                    version = version,
                    notes = release.body.orEmpty(),
                    apkUrl = apk,
                    pageUrl = release.html_url.ifBlank { "https://github.com/$REPO/releases" }
                )
            } finally {
                client.close()
            }
        }.getOrNull()
    }

    fun isNewer(remote: String, current: String): Boolean {
        fun parts(value: String): List<Int> = value.split('.').map {
            it.filter { ch -> ch.isDigit() }.toIntOrNull() ?: 0
        }
        val a = parts(remote)
        val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }
}
