package az.qoshul.app.core.log

/*
 * ════════════════════════════════════════════════════════════════════
 * Loop 68 — ŞƏBƏKƏ LOGU (Ktor).
 *
 * Hər HTTP sorğu/cavab loqa düşür:
 *   OK [supabase] POST https://…/rest/v1/rpc/join_event → 200 (142 ms) req={"p_event_id":…}
 *   ← [supabase] 200 POST /rest/v1/rpc/join_event cavab: {"ok":true}
 *   × [m4] GET https://…/m4/config — HttpRequestTimeoutException: … (20001 ms)
 *
 * Texniki qərar (Ktor 3.6.2 mənbəyindən yoxlanılıb): cavab body-si
 * `ResponseObserver` ilə oxunur — o, body-nin SURƏTİNİ verir, əslini
 * istifadəçiyə (JSON parse) ötürür. HttpSend interceptor-u body-yə
 * TOXUNMUR (yalnız metod/URL/status/vaxt/xəta).
 *
 * Məxfilik: header-lər (Authorization, apikey) loqa yazılmır; body
 * LogRedactor-dan keçir (şifrə/token → ***, söhbət mətni → [text N]).
 * ════════════════════════════════════════════════════════════════════
 */

import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.api.ClientPlugin
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.observer.ResponseObserver
import io.ktor.client.plugins.plugin
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.request
import io.ktor.http.ContentType
import io.ktor.http.content.OutgoingContent
import io.ktor.http.content.TextContent
import io.ktor.http.contentLength
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException

/** Ktor klient konfiqurasiyasına loq əlavə edir: `HttpClient(CIO) { appNetLog("m4") }` */
fun HttpClientConfig<*>.appNetLog(tag: String) {
    install(ResponseObserver) {
        onResponse { response -> NetLogBody.log(tag, response) }
    }
    install(NetLogPlugin) { this.tag = tag }
}

class NetLogConfig {
    var tag: String = "http"
}

/** Sorğu/xəta sətirləri (cavab body-si yuxarıdakı ResponseObserver ilə). */
val NetLogPlugin: ClientPlugin<NetLogConfig> = createClientPlugin("QoshulNetLog", ::NetLogConfig) {
    val tag = pluginConfig.tag
    client.plugin(HttpSend).intercept { request ->
        val start = System.nanoTime()
        val method = request.method.value
        val url = request.url.buildString()
        val seg = lastSegment(request.url.pathSegments.lastOrNull().orEmpty())
        val bodyDesc = requestBodyDesc(request)
        try {
            val call = execute(request)
            val ms = (System.nanoTime() - start) / 1_000_000
            val status = call.response.status
            val mark = if (status.isSuccess()) "OK" else "ERR"
            AppLog.net(
                "$mark [$tag] $method $url → ${status.value} ($ms ms)$bodyDesc",
                rateKey = "$tag $method $seg ${status.value}",
            )
            call
        } catch (t: Throwable) {
            val ms = (System.nanoTime() - start) / 1_000_000
            val kind = if (t is CancellationException) "ləğv edildi" else "XƏTA"
            AppLog.net(
                "× [$tag] $method $url — $kind: ${t.javaClass.simpleName}: ${t.message?.take(200)} ($ms ms)$bodyDesc",
                rateKey = "$tag $method $seg err",
            )
            throw t
        }
    }
}

/** Cavab body-sinin ilk 4 KB-ı (yalnız JSON/mətn). */
internal object NetLogBody {
    const val MAX_BODY = 4096

    suspend fun log(tag: String, r: HttpResponse) {
        runCatching {
            val len = r.contentLength() ?: -1L
            val ct = r.contentType()
            val textual = ct != null && (
                ct.match(ContentType.Application.Json) ||
                    ct.match(ContentType.Text.Plain) ||
                    ct.match(ContentType.Text.Html) ||
                    ct.match(ContentType.Text.Any)
                )
            // böyük/ikili body (şəkil, audio) oxunmur
            if (!textual || len == 0L || len > MAX_BODY) return
            // SaveBody plugin-i (Ktor 3-də standart) gövdəni saxlayır — bu
            // oxunuş surətdən gedir, çağıranın öz bodyAsText()-i pozulmur
            val text = r.bodyAsText()
            if (text.isBlank()) return
            AppLog.net(
                "← [$tag] ${r.status.value} ${r.request.method.value} " +
                    "${lastSegment(r.request.url.encodedPath)} cavab: ${LogFormat.clip(text, 1200)}",
                rateKey = "$tag ${lastSegment(r.request.url.encodedPath)} cavab",
            )
        }
    }
}

/** İstək body-sinin qısa təsviri (yalnız mətn; header-lər YOX). */
internal fun requestBodyDesc(request: HttpRequestBuilder): String {
    val body = request.body
    return when (body) {
        is TextContent -> " istək: " + LogFormat.clip(body.text, 300)
        is OutgoingContent.ByteArrayContent -> " istək: <bytes ${body.bytes().size}>"
        is OutgoingContent.NoContent -> ""
        is OutgoingContent -> " istək: <${body::class.simpleName}>"
        null -> ""
        else -> " istək: <${body.javaClass.simpleName}>"
    }
}

/** `/rest/v1/rpc/join_event` → `join_event` (son seqment). */
internal fun lastSegment(path: String): String {
    val p = path.substringBefore('?').trimEnd('/')
    return p.substringAfterLast('/').ifEmpty { "/" }
}
