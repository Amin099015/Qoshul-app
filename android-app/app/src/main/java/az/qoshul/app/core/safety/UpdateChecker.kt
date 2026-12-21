package az.qoshul.app.core.safety

/*
 * Loop 65 (2026-12-19) — İSTEHSLATAT SELF-UPDATE YOXLANMASI.
 *
 * Qlobal APK modeli: GitHub Releases „latest“ API-si. Müqayisə
 * versionName semver üçlüyü üzərindən (local 0.117.0 vs remote
 * tag v0.118.0 → minor 118 > 117 → yeniləmə var).
 *  - Açılışda fon zəncirində yoxla (səssiz — uğursuzluqda heç nə).
 *  - Yeni versiya VARSA: UpdateChecker.pendingUpdate dolur; Settings
 *    „Yeniləmələr“ bölgəsi onu göstərir, istifadəçi razı olanda APK
 *    brauzerlə endirilir (Android install-unknown-apps standart axını).
 *  - Heç bir avtomatik endirmə YOX (istifadəçi razılığı = qlobal norm).
 *
 * Yalnız https://github.com/Amin099015/Qoshul-app (rəsmi repo, hardcode).
 */

import android.content.Intent
import android.net.Uri
import az.qoshul.app.BuildConfig
import az.qoshul.app.core.log.appNetLog
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class UpdateInfo(
    val versionName: String,
    val apkUrl: String,
    val apkSizeBytes: Long,
    val releaseUrl: String,
)

object UpdateChecker {

    private const val REPO_LATEST =
        "https://api.github.com/repos/Amin099015/Qoshul-app/releases/latest"

    /** Son yoxlama nəticəsi (UI oxuyur; null = yeniləmə yox/uyğun). */
    @Volatile var pendingUpdate: UpdateInfo? = null
        private set

    /** "0.117.0" → (0, 117, 0) */
    private fun parseSemVer(v: String): IntArray {
        val parts = v.removePrefix("v").split('.')
        return IntArray(3) { i ->
            parts.getOrNull(i)?.filter { c -> c.isDigit() }?.take(4)?.toIntOrNull() ?: 0
        }
    }

    private fun isNewer(remote: String, local: String): Boolean {
        val r = parseSemVer(remote)
        val l = parseSemVer(local)
        for (i in 0 until 3) {
            if (r[i] != l[i]) return r[i] > l[i]
        }
        return false
    }

    /** Açılışda çağır (MainActivity). Səssiz — UI donmur. */
    fun checkAsync() {
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val http = HttpClient {
                    // Loop 68: GitHub „latest“ sorğusu diaqnostika loqunda
                    appNetLog("update")
                }
                try {
                    val text = http.get(REPO_LATEST) {
                        header("Accept", "application/vnd.github+json")
                    }.bodyAsText()
                    val json = Json.parseToJsonElement(text).jsonObject
                    val tagName = json["tag_name"]?.jsonPrimitive?.content ?: return@launch
                    val assets = json["assets"]?.jsonArray ?: return@launch
                    var apkUrl = ""
                    var apkSize = 0L
                    for (a in assets) {
                        val obj = a.jsonObject
                        val name = obj["name"]?.jsonPrimitive?.content ?: continue
                        if (name.endsWith(".apk")) {
                            apkUrl = obj["browser_download_url"]?.jsonPrimitive?.content ?: ""
                            apkSize = obj["size"]?.jsonPrimitive?.int?.toLong() ?: 0L
                            break
                        }
                    }
                    if (apkUrl.isEmpty()) return@launch
                    val newer = isNewer(tagName, BuildConfig.VERSION_NAME)
                    // Loop 68: hansı versiyanın harda olduğunu diaqnostika bilir
                    az.qoshul.app.core.log.AppLog.sys(
                        "yeniləmə yoxlaması: son buraxılış $tagName · lokal " +
                            BuildConfig.VERSION_NAME + " · " +
                            (if (newer) "yeni versiya VAR" else "yeniləmə yoxdur"),
                    )
                    if (newer) {
                        pendingUpdate = UpdateInfo(
                            versionName = tagName.removePrefix("v"),
                            apkUrl = apkUrl,
                            apkSizeBytes = apkSize,
                            releaseUrl =
                                "https://github.com/Amin099015/Qoshul-app/releases/latest",
                        )
                    }
                } finally {
                    http.close()
                }
            }.onFailure {
                az.qoshul.app.core.log.AppLog.err("yeniləmə yoxlaması uğursuz", it)
            }
        }
    }

    /** „Yenilə“ düyməsi — APK-nı brauzerlə endir (Android standart axını). */
    fun openDownload(context: android.content.Context, url: String) {
        runCatching {
            val i = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(i)
        }
    }
}
