
package com.vocab.app

import android.app.DownloadManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

object UpdateManager {

    private const val PREFS = "vocab_update"

    private const val KEY_LAST_CHECK = "last_check"
    private const val KEY_AUTO_CHECK = "auto_check"
    private const val KEY_PENDING_VERSION = "pending_version"
    private const val KEY_PENDING_FILE = "pending_file"
    private const val KEY_DOWNLOAD_ID = "download_id"

    private const val API_URL =
        "https://api.github.com/repos/how-527/VocabApp/releases/latest"

    private const val CHANNEL_ID = "vocab_update"
    private const val NOTIFICATION_ID = 1001

    data class ReleaseInfo(
        val version: String,
        val downloadUrl: String,
        val releaseUrl: String,
        val digest: String?
    )

    // ==============================
    // 版本與下載狀態
    // ==============================

    fun getPendingVersion(context: Context): String? {
        return prefs(context).getString(KEY_PENDING_VERSION, null)
    }

    fun getPendingFile(context: Context): File? {
        val path = prefs(context).getString(KEY_PENDING_FILE, null)
            ?: return null

        return File(path).takeIf {
            it.exists() && it.length() > 0
        }
    }

    fun getReleaseUrl(context: Context): String? {
        return prefs(context).getString("release_url", null)
    }

    // ==============================
    // 自動檢查更新設定
    // ==============================

