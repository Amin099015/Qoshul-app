package az.qoshul.app.features.chats

/*
 * ════════════════════════════════════════════════════════════════════
 * SÖHBƏTLƏR / MESAJLAR — LOOP 60 TAM YENİDƏNQURMA (sahib direktivi
 * 2026-12-17: „mesajlar sistemindəki hərşeyi sıfırdan yaz, var olanı
 * tam sil sonra yenidən yarat … 3 şəkildən chat və digər yaxşı olmayan
 * hissələrin stilini bənzət“).
 *
 * LOOP 60 DİZAYNI (Evenro „Chat and Message“ dili, Qoşul rəngləri):
 *  • SİYAHI: böyük başlıq solda + qrup-yarat ikonu; pill axtarış
 *    (boz dolğu, lup, təmizlə); Şip-Şak zolağı; pill kateqoriya
 *    keçidləri (aktiv brend dolğu + ağ mətn, badge hər tabda);
 *  • SIRA: 56dp dairə avatar + ad W700 + son mesaj boz + vaxt sağ
 *    üst + oxunmamış brend badge; sıralar arasında nazik ayırıcı;
 *  • OTAQ: ağ başlıq (gerı + avatar + ad + status/„yazır…“ + ⋮);
 *    balonlar — göndərilən BREND yaşıl/ağ mətn, gələn açıq boz/tünd
 *    mətn, 16dp radius + göndərən tərəfində kiçik „quyruq“ küncü;
 *    gün ayırıcı kapsulları; pill „Mesaj yaz...“ composer + göndər
 *    dairəsi; tez-cavab çipləri (DM-də).
 *
 * ARXİTEKTURA (Loop 31-dən qorunur):
 *  • Söhbət siyahısı YALNIZ serverdən: conversations cədvəli (DM +
 *    EVENT + GROUP birlikdə) — son mesaj, vaxt, oxunmamış sayı və
 *    başlıq serverdə hesablanır (chat_conversations RPC).
 *  • Otaq ayrı kompozisiyadır (ChatRoom): gün ayırıcıları, oxundu
 *    nişanları, kursor səhifələmə, typing real-vaxt, qaralamalar,
 *    tez cavablar.
 *  • QORUNAN mexanikalar: chatFocus, TypingIndicator broadcast,
 *    pull-to-refresh, axtarış (istifadəçi + qrup), qrup yarat/qoşul,
 *    report / uyğunluğu ləğv et / blokla / söhbəti sil.
 * ════════════════════════════════════════════════════════════════════
 */

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.qoshul.app.core.backend.SupabaseBackend
import az.qoshul.app.core.backend.TypingIndicator
import az.qoshul.app.core.engine.ChatEngine
import az.qoshul.app.core.engine.EcosystemEngine
import az.qoshul.app.core.engine.PeopleEngine
import az.qoshul.app.core.engine.SyncEngine
import az.qoshul.app.core.model.ChatConversation
import az.qoshul.app.core.model.ChatMsg
import az.qoshul.app.core.model.MsgState
import az.qoshul.app.core.model.reportReasons
import az.qoshul.app.core.motion.StaggerIn
import az.qoshul.app.core.motion.TypingDots
import az.qoshul.app.core.motion.pressable
import az.qoshul.app.core.glass.GlassSurface
import az.qoshul.app.core.theme.Q
import az.qoshul.app.core.theme.T
import az.qoshul.app.core.ui.AvatarImage
import az.qoshul.app.core.ui.ChatFocusState
import az.qoshul.app.core.ui.EmptyState
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * D-290: söhbət siyahısının boş/xəta vəziyyəti — glassmorphism kart.
 * Əvvəlki `EmptyState` yalnız mətn idi: server xətası boş ekrana bənzəyirdi
 * və istifadəçi heç nə edə bilmirdi. İndi: yaşıl-kəhrəba şüşə kartı, aydın
 * başlıq + tam genişlikli (kəsilməyən) brend düyməsi.
 */
@Composable
private fun ChatListStateCard(
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 26.dp, bottom = 12.dp),
        shape = RoundedCornerShape(24.dp),
        luminance = 0.46f,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Q.secondary, Q.rankBadgeBg))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.ChatBubbleOutline,
                    contentDescription = null,
                    tint = Q.primaryText,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(title, style = T.h2, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(
                message,
                style = T.bodySm.copy(color = Q.mutedFg),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(18.dp))
            // Tam genişlikli brend düyməsi — kartın iç paddingində, heç vaxt kəsilmir.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Q.rPill))
                    .background(Q.primary)
                    .pressable(onClick = onAction)
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    actionLabel,
                    style = T.label.copy(color = Q.primaryFg),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}


