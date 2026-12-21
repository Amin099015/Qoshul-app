package az.qoshul.app.core.engine

import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

import az.qoshul.app.core.data.RemoteContent
import az.qoshul.app.core.data.QoshulDataSource
import az.qoshul.app.core.data.Taxonomy
import az.qoshul.app.core.data.ServerDataSource
import az.qoshul.app.core.data.dateLabelFor
import az.qoshul.app.core.data.dateLabelToIso
import az.qoshul.app.core.model.ActivityXpResult
import az.qoshul.app.core.model.AppNotification
import az.qoshul.app.core.model.AssistantParse
import az.qoshul.app.core.model.BadgeDef
import az.qoshul.app.core.model.ChatMessage
import az.qoshul.app.core.model.CouponOffer
import az.qoshul.app.core.model.CouponPurchase
import az.qoshul.app.core.model.EventProposal
import az.qoshul.app.core.model.LocalDate
import az.qoshul.app.core.model.MapVisibility
import az.qoshul.app.core.model.NotifType
import az.qoshul.app.core.model.NotificationPrefs
import az.qoshul.app.core.model.Partner
import az.qoshul.app.core.model.Person
import az.qoshul.app.core.model.PersonalityResult
import az.qoshul.app.core.model.QoshulEvent
import az.qoshul.app.core.model.ReportEntry
import az.qoshul.app.core.model.ImageKey
import az.qoshul.app.core.model.ResvStatus
import az.qoshul.app.core.model.ADMIN_VENUE_ID
import az.qoshul.app.core.model.AdminApplication
import az.qoshul.app.core.model.AdminApplyStatus
import az.qoshul.app.core.model.AdminDeposit
import az.qoshul.app.core.model.AdminOffer
import az.qoshul.app.core.model.AdminReservation
import az.qoshul.app.core.model.AdminResvSource
import az.qoshul.app.core.model.AdminZone
import az.qoshul.app.core.model.AdminZoneStatus
import az.qoshul.app.core.model.AdminZoneType
import az.qoshul.app.core.model.EventModStatus
import az.qoshul.app.core.model.EventSource
import az.qoshul.app.core.model.Tour
import az.qoshul.app.core.model.TourOperator
import az.qoshul.app.core.model.TourStage
import az.qoshul.app.core.model.TourStageKind
import az.qoshul.app.core.model.Reservation
import az.qoshul.app.core.model.SpendError
import az.qoshul.app.core.model.SpendPreview
import az.qoshul.app.core.model.UserCoupon
import az.qoshul.app.core.model.VenueXpAccount
import az.qoshul.app.core.model.XpCardCode
import az.qoshul.app.core.model.XpRules
import az.qoshul.app.core.model.ChatConversation
import az.qoshul.app.core.model.ChatMsg
import az.qoshul.app.core.model.MsgState
import az.qoshul.app.core.model.ActivityCategory
import az.qoshul.app.core.model.ActivityEntry
import az.qoshul.app.core.model.ReferralLink
import az.qoshul.app.core.model.PassedPerson
import az.qoshul.app.core.model.AdItem
import az.qoshul.app.core.model.AdPlacement
import az.qoshul.app.core.model.AdsConfig
import az.qoshul.app.core.ads.AdsGate
import az.qoshul.app.core.analytics.Analytics
import az.qoshul.app.core.model.badgeDefs
import az.qoshul.app.core.model.isQuietHours
import az.qoshul.app.core.backend.SyncEvent
import az.qoshul.app.core.backend.SyncSink
import az.qoshul.app.core.safety.Safety
import az.qoshul.app.core.model.parseAssistantEvent
import az.qoshul.app.core.theme.DesignColor
import az.qoshul.app.core.theme.DesignMode
import az.qoshul.app.core.theme.Q
import java.time.LocalDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.asStateFlow


/**
 * LOOP 63 (V3 Faza 6b/7): söhbətlər V2: konversiyalar + optimistic göndəriş — AppEngine-dən
 * ayrılıb; body-lər VERBATIM köçürülüb (davranış dəyişməz).
 */
class ChatEngine internal constructor(c: QoshulCore) : EngineBase(c) {


    // ═════════════════════════ Söhbətlər ═════════════════════════

