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
 * LOOP 63 (V3 Faza 6b/7): AppEngine monoliti parçalandı — bu interfeys
 * domain Engine-lərin gördüyÜ ŞƏRİDİ HAL səthidir (state + infra).
 * EngineBase bunu `by c` delegate edir — body-lər dəyişməz qalır.
 */
interface QoshulCoreApi {
    var signedInV: Boolean
    var onboardedV: Boolean
    var profileLoadedV: Boolean
    var syncErrorV: String
    var profileNameV: String
    var firstNameV: String
    var lastNameV: String
    var profileUsernameV: String
    var avatarV: String
    var coverImageKeyV: String
    var heightCmV: Int?
    var weightKgV: Int?
    var cityV: String
    var statusV: String
    var universityV: String
    var workFieldV: String
    var languagesV: List<String>
    var interestsV: List<String>
    var goalsV: List<String>
    var personalityV: PersonalityResult?
    var availabilityV: List<String>
    var groupSizeV: String
    var budgetV: String
    var birthDateV: LocalDate?
    var genderV: String
    var bioV: String
    var intentBadgeV: String
    var socialLinksV: az.qoshul.app.core.model.SocialLinks
    var myUserIdV: String
    var myNoteV: az.qoshul.app.core.model.UserNote?
    val snapTrayV: MutableList<az.qoshul.app.core.model.SnapTrayItem>
    val communityPostsV: MutableList<az.qoshul.app.core.model.CommunityPost>
    val toursEcoV: MutableList<az.qoshul.app.core.model.TourEco>
    var photoCountV: Int
    var profileCompletedV: Boolean
    var mapVisibilityV: MapVisibility
    var showDistanceV: Boolean
    var designColorV: DesignColor
    var designModeV: DesignMode
    var uiLangV: String
    var xpV: Int
    val xpEventIds: MutableSet<String>
    val earnedBadgesV: MutableSet<String>
    var matchXpToday: Int
    var matchXpDay: LocalDate
    var reviewXpThisWeek: Int
    var reviewXpWeekKey: String
    var loginStreakV: Int
    var lastLoginDayV: Long?
    val venueXpV: MutableMap<String, VenueXpAccount>
    val venueXp: Map<String, az.qoshul.app.core.model.VenueXpAccount>
    val finishedActivitiesV: MutableSet<String>
    var xpCardV: XpCardCode?
    var xpCardVenueIdV: String?
    val eventsV: MutableList<az.qoshul.app.core.model.QoshulEvent>
    val joinedV: MutableSet<String>
    val pendingV: MutableSet<String>
    val savedV: MutableSet<String>
    val checkedInV: MutableSet<String>
    val friendshipsV: MutableMap<String, String>
    val swipesV: MutableMap<String, Boolean>
    val matchesV: MutableSet<String>
    val reservationsV: MutableList<Reservation>
    var noShowCountV: Int
    var restrictedUntilV: LocalDateTime?
    val offersV: MutableList<az.qoshul.app.core.model.CouponOffer>
    val couponsV: MutableList<UserCoupon>
    var adminAppV: AdminApplication?
    val adminZonesV: MutableList<AdminZone>
    val adminResvV: MutableList<AdminReservation>
    val adminOffersV: MutableList<AdminOffer>
    var adminPinV: String
    var adminUnlockedV: Boolean
    var tourOpV: TourOperator?
    val toursV: MutableList<Tour>
    var tourPinV: String
    var tourUnlockedV: Boolean
    val businessPostsV: MutableList<az.qoshul.app.core.model.BusinessStatusPost>
    val waitlistV: MutableMap<String, MutableList<String>>
    val contentReportsV: MutableMap<String, String>
    val tourJoinedV: MutableSet<String>
    var couponSeq: Int
    val notificationsV: MutableList<az.qoshul.app.core.model.AppNotification>
    val notifPrefs: az.qoshul.app.core.model.NotificationPrefs
    val blockedV: MutableSet<String>
    val reportCountsV: MutableMap<String, Int>
    val restrictedUsersV: MutableSet<String>
    val reportsV: MutableList<ReportEntry>
    val eventMessagesV: MutableMap<String, MutableList<az.qoshul.app.core.model.ChatMessage>>
    val friendMessagesV: MutableMap<String, MutableList<az.qoshul.app.core.model.ChatMessage>>
    val groupsV: MutableList<az.qoshul.app.core.backend.SupabaseReader.GroupInfo>
    val groupMessagesV: MutableMap<String, MutableList<ChatMessage>>
    val conversationsV: MutableList<ChatConversation>
    var openConversationV: ChatConversation?
    val chatMsgsV: MutableMap<String, MutableList<ChatMsg>>
    val chatHistoryEndV: MutableSet<String>
    var chatLoadingV: Boolean
    /**
     * D-290: söhbət siyahısı yüklənmə xətası (boş sətir = xəta yoxdur).
     * Əvvəl `chat_conversations` xətası səssizcə boş siyahıya çevrilirdi —
     * ekran boş görünür, istifadəçi „mesajlaşma işləmir“ güman edirdi.
     * İndi UI aydın xəta vəziyyəti + təkrar cəhd düyməsi göstərir.
     */
    var chatListErrorV: String
    var chatLocalId: Long
    val activityV: MutableList<ActivityEntry>
    var referralLinksV: MutableList<ReferralLink>
    var passedHistoryV: MutableList<PassedPerson>
    var adsDayV: String
    var adsFeedShownV: Int
    var adsRewardedV: Int
    val refreshingV: kotlinx.coroutines.flow.MutableStateFlow<Boolean>
    val refreshing: kotlinx.coroutines.flow.StateFlow<Boolean>
    val assistantMsgsV: MutableList<ChatMessage>
    var assistantBusyV: Boolean
    var assistantJob: Job?
    var assistantErrorV: String
    val replyJobs: MutableList<kotlinx.coroutines.Job>
    var aiScoresV: Map<String, Int>?
    var ledgerSeq: Int
    val state: kotlinx.coroutines.flow.StateFlow<AppUiState>
    val pendingXpAwards: LinkedHashMap<String, Int>
    var lastMatchedPersonIdV: String?
    var lastLikedPersonIdV: String?
    var lastSwipeFailedV: Boolean
    val myVenueReviewsV: MutableMap<String, Boolean>
    val dataSource: az.qoshul.app.core.data.QoshulDataSource
    val scope: kotlinx.coroutines.CoroutineScope?
    val clock: () -> java.time.LocalDateTime
    val sync: az.qoshul.app.core.backend.SyncSink?