/** Söhbətlər tabı — vahid siyahı (server conversations) + otaq. */
@Composable
fun ChatsScreen(
    people: PeopleEngine,
    chat: ChatEngine,
    ecosystem: EcosystemEngine,
    sync: SyncEngine,
    chatFocus: ChatFocusState? = null,
    onOpenPeople: () -> Unit = {},
) {
    val st by people.state.collectAsStateWithLifecycle()

    // Açıldıqda siyahını serverdən yenilə (chat_conversations RPC).
    // Loop 39 (sahib direktivi: „user hansı pəncərəni açsa anlıq olaraq
    // ordakı fielddən databaseyə info versin“): CANLI SORĞULAMA — tab
    // görünən olduğu müddətdə hər 5 saniyədə siyahı serverdən təzələnir
    // (realtime əvəzinə sadə və etibarlı poll; şəbəkə xətası səssiz udulur —
    // refreshing qorunması AppEngine-dədir).
    LaunchedEffect(Unit) {
        while (true) {
            chat.refreshConversations()
            kotlinx.coroutines.delay(5000)
        }
    }

    // chatFocus (EventDetail / profil / match-dən) → söhbəti aç.
    LaunchedEffect(chatFocus?.request) {
        when (val r = chatFocus?.request) {
            is ChatFocusState.Target.Event -> {
                chat.openEventChat(r.eventId)
                chatFocus.consume()
            }
            is ChatFocusState.Target.Friend -> {
                chat.openDmWith(r.personId, people.personById(r.personId)?.firstName ?: "Söhbət")
                chatFocus.consume()
            }
            is ChatFocusState.Target.Group -> {
                chat.openGroupChat(r.groupId)
                chatFocus.consume()
            }
            null -> Unit
        }
    }

    // Otaq açıqdırsa sistem GERİ otağı qapatır (tətbiqi yox).
    BackHandler(enabled = st.openConversation != null) { chat.closeConversation() }

    val open = st.openConversation
    if (open != null) {
        ChatRoom(
            people, chat = chat,
            conv = open,
            onBack = { chat.closeConversation() },
        )
    } else {
        ConversationList(people, chat, ecosystem, sync, onOpenPeople)
    }
}

// ═════════════════════════ Söhbət siyahısı ═════════════════════════

