package az.qoshul.app.core.backend

import az.qoshul.app.core.model.ChatConversation
import az.qoshul.app.core.model.ChatMsg
import az.qoshul.app.core.model.PassedPerson
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/*
 * ════════════════════════════════════════════════════════════════════
 * Loop 38 — ÇAT + İNSANLARA YAZMA BACKEND (SIFIRDAN YAZILIB)
 *
 * Sahib direktivi (2026-12-05): „chatlar və insanlara yazma sisteminin
 * bütün backendini sıfırdan yaz“ + „yenidən yaz dedikdə proqramın çökməsi
 * problemini düzəlt“.
 *
 * DÖRD QATLI MÜDAFİƏ (çökmə diaqnozlarının dərsləri — Loop 31/33/38):
 *  1. UUID QAPISI — uuid parametrli RPC-lərə PLACEHOLDER id („dm-x“,
 *     „ev-x“, „gr-x“, test id-ləri „p-test“ və s.) HEÇ VAXT göndərilmir
 *     → PostgREST cast-xətası sinfi (0002-0015 dövrünün əsas çökmə səbəbi)
 *     kökündən mümkün deyil. [isServerId] yoxlaması hər çıxış nöqtəsindədir.
 *  2. TOTAL TRY — hər funksiya runCatching ilə sarılıdır; şəbəkə/serializasiya/
 *     parse xətaları kallerə HEÇ VAXT çatmır (UI onClick-də çökmə yoxdur).
 *  3. HOSTILE-PARSE — hər sahə defaultlu (D-202/D-203 dili); pozulmuş/
 *     boş sətirlər skip; dublikat id-lər distinctBy (LazyColumn key
 *     „already used“ çökməsi mümkün deyil — üçqat qat: SQL DISTINCT ON →
 *     burada distinctBy → UI-da remember distinctBy).
 *  4. LEGACY FORMAT — recontact_person əvvəl boolean qaytarırdı, yeni
 *     0020 jsonb ({ok, conversation_id, title}); HƏR İKİSİ qəbul olunur
 *     (köhnə server + yeni server + roll-back — müdafiə aşağı düşmür).
 *
 * SAXLANMA: normallaşdırılmış relational (0015/0020) — conversations +
 * conversation_participants + chat_messages; bigint identity kursoru
 * stabildir (saat sürüşməsi yoxdur — köhnə messages cədvəli dərsi).
 * ════════════════════════════════════════════════════════════════════
 */

/** chat_open / recontact_person açılış nəticəsi — hər sahə defaultlu. */
data class ChatOpenResult(
    val ok: Boolean = false,
    val conversationId: String = "",
    val title: String = "",
    val error: String = "",
)

/** chat_send nəticəsi — hər sahə defaultlu. */
data class ChatSendResult(
    val ok: Boolean = false,
    val conversationId: String = "",
    val messageId: Long = 0L,
    val error: String = "",
)

/**
 * D-290: söhbət siyahısı nəticəsi — „boş“ ilə „xəta“ ayrılır.
 * Əvvəl hər failure boş siyahıya düşürdü (səssiz uğursuzluq): ekran boş
 * görünür, istifadəçi mesajlaşmanın işləmədiyini güman edirdi. İndi UI
 * xətada aydın mesaj + təkrar cəhd göstərir, boş siyahıda isə „insanları
 * tap“ təklifini.
 */
sealed class ChatListResult {
    data class Ok(val items: List<ChatConversation>) : ChatListResult()
    data class Failed(val message: String) : ChatListResult()
}

object ChatBackend {

    // ─────────────────────────── UUID qapısı ───────────────────────────

    /**
     * Server conversation/person id HƏQİQİ uuid-dirmi? Yalnız bu KEÇƏNDƏ
     * uuid parametrli RPC çağırılır. Placeholder-lər („dm-“, „ev-“, „gr-“
     * prefiksləri), test id-ləri („p-test“ və s.) və boşluqlar RPC-yə
     * getmir — serverdə cast xətası yoxdur, klientdə gözləmə yoxdur.
     */
    fun isServerId(id: String?): Boolean {
        if (id.isNullOrBlank() || id.length != 36) return false
        return runCatching {
            // strict uuid parse (00000000-0000-0000-0000-000000000000 forması)
            java.util.UUID.fromString(id)
            true
        }.getOrDefault(false)
    }

    /** Konuşma növü — ChatConversation.kind → server p_kind. */
    private fun serverKind(c: ChatConversation): String = when {
        c.isEvent -> "EVENT"
        c.isGroup -> "GROUP"
        else -> "PERSONAL"
    }

    // ─────────────────────────── RPC köməkçiləri ───────────────────────

