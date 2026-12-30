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

data class DesktopUpdateInfo(
    val version: String,
    val tagName: String,
    val releaseUrl: String,
)

sealed interface DesktopUpdateState {
    data object Idle : DesktopUpdateState
    data object Checking : DesktopUpdateState
    data object UpToDate : DesktopUpdateState
    data class Available(val info: DesktopUpdateInfo) : DesktopUpdateState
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

    companion object {
        fun selectLatestDesktopUpdate(
            releasesJson: String,
            currentVersion: String,
        ): DesktopUpdateState {
            val arr = runCatching { Json.parseToJsonElement(releasesJson).jsonArray }.getOrNull()
                ?: return DesktopUpdateState.Error("Invalid release metadata")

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
                    if (best == null || compareSemver(candidateVersion, best.version) > 0) {
                        best = DesktopUpdateInfo(
                            version = candidateVersion,
                            tagName = tag,
                            releaseUrl = url,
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