@Composable
private fun ConversationList(
    people: PeopleEngine,
    chat: ChatEngine,
    ecosystem: EcosystemEngine,
    sync: SyncEngine,
    onOpenPeople: () -> Unit = {},
) {
    val st by people.state.collectAsStateWithLifecycle()
    val conversations = st.conversations
    // ═══ Loop 37 (texniki tələb 2 — „Şəxsi Söhbətlər və Qrupların
    // Ayrılması“): Hamısı / Şəxsi / Qruplar keçidləri; hər tabda oxunmamış
    // mesaj sayı badge-i. Şəxsi = təkbətək DM; Qruplar = tədbir + tur +
    // maraq qruplarının yazışmaları. ═══
    var chatTab by rememberSaveable { mutableIntStateOf(0) }

    // ═══ Axtarış (istifadəçi + qrup) — 350ms debounce, paralel RPC ═══
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var userResults by remember {
        mutableStateOf<List<az.qoshul.app.core.backend.SupabaseReader.SearchUserResult>>(emptyList())
    }
    var groupResults by remember {
        mutableStateOf<List<az.qoshul.app.core.backend.SupabaseReader.SearchGroupResult>>(emptyList())
    }
    var searchBusy by remember { mutableStateOf(false) }
    var joinError by remember { mutableStateOf("") }
    // ═══ V2 (Addım 4): ŞİP-ŞAK & QEYDLƏR — zolaq + kamera + viewer ═══
    var snapCameraOpen by remember { mutableStateOf(false) }
    var viewingSnap by remember {
        mutableStateOf<az.qoshul.app.core.model.SnapTrayItem?>(null)
    }
    // Auditoriya üçün qarşılıqlı dostlar (id → ad)
    val friendOptions = remember(st.friendships, st.version) {
        st.friendships.filterValues { it == "accepted" }.keys.mapNotNull { id ->
            val p = people.personById(id)
            (p?.firstName?.ifBlank { null } ?: "Dost").let { name -> id to "$name ${p?.lastName ?: ""}".trim() }
        }
    }
    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        if (q.length < 2) {
            userResults = emptyList(); groupResults = emptyList()
            return@LaunchedEffect
        }
        kotlinx.coroutines.delay(350)
        searchBusy = true
        try {
            kotlinx.coroutines.coroutineScope {
                val users = async {
                    runCatching { chat.searchUsers(q) }.getOrDefault(emptyList())
                }
                val groups = async {
                    runCatching { chat.searchGroups(q) }.getOrDefault(emptyList())
                }
                userResults = users.await()
                groupResults = groups.await()
            }
        } finally {
            searchBusy = false
        }
    }

    var showCreateGroup by remember { mutableStateOf(false) }
    if (showCreateGroup) {
        CreateGroupSheet(
            onDismiss = { showCreateGroup = false },
            onCreate = { username, name, bio ->
                chat.createGroup(username, name, bio, st.city) { ok, error, gid ->
                    if (ok && gid != null) {
                        showCreateGroup = false
                        chat.refreshConversations()
                    } else {
                        joinError = error
                    }
                }
            },
        )
    }

    val refreshing by people.refreshing.collectAsStateWithLifecycle()
    PullToRefreshBox(isRefreshing = refreshing, onRefresh = {
        sync.refreshFromServer()
        chat.refreshConversations()
    }) {
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            // — başlıq: „Mesajlar“ solda + qrup-yarat sağda —
            item(key = "title") {
                Column(Modifier.padding(top = 14.dp, bottom = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Mesajlar", style = T.h1)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                if (conversations.isEmpty()) "Görüşdən əvvəl tanış olaq."
                                else "${conversations.size} söhbət · canlı",
                                style = T.metaSm,
                            )
                        }
                        // qrup yaratma düyməsi
                        IconButton(onClick = { showCreateGroup = true }) {
                            Icon(Icons.Filled.Add, "Qrup yarat", tint = Q.primaryText)
                        }
                    }
                }
            }
            // — axtarış zolağı —
            item(key = "search") {
                SearchField(value = searchQuery, onValueChange = { searchQuery = it })
                if (joinError.isNotBlank()) {
                    Text(
                        joinError,
                        style = T.bodySm.copy(color = Q.destructive),
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
            // — V2 (Addım 4): ŞİP-ŞAK & QEYDLƏR ZOLAĞI — axtarışın
            // dərhal altında, kateqoriya tablarının ÜSTÜNDƏ (spec dili):
            // öz kartın (24s qeyd + kamera) + dostların 1x snap halqaları.
            item(key = "snapsTray") {
                az.qoshul.app.features.snaps.SnapsTray(
                    engine = ecosystem,
                    myNote = st.myNote,
                    tray = st.snapTray,
                    onOpenCamera = { snapCameraOpen = true },
                    onOpenViewer = { viewingSnap = it },
                )
            }
            // — Loop 37 (texniki tələb 2): KATEQORİYA KEÇİDLƏRİ axtarış
            // panelinin ALTINDA — Hamısı · Şəxsi · Qruplar · İstəklər +
            // oxunmamış badge. Axtarış aktiv olanda gizlidir.
            if (searchQuery.trim().length < 2) {
                item(key = "chatTabs") {
                    val dmUnread = conversations
                        .filter { !it.isEvent && !it.isGroup }.sumOf { it.unread }
                    val grpUnread = conversations
                        .filter { it.isEvent || it.isGroup }.sumOf { it.unread }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    ) {
                        ChatTabPill(
                            label = "Hamısı", unread = dmUnread + grpUnread,
                            active = chatTab == 0, modifier = Modifier.weight(1f),
                        ) { chatTab = 0 }
                        ChatTabPill(
                            label = "Şəxsi", unread = dmUnread,
                            active = chatTab == 1, modifier = Modifier.weight(1f),
                        ) { chatTab = 1 }
                        ChatTabPill(
                            label = "Qruplar", unread = grpUnread,
                            active = chatTab == 2, modifier = Modifier.weight(1f),
                        ) { chatTab = 2 }
                        // V2 (Addım 8): İSTƏKLƏR — gələn dostluq istəkləri
                        ChatTabPill(
                            label = "İstəklər",
                            unread = st.friendships.count { it.value == "received" },
                            active = chatTab == 3, modifier = Modifier.weight(1f),
                        ) { chatTab = 3 }
                    }
                }
            }
            // — axtarış nəticələri (siyahını əvəz edir) —
            if (searchQuery.trim().length >= 2) {
                if (userResults.isEmpty() && groupResults.isEmpty() && !searchBusy) {
                    item(key = "no-results") {
                        Text(
                            "Heç nə tapılmadı",
                            style = T.subtitle,
                            modifier = Modifier.padding(top = 16.dp, start = 16.dp),
                        )
                    }
                }
                if (userResults.isNotEmpty()) {
                    item(key = "search-users") {
                        SectionLabel(icon = Icons.Filled.Person, title = "İstifadəçilər")
                        userResults.forEach { u ->
                            ConversationRow(
                                title = if (u.username.isNotBlank()) "@${u.username}" else u.displayName,
                                subtitle = (if (u.username.isNotBlank()) u.displayName else u.city) +
                                    " · Şəxsi",
                                avatarUrl = "", icon = Icons.Filled.Person,
                                unread = 0, time = "", onClick = { chat.openDmWith(u.personId, u.displayName) },
                            )
                        }
                    }
                }
                if (groupResults.isNotEmpty()) {
                    item(key = "search-groups") {
                        SectionLabel(icon = Icons.Filled.Groups, title = "Qruplar")
                        groupResults.forEach { g ->
                            ConversationRow(
                                title = g.name,
                                subtitle = "@${g.username} · ${g.memberCount} üzv" +
                                    if (g.isMember) " · üzvsən" else "",
                                avatarUrl = "", icon = Icons.Filled.Group,
                                unread = 0, time = "",
                                onClick = {
                                    if (g.isMember) {
                                        chat.openGroupChat(g.groupId, g.name)
                                    } else {
                                        chat.joinGroup(g.username) { ok, error ->
                                            if (ok) chat.openGroupChat(g.groupId, g.name)
                                            else joinError = error
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
                return@LazyColumn
            }
            // — tab filtri — V2 (Addım 8): „Qoshul Bələdçi“ söhbəti
            // HƏMİŞƏ birinci pinlənir.
            val pinnedConvs = conversations.sortedByDescending {
                it.title == "Qoshul Bələdçi"
            }
            val shownConvs = when (chatTab) {
                1 -> pinnedConvs.filter { !it.isEvent && !it.isGroup }
                2 -> pinnedConvs.filter { it.isEvent || it.isGroup }
                // V2 (Addım 8): İstəklər tabı — söhbət siyahısı BOŞ (istək
                // kartları aşağıda item kimi göstərilir)
                3 -> emptyList()
                else -> conversations
            }
            // ═══ V2 (Addım 8): İSTƏKLƏR TABI — gələn dostluq istəkləri
            // (qəbul et / rədd et; RespondFriendIntent → server) ═══
            if (chatTab == 3) {
                val requests = st.friendships
                    .filter { it.value == "received" }.keys.toList()
                if (requests.isEmpty()) {
                    item(key = "req-empty") {
                        EmptyState(
                            icon = Icons.Filled.PersonAdd,
                            text = "Yeni dostluq istəyi yoxdur.\nİnsanlar sənə yazanda burada görünəcək.",
                        )
                    }
                } else {
                    items(requests, key = { "req-$it" }) { personId ->
                        val p = people.personById(personId)
                        val name = p?.fullName ?: "İstifadəçi"
                        RequestCard(name = name, photo = p?.image ?: "", personId = personId,
                            onAccept = { people.acceptFriend(personId, true) },
                            onDecline = { people.acceptFriend(personId, false) })
                    }
                }
            } else if (shownConvs.isEmpty()) {
                item(key = "empty") {
                    // D-290: boş ekran artıq səssiz deyil — server xətası
                    // olduqda aydın mesaj + təkrar cəhd, həqiqətən boş
                    // olduqda isə „insanları tap“ keçidi (glassmorphism kart).
                    val listError = st.chatListError
                    if (listError.isNotBlank()) {
                        ChatListStateCard(
                            title = "Söhbətlər yüklənmədi",
                            message = listError,
                            actionLabel = "Təkrar cəhd et",
                            onAction = { chat.retryConversations() },
                        )
                    } else {
                        ChatListStateCard(
                            title = "Hələ söhbət yoxdur",
                            message = when (chatTab) {
                                1 -> "Tədbirə qoşul və ya maraq bildir — təkbətək söhbətlər burada açılır."
                                2 -> "Tədbir qruplarına qoşul — yazışmalar burada görünür."
                                else -> "Yeni insanlarla tanış ol, söhbəti burada başlat."
                            },
                            actionLabel = "İnsanları tap",
                            onAction = onOpenPeople,
                        )
                    }
                }
            } else {
                // — vahid söhbət siyahısı (DM + EVENT + GROUP birlikdə) —
                itemsIndexed(shownConvs, key = { _, c -> c.id }) { i, c ->
                    StaggerIn(i.coerceIn(0, 8)) {
                        ConversationRow(
                            title = c.title,
                            subtitle = when {
                                c.isEvent -> "Tədbir qrupu" +
                                    if (c.lastMessage.isEmpty()) "" else " · ${c.lastMessage}"
                                c.isGroup -> "Qrup" +
                                    if (c.lastMessage.isEmpty()) "" else " · ${c.lastMessage}"
                                else -> if (c.lastMessage.isEmpty()) "Şəxsi söhbət"
                                else (if (c.lastMine) "Sən: " else "") + c.lastMessage
                            },
                            avatarUrl = c.avatarUrl,
                            icon = when {
                                c.isEvent -> Icons.Filled.Groups
                                c.isGroup -> Icons.Filled.Group
                                else -> Icons.Filled.Person
                            },
                            unread = c.unread,
                            time = timeLabel(c.lastAt),
                            onClick = { chat.openConversation(c) },
                        )
                    }
                }
            }
        }
    }
// ═══ V2 (Addım 4): Şip-Şak tam-ekran qatları ═══
    if (snapCameraOpen) {
        az.qoshul.app.features.snaps.SnapCameraSheet(
            engine = ecosystem,
            friendIds = friendOptions,
            onDismiss = { snapCameraOpen = false },
        )
    }
    viewingSnap?.let { snap ->
        az.qoshul.app.features.snaps.SnapViewerOverlay(
            engine = ecosystem, snap = snap,
            onDismiss = { viewingSnap = null },
        )
    }
}

/**
 * Axtarış zolağı — Loop 33 (direktiv 6.1): doldurulmuş pill, ikon +
 * təmizlə düyməsi. Loop 60: boz dolğu (#F5F5F7 dili → Q.muted).
 */
@Composable
private fun SearchField(value: String, onValueChange: (String) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .background(Q.muted, RoundedCornerShape(Q.rPill.dp))
            .padding(horizontal = 14.dp, vertical = 11.dp),
    ) {
        Icon(Icons.Filled.Search, null, tint = Q.mutedFg, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = T.bodySm.copy(color = Q.foreground),
            cursorBrush = SolidColor(Q.primary),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) {
                        Text("İstifadəçi (@ad.soyad) və ya qrup axtar", style = T.bodySm.copy(color = Q.mutedFg))
                    }
                    inner()
                }
            },
        )
        if (value.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.Filled.Close, "Axtarışı təmizlə",
                tint = Q.mutedFg, modifier = Modifier
                    .size(16.dp)
                    .pressable(onClick = { onValueChange("") }),
            )
        }
    }
}

/** Bölmə etiketi — kiçik ikon + başlıq (axtarış nəticələri). */
@Composable
private fun SectionLabel(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = 14.dp, bottom = 4.dp, start = 4.dp),
    ) {
        Icon(icon, null, tint = Q.primaryText, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(title, style = T.label)
    }
}