    fun now(): LocalDateTime
    fun today(): LocalDate
    fun emit()
    fun weekKey(d: LocalDate): String
    val rank: String
    val rankIndex: Int
    val xpProgress: XpRules.XpProgress
    fun award(key: String, amount: Int): Boolean
    fun reportFailure(tag: String, err: Throwable)
    fun report(e: SyncEvent)
    fun mergeMessages( server: List<ChatMessage>, oldLocal: List<ChatMessage>?, ): MutableList<ChatMessage>
    suspend fun syncServerBadges()
    suspend fun seedServerLedger()
    fun grantBadge(key: String)
    fun notify(type: NotifType, title: String, body: String)
    fun cancelAccountDeletionSilently()
    fun logActivity( category: ActivityCategory, action: String, entityType: String = "", entityId: String = "", )
    fun confirmReferralIfNeeded()
}

/**
 * LOOP 63: AppEngine-in (4369 sətir) varisi — ŞƏRİDİ HAL: bütün dəyişən
 * state + cross-domain infra (emit/award/report/notify/sync). UI bu
 * sinifi GÖRMÜR — EngineGraph domain Engine-ləri ilə çatdırır.
 * Body-lər AppEngine-dən VERBATIM köçürülüb (davranış dəyişməz).
 */
class QoshulCore(
    /**
     * D-151: yalnız server mənbəyi — başlanğıc BOŞ; [applyServerData]
     * [ServerDataSource] mutable listlərinə serverdən oxunan datanı yazır,
     * bütün getterlər dataSource üzərindən oxuyur (fake mənbə APK-da YOXDUR).
     */
    override val dataSource: QoshulDataSource = ServerDataSource,
    override val scope: CoroutineScope? = null,
    override val clock: () -> LocalDateTime = { LocalDateTime.now() },
    /**
     * Backend güzgüsü. Mutasiyalar [SyncEvent] kimi [sync]-ə çatdırılır
     * (D-170: ikili rejim YOXDUR — testlər RecordingSync verir, istehsal
     * SupabaseSync qurur);
     * qaydaları server tərəfdə SQL funksiyaları zorlayır (supabase/0002).
     */
    override val sync: SyncSink? = null,
) : QoshulCoreApi {

    // ═══════════════ Daxili dəyişən hal (Flutter field-ləri) ═══════════════

    // — auth/onboarding —
    override var signedInV = false
    override var onboardedV = false
    // C (D-170): onboarded qərarı YALNIZ serverdən gələn profillə verilir.
    // profileLoadedV=false → UI loading göstərir, onboarding AÇILMIR;
    // xəta → syncErrorV + UI retry düyməsi (səssiz udma YOXDUR)
    override var profileLoadedV = false
    override var syncErrorV = ""
    // A.1 (D-170): BÜTÜN başlanğıc dəyərlər BOŞ — static/default məlumat
    // yoxdur. Profil məlumatı yalnız qeydiyyatda istifadəçidən alınır
    // (onboarding) və ya serverdən gəlir (applyServerData). Boş String/
    // boş List tiplər saxlanılıb — UI-da null yoxlaması lazım deyil.
    override var profileNameV = ""
    override var firstNameV = ""
    override var lastNameV = ""
    // D-196: profil username-i (serverdən; empty = təyin edilməyib)
    override var profileUsernameV = ""
    // D-112: profil şəkli açarı (imagePaint açarları — coffee/padel/tech/
    // friends_baku); profil redaktə ekranından seçilir; boş → imagePaint
    // default avatar (friends_baku) göstərir
    override var avatarV = ""
    /** D-187: cover (uzun şəkil) açarı — profil başlığı fonu / kəşf kartı üzü. */
    override var coverImageKeyV = ""
    /** 0014 (Loop 27): boy (sm) — Information bloku; null = doldurulmayıb. */
    override var heightCmV: Int? = null
    /** 0014 (Loop 27): çəki (kq) — Information bloku; null = doldurulmayıb. */
    override var weightKgV: Int? = null
    override var cityV = ""
    override var statusV = ""
    override var universityV = ""
    override var workFieldV = ""
    override var languagesV = listOf<String>()
    override var interestsV = listOf<String>()
    override var goalsV = listOf<String>()
    override var personalityV: PersonalityResult? = null
    override var availabilityV = listOf<String>()
    override var groupSizeV = ""
    override var budgetV = ""

    // — ROL B: profil yaradılması —
    override var birthDateV: LocalDate? = null
    override var genderV = ""
    override var bioV = ""
    /** V2 (Addım 1): Məqsəd Nişanı — profil şəklinin üstündəki etiket. */
    override var intentBadgeV = ""
    /** V2 (Addım 1): sosial şəbəkə linkləri (Boy/Çəki vitrin əvəzi). */
    override var socialLinksV = az.qoshul.app.core.model.SocialLinks()
    /** V2 (Addım 1): öz istifadəçi ID-m — self-match filtri üçün. */
    override var myUserIdV = ""

    // ═══ V2 (Addım 2): EKOSİSTEM HALI — qeydlər, snaps, postlar, turlar ═══
    /** Mənim aktiv 24 saatlıq qeydim (null = yoxdur). */
    override var myNoteV: az.qoshul.app.core.model.UserNote? = null
    /** Şip-Şak zolağı (baxılmamışlar əvvəl). */
    override val snapTrayV = mutableListOf<az.qoshul.app.core.model.SnapTrayItem>()
    /** İcma paylaşım lenti („Paylaşımlar“ tabı). */
    override val communityPostsV = mutableListOf<az.qoshul.app.core.model.CommunityPost>()
    /** Server turları (V2 ekosistemi — Loop 30 klient modelindən ayrı). */
    override val toursEcoV = mutableListOf<az.qoshul.app.core.model.TourEco>()
    // E (D-170): şəkil backendi hələ AKTİV DEYİL — photo_count 0-dan
    // başlayır; storage API hazır olanda redaktə ekranı açılacaq
    override var photoCountV = 0
    internal var phoneVerifiedV = false
    override var profileCompletedV = false

    // — ROL TAB 5 + D-027: məxfilik —
    override var mapVisibilityV = MapVisibility.EVERYONE
    override var showDistanceV = true

    // — D-119: dizayn seçimi (Rəng: Yaşıl default / Qızılı; Mod: Ağ default /
    // Qara) — başlanğıc Q tokenlərinin ilkin dəyərləri ilə eynidir —
    override var designColorV = DesignColor.GREEN
    override var designModeV = DesignMode.LIGHT
    // §9.5 (Green Campus spec): UI dili (az/ru/en) — L10n tərəfindən oxunur.
    override var uiLangV = "az"

    // — XP 1: Peşəkarlıq (xərclənmir) —
    // I.1 (D-170): başlanğıc XP 0 — köhnə 320 static idi; XP yalnız
    // serverdən (applyServerData → me.xp) gəlir
    override var xpV = 0
    override val xpEventIds = mutableSetOf<String>()
    override val earnedBadgesV = mutableSetOf<String>()
    override var matchXpToday = 0
    // A2: field-initsializatorlar artıq clock-dan bəslənir (bypass yoxdur)
    override var matchXpDay: LocalDate = clock().toLocalDate()
    override var reviewXpThisWeek = 0
    override var reviewXpWeekKey = weekKey(clock().toLocalDate())
    override var loginStreakV = 1
    // B2: son giriş günü (epochDay) — gap semantikası üçün; dailyLoginDone
    // proses-bayrağı əvəzinə (proseslərarası/saat-keçidi düzgün işləyir)
    override var lastLoginDayV: Long? = null

    // — XP 2: Endirim (obyektə-məxsus, D-026) — serverdən oxunur (D-151) —
    override val venueXpV: MutableMap<String, VenueXpAccount> =
        dataSource.initialVenueXp().toMutableMap()
    override val venueXp: Map<String, VenueXpAccount> get() = venueXpV

    /**
     * A3 (M0): başlanğıc data invariantları — pozuntu SƏSSİZ deyil, qurulma
     * anda dərhal xəta (fail-fast; köhnə: v3 Techno Hub hesabsız qalıb
     * buyCoupon səssiz-null edirdi). M1-də FK, M2-də typed ID-lər bunu
     * tip səviyyəsinə daşıyacaq.
     */
    init {
        val problems = dataInvariants()
        check(problems.isEmpty()) {
            "DataSource invariantları pozulub (A3): ${problems.joinToString("; ")}"
        }
    }

    override val finishedActivitiesV = mutableSetOf<String>()
    override var xpCardV: XpCardCode? = null
    override var xpCardVenueIdV: String? = null

    // — tədbirlər —
    // D-151: başlanğıc BOŞ — applyServerData serverdən oxunan tədbirləri
    // yazır; "e0" hardcoded demo iştirakı silindi.
    override val eventsV = dataSource.events.toMutableList()
    override val joinedV = mutableSetOf<String>()
    override val pendingV = mutableSetOf<String>()
    override val savedV = mutableSetOf<String>()
    override val checkedInV = mutableSetOf<String>()

    // — insanlar / dostluqlar —
    // D-176: başlanğıc hardcoded ("p2" to "accepted") SİLİNDİ — dostluqlar
    // yalnız serverdən gəlir (applyServerData → d.friendships)
    override val friendshipsV = mutableMapOf<String, String>()

    // — ROL D: match —
    // D-176: swipes serverdən bərpa olunur (applyServerData → d.swipedPeople);
    // köhnə proqnoz SİLİNDİ — match qərarı record_swipe cavabıdır
    override val swipesV = mutableMapOf<String, Boolean>()
    override val matchesV = mutableSetOf<String>()

    // — ROL E: rezervlər —
    override val reservationsV = mutableListOf<Reservation>()
    override var noShowCountV = 0
    override var restrictedUntilV: LocalDateTime? = null

    // — ROL G: kuponlar —
    override val offersV = dataSource.offers.toMutableList()
    override val couponsV = mutableListOf<UserCoupon>()

    // Loop 29 (sahib direktivi): ŞİRKƏT/ADMIN PANEL vəziyyəti — müraciət
    // forması, təsdiq kodu, müstəqil admin PIN, zonalar (masa/kabinet),
    // rezervasiyalar (tətbiqdən + kənar), təkliflər. Lokal-first (rezerv/
    // kupon axınları ilə eyni pattern — server sinonkronizasiyası gələcək
    // fazada eyni SyncEvent kanalından qoşulur).
    override var adminAppV: AdminApplication? = null
    override val adminZonesV = mutableListOf<AdminZone>()
    override val adminResvV = mutableListOf<AdminReservation>()
    override val adminOffersV = mutableListOf<AdminOffer>()
    override var adminPinV = ""
    override var adminUnlockedV = false

    // Loop 30 (sahib direktivi): TUR SİSTEMİ — operator müraciəti (eyni
    // mərhələli axın: forma → kod → PIN), turlar (mərhələləri event kimi),
    // gözləmə siyahıları (event + tur) və report/moderasiya.
    override var tourOpV: TourOperator? = null
    override val toursV = mutableListOf<Tour>()
    override var tourPinV = ""
    override var tourUnlockedV = false
    /** Loop 37 (direktiv 4.3): biznes status paylaşımları — məkan/tur
     *  sahiblərinin öz auditoriyası üçün qısa yayınları. */
    override val businessPostsV = mutableListOf<az.qoshul.app.core.model.BusinessStatusPost>()
    /** EventId / TourId → gözləmə siyahısı (adlar, sırayla). */
    override val waitlistV = mutableMapOf<String, MutableList<String>>()
    /** 4.2: məzmun (event/tur) reportları — id → səbəb (ROL I-in reportsV
     *  istifadəçi-report sayğacından FƏRQLİ ad: contentReportsV). */
    override val contentReportsV = mutableMapOf<String, String>()
    /** 3.1: mənim qoşulduğum turlar (UI vəziyyəti: Qoşuldun / Çıx). */
    override val tourJoinedV = mutableSetOf<String>()
    override var couponSeq = 1

    // — ROL H: bildirişlər —
    override val notificationsV = dataSource.initialNotifications.toMutableList()
    override val notifPrefs = NotificationPrefs()

    // — ROL I: moderasiya —
    override val blockedV = mutableSetOf<String>()
    override val reportCountsV = mutableMapOf<String, Int>()
    override val restrictedUsersV = mutableSetOf<String>()
    override val reportsV = mutableListOf<ReportEntry>()

    // — söhbətlər —
    override val eventMessagesV =
        dataSource.initialEventMessages.mapValues { it.value.toMutableList() }.toMutableMap()
    override val friendMessagesV =
        dataSource.initialFriendMessages.mapValues { it.value.toMutableList() }.toMutableMap()

    // — D-195: QRUPLAR (eventlərdən ayrı qrup sistemi) —
    override val groupsV =
        mutableListOf<az.qoshul.app.core.backend.SupabaseReader.GroupInfo>()
    override val groupMessagesV =
        mutableMapOf<String, MutableList<ChatMessage>>()

    // ═══ Loop 31 (sahib direktivi 2026-12-04) ═══
    // ÇAT V2 — serverdə conversations/chat_messages üzərində; kursor
    // səhifələmə + optimistic göndəriş + oxunmamış sayı serverdən.
    override val conversationsV = mutableListOf<ChatConversation>()
    override var openConversationV: ChatConversation? = null
    override val chatMsgsV = mutableMapOf<String, MutableList<ChatMsg>>()
    override val chatHistoryEndV = mutableSetOf<String>()
    override var chatLoadingV = false
    override var chatListErrorV = ""
    override var chatLocalId = -1L
    // Universal tarixçə (bütün funksiyalar üçün) — növbə + nümayiş.
    override val activityV = mutableListOf<ActivityEntry>()
    internal val pendingActivityV = mutableListOf<ActivityEntry>()
    internal var activitySeqV = -1L
    // Referal linkləri + iddiaların tarixçəsi.
    override var referralLinksV = mutableListOf<ReferralLink>()
    // Ləğv edilənlər tarixçəsi („Sənə uyğun insanlar“).
    override var passedHistoryV = mutableListOf<PassedPerson>()
    // Reklam limitləri (günlük sayğac; gün dəyişəndə sıfırlanır).
    override var adsDayV = ""
    override var adsFeedShownV = 0
    override var adsRewardedV = 0

    // — D-193: reload gedişatı (pull-to-refresh spinner) —
    override val refreshingV =
        kotlinx.coroutines.flow.MutableStateFlow(false)
    /** Pull-to-refresh / reload vəziyyəti — UI spinner üçün. */
    override val refreshing: kotlinx.coroutines.flow.StateFlow<Boolean> =
        refreshingV.asStateFlow()

    // — assistant —
    override val assistantMsgsV = mutableListOf<ChatMessage>()
    override var assistantBusyV = false
    override var assistantJob: Job? = null
    override var assistantErrorV = ""
    override val replyJobs = mutableListOf<Job>()

    // — D-179: AI tövsiyə skorları (serverdən; null = zolaq gizlədilir) —
    override var aiScoresV: Map<String, Int>? = null

    override var ledgerSeq = 100
    internal var version = 0L

    // ═════════════════════════ State axını ═════════════════════════

    internal val _state = kotlinx.coroutines.flow.MutableStateFlow(buildState())
    override val state: kotlinx.coroutines.flow.StateFlow<AppUiState> get() = _state

    /**
     * I.4: gözləmədə olan optimistic XP məbləğləri (rollback üçün).
     * D-175 (ikinci dalğa): açar → (məbləğ, kritiklik). KRİTİK əməliyyatların
     * (join/leave/save/swipe/buy/spend/reserve/checkin/finish) XP-ləri
     * xətada rollback olunur; metadata-only hadisələr optimistic qalır.
     */
    override val pendingXpAwards = linkedMapOf<String, Int>()

    /** Server təsdiqli son match (UI dialoq üçün; consume ilə təmizlənir). */
    override var lastMatchedPersonIdV: String? = null

    /**
     * D-187: son MARAQ bildirilən insan (match OLMASA da) — MatchScreen
     * swipe animasiyası bitəndə birbaşa söhbətə keçir. Consume ilə təmizlənir.
     */
    override var lastLikedPersonIdV: String? = null

    /** Loop 25: son swipe RPC XƏTASI — UI (likedOpen/chat keçidi) yoxlayır:
     *  ERROR halında maraq serverə ÇATMAYIB → söhbətə keçid YOX (itkin like
     *  qarşısı). Boolean swipe() ERROR-u NOT_MATCHED-dən ayırmadığı üçün ayrı
     *  bayraq lazımdır (imza testlərlə sabitdir). */
    override var lastSwipeFailedV = false

    /** D-178: serverdən oxunan öz rəy statusları (applyServerData yazır). */
    override val myVenueReviewsV = mutableMapOf<String, Boolean>()
    /**
     * A2 (M0): vahid vaxt mənbəyi — ARTIQ PUBLİK. Modellerin/UI-ın bütün
     * "indi" ehtiyacları bu tək nöqtədən ötürülür (clock injeksiyası
     * bypass edilə bilmir); testlərdə frozen clock məcburidir.
     */
    override fun now(): LocalDateTime = clock()


    /** A2: tarix ehtiyacı olan UI-lar üçün (xəritə "indi açıqdır", tarix seçici). */
    override fun today(): LocalDate = now().toLocalDate()


    internal fun dataInvariants(): List<String> = buildList {
        dataSource.partners.forEach { p ->
            if (venueXp[p.id] == null) {
                add("partner ${p.id} (${p.name}) üçün venue XP hesabı yoxdur")
            }
        }
        dataSource.offers.forEach { o ->
            if (dataSource.partners.none { it.id == o.venueId }) {
                add("təklif ${o.id} naməlum obyektə (${o.venueId}) istinad edir")
            }
        }
        dataSource.events.forEach { e ->
            val vid = e.venueId ?: return@forEach
            if (dataSource.partners.none { it.id == vid }) {
                add("tədbir ${e.id} naməlum obyektə ($vid) istinad edir")
            }
        }
    }


    internal fun buildState() = AppUiState(
        version = ++version,
        signedIn = signedInV, onboarded = onboardedV,
        profileLoaded = profileLoadedV, syncError = syncErrorV,
        profileName = profileNameV, firstName = firstNameV, lastName = lastNameV,
        username = profileUsernameV,
        avatar = avatarV,
        coverImageKey = coverImageKeyV,
        heightCm = heightCmV, weightKg = weightKgV,
        city = cityV, status = statusV, university = universityV, workField = workFieldV,
        languages = languagesV, interests = interestsV, goals = goalsV,
        personality = personalityV, availability = availabilityV,
        groupSize = groupSizeV, budget = budgetV,
        birthDate = birthDateV, gender = genderV, bio = bioV,
        // V2 (Addım 1): Məqsəd Nişanı + sosial linklər
        intentBadge = intentBadgeV,
        socialLinks = socialLinksV,
        photoCount = photoCountV, phoneVerified = phoneVerifiedV,
        profileCompleted = profileCompletedV,
        mapVisibility = mapVisibilityV, showDistance = showDistanceV,
        designColor = designColorV, designMode = designModeV, uiLang = uiLangV,
        xp = xpV, awardedKeys = xpEventIds.toSet(), earnedBadges = earnedBadgesV.toSet(), loginStreak = loginStreakV,
        venueXp = venueXp, discountXpTotal = venueXp.values.sumOf { it.balance },
        xpCard = xpCardV, xpCardVenueId = xpCardVenueIdV,
        events = eventsV.toList(), joined = joinedV.toSet(), pending = pendingV.toSet(),
        saved = savedV.toSet(), checkedIn = checkedInV.toSet(),
        friendships = friendshipsV.toMap(), swipes = swipesV.toMap(),
        matches = matchesV.toSet(),
        reservations = reservationsV.toList(), noShowCount = noShowCountV,
        restrictedUntil = restrictedUntilV,
        offers = offersV.toList(), coupons = couponsV.toList(),
        notifications = notificationsV.toList(),
        blocked = blockedV.toSet(), restrictedUsers = restrictedUsersV.toSet(),
        eventMessages = eventMessagesV.mapValues { it.value.toList() },
        friendMessages = friendMessagesV.mapValues { it.value.toList() },
        groups = groupsV.toList(),
        groupMessages = groupMessagesV.mapValues { it.value.toList() },
        // Loop 31: çat V2 + tarixçə + referal + reklam
        conversations = conversationsV.toList(),
        openConversation = openConversationV,
        chatMessages = chatMsgsV.mapValues { it.value.toList() },
        chatLoading = chatLoadingV,
        chatListError = chatListErrorV,
        activity = activityV.toList(),
        referralLinks = referralLinksV.toList(),
        passedHistory = passedHistoryV.toList(),
        adsRewardedLeft = AdsGate.rewardedLeft(adsRewardedV),
        assistantMsgs = assistantMsgsV.toList(), assistantBusy = assistantBusyV,
        assistantError = assistantErrorV,
        aiRecommendationsAvailable = aiScoresV != null,
        finishedActivities = finishedActivitiesV.toSet(),
        // Loop 29: admin panel
        adminApplication = adminAppV,
        adminZones = adminZonesV.toList(),
        adminReservations = adminResvV.toList(),
        adminOffers = adminOffersV.toList(),
        adminPin = adminPinV,
        adminUnlocked = adminUnlockedV,
        // Loop 30: tur sistemi
        tourOperator = tourOpV,
        tours = toursV.toList(),
        // Loop 37 (direktiv 4.3): biznes status paylaşımları
        businessStatusPosts = businessPostsV.toList(),
        tourPin = tourPinV,
        tourUnlocked = tourUnlockedV,
        waitlists = waitlistV.mapValues { it.value.toList() },
        reports = contentReportsV.toMap(),
        myTours = tourJoinedV.toSet(),
        // ═══ V2 (Addım 2): ekosistem — qeydlər, snaps, posts, turlar ═══
        myNote = myNoteV,
        myUserId = myUserIdV,
        snapTray = snapTrayV.toList(),
        communityPosts = communityPostsV.toList(),
        toursEco = toursEcoV.toList(),
    )


    override fun emit() {
        _state.value = buildState()
    }


    override fun weekKey(d: LocalDate): String = "${d.year}-W${d.get(java.time.temporal.WeekFields.ISO.weekOfWeekBasedYear())}"

    override val rank: String get() = XpRules.rankForXp(xpV)

    override val rankIndex: Int get() = XpRules.rankIndexForXp(xpV)

    override val xpProgress: XpRules.XpProgress get() = XpRules.xpProgress(xpV)


    // ═════════════════════════ XP mühərriki ═════════════════════════

    /**
     * İdemponent Peşəkarlıq XP mükafatı — eyni açar ikinci dəfə sayılmır.
     *
     * I.1/I.4 (D-170): XP optimistic artırılır (UI dərhal reaksiya verir),
     * amma server avtoritativdir — sync xətası gələndə ROLLBACK olunur
     * ([onSyncError] kanalı) və növbəti refreshFromServer server XP-sini
     * qaytarır. XpAwarded güzgü getmir (qayda 8) — server eyni qaydanı
     * öz intent RPC-si daxilində icra edir.
     */
    override fun award(key: String, amount: Int): Boolean {
        if (xpEventIds.contains(key)) return false
        xpEventIds.add(key)
        val beforeRank = rankIndex
        xpV += amount
        pendingXpAwards[key] = amount
        report(SyncEvent.XpAwarded(key, amount, "award"))
        maybeLevelUp(beforeRank)
        return true
    }


    /**
     * D-176 (ikinci dalğa): report() təsnifatı — hər [SyncEvent] ya KRİTİK,
     * ya METADATA-dır. KRİTİK = server dəyişikliyi görünən state-i dəyişir;
     * xətada optimistic dəyişikliklər rollback olunmalıdır. METADATA =
     * güzgü məlumatı (prefslər, lokasiya, bildiriş seçimi); xətada yalnız
     * Snackbar ilə bildirilir, rollback lazım deyil (server refresh-də
     * doğruluğu bərpa edir).
     */
    internal fun criticalityOf(e: SyncEvent): Criticality = when (e) {
        is SyncEvent.XpAwarded -> Criticality.METADATA // güzgü getmir (qayda 8)
        is SyncEvent.JoinEventIntent,
        is SyncEvent.LeaveEventIntent,
        is SyncEvent.SaveEventIntent,
        is SyncEvent.SwipeIntent,
        is SyncEvent.BuyCouponIntent,
        is SyncEvent.SpendIntent,
        is SyncEvent.CreateReservationIntent,
        is SyncEvent.UseReservationIntent,
        is SyncEvent.CancelReservationIntent,
        is SyncEvent.NoShowIntent,
        is SyncEvent.CheckInIntent,
        is SyncEvent.GrantVenueXpIntent,
        is SyncEvent.RequestFriendIntent,
        is SyncEvent.RespondFriendIntent,
        is SyncEvent.AddVenueReviewIntent,
        is SyncEvent.CreateEventIntent -> Criticality.CRITICAL
        else -> Criticality.METADATA
    }


    /**
     * I.4 (D-170): sync xətası → optimistic dəyişikliklər geri qaytarılır
     * və istifadəçiyə xəta görünür. SupabaseSync.rpcAsync onFailure
     * kanalından çağırılır (aşağıda AppEngine.reportFailure).
     *
     * D-175 (ikinci dalğa): report() təsnifatı — kritik əməliyyatların
     * xətası rollback-in dəstəklənməsi (pendingXpAwards + əməliyyat-specific
     * rollback bərpası refreshFromServer ilə), metadata xətalar yalnız
     * syncErrorV-ə yazılır (Snackbar UI-da göstərir).
     */
    override fun reportFailure(tag: String, err: Throwable) {
        // Loop 25 (Telegram rollback pariteti): əvvəl HƏR HANSI RPC xətası
        // (update_location kimi metadata daxil) BÜTÜN pending XP-ləri silirdi
        // və açarlar xpEventIds-də qalırdı (XP sessiya sonunadək itkin).
        // İndi: rollback YALNIZ həmin intent-ə aid açarlara; açarlar da
        // xpEventIds-dən silinir (istifadəçi retry edib yenidən qazana bilər).
        val fn = tag.removePrefix("sync:")
        val keys = xpAwardKeysFor(fn)
        if (keys.isNotEmpty()) {
            keys.forEach { k ->
                val amount = pendingXpAwards.remove(k)
                if (amount != null) xpV -= amount
                xpEventIds.remove(k)
            }
            syncErrorV = "Sinxronizasiya xətası — dəyişikliklər geri alındı (${err.message?.take(80) ?: err::class.simpleName})"
            emit()
        }
        // Loop 25 (Telegram markAsError pariteti): mesaj göndərmə RPC-i
        // alınmadı → optimistic mesajlar „göndərilmədi“ kimi qalır (İTİRMƏ YOX)
        if (fn == "send_message") markPendingMessagesFailed()
        az.qoshul.app.core.safety.Safety.onCaught?.invoke(tag, err)
    }


    /**
     * Loop 25: XP rollback korrelyasiyası — uğursuz RPC fn-i → həmin intent-ə
     * aid optimistic XP açarları (award() açar prefiksləri birmənalıdır).
     * Metadata RPC-lər (update_location, set_notif_pref, save_prefs, …)
     * BOŞ siyahı qaytarır → heç bir XP geri alınmır.
     */
    internal fun xpAwardKeysFor(fn: String): List<String> = when (fn) {
        "save_profile" -> pendingXpAwards.keys.filter {
            it == "registration" || it == "profile-full" || it == "personality-set" ||
                it == "invite" || it == "phone-verify"
        }
        "daily_login" -> pendingXpAwards.keys.filter {
            it.startsWith("login-") || it.startsWith("streak-7-")
        }
        "join_event" -> pendingXpAwards.keys.filter { it.startsWith("join-") }
        "check_in_event" -> pendingXpAwards.keys.filter { it.startsWith("checkin-") }
        "create_event" -> pendingXpAwards.keys.filter { it.startsWith("hosting-") }
        "add_review" -> pendingXpAwards.keys.filter { it.startsWith("review-") }
        "record_swipe" -> pendingXpAwards.keys.filter { it.startsWith("match-") }
        "use_reservation" -> pendingXpAwards.keys.filter { it.startsWith("resv-") }
        else -> emptyList()
    }


    /** Loop 25: göndərilməmiş optimistic mesajlar „göndərilmədi“ işarəsi alır. */
    internal fun markPendingMessagesFailed() {
        var changed = false
        for (store in listOf(eventMessagesV, friendMessagesV, groupMessagesV)) {
            for (k in store.keys.toList()) {
                val list = store[k] ?: continue
                for (i in list.indices) {
                    val m = list[i]
                    if (m.mine && m.pending) {
                        list[i] = m.copy(pending = false, failed = true)
                        changed = true
                    }
                }
            }
        }
        if (changed) emit()
    }


    /**
     * M1: güzgü çıxışı — heç vaxt atmır, heç vaxt bloklamır (Safety qatır).
     * Server tərəfdə eyni qayda intent RPC-ləri içində icra olunur (qayda 8).
     *
     * D-176 (ikinci dalğa): KRİTİK hadisələrin güzgüsi çıxışda kritiklik
     * etiketi ilə qeyd olunur — rpcAsync xətası gələndə reportFailure
     * yalnız kritik əməliyyatlar üçün rollback edir.
     */
    override fun report(e: SyncEvent) {
        // Loop 31: hər server intent-i eyni anda universal tarixçəyə
        // düşür (bütün funksiyalar üçün vahid jurnal).
        logActivityFrom(e)
        val s = sync ?: return
        Safety.run("engine:report") { s.report(e) }
    }


    internal fun maybeLevelUp(beforeIndex: Int) {
        val after = rankIndex
        if (after > beforeIndex) {
            notify(
                NotifType.LEVEL_UP,
                "Yeni səviyyə: ${XpRules.rankNames[after]}",
                "Təbriklər! Səviyyə artımı yeni endirim imkanları açır.",
            )
        }
    }


    /** Loop 25: server siyahısı + təsdiqlənməmiş lokal mesajların birləşməsi. */
    override fun mergeMessages(
        server: List<ChatMessage>,
        oldLocal: List<ChatMessage>?,
    ): MutableList<ChatMessage> {
        val out = server.toMutableList()
        if (oldLocal != null) {
            oldLocal
                .filter { it.mine && (it.pending || it.failed) && server.none { s -> s.mine && s.body == it.body } }
                .forEach { out.add(it) }
        }
        return out
    }


    /**
     * Serverdən yenidən oxu (pull-to-refresh / re-entry).
     *
     * C (D-170): nəticə state-i — [AppUiState.profileLoaded] /
     * [AppUiState.syncError]. XƏTA SƏSSİZ UDULMUR: onFailure xətanı
     * syncErrorV-yə yazır (UI retry düyməsi göstərir) + Safety.log-a
     * düşür. Test engine-ləri (FakeData fixture) təsirlənmir —
     * PLACEHOLDER build-də funksiya heç başlamır.
     */
    // ── 0046: server həqiqəti köməkçiləri (badge + XP ledger) ──────────

    /** Badge-lər serverdən oxunur — lokal set server dəyəri ilə əvəz olunur. */
    suspend override fun syncServerBadges() {
        val badges = az.qoshul.app.core.backend.ServerTruth.myBadges()
        if (badges.isNotEmpty()) {
            earnedBadgesV.clear()
            earnedBadgesV.addAll(badges)
            emit()
        }
    }


    /**
     * XP hərəkətləri server ledgerindən hesablara seed olunur (balans
     * DƏYİŞMİR — seedHistory yalnız tarixçə yazır). Yalnız boş hesablara:
     * optimistik girişlər sessiya içində qorunur, dublikat yoxdur.
     */
    suspend override fun seedServerLedger() {
        val rows = az.qoshul.app.core.backend.ServerTruth.venueLedger(30)
        if (rows.isEmpty()) return
        rows.reversed().forEach { r ->
            val acct = venueXpV[r.venueId] ?: return@forEach
            if (acct.recentLedger.isNotEmpty()) return@forEach
            val at = runCatching {
                java.time.OffsetDateTime.parse(r.at).toLocalDateTime()
            }.getOrElse { now() }
            acct.seedHistory(
                az.qoshul.app.core.model.XpLedgerEntry(
                    "srv-${r.at}-${r.venueId}", r.venueId, r.delta > 0,
                    kotlin.math.abs(r.delta), r.balance, r.note, at,
                ),
            )
        }
    }


    /** Badge ver — lokalda qeyd et və SERVERƏ yaz (restart-da itmir, 0046). */
    override fun grantBadge(key: String) {
        if (!earnedBadgesV.add(key)) return
        scope?.launch { az.qoshul.app.core.backend.ServerTruth.grantBadge(key) }
    }


    // ═════════════════════════ Bildirişlər (ROL H) ═════════════════════════

    override fun notify(type: NotifType, title: String, body: String) {
        if (!notifPrefs.isEnabled(type)) return
        val t = now()
        if (type.isMarketing && isQuietHours(t)) return
        notificationsV.add(
            0,
            AppNotification(
                id = "n${notificationsV.size + 1}-${t.nano / 1_000_000 % 100000}",
                type = type, title = title, body = body, at = t,
            ),
        )
        if (notificationsV.size > 50) notificationsV.removeAt(notificationsV.size - 1)
    }


    /** Loop 33 (direktiv 5.2): silinmə gözləməsini ləğv et + hesabı bərpa et
     *  (SQL idempotentdir — gözləmə yoxdursa heç nə dəyişmir). */
    override fun cancelAccountDeletionSilently() {
        val s = scope ?: return
        s.launch {
            runCatching {
                az.qoshul.app.core.backend.SupabaseBackend.rpcNow(
                    az.qoshul.app.core.backend.RpcCall(
                        "cancel_account_deletion",
                        kotlinx.serialization.json.buildJsonObject { },
                    ),
                )
            }
        }
    }


    // ═══════════════ Loop 31: UNIVERSAL TARİXÇƏ ═══════════════

    /** Funksiya hadisələrini tarixçəyə yaz (lokal nümayiş + server növbə). */
    override fun logActivity(
        category: ActivityCategory,
        action: String,
        entityType: String,
        entityId: String,
    ) {
        val e = ActivityEntry(
            id = activitySeqV--, category = category, action = action,
            entityType = entityType, entityId = entityId, createdAt = "",
        )
        activityV.add(0, e)
        if (activityV.size > 300) activityV.removeAt(activityV.size - 1)
        pendingActivityV.add(e)
        if (pendingActivityV.size >= 15) flushActivity()
        emit()
    }


    /** Növbədəki tarixçə qeydlərini serverə bir batch ilə yazır. */
    internal fun flushActivity() {
        val s = scope ?: return
        val batch = pendingActivityV.toList()
        pendingActivityV.clear()
        if (batch.isEmpty()) return
        s.launch {
            runCatching {
                val events = kotlinx.serialization.json.buildJsonArray {
                    for (e in batch) {
                        add(
                            kotlinx.serialization.json.buildJsonObject {
                                put("category", kotlinx.serialization.json.JsonPrimitive(e.category.name))
                                put("action", kotlinx.serialization.json.JsonPrimitive(e.action))
                                put("entityType", kotlinx.serialization.json.JsonPrimitive(e.entityType))
                                put("entityId", kotlinx.serialization.json.JsonPrimitive(e.entityId))
                                put("meta", kotlinx.serialization.json.buildJsonObject { })
                            },
                        )
                    }
                }
                az.qoshul.app.core.backend.SupabaseBackend.rpcNow(
                    az.qoshul.app.core.backend.RpcCall(
                        "record_activities",
                        kotlinx.serialization.json.buildJsonObject {
                            put("p_events", events)
                        },
                    ),
                )
            }
        }
    }


    /** Mərkəzi qeyd — report() kanalından (SyncEvent → tarixçə). */
    internal fun logActivityFrom(e: SyncEvent) {
        when (e) {
            is SyncEvent.SwipeIntent -> logActivity(
                ActivityCategory.MATCH,
                if (e.interested) "Maraq bildirildi" else "Ləğv edildi (keçildi)",
                "person", e.targetId,
            )
            is SyncEvent.MessageIntent -> {} // çatda öz qeydi var (sendChatMessage)
            is SyncEvent.JoinEventIntent ->
                logActivity(ActivityCategory.EVENT, "Tədbirə qoşuldu", "event", e.eventId)
            is SyncEvent.LeaveEventIntent ->
                logActivity(ActivityCategory.EVENT, "Tədbirdən çıxıldı", "event", e.eventId)
            is SyncEvent.SaveEventIntent ->
                logActivity(ActivityCategory.EVENT, "Tədbir saxlanıldı", "event", e.eventId)
            is SyncEvent.CreateEventIntent ->
                logActivity(ActivityCategory.EVENT, "Tədbir yaradıldı", "event", e.title)
            is SyncEvent.CheckInIntent ->
                logActivity(ActivityCategory.EVENT, "Yerində yoxlanış (check-in)", "event", e.eventId)
            is SyncEvent.BuyCouponIntent ->
                logActivity(ActivityCategory.COUPON, "Kupon alındı", "offer", e.offerId)
            is SyncEvent.SpendIntent ->
                logActivity(ActivityCategory.COIN, "Coin xərcləndi", "venue", e.venueId)
            is SyncEvent.CreateReservationIntent ->
                logActivity(ActivityCategory.RESERVATION, "Rezerv yaradıldı", "venue", e.venueId)
            is SyncEvent.CancelReservationIntent ->
                logActivity(ActivityCategory.RESERVATION, "Rezerv ləğv edildi", "resv", e.reservationId)
            is SyncEvent.UseReservationIntent ->
                logActivity(ActivityCategory.RESERVATION, "Rezerv istifadə olundu", "resv", e.qrCode)
            is SyncEvent.RequestFriendIntent ->
                logActivity(ActivityCategory.MATCH, "Dostluq sorğusu göndərildi", "person", e.personId)
            is SyncEvent.RespondFriendIntent ->
                logActivity(ActivityCategory.MATCH, "Dostluq sorğusuna cavab verildi", "person", e.requesterId)
            is SyncEvent.CreateGroupIntent ->
                logActivity(ActivityCategory.CHAT, "Qrup yaradıldı", "group", e.name)
            is SyncEvent.JoinGroupIntent ->
                logActivity(ActivityCategory.CHAT, "Qrupa qoşulundu", "group", e.groupUsername)
            is SyncEvent.LeaveGroupIntent ->
                logActivity(ActivityCategory.CHAT, "Qrupdan çıxıldı", "group", e.groupId)
            is SyncEvent.ReportIntent ->
                logActivity(ActivityCategory.MODERATION, "Şikayət göndərildi", e.targetType, e.targetId)
            is SyncEvent.BlockIntent ->
                logActivity(ActivityCategory.MODERATION, if (e.blocked) "Blok edildi" else "Blok açıldı", "person", e.targetId)
            is SyncEvent.DailyLoginIntent ->
                logActivity(ActivityCategory.AUTH, "Giriş edildi (gündəlik)", "session", "")
            else -> {} // XP/metadata güzgüləri — tarixçədə şum olur, skip
        }
    }


    /**
     * Dəvət linkinə girişi təsdiqlə — yalnız ONDA 100 Coin:
     * dəvətli onboarding-i bitirəndə serverdə inviter +100 yazır.
     * (claim_referral girişdə avtomatik çağırılır — deep-link axını.)
     */
    override fun confirmReferralIfNeeded() {
        val s = scope ?: return
        s.launch {
            runCatching {
                az.qoshul.app.core.backend.SupabaseBackend.rpcNow(
                    az.qoshul.app.core.backend.RpcCall(
                        "confirm_referral",
                        kotlinx.serialization.json.buildJsonObject { },
                    ),
                )
            }
        }
    }


    /** D-176: əməliyyat kritikliyi (rollback siyasəti üçün). */
    enum class Criticality { CRITICAL, METADATA }
}