    // Loop 31: köhnə API-lər eyni imzada qalır, amma ARTIQ çat V2
    // (conversations/chat_messages) üzərindən gedir — çağırış yerləri
    // (EventDetail, profil DM, qrup) qırılmır.
    fun sendEventMessage(eventId: String, text: String) {
        val title = eventsV.firstOrNull { it.id == eventId }?.title ?: "Tədbir söhbəti"
        val conv = conversationsV.firstOrNull { it.isEvent && it.eventId == eventId }
            ?: ChatConversation(
                id = "ev-$eventId", kind = "EVENT", title = title, eventId = eventId,
            ).also { conversationsV.add(0, it) }
        sendChatMessage(conv, text)
        // legacy UI güzgüsü (EventDetail sheets) — qorunur
        eventMessagesV.getOrPut(eventId) { mutableListOf() }
            .add(ChatMessage("Sən", text, mine = true, pending = true))
        emit()
    }


    fun sendFriendMessage(personId: String, text: String) {
        val conv = conversationsV.firstOrNull { it.isDm && it.otherId == personId }
            ?: ChatConversation(
                id = "dm-$personId", kind = "DM",
                title = dataSource.people.firstOrNull { it.id == personId }?.firstName
                    ?: "Söhbət",
                otherId = personId,
            ).also { conversationsV.add(0, it) }
        sendChatMessage(conv, text)
        friendMessagesV.getOrPut(personId) { mutableListOf() }
            .add(ChatMessage("Sən", text, mine = true, pending = true))
        emit()
    }


    // ═════════════ D-195: QRUPLAR (eventlərdən ayrı) ═════════════

    /** D-195 → Loop 31: qrup mesajı çat V2 üzərindən. */
    fun sendGroupMessage(groupId: String, text: String) {
        val g = groupsV.firstOrNull { it.id == groupId }
        val conv = conversationsV.firstOrNull { it.isGroup && it.groupId == groupId }
            ?: ChatConversation(
                id = "gr-$groupId", kind = "GROUP",
                title = g?.name ?: "Qrup söhbəti", groupId = groupId,
            ).also { conversationsV.add(0, it) }
        sendChatMessage(conv, text)
        groupMessagesV.getOrPut(groupId) { mutableListOf() }
            .add(ChatMessage("Sən", text, mine = true, pending = true))
        emit()
    }


    /** D-195: qrup yarat — nəticə callback-də (uğurda refresh + açılış). */
    fun createGroup(
        username: String, name: String, bio: String, city: String,
        onResult: (ok: Boolean, error: String, groupId: String?) -> Unit,
    ) {
        val s = scope ?: return
        s.launch {
            val call = az.qoshul.app.core.backend.RpcCall(
                "create_group",
                kotlinx.serialization.json.buildJsonObject {
                    put("p_username", kotlinx.serialization.json.JsonPrimitive(username.trim().lowercase()))
                    put("p_name", kotlinx.serialization.json.JsonPrimitive(name.trim()))
                    put("p_bio", kotlinx.serialization.json.JsonPrimitive(bio.trim()))
                    put("p_city", kotlinx.serialization.json.JsonPrimitive(city.trim()))
                },
            )
            // Loop 33 (direktiv 6.2): client hazır deyilsə ÇÖKÜŞ YOX — səbirli xəta
            val res = runCatching {
                az.qoshul.app.core.backend.SupabaseBackend.rpcNow(call)
            }.getOrDefault(Result.failure(Exception("Bağlantı hazır deyil")))
            res.getOrNull()?.let { el ->
                val o = (el as? kotlinx.serialization.json.JsonArray)
                    ?.firstOrNull() as? kotlinx.serialization.json.JsonObject
                if (o != null) {
                    val ok = (o["ok"] as? kotlinx.serialization.json.JsonPrimitive)?.content == "true"
                    val err = (o["error"] as? kotlinx.serialization.json.JsonPrimitive)?.content ?: ""
                    val gid = (o["group_id"] as? kotlinx.serialization.json.JsonPrimitive)?.content
                    if (ok) g.sync.refreshFromServer()
                    onResult(ok, err, gid)
                    return@launch
                }
            }
            val cause = res.exceptionOrNull()?.message?.take(80)
            onResult(
                false,
                if (cause != null) "Bağlantı xətası: $cause" else "Qrup yaradıla bilmədi — yenidən cəhd et",
                null,
            )
        }
    }


