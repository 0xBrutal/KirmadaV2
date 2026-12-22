package com.xbrutal.kirmada.utils

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class UpdateInfo(
    val tagName: String,
    val versionName: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val fileSize: Long
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(val updateInfo: UpdateInfo) : UpdateCheckResult()
    data class UpToDate(val currentVersion: String) : UpdateCheckResult()
    data class Error(val userMessage: String) : UpdateCheckResult()
}

object UpdateManager {
    private const val GITHUB_REPO_SLUG = "0xBrutal/KirmadaV2"
    private const val RELEASES_API_URL = "https://api.github.com/repos/$GITHUB_REPO_SLUG/releases/latest"

    private val updateHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", "Kirmada-App")
                    .header("Accept", "application/vnd.github+json")
                    .build()
                chain.proceed(request)
            }
            .build()
    }

    /**
     * Dynamically reads the installed app's versionName from PackageManager.
     */
    fun getAppVersionName(context: Context): String {
        return try {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            packageInfo.versionName ?: "1.2.0"
        } catch (_: Exception) {
            "1.2.0"
        }
    }

    /**
     * Fetches the latest release from GitHub API and checks if an update is available for the current installed version.
     */
    suspend fun checkForUpdates(context: Context): UpdateCheckResult = withContext(Dispatchers.IO) {
        val currentVersion = getAppVersionName(context)
        cleanUpOldApks(context, currentVersion)
        try {
            val request = Request.Builder()
                .url(RELEASES_API_URL)
                .build()

            val response = updateHttpClient.newCall(request).execute()
            if (!response.isSuccessful) {
                return@withContext when (response.code) {
                    404 -> UpdateCheckResult.Error("No releases found on GitHub repository")
                    403 -> UpdateCheckResult.Error("GitHub API rate limit exceeded. Try again later.")
                    else -> UpdateCheckResult.Error("GitHub API returned error code ${response.code}")
                }
            }

            val responseBody = response.body?.string() ?: return@withContext UpdateCheckResult.Error("Empty response from GitHub API")
            val jsonObject = JsonParser.parseString(responseBody).asJsonObject

            val tagName = jsonObject.get("tag_name")?.asString ?: return@withContext UpdateCheckResult.Error("Invalid release data")
            val versionName = tagName.removePrefix("v").removePrefix("V").trim()
            val releaseTitle = jsonObject.get("name")?.takeIf { !it.isJsonNull }?.asString ?: "Release $tagName"
            val releaseNotes = jsonObject.get("body")?.takeIf { !it.isJsonNull }?.asString ?: "No release notes provided."

            val assets = jsonObject.getAsJsonArray("assets") ?: return@withContext UpdateCheckResult.Error("Release has no assets attached")
            var apkUrl: String? = null
            var apkSize = 0L

            for (i in 0 until assets.size()) {
                val asset = assets.get(i).asJsonObject
                val name = asset.get("name")?.asString ?: ""
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = asset.get("browser_download_url")?.asString
                    apkSize = asset.get("size")?.asLong ?: 0L
                    break
                }
            }

            if (apkUrl.isNullOrBlank()) {
                return@withContext UpdateCheckResult.Error("Release $tagName has no APK asset attached")
            }

            val updateInfo = UpdateInfo(
                tagName = tagName,
                versionName = versionName,
                releaseTitle = releaseTitle,
                releaseNotes = releaseNotes,
                downloadUrl = apkUrl,
                fileSize = apkSize
            )

            if (isUpdateAvailable(currentVersion, versionName)) {
                UpdateCheckResult.UpdateAvailable(updateInfo)
            } else {
                UpdateCheckResult.UpToDate(currentVersion)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            UpdateCheckResult.Error("Network error checking for updates: ${e.localizedMessage ?: e.message}")
        }
    }

    /**
     * Compares two semantic version strings (e.g., "1.2.1" > "1.2.0").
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

    private fun getApkDirectory(context: Context): File {
        val apkDir = File(context.cacheDir, "apks")
        if (!apkDir.exists()) apkDir.mkdirs()
        return apkDir
    }

    /**
     * Checks if a valid cached APK file already exists for the given version.
     */
    fun getCachedApk(context: Context, versionName: String = "", expectedSize: Long = 0L): File? {
        val apkDir = getApkDirectory(context)
        val safeVersion = versionName.ifBlank { "latest" }.replace("[^a-zA-Z0-9._-]".toRegex(), "_")
        val targetFile = File(apkDir, "update_$safeVersion.apk")
        val fallbackFile = File(apkDir, "update.apk")

        val candidates = listOf(targetFile, fallbackFile)
        for (candidate in candidates) {
            if (candidate.exists() && candidate.isFile && candidate.length() > 0L) {
                if (expectedSize <= 0L || candidate.length() == expectedSize) {
                    return candidate
                }
            }
        }
        return null
    }

    /**
     * Cleans up old or obsolete APK files in cache to save disk space.
     */
    fun cleanUpOldApks(context: Context, currentVersion: String = getAppVersionName(context)) {
        try {
            val apkDir = File(context.cacheDir, "apks")
            if (!apkDir.exists() || !apkDir.isDirectory) return

            val files = apkDir.listFiles() ?: return
            for (file in files) {
                if (!file.isFile) continue
                val name = file.name
                if (name.endsWith(".tmp")) {
                    if (System.currentTimeMillis() - file.lastModified() > TimeUnit.DAYS.toMillis(1)) {
                        file.delete()
                    }
                    continue
                }
                if (name.startsWith("update_") && name.endsWith(".apk")) {
                    val fileVersion = name.removePrefix("update_").removeSuffix(".apk").replace("_", ".")
                    if (!isUpdateAvailable(currentVersion, fileVersion)) {
                        file.delete()
                    }
                } else if (name == "update.apk") {
                    file.delete()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Downloads the APK file to cache directory with live progress callback.
     * Uses version-aware cache check to avoid re-downloading if already present.
     */
    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        versionName: String = "",
        expectedSize: Long = 0L,
        onProgress: (progress: Float, downloadedBytes: Long, totalBytes: Long) -> Unit
    ): File? = withContext(Dispatchers.IO) {
        val cached = getCachedApk(context, versionName, expectedSize)
        if (cached != null) {
            val len = cached.length()
            onProgress(1f, len, len)
            return@withContext cached
        }

        try {
            val apkDir = getApkDirectory(context)
            val safeVersion = versionName.ifBlank { "latest" }.replace("[^a-zA-Z0-9._-]".toRegex(), "_")
            val targetFile = File(apkDir, "update_$safeVersion.apk")
            val tempFile = File(apkDir, "update_$safeVersion.apk.tmp")

            if (tempFile.exists()) tempFile.delete()
            if (targetFile.exists()) targetFile.delete()

            val request = Request.Builder().url(downloadUrl).build()
            val response = updateHttpClient.newCall(request).execute()
            if (!response.isSuccessful) return@withContext null

            val body = response.body ?: return@withContext null
            val totalBytes = body.contentLength()

            body.byteStream().use { inputStream ->
                FileOutputStream(tempFile).use { outputStream ->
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

            if (tempFile.exists() && tempFile.length() > 0L) {
                tempFile.renameTo(targetFile)
                targetFile
            } else {
                null
            }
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