/**
 * Söhbət sətri — Evenro dili: 56dp avatar, ad W700, son mesaj boz,
 * vaxt sağ üst, oxunmamış brend badge, sıra altında nazik ayırıcı.
 */
@Composable
private fun ConversationRow(
    title: String,
    subtitle: String,
    avatarUrl: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    unread: Int,
    time: String,
    onClick: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .pressable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 12.dp),
        ) {
            // avatar: server foto → baş hərf dairəsi (brend)
            if (avatarUrl.isNotBlank()) {
                AvatarImage(avatarUrl, title, Modifier.size(56.dp).clip(CircleShape))
            } else {
                Box(
                    Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Q.secondary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, null, tint = Q.primaryText, modifier = Modifier.size(24.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title, style = T.body.copy(fontWeight = FontWeight.W700),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(8.dp))
                    if (time.isNotBlank()) {
                        Text(
                            time.substringBefore(" · "), style = T.metaSm.copy(color = Q.mutedFg),
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        subtitle,
                        style = T.bodySm.copy(
                            color = Q.mutedFg,
                            fontWeight = if (unread > 0) FontWeight.W600 else FontWeight.W400,
                        ),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (unread > 0) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier
                                .size(if (unread > 9) 24.dp else 20.dp)
                                .clip(CircleShape)
                                .background(Q.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                unread.coerceAtMost(99).toString(),
                                style = T.metaSm.copy(color = Q.primaryFg, fontWeight = FontWeight.W700),
                            )
                        }
                    }
                }
            }
        }
        // — nazik ayırıcı (Evenro siyahı dili) —
        Box(
            Modifier
                .padding(start = 68.dp)
                .fillMaxWidth()
                .height(1.dp)
                .background(Q.border)
        )
    }
}

