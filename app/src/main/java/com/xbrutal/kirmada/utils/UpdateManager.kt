package com.xbrutal.kirmada.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.google.gson.JsonParser
import com.xbrutal.core.Utils.Client
import com.xbrutal.core.Utils.DNSOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

data class UpdateInfo(
    val tagName: String,
    val versionName: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val fileSize: Long
)

object UpdateManager {
    private const val GITHUB_REPO_SLUG = "xbrutal/KirmadaV2"
    private const val RELEASES_API_URL = "https://api.github.com/repos/$GITHUB_REPO_SLUG/releases/latest"

    private fun getOkHttpClient() = run {
        if (Client.client == null) {
            Client.GenHttpClient(DNSOptions.SYSTEM)
        }
        Client.client
    }

    /**
     * Fetches the latest release from GitHub Releases API.
     * Returns null if no release or valid APK asset is found or on network error.
     */
    suspend fun fetchLatestRelease(): UpdateInfo? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(RELEASES_API_URL)
                .header("Accept", "application/vnd.github+json")
                .build()

            val response = getOkHttpClient().newCall(request).execute()
            if (!response.isSuccessful) return@withContext null

            val responseBody = response.body?.string() ?: return@withContext null
            val jsonObject = JsonParser.parseString(responseBody).asJsonObject

            val tagName = jsonObject.get("tag_name")?.asString ?: return@withContext null
            val versionName = tagName.removePrefix("v").removePrefix("V").trim()
            val releaseTitle = jsonObject.get("name")?.takeIf { !it.isJsonNull }?.asString ?: "Release $tagName"
            val releaseNotes = jsonObject.get("body")?.takeIf { !it.isJsonNull }?.asString ?: "No release notes provided."

            val assets = jsonObject.getAsJsonArray("assets") ?: return@withContext null
            var apkUrl: String? = null
            var apkSize: Long = 0L

            for (i in 0 until assets.size()) {
                val asset = assets.get(i).asJsonObject
                val name = asset.get("name")?.asString ?: ""
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = asset.get("browser_download_url")?.asString
                    apkSize = asset.get("size")?.asLong ?: 0L
                    break
                }
            }

            if (apkUrl.isNullOrBlank()) return@withContext null

            UpdateInfo(
                tagName = tagName,
                versionName = versionName,
                releaseTitle = releaseTitle,
                releaseNotes = releaseNotes,
                downloadUrl = apkUrl,
                fileSize = apkSize
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Compares two semantic version strings (e.g., "1.0.1" > "1.0.0").
     * Returns true if latestVersion is strictly greater than currentVersion.
     */
    fun isUpdateAvailable(currentVersion: String, latestVersion: String): Boolean {
        try {
            val currentParts = currentVersion.removePrefix("v").removePrefix("V")
                .split(".", "-").mapNotNull { it.toIntOrNull() }
            val latestParts = latestVersion.removePrefix("v").removePrefix("V")
                .split(".", "-").mapNotNull { it.toIntOrNull() }

            val maxLen = maxOf(currentParts.size, latestParts.size)
            for (i in 0 until maxLen) {
                val curr = currentParts.getOrElse(i) { 0 }
                val late = latestParts.getOrElse(i) { 0 }
                if (late > curr) return true
                if (late < curr) return false
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return false
    }

    /**
     * Downloads the APK file to cache directory with live progress callback.
     */
    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        onProgress: (progress: Float, downloadedBytes: Long, totalBytes: Long) -> Unit
    ): File? = withContext(Dispatchers.IO) {
        try {
            val apkDir = File(context.cacheDir, "apks")
            if (!apkDir.exists()) apkDir.mkdirs()

            val targetFile = File(apkDir, "update.apk")
            if (targetFile.exists()) targetFile.delete()

            val request = Request.Builder().url(downloadUrl).build()
            val response = getOkHttpClient().newCall(request).execute()
            if (!response.isSuccessful) return@withContext null

            val body = response.body ?: return@withContext null
            val totalBytes = body.contentLength()

            body.byteStream().use { inputStream ->
                FileOutputStream(targetFile).use { outputStream ->
                    val buffer = ByteArray(8192)
                    var bytesRead: Int
                    var downloadedBytes = 0L

                    while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                        outputStream.write(buffer, 0, bytesRead)
                        downloadedBytes += bytesRead
                        val progress = if (totalBytes > 0) downloadedBytes.toFloat() / totalBytes.toFloat() else 0f
                        onProgress(progress.coerceIn(0f, 1f), downloadedBytes, totalBytes)
                    }
                    outputStream.flush()
                }
            }

            targetFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Prompts for unknown app sources permission if required on API 26+, or directly launches APK installation.
     */
    fun installApk(context: Context, apkFile: File) {
        try {
            if (!context.packageManager.canRequestPackageInstalls()) {
                val permissionIntent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(permissionIntent)
                return
            }

            val authority = "${context.packageName}.fileprovider"
            val apkUri: Uri = FileProvider.getUriForFile(context, authority, apkFile)

            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            context.startActivity(installIntent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
