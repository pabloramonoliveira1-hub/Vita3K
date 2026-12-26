package org.vita3k.emulator.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class VitaDbHomebrewItem(
    val id: String,
    val name: String,
    val author: String,
    val description: String,
    val downloadUrl: String,
    val iconUrl: String,
    val isCachedOffline: Boolean
)
object VitaDbOfflineManager {
             private val VITADB_API_URL = listOf("https://aphorosv-api", "onrender", "com/api/vitadb").joinToString(".")
    private val VITADB_MIRROR_URL = listOf("https://rinnegatamante", "eu/vitadb/list_hbs_json.php").joinToString(".")
    private val VITADB_ICONS_BASE_URL = listOf("https://rinnegatamante", "eu/vitadb/icons/").joinToString(".")
    fun getCacheDir(context: Context): File {
        val dir = File(context.filesDir, "vitadb_cache")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getCachedVpkFile(context: Context, homebrewId: String): File {
        val safeId = homebrewId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(getCacheDir(context), "$safeId.vpk")
    }

    fun isAvailableOffline(context: Context, homebrewId: String): Boolean {
        val file = getCachedVpkFile(context, homebrewId)
        return file.exists() && file.length() > 1024L
    }

    private fun downloadJsonFromUrl(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 30000
            readTimeout = 30000
            setRequestProperty("User-Agent", "Mozilla/5.0 (Android; CetusX)")
            setRequestProperty("Accept", "application/json, text/plain, */*")
        }
        return try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.use {
                    BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText()
                }
            } else ""
        } finally {
            conn.disconnect()
        }
    }

    suspend fun fetchCatalog(context: Context): List<VitaDbHomebrewItem> = withContext(Dispatchers.IO) {
        val cacheIndexFile = File(getCacheDir(context), "catalog_index.json")
        var rawJson = ""

        try {
            rawJson = downloadJsonFromUrl(VITADB_API_URL)
            if (rawJson.isBlank() || !rawJson.trimStart().startsWith("[")) {
                rawJson = downloadJsonFromUrl(VITADB_MIRROR_URL)
            }
            if (rawJson.trimStart().startsWith("[")) {
                cacheIndexFile.writeText(rawJson)
            }
        } catch (_: Exception) {
            if (cacheIndexFile.exists()) {
                rawJson = cacheIndexFile.readText()
            }
        }

        if (rawJson.isBlank() && cacheIndexFile.exists()) {
            rawJson = cacheIndexFile.readText()
        }
        if (rawJson.isBlank()) return@withContext emptyList()

        parseCatalogJson(context, rawJson)
    }
    private fun parseCatalogJson(context: Context, rawJson: String): List<VitaDbHomebrewItem> {
        return try {
            val array = JSONArray(rawJson)
            val result = mutableListOf<VitaDbHomebrewItem>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id", obj.optString("titleid", "hb_$i"))
                val name = obj.optString("name", "").trim()
                val downloadUrl = obj.optString("url", "").trim()
                if (name.isEmpty() || downloadUrl.isEmpty()) continue

                val author = obj.optString("author", "Comunidade Vita")
                val desc = obj.optString("description", "Homebrew / Fan-Port PS Vita")
                val icon = obj.optString("icon", "")
                val fullIcon = if (icon.startsWith("http")) icon
                else if (icon.isNotBlank()) "https://rinnegatamante.it/vitadb/icons/$icon"
                else ""

                result.add(
                    VitaDbHomebrewItem(
                        id = id,
                        name = name,
                        author = author,
                        description = desc,
                        downloadUrl = downloadUrl,
                        iconUrl = fullIcon,
                        isCachedOffline = isAvailableOffline(context, id)
                    )
                )
            }
            // Prioriza no topo os que já estão baixados offline no aparelho
            result.sortedByDescending { it.isCachedOffline }
        } catch (_: Exception) {
            emptyList()
        }
    }
    suspend fun downloadOrGetOfflineVpk(
        context: Context,
        item: VitaDbHomebrewItem,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val targetFile = getCachedVpkFile(context, item.id)
        if (targetFile.exists() && targetFile.length() > 1024L) {
            onProgress(1f)
            return@withContext Result.success(targetFile)
        }

        val tempFile = File(getCacheDir(context), "${targetFile.name}.tmp")
        try {
            val conn = (URL(item.downloadUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15000
                readTimeout = 20000
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                return@withContext Result.failure(Exception("Erro HTTP $code ao baixar ${item.name}"))
            }

            val totalBytes = conn.contentLength.toLong()
            BufferedInputStream(conn.inputStream).use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(8192)
                    var downloaded = 0L
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0) {
                            onProgress((downloaded.toFloat() / totalBytes).coerceIn(0f, 0.99f))
                        }
                    }
                    output.flush()
                }
            }
            conn.disconnect()

            if (targetFile.exists()) targetFile.delete()
            tempFile.renameTo(targetFile)
            onProgress(1f)
            Result.success(targetFile)
        } catch (e: Exception) {
            if (tempFile.exists()) tempFile.delete()
            Result.failure(Exception("Sem conexão ou falha no download: ${e.message}"))
        }
    }
    fun installVpkFile(context: Context, vpkFile: File): Result<Unit> {
        return try {
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                vpkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/octet-stream")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("Arquivo salvo em ${vpkFile.absolutePath}. Instale pelo botão '+' na tela inicial."))
        }
    }
}