/** V2 (Addım 8): dostluq istəyi kartı — qəbul (brend) / rədd (kontur). */
@Composable
private fun RequestCard(
    name: String,
    photo: String,
    personId: String,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .background(Q.card, RoundedCornerShape(16.dp))
            .border(1.dp, Q.border, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        if (photo.isNotBlank()) {
            AvatarImage(photo, name, Modifier.size(44.dp).clip(CircleShape))
        } else {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Q.secondary),
                contentAlignment = Alignment.Center,
            ) { Text(name.take(1).uppercase().ifEmpty { "?" }, style = T.titleLg.copy(color = Q.primaryText)) }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = T.bodySm.copy(fontWeight = FontWeight.W700), maxLines = 1)
            Text("Sənə dostluq istəyi göndərib", style = T.metaSm.copy(color = Q.mutedFg), maxLines = 1)
        }
        // QƏBUL — brend pill
        Box(
            Modifier
                .background(Q.primary, RoundedCornerShape(Q.rPill))
                .pressable(onClick = onAccept)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) { Text("Qəbul", style = T.button.copy(color = Q.primaryFg)) }
        Spacer(Modifier.width(6.dp))
        // RƏDD — kontur pill
        Box(
            Modifier
                .border(1.dp, Q.border, RoundedCornerShape(Q.rPill))
                .pressable(onClick = onDecline)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) { Text("Rədd", style = T.button.copy(color = Q.mutedFg)) }
    }
}

// ═════════════════════════ Söhbət otağı ═════════════════════════

