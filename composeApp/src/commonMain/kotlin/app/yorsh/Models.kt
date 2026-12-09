package app.yorsh

import kotlinx.serialization.Serializable

@Serializable
enum class DiscType { EP, SINGLE, ALBUM, WORK }

@Serializable
data class Profile(
    val id: String,
    val name: String,
    val avatar: String? = null,
    val email: String? = null,
    val provider: String = "offline"
)

@Serializable
data class Folder(
    val id: String,
    val name: String,
    val image: String? = null,
    val createdAt: Long = 0L
)

@Serializable
data class Disc(
    val id: String,
    val folderId: String,
    val name: String,
    val type: DiscType = DiscType.SINGLE,
    val image: String? = null,
    val createdAt: Long = 0L
)

@Serializable
data class Track(
    val id: String,
    val discId: String,
    val title: String,
    val artist: String = "",
    val file: String,
    val ext: String = "mp3",
    val durationMs: Long = 0L,
    val size: Long = 0L,
    val take: Int = 1,
    val uploadedAt: Long = 0L
)

@Serializable
data class Settings(
    val serverCode: String = "",
    val serverId: String = "",
    val port: Int = 47821,
    val autoStartServer: Boolean = false,
    val autoConnect: Boolean = false,
    val lastServerId: String? = null,
    val lastServerName: String? = null,
    val lastServerHost: String? = null,
    val serverToken: String? = null,
    val googleClientId: String = ""
)

@Serializable
data class AppData(
    val profile: Profile? = null,
    val folders: List<Folder> = emptyList(),
    val discs: List<Disc> = emptyList(),
    val tracks: List<Track> = emptyList(),
    val deleted: List<String> = emptyList(),
    val settings: Settings = Settings()
)

@Serializable
data class ServerInfo(
    val id: String,
    val name: String,
    val port: Int,
    val code: String = "",
    val version: String = "0.0.1",
    val host: String = ""
)

@Serializable
data class PairRequest(val code: String)

@Serializable
data class PairResponse(
    val token: String,
    val serverId: String,
    val name: String,
    val port: Int
)

@Serializable
data class LibraryPayload(
    val serverId: String = "",
    val folders: List<Folder> = emptyList(),
    val discs: List<Disc> = emptyList(),
    val tracks: List<Track> = emptyList(),
    val deleted: List<String> = emptyList()
)

@Serializable
data class MergeResponse(
    val missing: List<String> = emptyList(),
    val library: LibraryPayload = LibraryPayload()
)

@Serializable
data class Beacon(
    val id: String,
    val name: String,
    val port: Int,
    val code: String
)