    /** D-195: username ilə qrupa qoşul (uğurda refresh + açılış). */
    fun joinGroup(
        groupUsername: String,
        onResult: (ok: Boolean, error: String) -> Unit,
    ) {
        val s = scope ?: return
        s.launch {
            val call = az.qoshul.app.core.backend.RpcCall(
                "join_group",
                kotlinx.serialization.json.buildJsonObject {
                    put("p_group_username", kotlinx.serialization.json.JsonPrimitive(groupUsername.trim().lowercase()))
                },
            )
            // Loop 33 (direktiv 6.2): client hazır deyilsə ÇÖKÜŞ YOX — səbirli xəta
            val res = runCatching {
                az.qoshul.app.core.backend.SupabaseBackend.rpcNow(call)
            }.getOrDefault(Result.failure(Exception("Bağlantı hazır deyil")))
            res.getOrNull()?.let { el ->
                val o = (el as? kotlinx.serialization.json.JsonArray)
                    ?.firstOrNull() as? kotlinx.serialization.json.JsonObject
                if (o != null) {
                    val ok = (o["ok"] as? kotlinx.serialization.json.JsonPrimitive)?.content == "true"
                    val err = (o["error"] as? kotlinx.serialization.json.JsonPrimitive)?.content ?: ""
                    if (ok) g.sync.refreshFromServer()
                    onResult(ok, err)
                    return@launch
                }
            }
            val cause2 = res.exceptionOrNull()?.message?.take(80)
            onResult(
                false,
                if (cause2 != null) "Bağlantı xətası: $cause2" else "Qoşulma alınmadı — yenidən cəhd et",
            )
        }
    }


    /** D-195: qrupdan çıx (lokal + leave_group + refresh). */
    fun leaveGroup(groupId: String) {
        report(SyncEvent.LeaveGroupIntent(groupId))
        groupsV.removeAll { it.id == groupId }
        groupMessagesV.remove(groupId)
        emit()
    }


    /** D-195: qrup ID ilə tapma (söhbət başlığı üçün). */
    fun groupById(groupId: String): az.qoshul.app.core.backend.SupabaseReader.GroupInfo? =
        groupsV.firstOrNull { it.id == groupId }


    /** D-196: söhbətlər üçün istifadəçi axtarışı (search_users). */
    suspend fun searchUsers(query: String): List<az.qoshul.app.core.backend.SupabaseReader.SearchUserResult> =
        az.qoshul.app.core.backend.SupabaseReader.searchUsers(query)


    /** D-196: söhbətlər üçün qrup axtarışı (search_groups). */
    suspend fun searchGroups(query: String): List<az.qoshul.app.core.backend.SupabaseReader.SearchGroupResult> =
        az.qoshul.app.core.backend.SupabaseReader.searchGroups(query)


    /** ROL TAB 4: "Söhbəti sil" — şəxsi söhbəti bağlayır (lokal UI state). */
    fun deleteChat(personId: String) {
        friendMessagesV.remove(personId)
        friendshipsV.remove(personId)
        // Loop 31: yeni sistemdəki söhbət də təmizlənir
        conversationsV.removeAll { it.isDm && it.otherId == personId }
        emit()
    }


    // ═════════════════ Loop 31: ÇAT V2 (sahib direktivi) ═════════════════

    /**
     * Çat V2 — söhbət siyahısını serverdən yeniləyir (chat_conversations
     * RPC; oxunmamış sayı + son mesaj serverdə hesablanır). Xəta → mövcud
     * lokal siyahı saxlanılır (səssiz).
     */
    fun refreshConversations() {
        val s = scope ?: return
        if (!az.qoshul.app.core.backend.BackendConfig.isConfigured) return
        s.launch {
            // D-290: TİPLİ nəticə — xəta artıq səssiz boş siyahı deyil.
            when (val r = az.qoshul.app.core.backend.ChatBackend.conversationsResult()) {
                is az.qoshul.app.core.backend.ChatListResult.Ok -> {
                    chatListErrorV = ""
                    val list = r.items
                    if (list.isNotEmpty()) {
                        // lokalkı optimistic placeholder-lərin üzərinə server həqiqəti
                        conversationsV.clear()
                        conversationsV.addAll(list)
                        openConversationV = openConversationV?.let { o ->
                            list.firstOrNull { it.id == o.id } ?: o
                        }
                        emit()
                    } else if (conversationsV.isEmpty()) {
                        // V0.100 (V3 Faza 2): server boş qaytardı / oflayn —
                        // keşdən hidratasiya (restartdan sonra da dolu açılır;
                        // şəbəkə qayıdanda növbəti refresh həqiqəti yazır).
                        val cached = runCatching {
                            az.qoshul.app.core.backend.ChatBackend.cachedConversations()
                        }.getOrNull()
                        if (!cached.isNullOrEmpty()) {
                            conversationsV.addAll(cached)
                            emit()
                        }
                    }
                }
                is az.qoshul.app.core.backend.ChatListResult.Failed -> {
                    // Server xətası: mövcud lokal siyahı SAXLANILIR (data itkisi yox),
                    // UI-a aydın mesaj gedir; keş varsa ondан hidratasiya belə cəhd olunur.
                    chatListErrorV = r.message
                    if (conversationsV.isEmpty()) {
                        val cached = runCatching {
                            az.qoshul.app.core.backend.ChatBackend.cachedConversations()
                        }.getOrNull()
                        if (!cached.isNullOrEmpty()) conversationsV.addAll(cached)
                    }
                    emit()
                }
            }
        }
    }

