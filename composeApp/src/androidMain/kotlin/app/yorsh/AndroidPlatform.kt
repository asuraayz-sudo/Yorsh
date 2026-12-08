package app.yorsh

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import android.util.Base64

actual fun appDataDir(): String = AndroidContext.app.filesDir.absolutePath
actual fun appVersion(): String = BuildConfig.VERSION_NAME
actual fun platformLabel(): String = "Android"
actual fun deviceLabel(): String = "${Build.MANUFACTURER} ${Build.MODEL}".trim().replaceFirstChar { it.uppercase() }

actual fun createAudioPlayer(): AudioPlayer = ExoAudioPlayer()

actual fun decodeImageData(dataUrl: String?): ImageBitmap? {
    if (dataUrl.isNullOrBlank()) return null
    return runCatching {
        val payload = if (dataUrl.contains(',')) dataUrl.substringAfter(',') else dataUrl
        val bytes = Base64.decode(payload, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()
}

actual fun imageToDataUrl(path: String): String? {
    return runCatching {
        val original = BitmapFactory.decodeFile(path) ?: return null
        val orientation = runCatching {
            ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        }
        val rotated = if (orientation == ExifInterface.ORIENTATION_NORMAL) original
        else Bitmap.createBitmap(original, 0, 0, original.width, original.height, matrix, true)
        val side = minOf(rotated.width, rotated.height)
        val cropped = Bitmap.createBitmap(rotated, (rotated.width - side) / 2, (rotated.height - side) / 2, side, side)
        val scaled = Bitmap.createScaledBitmap(cropped, 512, 512, true)
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
        "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }.getOrNull()
}

actual fun audioDurationMs(path: String): Long {
    return runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(path)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } finally {
            retriever.release()
        }
    }.getOrDefault(0L)
}

actual suspend fun googleSignIn(clientId: String): GoogleResult {
    if (clientId.isBlank()) {
        return GoogleResult(error = "O login com Google precisa de um Web Client ID. Configure em Ajustes. No Windows, use o modo offline.")
    }
    return try {
        val activity = AndroidContext.activity
        val credentialManager = CredentialManager.create(activity)
        val option = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(false)
            .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val result = credentialManager.getCredential(context = activity, request = request)
        val credential = result.credential
        if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val google = GoogleIdTokenCredential.createFrom(credential.data)
            val payload = parseJwt(google.idToken)
            val name = google.displayName?.takeIf { it.isNotBlank() }
                ?: payload?.optString("name")?.takeIf { it.isNotBlank() }
                ?: "Ouvinte"
            val email = google.id.takeIf { it.contains('@') } ?: payload?.optString("email")
            val sub = payload?.optString("sub")?.takeIf { it.isNotBlank() } ?: email ?: name
            val picture = google.profilePictureUri?.toString()
                ?: payload?.optString("picture")?.takeIf { it.isNotBlank() }
            val avatar = withContext(Dispatchers.IO) {
                picture?.let { url ->
                    runCatching {
                        val bytes = URL(url).openStream().use { it.readBytes() }
                        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        if (bitmap == null) null else {
                            val side = minOf(bitmap.width, bitmap.height)
                            val cropped = Bitmap.createBitmap(bitmap, (bitmap.width - side) / 2, (bitmap.height - side) / 2, side, side)
                            val scaled = Bitmap.createScaledBitmap(cropped, 512, 512, true)
                            val out = ByteArrayOutputStream()
                            scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
                            "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                        }
                    }.getOrNull()
                }
            }
            GoogleResult(GoogleAccount(id = sub, name = name, email = email, avatar = avatar))
        } else {
            GoogleResult(error = "O Google devolveu uma credencial inesperada.")
        }
    } catch (t: Throwable) {
        GoogleResult(error = t.message?.takeIf { it.isNotBlank() } ?: "Não foi possível entrar com o Google.")
    }
}

private fun parseJwt(token: String): JSONObject? = runCatching {
    val payload = token.split('.').getOrNull(1) ?: return null
    val json = String(Base64.decode(payload, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING))
    JSONObject(json)
}.getOrNull()

actual suspend fun downloadAndInstallApk(url: String, fileName: String): String = withContext(Dispatchers.IO) {
    try {
        val context = AndroidContext.app
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val apk = File(dir, fileName)
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 15000
            readTimeout = 120000
            setRequestProperty("User-Agent", "Yorsh")
        }
        connection.connect()
        if (connection.responseCode !in 200..299) {
            return@withContext "Falha no download (${connection.responseCode})."
        }
        connection.inputStream.use { input -> apk.outputStream().use { output -> input.copyTo(output) } }
        withContext(Dispatchers.Main) {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
        "Download concluído. Confirme a instalação para atualizar por cima."
    } catch (t: Throwable) {
        "Erro ao baixar: ${t.message}"
    }
}

actual fun openExternal(url: String) {
    runCatching {
        val context = AndroidContext.app
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled = enabled, onBack = onBack)
}

@Composable
actual fun rememberAudioPicker(onResult: (List<String>) -> Unit): () -> Unit {
    val context = LocalContext.current
    val current by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val paths = uris.mapNotNull { copyToCache(context, it, "audio") }
        current(paths)
    }
    return { launcher.launch(arrayOf("audio/*")) }
}

@Composable
actual fun rememberImagePicker(onResult: (String?) -> Unit): () -> Unit {
    val context = LocalContext.current
    val current by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        current(uri?.let { copyToCache(context, it, "image") })
    }
    return { launcher.launch(arrayOf("image/*")) }
}

private fun copyToCache(context: android.content.Context, uri: Uri, prefix: String): String? {
    return runCatching {
        val displayName = context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
        }
        var ext = displayName?.substringAfterLast('.', "")?.lowercase().orEmpty()
        if (ext.isBlank() || ext.length > 5) {
            ext = when (context.contentResolver.getType(uri)) {
                "audio/mpeg" -> "mp3"
                "audio/mp4", "audio/x-m4a", "audio/m4a" -> "m4a"
                "audio/wav", "audio/x-wav" -> "wav"
                "audio/flac", "audio/x-flac" -> "flac"
                "audio/ogg", "audio/opus" -> "ogg"
                "image/png" -> "png"
                "image/webp" -> "webp"
                else -> if (prefix == "image") "jpg" else "mp3"
            }
        }
        val file = File(context.cacheDir, "$prefix-${UUID.randomUUID()}.$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
        if (file.exists() && file.length() > 0) file.absolutePath else null
    }.getOrNull()
}