@Composable
private fun ChatRoom(
    people: PeopleEngine, chat: ChatEngine,
    conv: ChatConversation,
    onBack: () -> Unit,
) {
    val st by people.state.collectAsStateWithLifecycle()
    val messages = st.chatMessages[conv.id] ?: emptyList()

    // Qaralama — hər söhbətə ayrıca (proses ölümündən sağ qalır).
    var text by rememberSaveable(conv.id) { mutableStateOf("") }
    val typingKey = chatTypingKey(conv)
    val typing = TypingIndicator.rememberTyping(typingKey)
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var jumpedToEnd by rememberSaveable(conv.id) { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var clearDialog by remember { mutableStateOf(false) }
    var reportOpen by remember { mutableStateOf(false) }
    var lastQuickAt by remember { mutableLongStateOf(0L) }

    // Yeni mesaj gələndə: aşağıdadırsa sona dart (yuxarıda oxuyursa YOX).
    LaunchedEffect(messages.size) {
        if (messages.isEmpty()) return@LaunchedEffect
        if (!jumpedToEnd) {
            runCatching { listState.scrollToItem(messages.size - 1) }
            jumpedToEnd = true
        } else if (!listState.canScrollForward) {
            runCatching { listState.animateScrollToItem(messages.size - 1) }
        }
    }

    // Yuxarı çatanda köhnə səhifə (kursor səhifələmə).
    val atTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex <= 0 && messages.size > 0 }
    }
    LaunchedEffect(atTop) {
        if (atTop) chat.loadOlderMessages(conv.id)
    }

    // Loop 33 (direktiv 6.2: „real-time işləməsini təmin et“): açıq qaldığı
    // müddətdə söhbət 5 saniyədən bir serverlə canlı sinxronlaşır — yeni
    // gələn mesajlar dərhal görünür (optimistic sətirlər qorunur);
    // „yazır…“ göstəricisi Realtime broadcast ilə işləyir.
    LaunchedEffect(conv.id) {
        while (true) {
            kotlinx.coroutines.delay(5000)
            chat.refreshChatMessages(conv.id)
        }
    }

    fun sendAction(body: String) {
        if (body.isBlank()) return
        chat.sendChatMessage(conv, body.trim())
        text = ""
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Q.background)
            .statusBarsPadding(),
    ) {
        // — otaq başlığı: gerı + avatar + ad + status + menyu (ağ bar) —
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(Q.card)
                .padding(horizontal = 4.dp, vertical = 8.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Geri",
                    tint = Q.foreground, modifier = Modifier.size(28.dp),
                )
            }
            if (conv.avatarUrl.isNotBlank()) {
                AvatarImage(conv.avatarUrl, conv.title, Modifier.size(38.dp).clip(CircleShape))
            } else {
                Box(
                    Modifier.size(38.dp).clip(CircleShape).background(Q.secondary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        when {
                            conv.isEvent -> Icons.Filled.Groups
                            conv.isGroup -> Icons.Filled.Group
                            else -> Icons.Filled.Person
                        },
                        null, tint = Q.primaryText, modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    conv.title, style = T.eventTitle, maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (typing) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TypingDots(color = Q.primaryText, size = 3.5f)
                        Spacer(Modifier.width(5.dp))
                        Text("yazır...", style = T.metaSm.copy(color = Q.primaryText))
                    }
                } else {
                    Text(
                        when {
                            conv.isEvent -> "Tədbir qrupu"
                            conv.isGroup -> "Qrup söhbəti"
                            else -> "Şəxsi söhbət"
                        },
                        style = T.metaSm,
                    )
                }
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Filled.MoreHoriz, "Menyu", modifier = Modifier.size(22.dp))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    if (conv.isDm && conv.otherId.isNotBlank()) {
                        DropdownMenuItem(
                            text = { Text("Yenidən yazma təklifi göndər") },
                            onClick = {
                                menuOpen = false
                                sendAction("Salam! Söhbətə davam edək?")
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Report et") },
                            onClick = { menuOpen = false; reportOpen = true },
                        )
                        DropdownMenuItem(
                            text = { Text("Uyğunluğu ləğv et") },
                            onClick = {
                                menuOpen = false
                                people.unmatch(conv.otherId)
                                onBack()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Blokla") },
                            onClick = {
                                menuOpen = false
                                people.blockUser(conv.otherId)
                                onBack()
                            },
                        )
                    }
                    if (conv.isGroup) {
                        DropdownMenuItem(
                            text = { Text("Qrupdan çıx") },
                            onClick = {
                                menuOpen = false
                                conv.groupId?.let { chat.leaveGroup(it) }
                                onBack()
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Söhbəti təmizlə (mənim üçün)") },
                        onClick = {
                            menuOpen = false
                            clearDialog = true
                        },
                    )
                }
            }
        }
        Box(
            Modifier.fillMaxWidth().height(1.dp).background(Q.border)
        )
        // — mesajlar —
        Box(Modifier.weight(1f)) {
            if (st.chatLoading && messages.isEmpty()) {
                Text(
                    "Yüklənir...", style = T.subtitle,
                    modifier = Modifier.align(Alignment.Center),
                )
            } else if (messages.isEmpty()) {
                Column(
                    Modifier.align(Alignment.Center).padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Hələ mesaj yoxdur.", style = T.subtitle)
                    Spacer(Modifier.height(6.dp))
                    Text("İlk mesajı sən yaz — salamlaşmaqla başla!", style = T.metaSm)
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    itemsIndexed(messages, key = { _, m -> m.id }) { i, m ->
                        // Gün ayırıcısı — tarix dəyişəndə.
                        val showDay = i == 0 || dayOf(messages[i - 1]) != dayOf(m)
                        if (showDay) {
                            DaySeparator(dayOf(m))
                        }
                        StaggerIn((messages.size - i).coerceIn(0, 8)) {
                            MessageBubble(m, isLastMine = m.id == messages.lastOrNull { it.mine }?.id)
                        }
                    }
                }
            }
        }
        // — yazma paneli: tez cavablar + pill composer —
        Column(
            Modifier
                .fillMaxWidth()
                .background(Q.card)
                .navigationBarsPadding()
                .imePadding(),
        ) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(Q.border))
            // Tez cavablar — yalnız boş olanda və DM-də
            if (text.isBlank() && conv.isDm) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, top = 10.dp)
                        .horizontalScroll(rememberScrollState()),
                ) {
                    listOf("Salam!", "Necəsən?", "Hara görüşək?").forEach { qr ->
                        Text(
                            qr,
                            style = T.label.copy(color = Q.primaryText),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .pressable {
                                    if (System.currentTimeMillis() - lastQuickAt > 500) {
                                        lastQuickAt = System.currentTimeMillis()
                                        sendAction(qr)
                                    }
                                }
                                .background(Q.secondary, RoundedCornerShape(Q.rPill))
                                .padding(horizontal = 16.dp, vertical = 9.dp),
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 14.dp),
            ) {
                // — pill composer (Evenro „Write a reply…“ dili) —
                BasicTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        TypingIndicator.broadcastTyping(typingKey, scope)
                    },
                    textStyle = T.body.copy(color = Q.foreground),
                    cursorBrush = SolidColor(Q.primary),
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { sendAction(text) }),
                    modifier = Modifier
                        .weight(1f)
                        .background(Q.muted, RoundedCornerShape(Q.rPill.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    decorationBox = { inner ->
                        Box {
                            if (text.isEmpty()) {
                                Text("Mesaj yaz...", style = T.bodySm.copy(color = Q.mutedFg))
                            }
                            inner()
                        }
                    },
                )
                Spacer(Modifier.width(10.dp))
                // — göndər dairəsi (brend) —
                Box(
                    Modifier
                        .size(44.dp)
                        .pressable(onClick = { sendAction(text) })
                        .clip(CircleShape)
                        .background(if (text.isNotBlank()) Q.primary else Q.muted),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send, "Göndər",
                        tint = if (text.isNotBlank()) Q.primaryFg else Q.mutedFg,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }

    // — „təmizlə“ təsdiqi —
    if (clearDialog) {
        AlertDialog(
            onDismissRequest = { clearDialog = false },
            title = { Text("Söhbəti təmizlə") },
            text = {
                Text("Mesajlar sənin üçün gizlədiləcək (qarşı tərəfdə qalır). Davam edim?")
            },
            confirmButton = {
                TextButton(onClick = {
                    clearDialog = false
                    chat.clearConversation(conv.id)
                    onBack()
                }) { Text("Təmizlə") }
            },
            dismissButton = {
                TextButton(onClick = { clearDialog = false }) { Text("İmtina") }
            },
        )
    }

    // — report dialoqu —
    if (reportOpen && conv.otherId.isNotBlank()) {
        var reason by remember { mutableStateOf(reportReasons.first()) }
        AlertDialog(
            onDismissRequest = { reportOpen = false },
            title = { Text("Report et") },
            text = {
                Column {
                    Text("Səbəb seç:", style = T.subtitle)
                    Spacer(Modifier.height(8.dp))
                    reportReasons.forEach { r ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            RadioButton(
                                selected = reason == r, onClick = { reason = r },
                                colors = RadioButtonDefaults.colors(selectedColor = Q.primaryText),
                            )
                            Text(r, style = T.bodyXs)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    people.reportUser(conv.otherId, reason)
                    reportOpen = false
                    onBack()
                }) { Text("Göndər") }
            },
            dismissButton = {
                TextButton(onClick = { reportOpen = false }) { Text("İmtina") }
            },
        )
    }
}