    /**
     * RPC çağırışı — QOSHUL API vahid qatı vasitəsilə (Loop 62, sahib
     * inventarı: „QoshulApi-ya Reader/ChatBackend keçidi“): 15 s timeout
     * (P0.3 — sonsuz spinner YOX) + typed xəta + retry (yalnız oxuda).
     * İstisna kallerə YENƏ DƏ ÇATMIR (dördqatlı müdafiə dəyişmir: null =
     * xəta, kallernin mövcud null-idarəsi işləyir).
     * [idempotent] = false → yazı RPC: retry YOX (double-send qoruması).
     */
    private suspend fun rpc(
        fn: String,
        idempotent: Boolean = true,
        params: JsonObjectBuilder.() -> Unit = {},
    ): JsonElement? = QoshulApi.rpc(fn, buildJsonObject(params), idempotent).getOrNull()

    /** jsonb obyekt gözlənilən RPC (chat_open/recontact kimi). */
    private suspend fun rpcObject(
        fn: String,
        idempotent: Boolean = true,
        params: JsonObjectBuilder.() -> Unit = {},
    ): JsonObject? = (rpc(fn, idempotent, params) as? JsonObject)

    /** jsonb massiv gözlənilən RPC (siyahılar). */
    private suspend fun rpcArray(
        fn: String,
        idempotent: Boolean = true,
        params: JsonObjectBuilder.() -> Unit = {},
    ): JsonArray = when (val el = rpc(fn, idempotent, params)) {
        is JsonArray -> el
        // PostgREST tək elementi massiv yerinə obyekt qaytara bilər
        is JsonObject -> (el["data"] as? JsonArray) ?: JsonArray(emptyList())
        else -> JsonArray(emptyList())
    }

    private fun JsonObject.str(k: String): String =
        runCatching { this[k]?.jsonPrimitive?.contentOrNull }.getOrNull() ?: ""

    private fun JsonObject.bool(k: String): Boolean =
        runCatching { this[k]?.jsonPrimitive?.booleanOrNull }.getOrNull() ?: false

    private fun JsonObject.long(k: String): Long? =
        runCatching { this[k]?.jsonPrimitive?.longOrNull }.getOrNull()

    private fun JsonObject.int(k: String): Int? =
        runCatching { this[k]?.jsonPrimitive?.intOrNull }.getOrNull()

    // ─────────────────────── AÇILIŞ (chat_open) ─────────────────────────

    /**
     * Söhbəti aç/tap/yarat — REAL conversation_id qaytarır (placeholder
     * axını yoxdur). Giriş qapıları serverdə (0020): DM blok/alıcı,
     * EVENT iştirakçı/təşkilatçı, GROUP üzv. Xətada ok=false + error —
     * istisna YOX.
     */
    suspend fun open(
        kind: String,
        eventId: String?,
        groupId: String?,
        recipientId: String?,
    ): ChatOpenResult {
        // uuid qapısı: alıcı yalnız həqiqi uuid (test id-ləri RPC-yə getmir)
        val recipient = recipientId?.takeIf { isServerId(it) }
        if (recipient == null && (kind == "PERSONAL" || kind == "DM")) {
            return ChatOpenResult(error = "Alıcı yanlışdır")
        }
        val o = rpcObject("chat_open", idempotent = false) {
            put("p_kind", kind)
            put("p_event_id", eventId ?: "")
            put("p_group_id", groupId ?: "")
            // uuid parametr: null YA VALID uuid — boş sətir cast xətasıdır
            put("p_recipient_id", recipient?.let { JsonPrimitive(it) } ?: JsonNull)
        } ?: return ChatOpenResult(error = "Bağlantı yoxdur")
        return parseOpen(o)
    }

    /** Hostile-parse: chat_open/recontact jsonb obyekti (hər sahə defaultlu). */
    internal fun parseOpen(o: JsonObject): ChatOpenResult = ChatOpenResult(
        ok = o.str("ok") == "true" || o.bool("ok"),
        conversationId = o.str("conversation_id"),
        title = o.str("title"),
        error = o.str("error"),
    )

    // ─────────────────────── GÖNDƏRMƏ (chat_send) ──────────────────────

    /**
     * Mesaj göndər (0020): 1-2000 simvol, saatda 60 mesaj rate limit,
     * 60 s eyni-mətn spam qapısı, blok/qapı yoxlaması — hamısı SERVERDƏ.
     * Uğurda REAL conversation_id (placeholder→server keçidi üçün).
     */
    suspend fun send(
        kind: String,
        body: String,
        eventId: String? = null,
        recipientId: String? = null,
        groupId: String? = null,
    ): ChatSendResult {
        val t = body.trim()
        if (t.isEmpty() || t.length > 2000) {
            return ChatSendResult(error = "Mesaj 1-2000 simvol olmalıdır")
        }
        val recipient = recipientId?.takeIf { isServerId(it) }
        val arr = rpcArray("chat_send", idempotent = false) {
            put("p_kind", kind)
            put("p_body", t)
            put("p_event_id", eventId ?: "")
            // uuid parametr: null YA VALID uuid — boş sətir cast xətasıdır
            put("p_recipient_id", recipient?.let { JsonPrimitive(it) } ?: JsonNull)
            put("p_group_id", groupId ?: "")
        }
        return parseSend(arr)
    }