    /** D-290: söhbət siyahısını yenidən yüklə (UI „Təkrar cəhd et“ düyməsi). */
    fun retryConversations() {
        chatListErrorV = ""
        emit()
        refreshConversations()
    }


    /**
     * Çat V2 — otağı açır: tarixçə kursorla yüklənir, serverdə oxundu
     * işarələnir (oxunmamış sıfırlanır), analitika qeydə alınır.
     */
    fun openConversation(c: ChatConversation) {
        openConversationV = c
        chatLoadingV = true
        chatHistoryEndV.remove(c.id)
        emit()
        Analytics.track("chat_open", props = mapOf("kind" to c.kind))
        val s = scope ?: return
        s.launch {
            // T1 (Loop 37 texniki tələb 1 — „söhbətə daxil olarkən çökmə“):
            // açılış korpusu TAM əhatəlidir — şəbəkə/oxunuş xətaları launch-ı
            // çökdürmür; loading state hər halda söndürülür (UI asılmır).
            // Loop 38: bütün RPC-lər ChatBackend-dən — uuid qapısı + total
            // try (placeholder id ilə mark_read/history çağrılmır belə).
            runCatching {
                az.qoshul.app.core.backend.ChatBackend.markRead(c.id)
                val msgs = az.qoshul.app.core.backend.ChatBackend.history(c.id)
                if (msgs.isNotEmpty()) {
                    // server DESC qaytarır → kronoloji ardıcıllıq üçün çevir
                    chatMsgsV[c.id] = msgs.asReversed().toMutableList()
                }
                val i = conversationsV.indexOfFirst { it.id == c.id }
                if (i >= 0) conversationsV[i] = conversationsV[i].copy(unread = 0)
            }
            chatLoadingV = false
            emit()
        }
    }


    /** Çat V2 — otağı qapat (geri: siyahı). */
    fun closeConversation() {
        openConversationV = null
        emit()
    }


    /** Çat V2 — köhnə mesajları yüklə (kursor səhifələmə, yuxarı scroll). */
    fun loadOlderMessages(convId: String) {
        val cur = chatMsgsV[convId] ?: return
        if (convId in chatHistoryEndV) return
        val first = cur.firstOrNull()?.id ?: return
        if (first < 0) return // optimistic ön sıra — server ID gözlənilir
        val s = scope ?: return
        s.launch {
            // T1 (Loop 37): köhnə səhifə yükləmə də eyni müdafiədədir.
            // Loop 38: ChatBackend.history — uuid qapısı (placeholder id ilə
            // RPC getmir, boş qayıdış).
            runCatching {
                val existing = cur.map { it.id }.toSet()
                val older = az.qoshul.app.core.backend.ChatBackend.history(
                    convId, before = first,
                )
                // deduplis: təkrar çağırışda eyni səhifə ikiqat prepend olmasın
                val fresh = older.filter { it.id !in existing }
                if (fresh.isEmpty()) {
                    chatHistoryEndV.add(convId)
                    return@runCatching
                }
                chatMsgsV[convId] = (fresh.asReversed() + cur).toMutableList()
                emit()
            }
        }
    }


