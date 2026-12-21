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


/** UI-nin oxuduğu immutabl snapshot. */
data class AppUiState(
    val version: Long,
    // auth/onboarding
    val signedIn: Boolean,
    val onboarded: Boolean,
    /** C (D-170): profil serverdən oxunub? false → loading ekranı. */
    val profileLoaded: Boolean = false,
    /** C (D-170): son sync xətası (boş = xəta yoxdur). */
    val syncError: String = "",
    val profileName: String,
    val firstName: String,
    val lastName: String,
    /** D-196: username (ad.soyad; boş = avto-generasiya gözlənilir). */
    val username: String = "",
    /** D-112: profil şəkli açarı (imagePaint). */
    val avatar: String,
    /** D-187: cover (uzun şəkil) açarı — profil başlığı / kəşf kartı üzü. */
    val coverImageKey: String = "",
    /** 0014 (Loop 27): boy (sm) — Information bloku; null = doldurulmayıb. */
    val heightCm: Int? = null,
    /** 0014 (Loop 27): çəki (kq) — Information bloku; null = doldurulmayıb. */
    val weightKg: Int? = null,
    val city: String,
    val status: String,
    val university: String,
    val workField: String,
    val languages: List<String>,
    val interests: List<String>,
    val goals: List<String>,
    val personality: PersonalityResult?,
    val availability: List<String>,
    val groupSize: String,
    val budget: String,
    val birthDate: LocalDate?,
    val gender: String,
    val bio: String,
    /** V2 (Addım 1): Məqsəd Nişanı (profil şəklinin üstündəki etiket). */
    val intentBadge: String = "",
    /** V2 (Addım 1): sosial şəbəkə linkləri (Boy/Çəki vitrin əvəzi). */
    val socialLinks: az.qoshul.app.core.model.SocialLinks = az.qoshul.app.core.model.SocialLinks(),
    val photoCount: Int,
    val phoneVerified: Boolean,
    val profileCompleted: Boolean,
    // məxfilik
    val mapVisibility: MapVisibility,
    val showDistance: Boolean,
    // dizayn (D-119) + §9.5 UI dili
    val designColor: DesignColor,
    val designMode: DesignMode,
    val uiLang: String = "az",
    // XP 1
    val xp: Int,
    /** D-155 TaskCenter: verilmiş XP açarları (prefiks uyğunluğu ilə yoxlanır). */
    val awardedKeys: Set<String> = emptySet(),
    val earnedBadges: Set<String>,
    val loginStreak: Int,
    // XP 2
    val venueXp: Map<String, VenueXpAccount>,
    val discountXpTotal: Int,
    val xpCard: XpCardCode?,
    val xpCardVenueId: String?,
    // tədbirlər
    val events: List<QoshulEvent>,
    val joined: Set<String>,
    val pending: Set<String>,
    val saved: Set<String>,
    val checkedIn: Set<String>,
    // insanlar
    val friendships: Map<String, String>,
    val swipes: Map<String, Boolean>,
    val matches: Set<String>,
    // rezervlər
    val reservations: List<Reservation>,
    val noShowCount: Int,
    val restrictedUntil: LocalDateTime?,
    // kuponlar
    val offers: List<CouponOffer>,
    val coupons: List<UserCoupon>,
    // bildirişlər
    val notifications: List<AppNotification>,
    // moderasiya
    val blocked: Set<String>,
    val restrictedUsers: Set<String>,
    // söhbətlər
    val eventMessages: Map<String, List<ChatMessage>>,
    val friendMessages: Map<String, List<ChatMessage>>,
    /** D-195: mənim qruplarım (eventlərdən ayrı). */
    val groups: List<az.qoshul.app.core.backend.SupabaseReader.GroupInfo> = emptyList(),
    /** D-195: qrup söhbətləri — groupId → mesajlar. */
    val groupMessages: Map<String, List<ChatMessage>> = emptyMap(),
    // Loop 31 (sahib direktivi): çat V2 — söhbət siyahısı + açıq otaq.
    val conversations: List<ChatConversation> = emptyList(),
    val openConversation: ChatConversation? = null,
    val chatMessages: Map<String, List<ChatMsg>> = emptyMap(),
    val chatLoading: Boolean = false,
    /** D-290: söhbət siyahısı yüklənmə xətası (boş = xəta yoxdur; UI retry göstərir). */
    val chatListError: String = "",
    /** Loop 31: universal tarixçə (bütün funksiyalar). */
    val activity: List<ActivityEntry> = emptyList(),
    /** Loop 31: referal linkləri + iddialar tarixçəsi. */
    val referralLinks: List<ReferralLink> = emptyList(),
    /** Loop 31: ləğv edilmiş insanlar („Sənə uyğun insanlar“ tarixçəsi). */
    val passedHistory: List<PassedPerson> = emptyList(),
    /** Loop 31: bugün qalan mükafatlı reklam sayı. */
    val adsRewardedLeft: Int = 0,
    // assistant
    val assistantMsgs: List<ChatMessage>,
    val assistantBusy: Boolean,
    /** D-175: son köməkçi xətası (boş = xəta yoxdur; UI xəta kartı göstərir). */
    val assistantError: String = "",
    /** D-179: AI tövsiyə RPC mövcuddurmu? false → „AI seçimi“ zolağı gizlədilir. */
    val aiRecommendationsAvailable: Boolean = false,
    // bitmiş aktivitelər
    val finishedActivities: Set<String>,
    // Loop 29 (sahib direktivi): admin panel — müraciət, zonalar, kənar
    // rezervasiyalar, təkliflər + müstəqil admin PIN qapısı
    val adminApplication: AdminApplication? = null,
    val adminZones: List<AdminZone> = emptyList(),
    val adminReservations: List<AdminReservation> = emptyList(),
    val adminOffers: List<AdminOffer> = emptyList(),
    val adminPin: String = "",
    val adminUnlocked: Boolean = false,
    // Loop 30 (sahib direktivi): tur sistemi + gözləmə + moderasiya
    val tourOperator: TourOperator? = null,
    val tours: List<Tour> = emptyList(),
    val tourPin: String = "",
    val tourUnlocked: Boolean = false,
    val waitlists: Map<String, List<String>> = emptyMap(),
    val reports: Map<String, String> = emptyMap(),
    /** Loop 30: mənim qoşulduğum turların ID-ləri. */
    val myTours: Set<String> = emptySet(),
    // ═══ V2 (Addım 2): ekosistem — qeydlər, snaps, posts, turlar ═══
    /** Mənim aktiv 24 saatlıq qeydim (null = yoxdur). */
    val myNote: az.qoshul.app.core.model.UserNote? = null,
    /** Şip-Şak zolağı — baxılmamışlar əvvəl (server sırası). */
    val snapTray: List<az.qoshul.app.core.model.SnapTrayItem> = emptyList(),
    /** İcma paylaşım lenti („Paylaşımlar“ tabı). */
    val communityPosts: List<az.qoshul.app.core.model.CommunityPost> = emptyList(),
    /** Server turları — canlı tutum + iştirakçı avatarları ilə. */
    val toursEco: List<az.qoshul.app.core.model.TourEco> = emptyList(),
    /** V2 (Addım 7): öz profil ID-m (postsByAuthor/repliesByAuthor üçün). */
    val myUserId: String = "",
    /** Loop 37 (direktiv 4.3): məkan/tur şirkəti status paylaşımları. */
    val businessStatusPosts: List<az.qoshul.app.core.model.BusinessStatusPost> = emptyList(),
) {
    val rankIndex: Int get() = XpRules.rankIndexForXp(xp)
    val rank: String get() = XpRules.rankForXp(xp)
    val badgeList: List<BadgeDef> get() = badgeDefs

    /** U2.4 (UI-11): oxunmamış sayı STATE-dən törəmədir — badge reaktiv yenilənir
     *  (əvvəl: AppShell engine.unreadCount getter-indən oxuyurdu — state dəyişsə
     *  də recompose tetikleyə bilmirdi). */
    val unreadCount: Int get() = notifications.count { !it.read }
}

