package app.yorsh.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.yorsh.AppData
import app.yorsh.Disc
import app.yorsh.DiscType
import app.yorsh.Folder
import app.yorsh.GoogleAccount
import app.yorsh.LibraryPayload
import app.yorsh.Profile
import app.yorsh.Settings
import app.yorsh.Track
import app.yorsh.appDataDir
import app.yorsh.net.SyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import java.io.File
import java.util.UUID

class YorshStore {
    private val root = File(appDataDir()).apply { mkdirs() }
    val audioDir = File(root, "audio").apply { mkdirs() }
    private val jsonFile = File(root, "library.json")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = false }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    var data by mutableStateOf(AppData())
        private set

    var ready by mutableStateOf(false)
        private set

    val player = PlayerController(this)
    val sync = SyncManager(this)

    init {
        load()
    }

    private fun load() {
        val loaded = runCatching {
            if (jsonFile.exists()) json.decodeFromString<AppData>(jsonFile.readText()) else AppData()
        }.getOrElse { AppData() }
        val settings = loaded.settings
        val fixedSettings = settings.copy(
            serverCode = if (settings.serverCode.length == 6) settings.serverCode else randomCode(),
            serverId = settings.serverId.ifBlank { UUID.randomUUID().toString() }
        )
        data = loaded.copy(settings = fixedSettings)
        if (fixedSettings != settings) persist(data)
        ready = true
    }

    private fun persist(snapshot: AppData) {
        scope.launch(Dispatchers.IO) {
            runCatching {
                val tmp = File(root, "library.json.tmp")
                tmp.writeText(json.encodeToString(snapshot))
                if (jsonFile.exists()) jsonFile.delete()
                tmp.renameTo(jsonFile)
            }
        }
    }

    private fun commit(next: AppData) {
        data = next
        persist(next)
    }

    private fun now() = System.currentTimeMillis()

    private fun randomCode(): String = (100000..999999).random().toString()

    fun ensureServerCode(): String {
        val current = data.settings.serverCode
        if (current.length == 6) return current
        val code = randomCode()
        commit(data.copy(settings = data.settings.copy(serverCode = code)))
        return code
    }

    fun renewServerCode(): String {
        val code = randomCode()
        commit(data.copy(settings = data.settings.copy(serverCode = code)))
        sync.restartServerIfRunning()
        return code
    }

    fun updateSettings(block: (Settings) -> Settings) {
        commit(data.copy(settings = block(data.settings)))
    }

    fun saveProfile(account: GoogleAccount?, name: String, avatar: String?, provider: String, email: String?) {
        val profile = Profile(
            id = account?.id ?: UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "Ouvinte" },
            avatar = avatar,
            email = account?.email ?: email,
            provider = provider
        )
        commit(data.copy(profile = profile))
    }

    fun updateProfile(name: String, avatar: String?, email: String?, provider: String?) {
        val p = data.profile ?: return
        commit(data.copy(profile = p.copy(name = name.trim().ifBlank { p.name }, avatar = avatar, email = email, provider = provider ?: p.provider)))
    }

    fun signOut() {
        commit(data.copy(profile = null))
    }

    fun createFolder(name: String, image: String?): Folder {
        val folder = Folder(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "Nova pasta" },
            image = image,
            createdAt = now()
        )
        commit(data.copy(folders = data.folders + folder))
        return folder
    }

    fun renameFolder(id: String, name: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        commit(data.copy(folders = data.folders.map { if (it.id == id) it.copy(name = clean) else it }))
    }

    fun setFolderImage(id: String, image: String?) {
        commit(data.copy(folders = data.folders.map { if (it.id == id) it.copy(image = image) else it }))
    }

    fun deleteFolder(id: String) {
        val discs = data.discs.filter { it.folderId == id }
        val discIds = discs.map { it.id }.toSet()
        val gone = data.tracks.filter { it.discId in discIds }
        gone.forEach { audioFile(it).delete() }
        val tomb = (listOf(id) + discIds + gone.map { it.id })
        commit(
            data.copy(
                folders = data.folders.filterNot { it.id == id },
                discs = data.discs.filterNot { it.folderId == id },
                tracks = data.tracks.filterNot { it.discId in discIds },
                deleted = (data.deleted + tomb).distinct().takeLast(2000)
            )
        )
    }

    fun createDisc(folderId: String, name: String, type: DiscType, image: String?): Disc? {
        if (data.folders.none { it.id == folderId }) return null
        val disc = Disc(
            id = UUID.randomUUID().toString(),
            folderId = folderId,
            name = name.trim().ifBlank { "Novo disco" },
            type = type,
            image = image,
            createdAt = now()
        )
        commit(data.copy(discs = data.discs + disc))
        return disc
    }

    fun renameDisc(id: String, name: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        commit(data.copy(discs = data.discs.map { if (it.id == id) it.copy(name = clean) else it }))
    }

    fun setDiscType(id: String, type: DiscType) {
        commit(data.copy(discs = data.discs.map { if (it.id == id) it.copy(type = type) else it }))
    }

    fun setDiscImage(id: String, image: String?) {
        commit(data.copy(discs = data.discs.map { if (it.id == id) it.copy(image = image) else it }))
    }

    fun deleteDisc(id: String) {
        val gone = data.tracks.filter { it.discId == id }
        gone.forEach { audioFile(it).delete() }
        commit(
            data.copy(
                discs = data.discs.filterNot { it.id == id },
                tracks = data.tracks.filterNot { it.discId == id },
                deleted = (data.deleted + listOf(id) + gone.map { it.id }).distinct().takeLast(2000)
            )
        )
    }

    fun addTrack(discId: String, sourcePath: String, titleOverride: String? = null): Track? {
        val disc = data.discs.firstOrNull { it.id == discId } ?: return null
        val source = File(sourcePath)
        if (!source.exists() || !source.isFile) return null
        val id = UUID.randomUUID().toString()
        val ext = source.extension.lowercase().ifBlank { "mp3" }
        val dest = File(audioDir, "$id.$ext")
        val copied = runCatching { source.copyTo(dest, overwrite = true) }.isSuccess
        if (!copied) return null

        var title = titleOverride?.trim().orEmpty()
        var artist = ""
        var duration = 0L
        runCatching {
            val audio = AudioFileIO.read(dest)
            val tag = audio.tag
            if (title.isBlank()) title = tag?.getFirst(FieldKey.TITLE)?.trim().orEmpty()
            artist = tag?.getFirst(FieldKey.ARTIST)?.trim().orEmpty()
            duration = (audio.audioHeader?.trackLength?.toLong() ?: 0L) * 1000L
        }
        if (title.isBlank()) title = source.nameWithoutExtension
        val takes = data.tracks.count { it.discId == discId && it.title.equals(title, ignoreCase = true) }
        val take = if (disc.type == DiscType.WORK) takes + 1 else 1
        val track = Track(
            id = id,
            discId = discId,
            title = title,
            artist = artist,
            file = dest.name,
            ext = ext,
            durationMs = duration,
            size = dest.length(),
            take = take,
            uploadedAt = now()
        )
        commit(data.copy(tracks = data.tracks + track))
        return track
    }

    fun renameTrack(id: String, title: String) {
        val clean = title.trim()
        if (clean.isBlank()) return
        commit(data.copy(tracks = data.tracks.map { if (it.id == id) it.copy(title = clean) else it }))
    }

    fun deleteTrack(id: String) {
        data.tracks.firstOrNull { it.id == id }?.let { audioFile(it).delete() }
        commit(
            data.copy(
                tracks = data.tracks.filterNot { it.id == id },
                deleted = (data.deleted + id).distinct().takeLast(2000)
            )
        )
    }

    fun track(id: String?): Track? = data.tracks.firstOrNull { it.id == id }

    fun audioFile(track: Track): File = File(audioDir, track.file)

    fun hasLocalFile(track: Track): Boolean = audioFile(track).exists()

    fun tracksOfDisc(discId: String): List<Track> = data.tracks.filter { it.discId == discId }

    fun discsOfFolder(folderId: String): List<Disc> = data.discs.filter { it.folderId == folderId }

    fun folder(id: String?): Folder? = data.folders.firstOrNull { it.id == id }

    fun disc(id: String?): Disc? = data.discs.firstOrNull { it.id == id }

    fun snapshot(): LibraryPayload = LibraryPayload(
        serverId = data.settings.serverId,
        folders = data.folders,
        discs = data.discs,
        tracks = data.tracks,
        deleted = data.deleted
    )

    fun libraryForServer(): LibraryPayload = snapshot()

    suspend fun mergePayload(payload: LibraryPayload) = withContext(Dispatchers.Main.immediate) {
        val deleted = (data.deleted + payload.deleted).distinct().takeLast(2000)
        val gone = deleted.toSet()
        val removed = data.tracks.filter { it.id in gone }
        withContext(Dispatchers.IO) { removed.forEach { runCatching { audioFile(it).delete() } } }

        val folders = data.folders.filterNot { it.id in gone }.toMutableList()
        payload.folders.filterNot { it.id in gone }.forEach { incoming ->
            val index = folders.indexOfFirst { it.id == incoming.id }
            if (index < 0) folders.add(incoming)
            else if (folders[index].name.isBlank()) folders[index] = incoming
        }
        val folderIds = folders.map { it.id }.toSet()
        val discs = data.discs.filterNot { it.id in gone }.toMutableList()
        payload.discs.filter { it.folderId in folderIds && it.id !in gone }.forEach { incoming ->
            val index = discs.indexOfFirst { it.id == incoming.id }
            if (index < 0) discs.add(incoming)
            else if (discs[index].name.isBlank()) discs[index] = incoming
        }
        val discIds = discs.map { it.id }.toSet()
        val tracks = data.tracks.filterNot { it.id in gone }.toMutableList()
        payload.tracks.filter { it.discId in discIds && it.id !in gone }.forEach { incoming ->
            val index = tracks.indexOfFirst { it.id == incoming.id }
            if (index < 0) {
                tracks.add(incoming.copy(file = "${incoming.id}.${incoming.ext.ifBlank { "mp3" }}"))
            } else if (tracks[index].durationMs <= 0 && incoming.durationMs > 0) {
                tracks[index] = tracks[index].copy(durationMs = incoming.durationMs)
            }
        }
        commit(data.copy(folders = folders, discs = discs, tracks = tracks, deleted = deleted))
    }

    suspend fun saveUploaded(trackId: String, bytes: ByteArray, ext: String) = withContext(Dispatchers.Main.immediate) {
        val t = data.tracks.firstOrNull { it.id == trackId } ?: return@withContext
        val name = "${t.id}.${ext.ifBlank { t.ext.ifBlank { "mp3" } }}"
        val file = File(audioDir, name)
        withContext(Dispatchers.IO) { file.writeBytes(bytes) }
        commit(data.copy(tracks = data.tracks.map { if (it.id == t.id) it.copy(file = name, size = file.length()) else it }))
    }

    suspend fun importDownloaded(meta: Track, bytes: ByteArray) = withContext(Dispatchers.Main.immediate) {
        val ext = meta.ext.ifBlank { "mp3" }
        val file = File(audioDir, "${meta.id}.$ext")
        withContext(Dispatchers.IO) { file.writeBytes(bytes) }
        val fixed = meta.copy(file = file.name, size = file.length())
        commit(data.copy(tracks = data.tracks.map { if (it.id == fixed.id) fixed else it }))
    }

    fun localTrackFor(meta: Track): Track? = data.tracks.firstOrNull { it.id == meta.id }

    fun trackFile(trackId: String): File? = data.tracks.firstOrNull { it.id == trackId }?.let { audioFile(it) }

    fun totalSizeBytes(): Long = data.tracks.sumOf { it.size }
}