/**
 * Mesaj balonu — Loop 60 (Evenro dili): göndərilən BREND yaşıl + ağ
 * mətn, gələn açıq boz + tünd mətn; 16dp radius, göndərən tərəfində
 * kiçik „quyruq“ küncü (6dp); sonuncu gedən mesajda status nişanı
 * (✓ göndərildi / göndərilmədi / göndərilir).
 */
@Composable
private fun MessageBubble(m: ChatMsg, isLastMine: Boolean) {
    Column(
        Modifier
            .fillMaxWidth(0.8f)
            .padding(top = 6.dp),
        horizontalAlignment = if (m.mine) Alignment.End else Alignment.Start,
    ) {
        if (!m.mine && m.senderName.isNotBlank()) {
            Text(
                m.senderName,
                style = T.metaSm.copy(fontWeight = FontWeight.W700, color = Q.primaryText),
                modifier = Modifier.padding(start = 14.dp, bottom = 3.dp),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            m.body,
            style = T.body.copy(color = if (m.mine) Q.primaryFg else Q.foreground),
            modifier = Modifier
                .background(
                    if (m.mine) Q.primary else Q.muted,
                    RoundedCornerShape(
                        topStart = 16.dp, topEnd = 16.dp,
                        bottomStart = 16.dp,
                        // „quyruq“ küncü — göndərən tərəfdə (Evenro dili)
                        bottomEnd = if (m.mine) 6.dp else 16.dp,
                    ),
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
        )
        if (m.mine && isLastMine) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 3.dp, end = 4.dp),
            ) {
                when (m.state) {
                    MsgState.PENDING -> {
                        Icon(
                            Icons.Filled.Schedule, "göndərilir",
                            tint = Q.mutedFg, modifier = Modifier.size(12.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text("göndərilir", style = T.metaSm.copy(color = Q.mutedFg))
                    }
                    MsgState.FAILED -> {
                        Icon(
                            Icons.Filled.Close, "göndərilmədi",
                            tint = Q.destructive, modifier = Modifier.size(12.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text("göndərilmədi", style = T.metaSm.copy(color = Q.destructive))
                    }
                    MsgState.SENT -> {
                        Icon(
                            Icons.Filled.DoneAll, "göndərildi",
                            tint = Q.mutedFg, modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text("göndərildi", style = T.metaSm.copy(color = Q.mutedFg))
                    }
                }
            }
        }
    }
}

/** Gün ayırıcı — mərkəzləşdirilmiş kapsul etiket. */
@Composable
private fun DaySeparator(label: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            label,
            style = T.metaSm.copy(fontWeight = FontWeight.W600, color = Q.mutedFg),
            modifier = Modifier
                .background(Q.muted, RoundedCornerShape(Q.rPill))
                .padding(horizontal = 14.dp, vertical = 5.dp),
        )
    }
}

// ═════════════════════════ Yardımçılar ═════════════════════════

/** Typing kanal açarı — hər iki tərəf üçün eyni sabit açar. */
private fun chatTypingKey(conv: ChatConversation): String {
    val me = SupabaseBackend.currentUserId()
    return when {
        conv.isGroup && conv.groupId != null -> "gr-${conv.groupId}"
        conv.isEvent && conv.eventId != null -> "ev-${conv.eventId}"
        conv.isDm && conv.otherId.isNotBlank() ->
            if (me != null) "dm-${listOf(me, conv.otherId).sorted().joinToString("-")}"
            else "dm-${conv.otherId}"
        else -> conv.id
    }
}

/** ISO vaxt → gün etiketi (Bu gün / Dünən / 12 noy). */
internal fun timeLabel(iso: String): String {
    val t = parseIso(iso) ?: return ""
    val now = LocalDateTime.now()
    return when {
        t.toLocalDate() == now.toLocalDate() -> "Bu gün ${t.format(DateTimeFormatter.ofPattern("HH:mm"))}"
        t.toLocalDate() == now.toLocalDate().minusDays(1) -> "Dünən"
        else -> t.format(DateTimeFormatter.ofPattern("d MMM", java.util.Locale.forLanguageTag("az")))
    }
}

/** ISO vaxt → gün başlığı (gün ayırıcı üçün). */
internal fun dayOf(m: ChatMsg): String {
    val t = parseIso(m.createdAt)
        ?: return if (m.id < 0) "Bu gün" else ""
    val now = LocalDateTime.now()
    return when {
        t.toLocalDate() == now.toLocalDate() -> "Bu gün"
        t.toLocalDate() == now.toLocalDate().minusDays(1) -> "Dünən"
        else -> t.format(DateTimeFormatter.ofPattern("d MMMM", java.util.Locale.forLanguageTag("az")))
    }
}

/** ISO-8601 parse — xarib format çökmürmür (null qaytarır). */
internal fun parseIso(raw: String): LocalDateTime? = runCatching {
    if (raw.isBlank()) null else java.time.OffsetDateTime.parse(raw).toLocalDateTime()
}.getOrNull()

// ═══════════════ Qrup yaratma dialoqu (D-195, qorunur) ═══════════════

// §5.3 (Green Campus spec): A–Z, 0–9, alt xətt (_) və defis (-) — hər ikisi
// işləməlidir; 3–32 simvol. Server (create_group RPC) EYNİ qaydanı yoxlayır
// (0045 miqrasiyası) — client/server regex uyğunsuzluğu SİL.
private val groupUsernameRegex = Regex("^[A-Za-z0-9_-]{3,32}$")
private val groupUsernameSanitizeRegex = Regex("[^A-Za-z0-9_-]")

@Composable
private fun CreateGroupSheet(
    onDismiss: () -> Unit,
    onCreate: (username: String, name: String, bio: String) -> Unit,
) {
    var username by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var bio by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf("") }

    val usernameValid = username.matches(groupUsernameRegex)
    val nameValid = name.trim().length in 3..60
    val canCreate = username.isNotBlank() && usernameValid && nameValid

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni qrup") },
        text = {
            Column {
                GroupField(
                    value = username,
                    onValueChange = {
                        username = it.replace(groupUsernameSanitizeRegex, "")
                        error = ""
                    },
                    hint = "Qrup adı",
                )
                Text(
                    "A–Z, 0–9, alt xətt (_) və defis (-)",
                    style = T.bodySm.copy(color = Q.mutedFg),
                    modifier = Modifier.padding(top = 4.dp),
                )
                if (username.isNotBlank() && !usernameValid) {
                    Text(
                        "3–32 simvol: A–Z, 0–9, _ və - istifadə oluna bilər",
                        style = T.bodySm.copy(color = Q.destructive),
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Spacer(Modifier.height(10.dp))
                GroupField(
                    value = name,
                    onValueChange = { name = it; error = "" },
                    hint = "Görünən ad (məs: Padel Bakı)",
                )
                Spacer(Modifier.height(10.dp))
                GroupField(
                    value = bio,
                    onValueChange = { bio = it },
                    hint = "Haqqında",
                )
                if (error.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(error, style = T.bodySm.copy(color = Q.destructive))
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canCreate,
                onClick = { onCreate(username.trim(), name.trim(), bio.trim()) },
            ) { Text("Yarat") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İmtina") }
        },
    )
}

/** Dialoq sahəsi — Q.muted fon, kontursuz, yumşaq künc. */
@Composable
private fun GroupField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
) {
    androidx.compose.foundation.text.BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = T.input.copy(color = Q.foreground),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(Q.primaryText),
        modifier = Modifier
            .fillMaxWidth()
            .background(Q.muted, RoundedCornerShape(Q.rMd.dp))
            .padding(horizontal = 16.dp, vertical = 13.dp),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) {
                    Text(hint, style = T.input.copy(color = Q.mutedFg))
                }
                inner()
            }
        },
    )
}