    /**
     * Çat V2 — mesaj göndər (optimistic + chat_send RPC + keçid
     * PENDING→SENT / FAILED). Placeholder söhbət serverdə yaradılır.
     */
    fun sendChatMessage(conv: ChatConversation, text: String) {
        val t = text.trim()
        if (t.isEmpty() || t.length > 2000) return
        val kind = when {
            conv.isEvent -> "EVENT"
            conv.isGroup -> "GROUP"
            else -> "PERSONAL"
        }
        val local = ChatMsg(
            id = chatLocalId--, senderId = "me", senderName = "Sən",
            body = t, mine = true, createdAt = "", state = MsgState.PENDING,
        )
        chatMsgsV.getOrPut(conv.id) { mutableListOf() }.add(local)
        val i = conversationsV.indexOfFirst { it.id == conv.id }
        if (i >= 0) {
            conversationsV[i] = conversationsV[i].copy(
                lastMessage = t, lastMine = true, unread = 0,
            )
        }
        logActivity(ActivityCategory.CHAT, "Mesaj göndərildi", kind.lowercase(), conv.otherId)
        Analytics.track("message_sent", props = mapOf("kind" to kind.lowercase()))
        emit()
        val s = scope ?: return
        s.launch {
            // Loop 38: ChatBackend.send — uuid qapısı + total try (xəta
            // kallerə çatmır; FAILED state aşağıda qoyulur).
            val res = runCatching {
                az.qoshul.app.core.backend.ChatBackend.send(
                    kind = kind,
                    body = t,
                    eventId = conv.eventId,
                    recipientId = conv.otherId,
                    groupId = conv.groupId,
                )
            }.getOrNull() ?: az.qoshul.app.core.backend.ChatSendResult(error = "Şəbəkə xətası")
            val ok = res.ok
            val serverConv = res.conversationId
            val list = chatMsgsV[conv.id]
            if (ok && list != null) {
                val idx = list.indexOfFirst { it.id == local.id }
                if (idx >= 0) {
                    list[idx] = list[idx].copy(state = MsgState.SENT)
                }
                if (serverConv.isNotBlank() && serverConv != conv.id) {
                    // placeholder → server ID keçidi
                    chatMsgsV[serverConv] = list
                    chatMsgsV.remove(conv.id)
                    val ci = conversationsV.indexOfFirst { it.id == conv.id }
                    if (ci >= 0) {
                        conversationsV[ci] = conversationsV[ci].copy(id = serverConv)
                        openConversationV = openConversationV?.let { o ->
                            if (o.id == conv.id) o.copy(id = serverConv) else o
                        }
                    }
                }
            } else if (list != null) {
                // uğursuz → „göndərilmədi“ (itirilmir, yenidən cəhd mümkün)
                val idx = list.indexOfFirst { it.id == local.id }
                if (idx >= 0) list[idx] = list[idx].copy(state = MsgState.FAILED)
            }
            emit()
            if (ok) refreshConversations()
        }
    }


    /** Çat V2 — „mənim üçün təmizlə“ (cleared_before watermark serverdə). */
    fun clearConversation(convId: String) {
        chatMsgsV.remove(convId)
        conversationsV.removeAll { it.id == convId }
        if (openConversationV?.id == convId) openConversationV = null
        emit()
        val s = scope ?: return
        s.launch {
            runCatching {
                az.qoshul.app.core.backend.SupabaseBackend.rpcNow(
                    az.qoshul.app.core.backend.RpcCall(
                        "chat_clear_for_me",
                        kotlinx.serialization.json.buildJsonObject {
                            put("p_conversation_id", kotlinx.serialization.json.JsonPrimitive(convId))
                        },
                    ),
                )
            }
        }
    }


    /** Çat V2 — hədəfə görə söhbəti tap/aç (chatFocus keçidləri üçün). */
    fun openDmWith(personId: String, fallbackName: String = "Söhbət") {
        val conv = conversationsV.firstOrNull { it.isDm && it.otherId == personId }
            ?: ChatConversation(
                id = "dm-$personId", kind = "DM", title = fallbackName,
                otherId = personId,
            ).also { conversationsV.add(0, it) }
        openConversation(conv)
        // Loop 33 (direktiv 6.2): placeholder → REAL id (chat_open RPC)
        if (conv.id.startsWith("dm-")) resolveConversation(conv, "PERSONAL", null, null, personId)
    }


