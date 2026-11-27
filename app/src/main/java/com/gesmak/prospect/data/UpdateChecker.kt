package com.gesmak.prospect.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.gesmak.prospect.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

data class RemoteProspectVersion(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val notes: String = "",
)

class UpdateChecker(private val context: Context) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val defaultApkUrl =
        "https://github.com/mafiruss12/gesmak-prospect/releases/download/apk-latest/GESMAK-PROSPECT.apk"

    private val versionUrl =
        "https://raw.githubusercontent.com/mafiruss12/gesmak-prospect/main/UPDATE_VERSION"

    fun check(): RemoteProspectVersion? {
        return try {
            val req = Request.Builder()
                .url("$versionUrl?t=${System.currentTimeMillis()}")
                .header("Cache-Control", "no-cache")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val text = resp.body?.string().orEmpty()
                var code = 0
                var name = ""
                var apk = defaultApkUrl
                var notes = ""
                for (line in text.lines()) {
                    val p = line.split("=", limit = 2)
                    if (p.size != 2) continue
                    when (p[0].trim()) {
                        "versionCode" -> code = p[1].trim().toIntOrNull() ?: 0
                        "versionName" -> name = p[1].trim()
                        "apkUrl" -> apk = p[1].trim()
                        "notes" -> notes = p[1].trim()
                    }
                }
                if (code <= 0) null else RemoteProspectVersion(code, name.ifBlank { "v$code" }, apk, notes)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun isUpdateAvailable(remote: RemoteProspectVersion): Boolean =
        remote.versionCode > BuildConfig.VERSION_CODE

    fun canInstallPackages(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.packageManager.canRequestPackageInstalls() else true

    fun openInstallSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    fun downloadApk(apkUrl: String, onProgress: (Int) -> Unit): File {
        val req = Request.Builder().url(apkUrl).get().build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Téléchargement échoué (${resp.code})")
            val body = resp.body ?: error("Fichier vide")
            val total = body.contentLength()
            val out = File(context.cacheDir, "GESMAK-PROSPECT-update.apk")
            if (out.exists()) out.delete()
            body.byteStream().use { input ->
                out.outputStream().use { output ->
                    val buf = ByteArray(16 * 1024)
                    var read: Int
                    var done = 0L
                    while (input.read(buf).also { read = it } != -1) {
                        output.write(buf, 0, read)
                        done += read
                        if (total > 0) onProgress(((done * 100) / total).toInt().coerceIn(0, 100))
                    }
                }
            }
            return out
        }
    }

    fun installApk(file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }
}