    /** Hostile-parse: chat_send cədvəl sətri (hər sahə defaultlu). */
    internal fun parseSend(arr: JsonArray): ChatSendResult {
        val row = (arr.firstOrNull() as? JsonObject) ?: JsonObject(emptyMap())
        return ChatSendResult(
            ok = row.str("ok") == "true" || row.bool("ok"),
            conversationId = row.str("conversation_id"),
            messageId = row.long("message_id") ?: 0L,
            error = row.str("error"),
        )
    }

    // ──────────────────── TARİXÇƏ (chat_history) ───────────────────────

    /**
     * Mesaj tarixçəsi — kursor səhifələmə (p_before = ən köhnə id; server
     * DESC qaytarır → kaller çevirir). Yalnız həqiqi uuid conv üçün RPC.
     */
    suspend fun history(
        conversationId: String,
        before: Long? = null,
        limit: Int = 50,
    ): List<ChatMsg> {
        if (!isServerId(conversationId)) return emptyList()
        val arr = rpcArray("chat_history") {
            put("p_conversation_id", conversationId)
            if (before == null) put("p_before", JsonNull) else put("p_before", before)
            put("p_limit", limit.coerceIn(1, 100))
        }
        return parseHistory(arr)
    }

    /** Hostile-parse: chat_history sətirləri (id-siz sətirlər skip; DESC qalır). */
    internal fun parseHistory(arr: JsonArray): List<ChatMsg> {
        val out = mutableListOf<ChatMsg>()
        for (el in arr) {
            val r = (el as? JsonObject) ?: continue // skalyar/null sətir → skip
            val id = r.long("id") ?: continue // id yoxdursa sətir etibarsızdır
            out.add(
                ChatMsg(
                    id = id,
                    senderId = r.str("sender_id"),
                    senderName = r.str("sender_name").ifEmpty { "İstifadəçi" },
                    body = r.str("body"),
                    mine = r.bool("mine"),
                    createdAt = r.str("created_at"),
                ),
            )
        }
        return out
    }

    // ──────────────── SÖHBƏT SİYAHISI (chat_conversations) ─────────────

    /**
     * Bütün söhbətlərim (DM + EVENT + GROUP) — son mesaj/oxunmamış serverdə.
     * V0.100 (V3 Faza 2, offline-first): uğurlu fetch XAM JSON-u keşə yazılır
     * (ChatOfflineCache) — restartda Çat tabı boş gözləmir.
     */
    suspend fun conversations(): List<ChatConversation> =
        when (val r = conversationsResult()) {
            is ChatListResult.Ok -> r.items
            is ChatListResult.Failed -> emptyList()
        }

    /**
     * D-290: söhbət siyahısı — TİPLİ nəticə. Xəta səssizcə boş siyahıya
     * çevrilmir: UI `Failed` olduqda aydın mesaj + təkrar cəhd göstərir.
     * `chat_conversations`-un canlı xətası (42883 uuid=text) məhz bu yolla
     * aşkarlanıb — əvvəl boş ekran kimi görünürdü.
     */
    suspend fun conversationsResult(): ChatListResult {
        val res = QoshulApi.rpc("chat_conversations")
        val err = res.exceptionOrNull()
        if (err != null) {
            return ChatListResult.Failed(QoshulApi.messageOf(err, "Söhbətlər yüklənmədi."))
        }
        val el = res.getOrNull()
            ?: return ChatListResult.Failed("Serverdən məlumat gəlmədi.")
        val arr = when (el) {
            is JsonArray -> el
            is JsonObject -> (el["data"] as? JsonArray) ?: JsonArray(emptyList())
            else -> JsonArray(emptyList())
        }
        val list = parseConversations(arr)
        if (list.isNotEmpty()) az.qoshul.app.core.v3.ChatOfflineCache.save(arr)
        return ChatListResult.Ok(list)
    }

    /** Restart hidratasiyası: keşdəki XAM JSON → EYNİ parser → siyahı. */
    suspend fun cachedConversations(): List<ChatConversation>? =
        az.qoshul.app.core.v3.ChatOfflineCache.load()?.let { parseConversations(it) }

