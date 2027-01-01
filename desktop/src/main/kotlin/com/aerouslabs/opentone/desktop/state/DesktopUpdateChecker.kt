package com.aerouslabs.opentone.desktop.state

import com.aerouslabs.opentone.desktop.DesktopBuildInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest

data class DesktopUpdateInfo(
    val version: String,
    val tagName: String,
    val releaseUrl: String,
    val releaseNotes: String = "",
    val installerName: String? = null,
    val installerUrl: String? = null,
    val expectedSha256: String? = null,
)

sealed interface DesktopUpdateState {
    data object Idle : DesktopUpdateState
    data object Checking : DesktopUpdateState
    data object UpToDate : DesktopUpdateState
    data class Available(val info: DesktopUpdateInfo) : DesktopUpdateState
    data class Downloading(val info: DesktopUpdateInfo, val progress: Float) : DesktopUpdateState
    data class ReadyToInstall(val info: DesktopUpdateInfo, val file: File, val verifiedSha256: String) : DesktopUpdateState
    data class Error(val message: String) : DesktopUpdateState
}

class DesktopUpdateChecker(
    private val http: OkHttpClient,
) {
    suspend fun checkForUpdate(
        currentVersion: String = DesktopBuildInfo.VERSION_NAME,
    ): DesktopUpdateState = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("https://api.github.com/repos/aerouslabs-dev/OpenTone/releases?per_page=30")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "OpenToneDesktop/${DesktopBuildInfo.VERSION_NAME}")
            .build()
        runCatching {
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext DesktopUpdateState.Error("Update check failed (HTTP ${resp.code})")
                }
                val body = resp.body?.string().orEmpty()
                selectLatestDesktopUpdate(body, currentVersion)
            }
        }.getOrElse {
            DesktopUpdateState.Error("Could not reach GitHub Releases")
        }
    }

    suspend fun downloadAndVerify(
        info: DesktopUpdateInfo,
        onProgress: (Float) -> Unit,
    ): Result<Pair<File, String>> = withContext(Dispatchers.IO) {
        val url = info.installerUrl ?: return@withContext Result.failure(IllegalStateException("No installer URL for this platform"))
        val name = info.installerName ?: "OpenTone-Desktop-${info.version}.bin"
        val dir = File(System.getProperty("java.io.tmpdir"), "opentone-updates").apply { mkdirs() }
        val tmpFile = File(dir, "$name.part")
        val finalFile = File(dir, name)

        val result = runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "OpenToneDesktop/${DesktopBuildInfo.VERSION_NAME}")
                .build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Download failed (HTTP ${resp.code})")
                val body = resp.body ?: error("Empty download response")
                val total = body.contentLength()
                var read = 0L
                val md = MessageDigest.getInstance("SHA-256")
                body.byteStream().use { input ->
                    tmpFile.outputStream().use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            md.update(buf, 0, n)
                            output.write(buf, 0, n)
                            read += n
                            if (total > 0L) {
                                onProgress((read.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
                val actualSha = md.digest().joinToString("") { "%02x".format(it) }
                val expected = info.expectedSha256?.trim()?.lowercase()?.removePrefix("sha256:")
                if (!expected.isNullOrBlank() && actualSha != expected) {
                    tmpFile.delete()
                    error("SHA-256 checksum mismatch! Expected ${expected.take(12)}…, got ${actualSha.take(12)}…")
                }
                if (finalFile.exists()) finalFile.delete()
                tmpFile.renameTo(finalFile)
                onProgress(1f)
                finalFile to actualSha
            }
        }
        if (result.isFailure) {
            tmpFile.delete()
        }
        result
    }

    companion object {
        fun selectLatestDesktopUpdate(
            releasesJson: String,
            currentVersion: String,
        ): DesktopUpdateState {
            val arr = runCatching { Json.parseToJsonElement(releasesJson).jsonArray }.getOrNull()
                ?: return DesktopUpdateState.Error("Invalid release metadata")

            val isWin = System.getProperty("os.name").orEmpty().contains("Windows", ignoreCase = true)
            val preferredExt = if (isWin) ".exe" else ".deb"

            var best: DesktopUpdateInfo? = null
            for (el in arr) {
                val obj = el.jsonObject
                val draft = obj["draft"]?.jsonPrimitive?.booleanOrNull == true
                val prerelease = obj["prerelease"]?.jsonPrimitive?.booleanOrNull == true
                if (draft || prerelease) continue

                val tag = obj["tag_name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (!tag.startsWith("desktop-v")) continue

                val candidateVersion = tag.removePrefix("desktop-v")
                if (compareSemver(candidateVersion, currentVersion) > 0) {
                    val url = obj["html_url"]?.jsonPrimitive?.contentOrNull
                        ?: "https://github.com/aerouslabs-dev/OpenTone/releases/tag/$tag"
                    val notes = obj["body"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    val assets = obj["assets"]?.let { runCatching { it.jsonArray }.getOrNull() }
                    val matchedAsset = assets
                        ?.map { it.jsonObject }
                        ?.firstOrNull { a ->
                            a["name"]?.jsonPrimitive?.contentOrNull.orEmpty().lowercase().endsWith(preferredExt)
                        }
                    val installerName = matchedAsset?.get("name")?.jsonPrimitive?.contentOrNull
                    val installerUrl = matchedAsset?.get("browser_download_url")?.jsonPrimitive?.contentOrNull
                    val expectedSha = matchedAsset?.get("digest")?.jsonPrimitive?.contentOrNull
                        ?.removePrefix("sha256:")

                    if (best == null || compareSemver(candidateVersion, best.version) > 0) {
                        best = DesktopUpdateInfo(
                            version = candidateVersion,
                            tagName = tag,
                            releaseUrl = url,
                            releaseNotes = notes,
                            installerName = installerName,
                            installerUrl = installerUrl,
                            expectedSha256 = expectedSha,
                        )
                    }
                }
            }
            return best?.let { DesktopUpdateState.Available(it) } ?: DesktopUpdateState.UpToDate
        }

        fun compareSemver(a: String, b: String): Int {
            val pa = a.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
            val pb = b.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
            val len = maxOf(pa.size, pb.size)
            for (i in 0 until len) {
                val va = pa.getOrElse(i) { 0 }
                val vb = pb.getOrElse(i) { 0 }
                if (va != vb) return va.compareTo(vb)
            }
            return 0
        }
    }
}