    // 預設開啟自動檢查
    fun isAutoCheckEnabled(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_AUTO_CHECK, true)
    }

    // 修改自動檢查設定
    fun setAutoCheckEnabled(
        context: Context,
        enabled: Boolean
    ) {
        prefs(context).edit()
            .putBoolean(KEY_AUTO_CHECK, enabled)
            .apply()
    }

    // 是否已經超過 24 小時
    fun shouldCheck(context: Context): Boolean {
        val last = prefs(context).getLong(KEY_LAST_CHECK, 0L)

        return System.currentTimeMillis() - last >=
            24 * 60 * 60 * 1000L
    }

    // 是否應該執行自動檢查
    fun shouldAutoCheck(context: Context): Boolean {
        return isAutoCheckEnabled(context) &&
            shouldCheck(context)
    }

    // ==============================
    // 檢查 GitHub 更新
    // ==============================

    fun checkForUpdate(
        context: Context,
        callback: (ReleaseInfo?, String?) -> Unit
    ) {
        Thread {
            var connection: HttpURLConnection? = null

            try {
                connection =
                    URL(API_URL).openConnection() as HttpURLConnection

                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                connection.setRequestProperty(
                    "Accept",
                    "application/vnd.github+json"
                )

                connection.setRequestProperty(
                    "User-Agent",
                    "VocabApp-Android"
                )

                val responseCode = connection.responseCode

                if (responseCode !in 200..299) {
                    throw Exception("GitHub 回應錯誤：$responseCode")
                }

                val json = JSONObject(
                    connection.inputStream.bufferedReader().use {
                        it.readText()
                    }
                )

                val tag = json.optString("tag_name")
                val latestVersion = tag.removePrefix("v")

                val assets = json.getJSONArray("assets")

                var downloadUrl: String? = null
                var digest: String? = null

                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)

                    val name = asset.optString("name")

                    if (name.endsWith(".apk", ignoreCase = true)) {
                        downloadUrl =
                            asset.optString("browser_download_url")

                        digest = asset.optString("digest")
                            .takeIf {
                                it.startsWith("sha256:")
                            }
                            ?.removePrefix("sha256:")

                        break
                    }
                }

                if (tag.isBlank() || downloadUrl.isNullOrBlank()) {
                    throw Exception("Release 找不到 APK")
                }

                val release = ReleaseInfo(
                    version = latestVersion,
                    downloadUrl = downloadUrl,
                    releaseUrl = json.optString("html_url"),
                    digest = digest
                )

                prefs(context).edit()
                    .putLong(
                        KEY_LAST_CHECK,
                        System.currentTimeMillis()
                    )
                    .apply()

                callback(release, null)

            } catch (e: Exception) {
                callback(
                    null,
                    e.message ?: "無法檢查更新"
                )

            } finally {
                connection?.disconnect()
            }

        }.start()
    }

    // ==============================
    // 版本比較
    // ==============================

    fun isNewerVersion(
        latest: String,
        current: String
    ): Boolean {

        val a = latest.split(".").map {
            it.toIntOrNull() ?: 0
        }

        val b = current.split(".").map {
            it.toIntOrNull() ?: 0
        }

        for (i in 0 until maxOf(a.size, b.size)) {

            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }

            if (x > y) return true
            if (x < y) return false
        }

        return false
    }

    // ==============================
    // 下載更新
    // ==============================

    fun downloadUpdate(
        context: Context,
        release: ReleaseInfo
    ): Long {

        val directory = context.getExternalFilesDir(
            Environment.DIRECTORY_DOWNLOADS
        ) ?: throw Exception("無法取得下載資料夾")

        if (!directory.exists() && !directory.mkdirs()) {
            throw Exception("無法建立下載資料夾")
        }

        val fileName = "VocabApp-${release.version}.apk"
        val file = File(directory, fileName)

        if (file.exists()) {
            file.delete()
        }

        val request = DownloadManager.Request(
            Uri.parse(release.downloadUrl)
        )
            .setTitle("VocabApp ${release.version}")
            .setDescription("正在下載更新檔案")
            .setNotificationVisibility(
                DownloadManager.Request.VISIBILITY_VISIBLE
            )
            .setDestinationInExternalFilesDir(
                context,
                Environment.DIRECTORY_DOWNLOADS,
                fileName
            )
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)

        val manager = context.getSystemService(
            Context.DOWNLOAD_SERVICE
        ) as DownloadManager

        val id = manager.enqueue(request)

        prefs(context).edit()
            .putString(KEY_PENDING_VERSION, release.version)
            .putString(KEY_PENDING_FILE, file.absolutePath)
            .putString("pending_digest", release.digest)
            .putString("release_url", release.releaseUrl)
            .putLong(KEY_DOWNLOAD_ID, id)
            .apply()

        return id
    }

    // ==============================
    // 下載完成處理
    // ==============================

    fun handleDownloadComplete(
        context: Context,
        downloadId: Long
    ) {

        val preferences = prefs(context)

        if (
            preferences.getLong(KEY_DOWNLOAD_ID, -1L) != downloadId
        ) {
            return
        }

        val file = getPendingFile(context) ?: return

        val digest = preferences.getString(
            "pending_digest",
            null
        )

        try {

            // 檢查下載任務是否成功
            val manager = context.getSystemService(
                Context.DOWNLOAD_SERVICE
            ) as DownloadManager

            val query = DownloadManager.Query()
                .setFilterById(downloadId)

            val cursor = manager.query(query)

            val successful = cursor.use {
                if (it.moveToFirst()) {
                    val status = it.getInt(
                        it.getColumnIndexOrThrow(
                            DownloadManager.COLUMN_STATUS
                        )
                    )

                    status == DownloadManager.STATUS_SUCCESSFUL
                } else {
                    false
                }
            }

            if (!successful) {
                file.delete()
                clearPending(context)
                return
            }

            // 驗證 SHA-256
            if (digest != null) {

                val actual = sha256(file)

                if (!actual.equals(digest, ignoreCase = true)) {
                    file.delete()
                    clearPending(context)
                    return
                }
            }

            // 下載完成，等待使用者確認安裝
            showDownloadedNotification(context)

        } catch (_: Exception) {
            file.delete()
            clearPending(context)
        }
    }

    // ==============================
    // 手動安裝更新
    // ==============================

    fun installPending(context: Context): Boolean {

        val file = getPendingFile(context) ?: return false

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val intent = Intent(Intent.ACTION_VIEW).apply {

            setDataAndType(
                uri,
                "application/vnd.android.package-archive"
            )

            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }

        context.startActivity(intent)

        return true
    }

    // ==============================
    // 清除待安裝更新
    // ==============================

    fun clearPending(context: Context) {

        getPendingFile(context)?.delete()

        prefs(context).edit()
            .remove(KEY_PENDING_VERSION)
            .remove(KEY_PENDING_FILE)
            .remove(KEY_DOWNLOAD_ID)
            .remove("pending_digest")
            .remove("release_url")
            .apply()

        val manager = context.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

        manager.cancel(NOTIFICATION_ID)
    }

    // ==============================
    // 下載完成通知
    // ==============================

    private fun showDownloadedNotification(
        context: Context
    ) {

        val version = getPendingVersion(context) ?: return

        val intent = Intent(
            context,
            VersionActivity::class.java
        ).apply {

            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= 23) {
                    PendingIntent.FLAG_IMMUTABLE
                } else {
                    0
                }
        )

        val manager = context.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

        if (Build.VERSION.SDK_INT >= 26) {

            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "VocabApp 更新",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }

        val notification = NotificationCompat.Builder(
            context,
            CHANNEL_ID
        )
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("VocabApp 新版本已下載")
            .setContentText("$version 已下載，等待確認安裝")
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        manager.notify(
            NOTIFICATION_ID,
            notification
        )
    }

    // ==============================
    // SHA-256 驗證
    // ==============================

    private fun sha256(file: File): String {

        val digest = MessageDigest.getInstance("SHA-256")

        file.inputStream().use { input ->

            val buffer = ByteArray(8192)

            while (true) {

                val count = input.read(buffer)

                if (count <= 0) break

                digest.update(buffer, 0, count)
            }
        }

        return digest.digest().joinToString("") {
            "%02x".format(it)
        }
    }

    // ==============================
    // SharedPreferences
    // ==============================

    private fun prefs(context: Context) =
        context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        )
}