    /** Çat V2 — tədbir söhbətini aç (chatFocus.Event). */
    fun openEventChat(eventId: String, fallbackTitle: String = "Tədbir qrupu") {
        val conv = conversationsV.firstOrNull { it.isEvent && it.eventId == eventId }
            ?: ChatConversation(
                id = "ev-$eventId", kind = "EVENT",
                title = eventsV.firstOrNull { it.id == eventId }?.title ?: fallbackTitle,
                eventId = eventId,
            ).also { conversationsV.add(0, it) }
        openConversation(conv)
        // Loop 33 (direktiv 6.2): placeholder → REAL id (chat_open RPC)
        if (conv.id.startsWith("ev-")) resolveConversation(conv, "EVENT", eventId, null, null)
    }


    /** Çat V2 — qrup söhbətini aç (chatFocus.Group). */
    fun openGroupChat(groupId: String, fallbackTitle: String = "Qrup söhbəti") {
        val conv = conversationsV.firstOrNull { it.isGroup && it.groupId == groupId }
            ?: ChatConversation(
                id = "gr-$groupId", kind = "GROUP",
                title = groupsV.firstOrNull { it.id == groupId }?.name ?: fallbackTitle,
                groupId = groupId,
            ).also { conversationsV.add(0, it) }
        openConversation(conv)
        // Loop 33 (direktiv 6.2): placeholder → REAL id (chat_open RPC)
        if (conv.id.startsWith("gr-")) resolveConversation(conv, "GROUP", null, groupId, null)
    }


    /**
     * Loop 38: placeholder → REAL server conversation_id keçidi (vahid
     * nöqtə — recontactPerson + resolveConversation yolları üçün).
     * Idempotentdir: artıq keçilibsə heç nə etmir.
     */
    internal fun swapConversationId(oldId: String, newId: String, newTitle: String) {
        if (oldId == newId) return
        val i = conversationsV.indexOfFirst { it.id == oldId }
        if (i < 0) return // artıq keçilib / silinib — heç nə etmə
        val updated = conversationsV[i].copy(id = newId, title = newTitle.ifBlank { conversationsV[i].title })
        conversationsV[i] = updated
        chatMsgsV[newId] = chatMsgsV.remove(oldId) ?: mutableListOf()
        if (openConversationV?.id == oldId) {
            // real id ilə tarixçə + oxunmuş işarəsi yenidən yüklənir
            openConversation(updated)
        }
        emit()
    }


    /**
     * Loop 33 (direktiv 6.2): chat_open — REAL conversation_id al (placeholder
     * „dm-{id}“ uuid-cast xətasının kök həlli: chat_mark_read / chat_history
     * artıq real uuid ilə işləyir; tarixçə ilk açılışda düzgün gəlir).
     * RPC uğursuzsa köhnə placeholder davranışı qalır (crash YOX).
     */
    private fun resolveConversation(
        conv: ChatConversation,
        kind: String,
        eventId: String?,
        groupId: String?,
        recipientId: String?,
    ) {
        val s = scope ?: return
        s.launch {
            // Loop 38: ChatBackend.open — uuid qapısı (test/placeholder id-lər
            // RPC-yə düşmür), total try, hostile-parse. Uğurda placeholder
            // → REAL id (vahid swapConversationId nöqtəsi).
            runCatching {
                val r = az.qoshul.app.core.backend.ChatBackend.open(
                    kind = kind,
                    eventId = eventId,
                    groupId = groupId,
                    recipientId = recipientId,
                )
                if (r.ok && r.conversationId.isNotBlank()) {
                    swapConversationId(conv.id, r.conversationId, r.title)
                }
            }
        }
    }


    /** Loop 33 (direktiv 6.2): açıq söhbətin canlı sinxronu — serverdən
     *  YENİ mesaj varsa (id böyükdürsə) siyahı yenilənir; optimistic
     *  (mənfi id) sətirlər pozulmur. */
    fun refreshChatMessages(convId: String) {
        val s = scope ?: return
        s.launch {
            runCatching {
                // Loop 38: ChatBackend.history — uuid qapısı daxildə
                val msgs = az.qoshul.app.core.backend.ChatBackend.history(convId)
                val server = msgs.asReversed()
                val local = chatMsgsV[convId].orEmpty()
                val newestLocal = local.lastOrNull { it.id > 0 }?.id ?: 0
                val newestServer = server.lastOrNull { it.id > 0 }?.id ?: 0
                if (newestServer > newestLocal) {
                    chatMsgsV[convId] = server.toMutableList()
                    emit()
                }
            }
        }
    }

}