/**
 * Loop 37 (texniki tələb 2 — „səliqəli kateqoriya keçidləri (Tabs/Pills)…
 * hər bir tab-da oxunmamış mesaj sayı (badge) aydın şəkildə görünsün“):
 * kateqoriya həbi — aktiv brend dolğu + ağ mətn, oxunmamış sayı sağda
 * badge dairəsi.
 */
@Composable
private fun ChatTabPill(
    label: String,
    unread: Int,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(38.dp)
            .pressable(onClick = onClick)
            .background(
                if (active) Q.primary else Q.card,
                RoundedCornerShape(Q.rPill),
            )
            .border(
                1.dp,
                if (active) Q.primary else Q.border,
                RoundedCornerShape(Q.rPill),
            ),
    ) {
        Text(
            label,
            style = T.chipXs.copy(
                color = if (active) Q.primaryFg else Q.mutedFg,
                fontWeight = if (active) FontWeight.W800 else FontWeight.W600,
            ),
        )
        if (unread > 0) {
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier
                    .size(if (unread > 9) 24.dp else 18.dp)
                    .background(
                        if (active) Q.primaryFg else Q.primary,
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "${unread.coerceAtMost(99)}",
                    style = T.metaSm.copy(
                        color = if (active) Q.primary else Q.primaryFg,
                        fontWeight = FontWeight.W700,
                    ),
                )
            }
        }
    }
}