    /** Hostile-parse: söhbət siyahısı + DUBLIKAT id-lər distinctBy (key çökməsi). */
    internal fun parseConversations(arr: JsonArray): List<ChatConversation> {
        val out = mutableListOf<ChatConversation>()
        for (el in arr) {
            val r = (el as? JsonObject) ?: continue
            val id = r.str("id")
            if (id.isBlank()) continue
            out.add(
                ChatConversation(
                    id = id,
                    kind = r.str("kind").ifEmpty { "DM" },
                    title = r.str("title").ifEmpty { "Söhbət" },
                    avatarUrl = r.str("avatar_url"),
                    otherId = r.str("other_id"),
                    eventId = r.str("event_id").ifBlank { null },
                    groupId = r.str("group_id").ifBlank { null },
                    lastMessage = r.str("last_message"),
                    lastMine = r.bool("last_mine"),
                    lastAt = r.str("last_at"),
                    unread = (r.int("unread") ?: 0).coerceIn(0, 9999),
                ),
            )
        }
        return out.distinctBy { it.id }
    }

    // ────────────────── OXUNDU / TƏMİZLƏ (watermark) ───────────────────

    /** Söhbəti oxunmuş işarələ (serverdə qalıcı — unread sıfırlanır). */
    suspend fun markRead(conversationId: String): Boolean {
        if (!isServerId(conversationId)) return false
        val el = rpc("chat_mark_read", idempotent = false) {
            put("p_conversation_id", conversationId)
        }
        return when (el) {
            is JsonPrimitive -> el.booleanOrNull ?: (el.contentOrNull == "true")
            is JsonObject -> el.str("ok") == "true" || el.bool("ok")
            else -> false
        }
    }

    /** „Mənim üçün təmizlə“ — cleared_before watermark (qarşı tərəfdə qalır). */
    suspend fun clearForMe(conversationId: String): Boolean {
        if (!isServerId(conversationId)) return false
        val el = rpc("chat_clear_for_me", idempotent = false) {
            put("p_conversation_id", conversationId)
        }
        return when (el) {
            is JsonPrimitive -> el.booleanOrNull ?: (el.contentOrNull == "true")
            is JsonObject -> el.str("ok") == "true" || el.bool("ok")
            else -> false
        }
    }

    // ─────────── YENİDƏN YAZ (recontact_person — 0020 jsonb) ───────────

    /**
     * „Yenidən yaz“ — ləğv edilmiş insana yenidən yazma:
     *  1. serverdə ən yeni hərəkət LIKE yazılır (kart geri gəlmir);
     *  2. DM söhbəti TAPILIR/YARADILIR;
     *  3. REAL conversation_id qaytarılır → UI placeholder-siz açılır
     *     (əvvəlki „dm-{id}“ uuid-cast çökmə sinfi tam bağlanır).
     * LEGACY: köhnə server boolean qaytarırdı — o halda ok=true, convId=""
     * (klient placeholder axını ilə davam edir — crash yox).
     */
    suspend fun recontact(personId: String): ChatOpenResult {
        if (!isServerId(personId)) {
            return ChatOpenResult(error = "İstifadəçi tapılmadı")
        }
        val el = rpc("recontact_person", idempotent = false) {
            put("p_target_id", personId)
        }
        return when (el) {
            // yeni format (0020): {ok, conversation_id, title, error}
            is JsonObject -> parseOpen(el)
            // legacy format (0015): boolean
            is JsonPrimitive -> ChatOpenResult(ok = el.booleanOrNull ?: true)
            else -> ChatOpenResult(error = "Bağlantı yoxdur")
        }
    }

    // ───────── LƏĞV EDİLMİŞLƏR TARİXÇƏSİ (read_pass_history) ──────────

    /**
     * Keçdiklərimin tarixçəsi — server DISTINCT ON (0020) + burada
     * distinctBy personId: eyni insan İKİ DƏFƏ keçilibsə belə siyahıda
     * bir sətir (LazyColumn key təhlükəsizliyi ikinci qat).
     */
    suspend fun passHistory(): List<PassedPerson> {
        val arr = rpcArray("read_pass_history")
        return parsePassHistory(arr)
    }

    /** Hostile-parse: tarixçə siyahısı + personId dedup (üçüncü qat UI-da). */
    internal fun parsePassHistory(arr: JsonArray): List<PassedPerson> {
        val out = mutableListOf<PassedPerson>()
        for (el in arr) {
            val r = (el as? JsonObject) ?: continue
            val pid = r.str("person_id")
            if (pid.isBlank()) continue
            out.add(
                PassedPerson(
                    personId = pid,
                    name = r.str("name").ifEmpty { "İstifadəçi" },
                    city = r.str("city"),
                    photoUrl = r.str("photo_url"),
                    passedAt = r.str("passed_at"),
                ),
            )
        }
        return out.distinctBy { it.personId }
    }
}
