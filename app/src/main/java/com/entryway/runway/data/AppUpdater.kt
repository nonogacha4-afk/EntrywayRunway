package com.entryway.runway.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.entryway.runway.domain.DownloadProgressSnapshot
import com.entryway.runway.domain.DownloadProgressTracker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

data class ReleaseInfo(
    val latestVersion: String,
    val tagName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val sizeBytes: Long
)

object AppUpdater {

    private const val LATEST_API =
        "https://api.github.com/repos/nonogacha4-afk/EntrywayRunway/releases/latest"

    suspend fun checkLatestRelease(currentVersionName: String): Result<ReleaseInfo?> =
        withContext(Dispatchers.IO) {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(LATEST_API).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8000
                    readTimeout = 8000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "EntrywayRunway-Android")
                }
                val code = conn.responseCode
                if (code !in 200..299) {
                    return@withContext Result.failure(IllegalStateException("서버 응답 오류 ($code)"))
                }
                val bodyText = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val root = JSONObject(bodyText)
                val tagName = root.optString("tag_name")
                val latestVer = extractSemver(tagName)
                val notes = root.optString("body").ifBlank { "새 버전이 준비되었어요." }

                val assets = root.optJSONArray("assets")
                var apkUrl = ""
                var apkSize = 0L
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val a = assets.getJSONObject(i)
                        val name = a.optString("name")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = a.optString("browser_download_url")
                            apkSize = a.optLong("size", 0L)
                            break
                        }
                    }
                }

                if (apkUrl.isBlank()) {
                    return@withContext Result.success(null)
                }

                if (compareSemver(latestVer, extractSemver(currentVersionName)) > 0) {
                    Result.success(
                        ReleaseInfo(
                            latestVersion = latestVer,
                            tagName = tagName,
                            releaseNotes = notes,
                            apkDownloadUrl = apkUrl,
                            sizeBytes = apkSize
                        )
                    )
                } else {
                    Result.success(null)
                }
            } catch (t: Throwable) {
                Result.failure(t)
            } finally {
                conn?.disconnect()
            }
        }

    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        onProgress: (DownloadProgressSnapshot) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val outFile = File(updatesDir, "EntrywayRunway-update.apk")
        val tmpFile = File(updatesDir, "EntrywayRunway-update.apk.part")
        try {
            conn = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 12000
                readTimeout = 30000
                setRequestProperty("User-Agent", "EntrywayRunway-Android")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException("다운로드 실패 ($code)"))
            }

            val total = conn.contentLengthLong.coerceAtLeast(0L)
            var downloaded = 0L
            val startedMs = android.os.SystemClock.elapsedRealtime()
            var lastEmitMs = startedMs
            conn.inputStream.use { input ->
                FileOutputStream(tmpFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buf)
                        if (read == -1) break
                        output.write(buf, 0, read)
                        downloaded += read
                        val nowMs = android.os.SystemClock.elapsedRealtime()
                        if (nowMs - lastEmitMs >= 120L) {
                            lastEmitMs = nowMs
                            val rate = DownloadProgressTracker.computeRate(downloaded, nowMs - startedMs)
                            onProgress(DownloadProgressSnapshot(downloaded, total, rate))
                        }
                    }
                }
            }
            val elapsedMs = android.os.SystemClock.elapsedRealtime() - startedMs
            val finalTotal = if (total > 0L) total else downloaded
            val finalRate = DownloadProgressTracker.computeRate(downloaded, elapsedMs)
            onProgress(DownloadProgressSnapshot(downloaded, finalTotal, finalRate))

            if (!DownloadProgressTracker.validateDownloadedApk(downloaded, total)) {
                tmpFile.delete()
                return@withContext Result.failure(IllegalStateException("다운로드 파일 검증에 실패했어요. 다시 시도해 주세요."))
            }
            if (outFile.exists()) outFile.delete()
            tmpFile.renameTo(outFile)
            Result.success(outFile)
        } catch (ce: CancellationException) {
            tmpFile.delete()
            throw ce
        } catch (t: Throwable) {
            tmpFile.delete()
            Result.failure(t)
        } finally {
            conn?.disconnect()
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    internal fun extractSemver(raw: String): String {
        val m = Regex("""(\d+\.\d+\.\d+)""").find(raw)
        return m?.groupValues?.get(1) ?: "0.0.0"
    }

    internal fun compareSemver(a: String, b: String): Int {
        val pa = a.split(".").mapNotNull { it.toIntOrNull() }
        val pb = b.split(".").mapNotNull { it.toIntOrNull() }
        for (i in 0 until 3) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }
}
