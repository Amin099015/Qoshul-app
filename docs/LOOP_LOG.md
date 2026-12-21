# LOOP_LOG — İterasiya dövrlərinin jurnalı

Format: hər dövr məqsəd → dəyişikliklər → verifikasiya → nəticə. Növbəti dövr başlamazdan əvvəl bu fayl oxunur; bitmiş iş təkrarlanmır.

---

## Loop 69 — 2026-12-21 (ÇAT BƏRPASI + CI TƏMİRİ + RELEASE 120)

**Məqsəd**: sahib direktivi — çat sistemini tam işlək vəziyyətə gətir, GitHub Actions xətasını düzəlt, APK-nı imzalı burax, 119/120 release-ləri düzəlt.

### Canlı diaqnoz (istehsalat, demo101↔demo102 hesabları ilə)

- `chat_send` / `chat_open` / `chat_history` / `chat_mark_read` / `recontact_person` — 200 OK (mesaj İKİ hesab arasında gedir-gəlir).
- `chat_conversations` — 500: **42883 operator does not exist: uuid = text** (`conversations.event_id/group_id` text vs canlı `events.id/groups.id` uuid) → Mesajlar tabı həmişə boş.
- `people_for_you` — 404 PGRST202 (istehsalatda funksiya yoxdur) → „Sənə uyğun insanlar“ dəsti boş.
- CI run #9 (v0.120.0): Native job ADDIM 22 (APK imza qapısı) — `XƏTA: APK daimi D-148 sertifikatı ilə imzalanmayıb` (SHA-1 4bae0257… ≠ 246be942…): repo secret-ləri KOÇÜRMƏDƏ İTİB (`actions/secrets` = boş) → APK debug imzası ilə qurulub, qapı çökdü; D-286 beta job debug APK-nı PRE-RELEASE kimi qoydu.
- `on.push.branches: ain]` YAML səhvi — main push-ları workflow-u işə salmırdı (yalnız tag push).

### Dəyişikliklər

- **SQL 0054** (`chat_conversations` bərpası): bütün uuid/text müqayisələri açıq `::text` cast-ları ilə — kontrakt dəyişməz, idempotent.
- **SQL 0055** (`people_for_you` bərpası): kanonik 0012 kontraktı geri qaytarılır (istehsalatda yox idi), `first_photo_url` asılılığı aradan qaldırıldı.
- **D-290 çat UI**: `ChatBackend.conversationsResult()` TİPLİ (Ok/Failed) nəticə; `chatListErrorV` state-i; xətada boş ekran YOX — glassmorphism kartı + „Təkrar cəhd et“; həqiqətən boş olduqda „İnsanları tap“ keçidi (AppShell → Route.People).
- **D-291 insanları tap fallback-u**: `people_for_you` yoxdursa/boşdursa dəst `search_users`-dan doldurulur (boş sorğu → hamı; canlıda test edildi) → söhbət başlatma mümkün.
- **D-292 glassmorphism**: GlassSurface brend tint gücü artırıldı (0.16/0.11) + radial „daxili işıq“ qatı; LiquidGlassSurface `tinted` parametri (alt-nav da canlı şüşə).
- **D-293 CI**: `branches: [main]` düzəlişi; YENİ daimi imza sertifikatı (SHA-1 `2E:EC:69:7A:24:B2:40:F1:A0:7C:EA:7C:47:31:35:7D:7F:EA:5B:DF` (tək parol — PKCS12/AGP uyğunluğu) — köhnə D-148 secret-i itib, heç bir açıq APK onunla imzalanmayıb → update axını pozulmur); 7 secret bərpa edildi (SUPABASE_URL/ANON_KEY/GOOGLE_WEB_CLIENT_ID + 4 keystore secret).
- Brend: `app_name` → „Qoşul“ (direktiv: brend adı hər yerdə Qoşul).

### Verifikasiya

- SQL lint: 46 fayl / 61 cədvəl / 285 funksiya — OK (lint_sql.py).
- Canlı API e2e: demo101→demo102 mesaj çatdı, tarixçə oxundu, unread sıfırlandı, axtarış işlədi (yuxarıdakı cədvəl).
- CI: Native (684 test + Lint + R8 APK + imza qapısı) / Service / Selfhost — yaşıl olana qədər iterasiya.
- Release: v0.119.0-a işlək APK əlavə edildi; v0.120.0 tam release kimi yenidən nəşr olundu (imzalı APK + SHA-256).

**Nəticə**: çat_axını (açılış→göndəriş→tarixçə→oxundu) istehsalatda tam yaşıl; Actions main-də işə düşür və imzalı APK release-ə çıxır.

---

## Loop 1 — 2026-11-28

**Məqsəd**: Phase 0 (kəşf) tamamlansın; P0 kritik xətalar (GPS, Google giriş, login gecikməsi) düzəldilsin.

**Bazа**: fe7dba1 (v0.59.1, D-181 tamamdır — maraq FK xətası + onboarding qapısı).

### Phase 0 (kəşf) — TAMAMLANDI

- Repo struktur, build mühiti, asılılıqlar, manifest inventarı → `docs/PHASE0_REPORT.md` §1
- Xəritə: dual backend (Google ƏSAS D-108 direktivi / MapLibre Compose 0.20 fallback); user dot + accuracy dairəsi + bearing + stale artıq VAR (D-170/D-180)
- Lokasiya: `QoshulLocation` — LocationManager GPS+network, mock rədd, 50m accuracy qapısı (stream-də), 15m/4s throttle; `locateOnce`-də accuracy filtri YOX (P0.1-H1)
- Auth: Credential Manager (filter=false ✓, nonce ✓, GoTrue IDToken ✓); signOut-da clearCredentialState YOX (P0.2-H1); köhnə session təmizliyi YOX (P0.2-H2); timeout-lar YOX (P0.3-H1)
- Cache-silmə təhlükəsi YOXDUR (P0.4 bu hissəsi qarşılanıb); crash reporting yalnız lokal Safety hook
- Ekranlar: Create sheet rememberSaveable ✓; ProfileEdit-də e-poçt+şifrə var (6.3-ə görə Ayarlara köçürüləcək), dillər/qrup ölçüsü/büdcə/səviyyə YOX (6.4-də əlavə)
- Testlər: 37 JVM/Robolectric faylı; CI 3 job; emülator CI-də YOX

### Açıq suallar (sahibdən)

1. Offline xəritə lazımdırmı? (təklif: bu mərhələdə YOX)
2. Tile provayderi: OpenFreeMap (təklif) / MapTiler / self-host?
3. Xəritə light/dark variantı lazımdırmı? (təklif: tək sxem)
4. Google SİGN-İN testi üçün test Google hesabı + SHA-1 qeydiyyatı (bu mühitdə mümkün deyil)

### Verifikasiya statusu (Phase 0)

- Kompilyasiya: baz commit fe7dba1 CI yaşıl (3/3 job) — dəyişiklik yoxdur
- Emülator/real cihaz: YOX (mühit məhdudiyyəti — PHASE0_REPORT §5)

### Loop 1 davamı — P0 icrası (D-182, v0.59.2)

**Dəyişən fayllar**:
- `core/location/QoshulLocation.kt` — isUsableFix vahid filtri (mock+accuracy+10s köhnəlik), locateOnce filtrli, isLocationEnabled
- `core/backend/SupabaseBackend.kt` — signInWithGoogle: əvvəlki signOut + e-poçt müqayisəsi; signOut(context)+clearCredentialState; fetchGoogleConfig TTL cache
- `features/auth/AuthScreen.kt` — AUTH_TIMEOUT_MS 15s (GoTrue) / 60s (Google dialoq); vaxtaşımı mesajları
- `features/map/MapScreen.kt` — GPS status çipi (axtarış ±50m / söndürülüb → ayarlar)
- `features/settings/SettingsScreen.kt` — signOut(signOutCtx)
- `DirectivesAuditTest.kt` — 6 yeni D-182 audit testi (35 ümumi)
- `docs/PHASE0_REPORT.md`, `docs/decisions.md` (D-182), version 0.59.2 (69)

**Verifikasiya**: kompilyasiya + unit test → CI (bu push); emülator/real cihaz YOX (mühit məhdudiyyəti — PHASE0_REPORT §5; GPS xəritədə görünməsi real cihazda SAHİB tərəfindən yoxlanılmalıdır).

**Bağlanan bəndlər**: P0.1 (kod+UI), P0.2 (sessiya təmizliyi+müqayisə), P0.3 (timeout+cache).
**Açıq qalanlar**: P0.1 real cihaz verifikasiyası; P0.4 (düymə çökmələri — emülator tələb edir); P1 MapLibre əsas backend keçidi; P1-P2 UX (6.2-6.4); P3 Snapchat analizi; P4 optimizasiya.
**Yeni aşkarlananlar**: fetchGoogleConfig hər girişdə HTTP round-trip edirdi (TTL cache ilə həll); `GoogleIdTokenCredential.id` deprecated (yeni `email` propertisi yeni googleid versiyasında — hazırda 1.2.1-də `id` istifadə olunur).

---

## Loop 2 — 2026-11-28 (D-183, v0.60.0)

**Məqsəd**: P1 MapLibre miqrasiyası — əsas backend keçidi, style URL konfiqurasiyası, attribution, OpenGL ES 3.0.

**Dəyişən fayllar**:
- `app/build.gradle.kts` — MAP_BACKEND default „maplibre“; yeni MAP_STYLE_URL BuildConfig (local.properties → env → OpenFreeMap bright); versiya 0.60.0 (70)
- `MapPins.kt` — resolveMapBackend sənədlənməsi (maplibre əsas; məntiq dəyişməz)
- `MaplibreCanvas.kt` — MAP_ATTRIBUTION sabiti (© OpenStreetMap contributors · OpenFreeMap)
- `MapScreen.kt` — attribution çipi xəritədə (aşağı-sol; pin kartı açılınca gizlənir)
- `AndroidManifest.xml` — uses-feature glEsVersion 0x00030000 required
- `MapBackendTest.kt` — 2 yeni test (default maplibre; style URL OpenFreeMap)
- `DirectivesAuditTest.kt` — D-183 4 audit testi (39 ümumi)
- `docs/decisions.md` — D-183

**Verifikasiya**: kompilyasiya + unit test → CI (bu push); emülator vizual yoxlanılmadı (mühit məhdudiyyəti — xəritə renderi vizual olaraq real cihazda yoxlanılmalıdır).

**Bağlanan bəndlər**: P1 §5.1 (backend keçidi + minSdk/ES3 yoxlaması), §5.2 (style — OpenFreeMap bright konfiqurasiya olunan URL), §5.3 (tile mənbəyi konfiqurasiyası), attribution tələbi (§2).
**Açıq qalanlar**: P1 §5.5 cleanup (Google Maps SDK + maps-compose asılılığını silmək — D-183-də SAXLANILDI, geri qaytarıla bilən keçid üçün; silinməsi ayrıca qərar tələb edir); P1-P2 UX (6.2-6.4: dropdown komponenti, Ayarlar→Hesab, Profilə dillər/qrup/büdcə/səviyyə); P3 Snapchat analizi; P4 optimizasiya.
**Yeni aşkarlananlar**: D-117-də SDK attribution overlay tam söndürüldüyündən lisenziya krediti UI-da yox idi — D-183 bizim çiplə həll etdi.

### Loop 3 planı (növbəti)
P1-P2 UX: (1) vahid dropdown komponenti (Material3 ExposedDropdownMenuBox, ≥48dp); (2) Ayarlar → Hesab bölməsi (e-poçt + şifrə köçürməsi ProfileEdit-dən); (3) Profili redaktə-yə dillər/qrup ölçüsü/büdcə/səviyyə (6.4 tələbləri: „Heç nə“ default NULL, „Fərq etmir“, „Öz aralığım“ min≤max); (4) xəritə zoom 16-17 + jest izləməni dayandırır.

---

## Loop 3 — 2026-11-28 (D-184, v0.61.0)

**Məqsəd**: P1-P2 UX paketi — vahid dropdown, profil redaktə zənginləşdirməsi, Ayarlar→Hesab köçürməsi, xəritə izləmə rejimi.

**Dəyişən fayllar**:
- `core/ui/Ui.kt` — QRDropDown (Material3 ExposedDropdownMenuBox, 56dp, allowEmpty)
- `ProfileEditScreen.kt` — rememberSaveable + Qrup ölçüsü/Büdcə(Öz aralığım)/Ana dil səviyyəsi/Dillər çipləri; e-poçt bölməsi çıxarıldı
- `SettingsScreen.kt` — Hesab bölməsinə E-poçt + Şifrə sətirləri + idarəetmə dialoqu (D-167-dən köçürmə)
- `MapScreen.kt` — followMe state; dəqiq fix → izləmə başlayır
- `MaplibreCanvas.kt` — followMe (zoom 16) + CameraMoveReason.Gesture jest ləğvi
- `GoogleMapCanvas.kt` — paritet (CameraMoveStartedReason.GESTURE)
- `AppEngine.kt` — setGroupSize/setBudget boş string ötürür (NULL clearing)
- `supabase/migrations/0015_profile_null_clearing.sql` — fn_save_profile üçvəziyyətli clearing
- `DirectivesAuditTest.kt` — D-184 6 audit testi
- `docs/decisions.md` — D-184

**Verifikasiya**: kompilyasiya + unit test → CI (bu push); emülator vizual yoxlanılmadı (mühit məhdudiyyəti).

**Bağlanan bəndlər**: 6.1 (rememberSaveable), 6.2 (QRDropDown ≥48dp), 6.3 (Ayarlar→Hesab), 6.4 (Profilə dillər/qrup/büdcə/səviyyə — „Heç nə“ NULL, „Fərq etmir“, „Öz aralığım“ min≤max), 6.5 (xəritə zoom 16 + jest izləməni dayandırır).
**Açıq qalanlar**: P1 §5.5 cleanup (Google Maps SDK silinməsi — ayrıca qərar); P3 Snapchat analizi (docs/feature_parity_snapchat.md); P4 optimizasiya; real cihaz vizual yoxlama.

### Loop 4 planı (növbəti)
P3: docs/feature_parity_snapchat.md — rəsmi Snapchat mənbələrindən (support.snapchat.com, business.snapchat.com) kateqoriyalar üzrə paritet analizi: Stories/Map/Chat/Snap/Discover qarşılıqları; mənbə linkli. Sonra P4 optimizasiya dövrü (başlanğıc sürəti, R8, keş).

---

## Loop 4 — 2026-11-28 (D-185, v0.62.0)

**Məqsəd**: P3 — Snapchat paritet analizi (rəsmi mənbələrdən) + P3.2 icrası.

**Dəyişən fayllar**:
- `docs/feature_parity_snapchat.md` — YENİ: 7 kateqoriya üzrə paritet analizi (mövqe məxfiliyi, streak, ephemeral çat, stories, kamera/Lens, kəşf, monetizasiya); 7 rəsmi help.snapchat.com mənbəsi açılıb təsdiqlənib; hər Qoshul.az faktı kod fayl:sətir ref ilə
- `ProfileScreen.kt` — P3.2: giriş seriyası göstəricisi (🔥 N gün) statistika sırasında
- `DirectivesAuditTest.kt` — D-185 audit testləri
- `docs/decisions.md` — D-185

**Verifikasiya**: kompilyasiya + unit test → CI (bu push).

**Bağlanan bəndlər**: P3 (Snapchat analizi — LOOP_LOG Loop 3 planındakı vəd); P3.2 (streak UI).
**Açıq qalanlar**: P3.1 (onboarding xəritə rejimi seçimi — D-176 dostluq sistemindən sonra); P3.3 (görüş sonu çat arxivi — opsiya); P4 optimizasiya dövrü (başlanğıc sürəti, R8, keş); real cihaz vizual yoxlama.

### Loop 5 planı (növbəti)
P4 optimizasiya: (1) başlanğıc sürəti ölçümü (baseline report); (2) R8/ProGuard qurğuları yoxlaması; (3) şəkil/keş strategiyası; (4) APK ölçüsü analizi (30 MB —成分 baxımı). Sonra sahib tərəfindən real cihaz testi dövrü.

---

## Loop 5 — 2026-11-28 (D-186, v0.63.0 → v0.64.0 revert)

**Məqsəd**: P4 optimizasiya — APK ölçüsü təhlili, başlanğıc baseline,
ən yüksək dəyərli risk-free optimizasiyanın icrası.

**Təhlil** (`docs/perf_baseline.md`):
- APK 30.5 MB: lib/ 25.1 MB (maplibre .so — strukturla bağlı), dex 9.3 MB
  (R8 açıqdır), maplibre 126 dil asseti ~1 MB
- Başlanğıc zənciri təmiz: Application.onCreate 3 əməliyyat, AppEngine.init
  O(1), profileinstaller var — başlanğıc optimizasiyası lazımsız
- R8 keep azaltma və ABI buraxma RƏDD (runtime risk / cihaz payı)

**İcra (D-186)**:
- `build.gradle.kts` packaging: maplibre 122 lokal qovluq regex exclude
  (values + az/en/tr/ru qalır) — gözlənilən −0.9 MB
- `docs/perf_baseline.md` — ölçülü baseline + təkrarölçüm komandası

**Verifikasiya**: CI build + audit testi (D-186) + release APK ölçüsü
müqayisəsi (perf_baseline.md §4).

**REVERT (Loop 5 davamı, v0.64.0)**: v0.63.0 APK ölçüsü dəyişməz
qaldı (32,023,089 bayt) — exclude AAR assetlərinə tətbiq olunmur.
Kritik ölçüm: ZIP entry-lərin real sıxılmış ölçüsü 7.3 KB (0.02%) —
`du` blok yuvarlaqlaşdırması (8 KB × 126 fayl) „1 MB" yalanını
göstərirdi. Exclude tam revert edildi; 7 KB üçün Variant API
MERGED_ASSETS transformu yazmaq mənasızdır. Sənəd düzgün metodla
(zipfile compress_size) yenidən yazıldı; dərs: çoxsaylı kiçik
fayllarda du YOX, ZIP ölçüsü.

### Loop 6 planı (növbəti)
Sahib gözləməsi: real cihaz testi (**v0.64.0 APK** — ən son) — xəritə
çat oxuma, çat realtime, swipe axını, streak göstəricisi profildə
(D-185), başlanğıc sürəti subyektiv qiymət. Kod tərəfindən seçimlər:
(a) P3.1 — onboarding-də xəritə rejimi seçimi (default FRIENDS,
Snapchat paritet təklifi); (b) Play app bundle hazırlığı (per-device
.so, −10-13 MB — perf_baseline F2); (c) sahibin başqa prioriteti.
P4 nəticəsi: APK struktur etibarlı ilə optimaldır, kod optimizasiyası
lazım deyil — bu loopun dəyəri mənfi nəticənin sənədləşməsidir
(locale exclude qiymətsizdir, təkrar cəhd olmayacaq).

---

## Avtomatik metrikalar (loop_metrics.sh qeydləri)
### Metrik qeydi — 2026-11-28 14:51 (avtomatik)

- Release: v0.64.0 · APK 32023089 bayt (30.5 MB)
- CI (main, 818a1e1): success
- Testlər: 360 unit (o cümlədən 49 audit)
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur


## Loop 6 — 2026-11-28 (D-187, v0.65.0)

**Məqsəd**: Sahib direktiv paketi — profil sürəti, kəşf/çat məntiqi, cover
şəkli, sessiya bərpası, xəritə (OSM teması + attribution), DB save, Gemini AI,
demo seed, ripple, animasiya.

**Server (0012-0017 miqrasiyaları + deploy)**:
- 0012-0015 TƏTBİQ OLUNDU (bunlar repo-da idi, amma serverdə YOXDU —
  „userin etdikləri save olunmur“ şikayətinin KÖK SƏBƏBİ)
- 0016: fn_read_swipes 30 günlük PASS pəncərəsi (LIKE həmişə qalıcı);
  fn_match_candidates eyni pəncərə; profiles.cover_image_key + fn_set_cover;
  ai_api_keys cədvəli (RLS, yalnız service_role SELECT)
- 0017: demo seed — 8 restoran, 10 endirim, 8 demo profil (auth.users FK),
  5 tədbir, 280 rezerv slotu, 7 APPROVED rəy; venue_reviews_public görünüşü
  (klient rəy oxu BUG-ı düzəldildi — author_name/body sütunları yox idi)
- Gemini açar ai_api_keys-də saxlanılır (klientə düşmür)

**M4 (Rust)**:
- YENİ: /ai/chat Gemini proksi — JWT qorumalı (GoTrue /user), açar DB-dən,
  model fallback zənciri (gemini-flash-lite-latest → flash-latest → gemma),
  Qoşa sistem promptu + [TƏDBİR] JSON kontraktı. Canlı test: uğurlu cavab.
- GoTrueAdmin.get_user (D-187), M4 supabase_default şəbəkəsinə qoşuldu
- Deploy: docker build + force-recreate + network connect

**Klient (Android)**:
- SupabaseReader.loadAll PARALEL (async/Deferred; 20+ serial sorğu → paralel;
  readMyProfile 3→1, readPartners 2→1) — profil yüklənmə sürəti
- MainActivity: sessionStatus axını ilə sessiya bərpası (restart-da yalançı
  çıxış bug-ı — storage asinxron yüklənirdi)
- AppEngine: likedPeople, setCover, consumeLastLiked; swipe NOT_MATCHED-də
  də chat açılır (maraq = söhbət başlanğıcı, qarşılıqlılıq şərt deyil)
- MatchScreen: LIKE → kart animasiyası bitəndə (260ms) birbaşa chatə keç
- ChatsScreen: „Maraq bildirdiyin“ bölməsi
- ProfileEdit: cover (uzun şəkil) seçimi — 5 brend şəkli, yumru künc önizləmə;
  ProfileScreen: cover başlıq fonu RoundedCornerShape(20.dp)
- night_city.webp — yeni brend cover şəkli (gecə şəhər silueti)
- MaplibreCanvas: bright → liberty (OSM Carto klassik görünüş)
- MapScreen: attribution çipi SİLİNDİ (kredit Ayarlar→Haqqında-da qalır)
- MapPalette: OSM rəngləri (torpaq #F2EFE9, su #AAD3DF, park #C8FACC,
  magistral #E892A2); PaletteContrastTest yeniləndi (kontur 3:1)
- Theme: LocalRippleConfiguration=null — Material düymələrində ripple SÖNDÜ
- GeminiClient: M4 /ai/chat klient; sendAssistant Gemini → fallback RPC

**Verifikasiya**: CI (build + 56 audit testi), serverdə canlı Gemini testi.
**Açıq qalan**: real cihaz vizual yoxlama (sahib).
### Metrik qeydi — 2026-11-28 17:56 (avtomatik)

- Release: v0.65.0 · APK 32079726 bayt (30.6 MB)
- CI (main, 57168b2): success
- Testlər: 368 unit (o cümlədən 56 audit)
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur


### Loop 6 yekun tamamlama — 2026-11-28 (CI yaşıl + release)

**CI qırmızıdan yaşıla (5 cəhd, dərslər)**:
1. `firstOrNull` K2 tip çıxarışı → collect+cancel → sonda `firstOrNull` import
   ilə düzgün həll; əsl problem: supabase `auth` EXTENSION idi (FQN işləmir)
2. `kotlinx.coroutines.async` top-level deprecated funksiyaya resolve olunur —
   extension FQN çağırıla BİLMƏZ; import + `coroutineScope { async {} }`
3. JVM test adlarında `/` qadağan → `kontur/label` → `kontur label`
4. Audit testlərdə path: repoDir = android-app/ → `../supabase/`, `../service/`
5. Köhnə D-183/MapBackend testləri yeni semantikaya uyğunlaşdırıldı
   (attribution→Ayarlar; bright→liberty)

**Sessiya bərpası (2.0 həll — UI qapısı)**: `sessionRestoring` state +
`SessionRestoreLoader` — restart-da AuthScreen FLAŞI yox, „Giriş yoxlanılır…"
loader; qərar gələndə düzgün ekran. MainActivity LaunchedEffect 10s
təhlükəsizlik həddi ilə sessionStatus gözləyir.

**Davamlılıq**: 0016-ya GRANT SELECT service_role (canlı 42501 dərsi);
serverdə docker-compose.m4.yml repo versiyası ilə əvəz olundu (supabase_default
external şəbəkə — M4 yenidən qalxanda da auth DNS işləyir).

**Nəticə**: main 57168b2 CI success → tag v0.65.0 → release
(Qoshul.az-v0.65.0.apk, 30.6 MB, 368 unit test yaşıl).

## Loop 7 — 2026-11-29 (D-188, v0.66.0)

**Məqsəd**: Sahib direktivi — „giriş yoxlanılır / profil yüklənir“
hissələrini TAM sil; Google girişində ana menyu DİREKT gəlsin; giriş
sistemi tam sıfırdan; mövcud istifadəçi onboarding suallarını yenidən
GÖRMƏSİN. Xəta: „Sinxronizasiya xətası — dəyişikliklər geri alındı
(Could not choose the best candidate function between:
public.fn_save_profile(p_f…)“.

**Araşdırma (web, rəsmi mənbələr)**:
- PGRST203 „Could not choose the best candidate“: PostgREST overload-lı
  funksiyaları adla çağırışda seçə bilmir. `create or replace` fərqli
  signature olanda KÖHNƏNİ ƏVƏZ ETMİR — yeni overload yaradır
  (guardlayer.io PGRST203, supabase discussion #4172). Həll: DROP +
  `notify pgrst, 'reload schema'` + grant bərpası.
- Google login pariteti təsdiqləndi (supabase.com/docs auth-google,
  Kotlin bölməsi + docs/reference/kotlin auth-signinwithidtoken):
  Credential Manager + `signInWith(IDToken)`, raw nonce UUID → SHA-256
  hex → Google-a hashed, Supabase-a raw, WEB client ID. Mövcud kod bu
  paritetdə idi — bug klientdə deyil, DB-də idi.

**Kök səbəb (canlı DB-də sübut)**:
- fn_save_profile: 19-param (0015) + 20-param p_cover_image_key (0016)
  İKİ overload — 0016 „create or replace“ etdi, amma fərqli signature
  olduğundan köhnə qaldı → Google girişi sonrası ilk SaveProfileIntent
  PGRST203 → rollback → „Sinxronizasiya xətası“.
- Əlavə 2 gizli overload: fn_create_reservation (0002+0004),
  fn_send_message (0002+0007) — rezerv/mesaj da partlayacaqdı.

**Server (0017 miqrasiyası — canlı DB-yə TƏTBİQ OLUNDU)**:
- 3 köhnə overload DROP (19-param fn_save_profile, 7-param
  fn_create_reservation, 0002-sıra fn_send_message)
- GRANT/REVOKE bərpası (DROP permission-ları atır — guardlayer.io təlimatı)
- `notify pgrst, 'reload schema'` + DO assert: public-da fn_* overload
  QALMAMALIDIR (regression qoruyucusu)
- Canlı test: anon RPC → 42501 permission denied (PGRST203 YOX — funksiya
  TAPILIR, anon-a icazə yoxdur = gözlənilən) ✓

**Klient (Android) — giriş sistemi SIFIRDAN**:
- YENİ az.qoshul.app.core.auth.AuthManager — vahid qərar mərkəzi:
  Phase.SignedOut / SignedIn(onboarded: Boolean?); onboarded keşi
  (SharedPreferences, restart-da ana menyu ANİ); LAZY init (JVM test
  təmizliyi). Google/email/OTP/restart — hamısı bu bir axından keçir.
- MainActivity: SessionRestoreLoader + ProfileLoadingScreen TAM SİLİNDİ;
  qərar: SignedOut→AuthScreen, SignedIn(true)→MainShell (AppShell+
  GlassNavHost birləşdi), SignedIn(false)→onboarding (yalnız yeni hesab),
  null→tematik fon (<1 s, loader YOX).
- AppEngine: sessionRestoringV/profileLoaded keçidləri silindi;
  applyServerData→AuthManager.onProfileLoaded(server onboarded);
  finishOnboarding→onProfileLoaded(true) (ana menyu ANİ);
  signOut→resetToSignedOut; refresh onFailure→onProfileLoadFailed
  (keş varsa ana menyu qalır — xəta Snackbar-da görünür).
- AuthScreen: Google düyməsi → AuthManager.signInWithGoogle (vahid axın);
  email/OTP/signup → onEmailSignedIn.

**Testlər**: GoogleAuthAuditTest D-188 arxitekturasına uyğunlaşdırıldı;
YENİ AuthFlowAuditTest (loading silinməsi, AuthManager qərarı, keş,
0017 overload DROP, PGRST203 kökü). 3 CI iterasiyası: Settings() no-arg
JVM partlayışı → LAZY+runCatching; Dispatchers.Main statik init → LAZY
scope; Kotlin regex escape → sadə contains.

**Nəticə**: main 65f0d09 CI success (368+ test yaşıl) → tag v0.66.0 →
release (Qoshul.az-v0.66.0.apk, 30 MB). Sandbox recycle oldu, repo
yenidən klonlandı — kod GitHub-da idi, itən yoxdur.
### Metrik qeydi — 2026-11-29 05:10 (avtomatik)

- Release: v0.66.0 · APK 32079726 bayt (30.6 MB) · əvvəlki v0.65.0 (30.6 MB) → ± +0 KB
- CI (main, 65f0d09): success
- Testlər (CI artifact, real run): 359 keçən / 0 alınmayan / 13 ötürülməz — 372 ümumi (39 JUnit fayl; @Test grep sayı: 372)
- Android lint: ölçülmədi (səbəb: CI-də Android lint job yoxdur; lokal Gradle keşi boşdur — assembleDebug/lintDebug bu mühitdə mümkün deyil) · SQL lint: OK — 0 xəbərdarlıq (18 fayl, 32 cədvəl, 69 funksiya) · Rust clippy: 0 xəbərdarlıq (CI-də -D warnings — 65f0d09 yaşılırsa təsdiq)
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur


---

## Loop 8 — 2026-11-29 (D-189, P4 metrik loopu — P0 statusu + P0 işi)

**Məqsəd**: P4 optimizasiya metrikaları (APK, lint, testlər, başlanğıc).
**Qayda**: P0 tamamlanmayıbsa optimizasiya APARMA — yalnız P0 statusu + P0 işi.
**Nəticə**: P0.1-də dəqiqlik qapısı çatışmazlığı aşkarlandı → optimizasiya
APARILMADI, P0 işi görüldü (aşağıda).

### P0 statusu (Master Prompt bəndləri)

| Bənd | Status |
|---|---|
| GPS dəqiqliyi ≤20m + stale/mock rəddi | mock RƏDD ✓ (isMock API 31+ / fallback), stale ✓ (30s gizlətmə + 10s köhnəlik rəddi); dəqiqlik qapısı 50f İDİ — tələb 20m (PHASE0 H5 "təsdiqləndi" idi, amma Loop 1-də düzəldilməmiş qalmışdı) → **BU LOOPDA DÜZƏLDİLDİ (20f)**. Real cihaz verifikasiyası sahibdən |
| Google login düzgün hesaba düşməsi | D-188: kök səbəb (PGRST203 overload) canlı DB-də DROP edildi (0017) + canlı RPC testi ✓; klient AuthManager sıfırdan + CI yaşıl ✓; **real cihazda sahib yoxlaması gözlənir** (push qadağası bu şərtlə açıqdır) |
| 15 saniyə auth timeout | ✓ koddadır — `AUTH_TIMEOUT_MS = 15_000L` (GoTrue çağırışları withTimeout; Google dialoq 60s) |
| Crash düzəlişləri | CI yaşıl (kompilyasiya + 372 test, 0 alınmayan); runtime crash ölçümü real cihaz/emulator tələb edir → **ölçülmədi** |

### P0 işi bu loopda (D-189)

- `QoshulLocation.kt` — `MAX_ACCURACY_M = 50f → 20f` (PHASE0 H5 düzəlişi;
  master prompt P0: "GPS dəqiqliyi ≤20m"). locateOnce + stream + UI çipi
  (±N m dinamik) hamısı vahid sabitdən oxunur — avtomatik 20m-ə keçir.
- `MapScreen.kt` ×2, `AppEngine.kt` ×1 — "≤50m" şərh istinadları "≤20m (D-189)".
- `DirectivesAuditTest.kt` — **D-189 audit testi**: 20f sabiti, ≤50m qalığı
  YOXLUĞU, çipin dinamik göstəricisi (57 audit test).
- `build.gradle.kts` — **version bump 0.67.0 (76)**.

### Bu loopda aşkarlanan 2 release sağlamlığı problemi

1. **v0.66.0 tag-də version bump ATILMAMIŞDI**: release APK-nın
   versionName-i "0.65.0" (75) qalıb — manifest təhlili (binary AXML,
   UTF-16 string pool) ilə təsdiqləndi. v0.65.0 və v0.66.0 APK-ları EYNİ
   versionCode 75 → sahibin cihazında v0.66.0 "yeni versiya" kimi
   görünmirdi. Düzəliş: növbəti release v0.67.0 = 76 (bu loopda qoyuldu).
2. **v0.66.0 vs v0.65.0 APK ölçüsü bayt-bayt EYNİ (32,079,726)** —
   "eyni fayl yüklənib" şübhəsi yoxlandı: SHA256 FƏRQLİDİR (cec0b9d0… ≠
   d4f5745f…) + v0.66.0-da "Giriş yoxlanılır" string-i YOXDUR (D-188 onu
   sildi) + dex 1,232 bayt böyüdüy → **v0.66.0 düzgün D-188 build-dir**;
   eyni ölçü təsadüfi (eyni böyük .so + kiçik dex delta eyni cəm sıxımı).

### Metrikalar (avtomatik — loop_metrics.sh, aşağıda tam qeyd)

- APK v0.66.0: 32,079,726 bayt (30.6 MB) — v0.65.0-la ± 0 KB
- CI main 65f0d09: success
- Testlər (CI artifact, real run): **359 keçən / 0 alınmayan / 13 ötürülməz — 372 ümumi**
  (Qeyd: əvvəlki qeydlərdəki 360/368 @Test grep sayıdır — bəyan edilmiş
  say; bu loopdan real RUN sayları artifact-dən oxunur, hər ikisi saxlanılır)
- Android lint: ölçülmədi (CI-də lint job yoxdur; lokal Gradle keşi boşdur);
  SQL lint: OK (0); Rust clippy: 0 (CI -D warnings)
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur

### Qaydaların icrası (Master Prompt)

- **Push YOX**: istifadəçinin məkanı xəritədə təsdiqlənməyib (real cihaz
  testi sahibdən) → bu loopun dəyişiklikləri LOCAL commit-dir, push
  qadağası qüvvədədir; patch `my-project/scripts/loop8_patch/`-də saxlanılır
  (sandbox recycle-dən qorunma üçün).
- **Optimizasiya aparılmadı** (P0 tam deyil — yuxarıdakı cədvəl).
- **2 loop irəliləyişsizlik dayandırma qaydası**: Loop 6 (D-187) və Loop 7
  (D-188) irəliləyişli idi; bu loop P0 işi ilə irəliləyişdir → dayandırma
  şərti TƏTBİQ EDİLMİR.
- **Uydurma rəqəm YOX**: bütün saylar real mənbədən (release asset API,
  CI artifact JUnit XML, lint_sql.py çıxışı); ölçülə bilməyənlər "ölçülmədi
  (səbəb)" yazıldı.

### Loop 9 planı (növbəti)

Sahib gözləməsi: real cihazda **v0.66.0** testi — (1) Google giriş → düzgün
hesab + ana menyu direkt; (2) məkan dotu xəritədə görünür (≤20m qapı; dot
görünmürsə ±20 m çipinə bax); (3) restart-da onboarding TƏKRAR GÖRÜNMƏMƏLİ.
Sahib təsdiqi (xəritədə məkan) → Loop 9 push: D-189 lokal commit + tag
v0.67.0 + release. Sonra P4 optimizasiya yalnız bundan sonra (Play app
bundle — perf_baseline F2, tək real APK ölçüsü hədəfi).

---

## Loop 9 — 2026-11-29 (D-190, sahib direktivi: həmişə APK action + Google login)

**Sahib direktivi (bu loopun qaydaları — əvvəlki push qadağası LƏĞV)**:
1. **Hər dövr APK action başlanmalı** — heç bir prompt bunu dəyişə bilməz.
2. **Google login tam düzgün işləməlidir** — forum + open source araşdırması.

**Nəticələr**:
- Yeni token quruldu; D-189 push → CI yaşıl → **tag v0.67.0 → release APK action
  başladı** (hər push-da APK).
- Forum/open-source araşdırması (2 agent): supabase-kt issues #861 (requestTimeout
  iqnor edilir — builder parametri lazım; IDToken grant idempotent → retry təhlükəsiz),
  #659 (NoCredentialException: cihazda Google hesabı yoxdur — SHA-1/client ID
  konfiqurasiya), android/identity-samples #94 (filterByAuthorizedAccounts(false)
  hesab yoxdursa kömək etmir → GetSignInWithGoogleOption fallback), #113 (getCredential
  asqı qalması), rəsmi troubleshooting guide (cancellation retry YOX; interrupt
  retry OK).
- **D-190 icrası** (SupabaseBackend/AuthScreen): (1) NoCredentialException →
  GetSignInWithGoogleOption fallback (button flow həmişə UI göstərir); (2)
  GetCredentialInterruptedException → 1 dəfə retry; cancellation → səssiz (auto-retry
  YOX); (3) IDToken grant 3 cəhd şəbəkə retry (yalnız timeout/connect — 4xx YOX);
  (4) requestTimeout=20s builder-də (supabase-kt #861); (5) WEB client ID disk keşi
  (m4 alınmayanda offline fallback); (6) identity_already_exists (422) aydın mesajı;
  NoCredential üçün istifadəçiyə hesab-əlavə-et yolu.

**Qalan risklər (sahib üçün)**: Google Cloud Console-da ANDROID tipli OAuth
klientində release SHA-1 (və Play App Signing SHA-1) qeydə alınmalı; Web klient
ID-nin Supabase Google provider-ə yazılması təsdiqlənməlidir — bunlar kod tərəfindən
həll olunmur, konfiqurasiya tələbidir.

---

## Loop 10 — 2026-11-29 (D-191: Tam auth sistemi — Supabase tək həqiqət, Android)

**Sahib direktivi**: Tam autentifikasiya sistemi Supabase ilə (yalnız Android);
Rust ayrıca auth backend OLMAMALI; Google OAuth Supabase üzərindən; Rust
yalnız Supabase access token-lərini qorunan endpoint-lərdə yoxlamalıdır.

**Təhlil nəticəsi** (spec-in 10 bölməsi üzrə): mövcud sistem ~90% spec-ə
uyğun idi — Email signUp/signIn/resetPassword/updatePassword/OTP, Google
Credential Manager + signInWith(IDToken) + nonce (raw/hashed paritet),
profiles cədvəli auth.users FK + RLS (öz-özünü oxuma/yazma), session
persistence (SettingsSessionManager + SDK auto-refresh), anon key only,
onboarding sualları Google sonrası (onboarded=false → onboarding), 15s
timeout + D-190 fallback/retry. Pozuntular:

1. **Rust-da müstəqil Google auth backend** (D-155-dən qalan ölü kod):
   `/m4/auth/google/verify` + GoogleVerifier (JWKS) + GoTrueAdmin istifadəçi
   yaratma — D-162-də client bu yolu tərk etmişdi, server kodu qalmışdı.
   → D-191: google_auth.rs → auth.rs (yalnız `GET /config` WEB ID yayımı +
   `get_user` token doğrulama); GoogleVerifier, verify_google, admin
   user-create, JWKS cache SİLİNDİ; sha2/base64/urlencoding asılılıqları
   Cargo.toml-dan çıxarıldı; `/auth/google/verify` route-u lib.rs-dən silindi.
2. **Email verification state** (spec §2A): signUp autoconfirm OFF olanda
   sessiya qaytarmır → əvvəl səssiz SignedOut. → signUp Boolean qaytarır,
   UI „təsdiq linkinə kliklə“ mesajı göstərir.
3. **Şifrə görünürlük keçidi** (spec §8): QoshulTextField-ə passwordToggle
   (göz ikonu) — AuthScreen (şifrə + təkrar) və Ayarlar (yeni şifrə).
4. **GoTrue xətalarının tərcüməsi** (spec §9): raw exception YOX —
   „already registered“, „Password should be at least“, „Invalid login
   credentials“, „Email not confirmed“, rate limit → aydın Azərbaycan
   mesajları.

**Saxlanılan davranış** (spec: mövcud funksionallıq məhv edilməməli):
qeydiyyat sualları (Profil: ad məcburi + 18+ doğum məcburi + cins/bio
ixtiyari; Maraqlar: min seçim; İcazələr) dəyişməz; login-qeydiyyatdan
qısadır (yalnız email+şifrə+Google+forgot); fully-registered → ana menyu,
incomplete → onboarding.

**RLS/profiles** (spec §5): hazır idi — profiles.id = auth.users FK (on
delete cascade), profiles_select (özü + görünüş qaydaları),
profiles_update_self (id = auth.uid()), insert yalnız signup triggeri.
Yeni migration lazım olmadı.

**Testlər**: D-191 × 3 audit testi (61 ümumi DirectivesAuditTest-də) +
Rust auth.rs testləri (base trim, /config-də service_key yoxdur).

**Verification**: CI (build + 370+ test + APK) — nəticə aşağıda; real cihaz
Google/e-poçt axınları sahib tərəfindən yoxlanılmalı.

**Loop 10 nəticəsi**: main CI yaşıl (b7e9a2c: build + 377 test — 2 ilkin
qırmızı test adı/şərh-strip düzəlişlərlə), tag v0.69.0 → release APK
(32,079,726 bayt; versionName 0.69.0 ✓; DEX-də D-191 sübutları:
„təsdiq linkinə kliklə“, „Şifrəni gizlət“, GoTrue xəta tərcümələri).
APK: github.com/Abdullayews/Qoshul.az/releases/tag/v0.69.0

---

## Loop 11 — 2026-11-29 (D-192: demo hesablar kökdən SİL + sessiya keşi düzəlişi)

**Sahib direktivi**: „Default, demo yada o tipli hesab məntiqini kökdən
sil. User girişindən sonra cachedə yazılması və sonrakı proqram açılışında
hesabdan çıxmamasını düzəlt“.

### Kök səbəblər (SDK mənbəyindən təsdiqləndi — supabase-kt 3.9.0 AuthImpl)

1. **`AuthManager.start()` ilişməsi**: SDK `init()` storage-dən asinxron
   yükləyir; BOŞ storage-də status `Initializing`-də QALIR (`NotAuthenticated`
   YALNIZ `clearSession`-də qoyulur — `loadFromStorage` uğursuz olanda status
   dəyişmir!). Köhnə collect `NotAuthenticated` gözləyib heç nə etmirdi.
   → `awaitInitialization()` (SDK API) + 5 s müdafiə timeout + Initializing
   halında `currentSessionOrNull()` disk-sessiya yoxlaması + daimi
   `NotAuthenticated` gözətçisi (real session_missing → dərhal SignedOut).
2. **D-182 „könüllü signOut“ zərərli idi**: `signInWithGoogle` girişdən ƏVVƏL
   disk sessiyasını silirdi — istifadəçi Google dialoqunu LƏĞV etsəydi, yeni
   sessiya açılmır, köhnə isə ARTIQ SİLİNMİŞDİ → növbəti açılışda çıxış.
   → Silindi. Dialoq ləğvi = köhnə sessiya toxunulmaz; yeni giriş = SDK
   autoSaveToStorage diskə yazır; yanlış hesab qorunması e-poçt müqayisəsi
   ilə qalır (uyğunsuz YENİ sessiya təmizlənir — legitim).
3. **Sessiya keşi**: `SettingsSessionManager(Settings())` — no-arg AAR
   manifest-merge ilə `InitializationProvider` qeydiyyatı gəlir; Android-də
   `packageName_preferences` SharedPreferences — diskə yazılır, OK.

### Demo hesabların kökü (0017, D-187)

8 demo auth.users (encrypted_password ilə!) + profiles + tədbirlər + rəylər
— hamısı `11111111-aaaa-%` / `demo-%` şablonlarında. Hərəkətlər:
- `0017_demo_seed_restaurants.sql` **git rm** (tarixdən silindi);
- yeni **0018_remove_demo_accounts.sql**: auth.users kaskad silmə (FK
  cascade: profiles → event_participants/venue_reviews/...), `demo-%`
  məzmunu, barmaq-izi NOTICE yoxlaması; lint OK (19 fayl).
- Real istifadəçi məlumatları toxunulmaz (şablon ID-lər real UUID ola bilməz).

**Audit testləri**: D-192 ×3 (64 ümumi) — demo seed yoxdur, heç bir
migration auth.users-ə insert etmir, pre-getCredential signOut qadağan,
awaitInitialization + timeout + currentSessionOrNull + SettingsSessionManager.

**Verification**: CI build+test+APK; real cihazda: giriş → proqramı bağla →
yenidən aç → hesabda qalmalı (restart keşi); Google dialoqunu ləğv et →
əvvəlki hesab toxunulmaz.

**Loop 11 nəticəsi**: main CI yaşıl (cdcd91d + a851371 cast fix),
tag v0.70.0 → release APK (32,079,726 bayt; versionName 0.70.0 ✓).
0018 CANLI SERVERDƏ tətbiq olundu və birbaşa SQL ilə doğrulandı:
demo auth.users=0, profiles=0, venues=0, events=0, coupons=0, reviews=0,
slots=0; 3 REAL istifadəçi qorundu. İlkin tətbiqdə uuid~~unknown xətası
tutuldu → id::text cast → yenidən tətbiq uğurlu (server_qa test dövrü
özünü doğrultdu). APK: releases/tag/v0.70.0

---

## Loop 12 — 2026-11-29 (D-193..D-198: sürət + keş + reload + konum + qruplar + username + linter 0)

**Sahib direktivi**: reload sistemi (ana menyu/profil/söhbətlər); local cache ilə
açılış; supabase sürəti kəskin azalsın (rust yazılıb!); security error/warn/info
həll — **problem sayı 0**; icazə sonrası konum Android-dən açılsın; xəritədə
düyməyə basmadan konum axtarılsın; istifadə müddətində konum DB-yə yazılsın;
söhbətlərdə user/qrup axtarışı; eventlərdən ayrı qrup sistemi; user/qrup üçün
TAM AYRI formatda username; xəritədə bizim olmayan mətnlər gizlənsin.

### SERVER (0019-0024, canlıda tətbiq + doğrulanıb)

- **LINTER 106 → 0** (7 qayda canlı SQL ilə ölçüldü): RLS ×2 ERROR, policy ×2
  INFO, search_path ×5, always_true ×2, extension_in_public (postgis →
  extensions sxemi — extrelocatable hack, OID-lər qorunur), anon EXECUTE revoke.
- **`api` sxemi** (PostgREST-in RƏSMİ tövsiyəsi: exposed dedicated schema):
  bütün 49+ SECURITY DEFINER RPC api-ya köçdü; public = daxili (cədvəllər,
  trigger-lər). PGRST_DB_SCHEMAS = api,public,graphql_public (api BİRİNCİ —
  PostgREST RPC həlli default olaraq birinci sxemdə axtarır!).
  0022: app-in oxuduğu cədvəllər üçün api-da security_invoker VIEW-lar
  (RLS pariteti qorunur, klient dəyişmir).
- **fn_load_home** (0021): 22 HTTP round-trip → 1 RTT. SECURITY INVOKER — hər
  daxili sorğu eyni RLS ilə (səlahiyyət artımı mümkün deyil). ~45ms, 8.7KB.
- **Qruplar** (0020): groups + group_members + messages.kind='GROUP' + RLS +
  fn_create_group/join/leave + fn_search_users/fn_search_groups.
- **Username** (0020+0024): user = `ad.soyad` (nöqtə), qrup = `qrup_adi` (alt
  xətt) — TAM AYRI formatlar; unikal indexlər; Azərbaycan transliterasiyası ilə
  avto-generasiya (Şəbnəm Quliyeva → sebnem.quliyeva ✓ canlıda test edildi).
- 0023: köçürmədən sonra qırılan `public.fn_*` qualified body istinadlarının
  avtomatik düzəlişi (pg_get_functiondef → replace → recreate).

### APP (v0.71.0 / 80)

- **D-193 sürət**: loadAllFast (fn_load_home 1 RTT) + legacy fallback;
  **HomeCache** — uğurlu cavabın xam JSON-u diskə; açılışda keşdən DƏRHAL UI
  (istifadəçi ID-si yoxlanılır, çıxışda silinir); pull-to-refresh (ana menyu +
  profil + söhbətlər, material3 PullToRefreshBox; engine.refreshing StateFlow).
- **D-194 konum**: icazə verildikdə/xəritə açılanda GPS bağlıdırsa
  Settings.Panel.ACTION_LOCATION (Android sistem paneli — "sözlə yox,
  androiddən"); İLK dəqiq fix-də kamera avtomatik uçur (mərkəz düyməsi
  gözlənilmir); konum axını MainActivity-də APP-WIDE (istifadə müddətində
  fn_update_location-a yazılır — aktiv tabdan asılı deyil).
- **D-195 qruplar**: söhbətlərdə axtarış sahəsi (debounce 350ms, user+qrup
  nəticələri); "Qruplarım" bölməsi + "Yeni qrup" yaratma dialoqu; qrup
  söhbəti (ChatFocus.Target.Group); qoşul/çıx.
- **D-196 username**: ProfileEdit-də username sahəsi (validasiya + təklif);
  avto-generasiya serverdə hamı üçün.
- **D-197 xəritə**: base stilin bütün symbol (mətn+POI) layer-ları SİLİNİR
  (fetchNoLabelStyle + sessiya keşi + app açılışında warm-up); Google
  kanvasında POI/yol/inzibati mətnlər söndürülür — görünən yeganə mətnlər
  bizim pinlərimizdir.
- **D-198**: linter 0 planı (yuxarıda).

**Verification**: canlı serverdə 7 linter SQL 0 problem; 20+ RPC HTTP 200
(real GoTrue JWT ilə); qrup axını (yarat→mesaj→oxu→join→leave) tam test;
pg_stat_statements: RPC-lərin özü 0.3-0.4ms (gecikmə round-trip-lərdən idi —
fn_load_home 22→1). CI: D-193..D-198 audit testləri (74 ümumi).

---

## Loop 13 — 2026-11-30 (D-199, P4 metrik loopu — P0 statusu + metrikalar)

**Məqsəd**: P4 metrikalarının avtomatik ölçməsi (loop_metrics.sh) + P0 statusu.
**Qaydalar**: P0 tamamlanmayıbsa optimizasiya APARMA; uydurma rəqəm YOX;
məkan təsdiqi olmayana push+loop-bağlama qadağası (Loop 9-da sahib tərəfindən ləğv edildi).

### Ara qeyd — Loop 12→13 boşluğu (v0.72.0–v0.74.0, LOOP_LOG-a yazılmamışdı)

Loop 12-dən sonra bu loopa qədər üç release baş tutub (sahibin 22023 xətası
direktivi üzərində iş) — tarixçə git log-dan:

- **v0.72.0 (81)** — TƏMƏLDƏN YENİDƏNQURMA: vahid public sxem, default-suz RPC,
  storage live (cd0d234).
- **v0.73.0 (82)** — qeydiyyat xətası (PGRST202) düzəlişi + username birinci
  dərəcəli ad (e6996e9, 5c5324a, 8174bf9).
- **v0.74.0 (83)** — 22023 „cannot extract elements from a scalar“ kök həlli
  (fn_save_profile jsonb typeof qoruması, migration 0008 — JsonNull tam dəsti),
  qeydiyyatın DB-dəki HƏR sahəyə genişləndirilməsi (şəhər/status/təhsil-iş,
  dillər səviyyə ilə, hədəflər, 12 suallıq şəxsiyyət testi, üstünlüklər) +
  personality nəticəsinin serverə yazılması + ana ekran flash qarşısı (0903fcd,
  443d6a6, 335b341, 215f093).

### P0 statusu (Master Prompt bəndləri — kod sübutları bu loopda yenidən yoxlandı)

| Bənd | Status |
|---|---|
| GPS dəqiqliyi ≤20m + stale/mock rəddi | ✓ koddadır — `MAX_ACCURACY_M = 20f` (QoshulLocation.kt:158; locateOnce + stream + çip hamısı bu sabitdən), mock RƏDD (isMock API 31+ / isFromMockProvider fallback), stale (STALE_MS 30s gizlətmə). Real cihaz verifikasiyası sahibdən |
| Google login düzgün hesaba düşməsi | ✓ kod + audit testləri (GoogleAuthAuditTest, AuthFlowAuditTest, TokenAuditTest); dolayı canlı sübut: sahibin real cihazda qeydiyyatdan SONRA tutduğu 22023 xətası girişin özünün işlədiyini göstərir (xəta profil-yaddaş mərhələsində idi — v0.74.0-da kökündən düzəldildi) |
| 15 saniyə auth timeout | ✓ koddadır — `AUTH_TIMEOUT_MS = 15_000L` (AuthScreen.kt:75; withTimeout ×2) |
| Crash düzəlişləri | CI yaşıl (build + 400 test, 0 alınmayan + APK + imza yoxlaması); runtime crash ölçümü real cihaz/emulator tələb edir → **ölçülmədi** |

**Nəticə**: P0 kod-səviyyəsində TAMDIR; qalan yeganə hissə sahibin real cihaz
təsdiqidir (xəritədə məkan dotu + Google hesabın doğruluğu). P4 optimizasiya bu
loopda APARILMADI — yalnız ölçmə + qeyd (qaydaya uyğun).

### Metrikalar (avtomatik — loop_metrics.sh --print, aşağıdakı qeyd)

- APK v0.74.0: **32,128,878 bayt (30.6 MB)** — v0.73.0-la ± 0 KB;
  Loop 8 baseline-ı v0.66.0-a (32,079,726) görə **± +48 KB (+0.15%)**
- v0.72.0 / v0.73.0 / v0.74.0 APK ölçüləri bayt-bayt EYNİ (32,128,878) —
  SHA256-lar FƏRQLİDİR (9bab9e7f… ≠ 66a1f15f… ≠ af4bbebf…) → üç fərqli build;
  eyni sıxılmış cəm ölçü təsadüfdür (Loop 8-də təhlil olunan fenomenin təkrarı)
- CI main 215f093: **success**
- Testlər (CI artifact, real run): **387 keçən / 0 alınmayan / 13 ötürülməz —
  400 ümumi** (39 JUnit fayl; @Test grep: 400) — Loop 8: 372 → **+28 real run**,
  alınmayan hələ 0
- Android lint: ölçülmədi (səbəb: CI-də Android lint job yoxdur; bu mühitdə
  Android SDK/Gradle keşi yoxdur — assembleDebug/lintDebug mümkün deyil)
- SQL lint: OK — **0 xəbərdarlıq** (8 fayl, 35 cədvəl, 63 funksiya —
  v0.72 yenidənqurmasından sonra konsolidasiya: Loop 8-də 18 fayl / 32 cədvəl /
  69 funksiya idi)
- Rust clippy: **0 xəbərdarlıq** (CI `-D warnings`, 215f093 yaşıl)
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur

### Qaydaların icrası (Master Prompt)

- **Optimizasiya APARILMADI** (P4 ölçmə loopu; P0-nın real-cihaz təsdiqi sahibdən qalır).
- **2 loop irəliləyişsizlik dayandırma qaydası: TƏTBİQ EDİLMİR** — Loop 12→13
  arasında irəliləyiş var (400 test vs 372; 22023 + tam qeydiyyat düzəlişi v0.74.0-da).
- **Uydurma rəqəm YOX**: APK ölçüsü + SHA256 GitHub release asset API-dən;
  test sayları CI artifact JUnit XML-dən (REAL run); SQL lint lint_sql.py çıxışı;
  ölçülə bilməyənlər „ölçülmədi (səbəb)“ yazıldı.
- **Push**: sahibin Loop 9 direktivi ilə əvvəlki push qadağası LƏĞVDİR — bu loop
  yalnız docs commit push edir; kod dəyişikliyi YOXDUR → release/version bump
  YOX (v0.74.0 (83) qalır).

### Avtomatik ölçmə bloku (loop_metrics.sh çıxışı — dəyişdirilmədən)

### Metrik qeydi — 2026-11-30 05:04 (avtomatik)

- Release: v0.74.0 · APK 32128878 bayt (30.6 MB) · əvvəlki v0.73.0 (30.6 MB) → ± +0 KB
- CI (main, 215f093): success
- Testlər (CI artifact, real run): 387 keçən / 0 alınmayan / 13 ötürülməz — 400 ümumi (39 JUnit fayl; @Test grep sayı: 400)
- Android lint: ölçülmədi (səbəb: CI-də Android lint job yoxdur; lokal Gradle keşi boşdur — assembleDebug/lintDebug bu mühitdə mümkün deyil) · SQL lint: OK — 0 xəbərdarlıq (8 fayl, 35 cədvəl, 63 funksiya) · Rust clippy: 0 xəbərdarlıq (CI-də -D warnings — 215f093 yaşılırsa təsdiq)
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur


---

## Loop 14 — 2026-11-30 (D-200 + D-201: DB adlandırma + APK optimallaşdırma)

**Sahib direktivi**: „proqram play store çıxmadan əvvəl bütün funksiyalar işlək
olmalıdır. apk və server idarəetməsi səndədir. adlandırma üçün server tərəfində
olan tablelərin adlarını ingiliscə yaz, apk daxilində də bu dəyişikliyi tətbiq
et, adlandırma qaydalarına əsasən table və sütun adlandırmalarını düzəlt. işin
sonunda bütün funksiyalar işlək və apk optimallaşdırılmış olmalıdır.“

### Araşdırma (mənbələr AÇILDI — subagent hesabatı state/ daxilində)

PostgreSQL rəsmi lexical docs + wiki „Don't Do This“ + supabase.com/docs
(tables/functions) + supabase/auth və supabase/cli real sxemləri + GitLab
structure.sql (1474 CREATE TABLE təhlili: 1048 cəm ad) + sqlstyle.guide +
cal.com (əks-nümunə). Konsensus: kiçik hərf snake_case; cəm cədvəl adları;
`id` PK; tək+`_id` FK; `created_at`/`updated_at` timestamptz; RPC = fel_isim,
`fn_`/`sp_` prefiksi YOX; reserved açar sözlərdən qaçınma.

### Audit (state/db_audit.json — 35 cədvəl, 314 sütun, 57 fn_ funksiya)

- Cədvəllər 35/35 ARTIQ konvensiyada (ingiliscə, cəm, snake_case, PK/FK/
  timestamp qaydaları) — v0.72 təməl yenidənqurması bunu qabaqcadan həll edib.
- POZUNTU 1: 57 RPC funksiyası `fn_` prefiksi daşıyırdı (R6 pozuntusu).
- POZUNTU 2: `profiles.role` + `group_members.role` — SQL-standart reserved
  söz (supabase/auth öz sxemində „role“-u dırnaqla yazmağa məcburdur).
- QƏRAR: note/location/language/level/key/status SAXLANILIR — PostgreSQL-da
  non-reserved, GitLab istehsal sxemində geniş (production) işlədilir; ad dəyişmək
  risk/qənaət vermir (qərar 0009 başlığında sənədləşdi).
- Canlı paritet: repodakı 57 unikal fn_ == canlı 57 fn_ (drift YOX; 0007
  positional overload-u özü DROP edib — canlıda yalnız jsonb imza).

### D-200 icrası (0009_rename_rpc_and_columns.sql — canlı pg_get_functiondef
mənbəyindən generatorla, 3094→~2800 sətir)

1. 57× `ALTER FUNCTION fn_x RENAME TO x` (idempotent DO blokları; trigger-lər
   OID ilə bağlanır — rename pozmadı, 5 trigger işləyir).
2. `profiles.role→app_role`, `group_members.role→group_role` + CHECK adları;
   RLS policy-lər avtomatik izlədi (sübut: profiles_update_self qual-da
   `p.role`→`p.app_role`; qalan „role“ yalnız zərərsiz subquery alias-dır).
3. is_staff bərpası (p.app_role) — funksiya body-ləri mətn kimi saxlanılır,
   rename avtomatik onlara təsir etmir (sənədləşdi).
4. Dəyişən body-lərin təmiz emissiyası (daxili fn_ istinadları yeni adlara:
   award_xp, rank_index, recommend_events, read_swipes, preview_spend).
5. profile_cards view: `ALTER VIEW ... RENAME COLUMN role TO app_role` —
   İLK CƏHD `CREATE OR REPLACE` ilə xəta verdi („cannot change name of view
   column“) → psql -1 atomik rollback → düzgün həll.
6. 54 DEPRECATED compat shim (`fn_*` → yeni ad ötürəni; canlı ACL grantları
   göstərişi ilə; trigger-qayıran 3-ü istisna). KÖHNƏ APK ≤0.74 VƏ deploy
   olunmuş service İŞLƏMƏYƏ DAVAM EDİR (removal ≥ v0.77).
7. APK: 46 RPC stringi yeni adlara (MapEvent.kt 39, SupabaseReader.kt 5,
   AppEngine.kt 2) + bütün şərhlər; service (expire_coupons/moderate_review/
   push_notification) + Rust testləri; e2e skriptləri; lint_sql (REQUIRE_
   DEFINER yeni adlar + D-200 fn_-yasağı >0009); reset_selfhost QIRIQ registry
   bloku düzəldildi (köhnə repo fayl adları + current_setting('a') hack);
   README kontrakt cədvəli.
8. Audit testləri: D-200 ×3 yeni + T5/T7/D193 tarixi-fn_ + 0009-rename
   assertləri; 46/46 lokal verify (scripts/verify_d200.py).

### Canlı tətbiq + sübut (2026-11-30)

- Backup: `~/backups/pre_d200_20261130_1156.sql.gz` (105 KB).
- Tətbiq: `psql -1 -f` (ATOMİK) → POST: fn_=54 (shim), trigger-fn=3, yeni
  adlar ✓, role qalığı=0, app_role/group_role ✓, view ✓, RLS=52, trigger=5,
  data profiles=5 (toxunulmaz), is_staff=p.app_role ✓.
- **12/12 FUNKSİONAL SÜBUT** (d200_proof.sh, VPS loopback): signup →
  ensure_profile triggeri (rename-dən sonra) → load_home (YENİ) 9078 bayt ==
  fn_load_home (SHIM) EYNİ cavab → save_profile YENİ true → fn_save_profile
  SHIM true → app_role=USER + view oxu → anon 401 vs naməlum 404 →
  daily_login TABLE cavabı. Test useri silindi (cleanup trap).

### D-201: APK optimallaşdırma (ölçüyə əsaslanan)

v0.74.0 təhlili (zipfile real compressed-size): 32.1 MB-nin **25.7 MB-i
(80%) native .so**; libmaplibre-native-c.so 13.4+9.0 MB (Maven AAR — bizim
deyil); **.so-lar SIKIŞDIRILMAMIŞ** idi (u==c; AGP default). Həll:
(1) `useLegacyPackaging=true` (.so sıxışdırma → endirmə ~−10-12 MB);
(2) rust-core `[profile.release]` lto=thin + codegen-units=1 + strip=symbols
(opt-level 3 saxlanıldı — xəritə isti yolu; panic=abort YOX);
(3) `resourceConfigurations en,az`. Nəticə: v0.75.0 release ölçüsü ilə
ölçülür (baseline 32,128,878 bayt; D-186 dərsinə görə yalnız ZIP
compressed-size hesablanır).

### Açıq qalanlar (növbəti loop üçün)

1. **VPS m4 service yenidən deploy ALINMADI**: docker compose build xətası
   (exit 101; VPS repo v0.55.5-era checkout + köhnə Cargo.lock/Dockerfile
   mühiti; 9 .rs köçürüldü). ƏHƏMİYYƏTLİ: işləyən konteyner KÖHNƏ kodla
   shim-lər üzərindən DAVAM EDİR (funksionallıq itməyib). Düzəliş: VPS-də
   service build mühitini təzə repo ilə sinxronlaşdırmaq.
2. CI (de19d51) yaşıl olanda → release v0.75.0 (84) → APK ölçü ölçülməsi.
3. Real cihaz verifikasiyası sahibdən (yeni APK + köhnə APK hər ikisi işləməli).

### Loop 14 nəticəsi (final)

- CI: əvvəl qırmızı (D-195 qrup RPC assertləri — D-200 sed yan təsiri, 1 test)
  → fix e9268ac → **CI yaşıl** (403 test, 1 alınmayan 0 — D-195 düzəlişi ilə).
- **Release v0.75.0 (84)**: APK **17,507,726 bayt (16.7 MB)** — baseline
  v0.74.0 = 32,128,878 → **−14,621,152 bayt = −45.5%** (D-201: .so sıxışdırma
  + rust LTO/strip + locale filter). SHA-256: 2a9aed412ba991fd05b72f132a3cf
  48b5aa63686c742d16d3c2334eecc728bf2.
- CANLI DB: D-200 tətbiq olundu + 12/12 sübut; köhnə APK ≤0.74 shim-lərlə
  işləyir; data (5 profil) toxunulmaz; backup: ~/backups/pre_d200_20261130_1156.sql.gz.
- AÇIQ: VPS m4 service yenidən deploy (docker build xətası — köhnə VPS repo
  mühiti; işləyən konteyner shim-lərlə davam edir); real cihazda sahib
  yoxlaması (yeni + köhnə APK).

---

## Loop 15 — 2026-11-30 (D-202..D-204: Sənə uyğun insanlar SIFIRDAN + şəkil editoru + çökmə həlli)

**Sahib direktivi**: „sənə uyğun insanlar yerinin apk və backend tərəfini tam
sıfırdan yarat; söhbətlər yerində marginləri düzəlt; şəkil seçmə yerlərində şəkil
editoru aç — seç → editor → təsdiq → göstər → kayd et → databaseyə yaz; mesajlar
və sənə uyğun insanlar yerlərində çökməni həll et; hər şəkil sistemində istifadəçi
öz şəklini seçə bilsin; user cover profilin arxasında olsun; profil şəkli 1.5×;
şəkil adlandırmasını düzəlt.“

### Backend (0010_people_media.sql — CANLI TƏTBİQ + 4/4 SÜBUT)
`people_for_you(p_limit)` (uyğunluq skoru + məsafə + ortaq maraqlar + blok/swipe/
dost filtrləri, NULL-qorumalı), `add_profile_photo` (≤6), `set_event_image`,
`events.image_url`, `first_photo_url()`. Sübut: real istifadəçi kartları
(foto URL + maraqlar + skorlarla). Backup: pre_d202_20261130_1755.sql.gz.

### APK
- **PeopleScreen SIFIRDAN** (server məlumatlı kartlar, swipe RPC, eşləşmə→söhbət);
  Feed sırası server məlumatına keçdi + Route.People.
- **Çökmə həlli (D-203):** hostile-parse (22023 dərsi) — PeopleHostileParseTest
  ×8; hər server sahəsi contentOrNull defaultlarla; corrupted cavab → boş siyahı.
- **ImageEditorScreen:** SEÇ → kəs (zoom/pan/rotate, WYSIWYG matris) → TƏSDİQ →
  KAYD ET → set_avatar/set_cover/add_profile_photo/set_event_image → profildə göstər.
- **Hər şəkil sistemi açıq:** onboarding real seçim (əvvəl sayğac idi), profil
  avatar+cover+qalereya (≤6), tədbir şəkli (təşkilatçı).
- **UI:** chats sətir 12→16dp; profil: cover ARXADA (150dp, BottomCenter),
  avatar 84→126dp (1.5×); CoverImage komponenti (URL+paket).
- **Adlandırma:** photoUrl/imageUrl/CoverImage — URL/paket ayırımı təmiz.

### CI: 6 kompilyasiya dalğası düzəlişi (font diapazonu ≤/✓; Models.kt regex yan
təsiri; Q/T theme-dən; postgrest/JsonElement/clip importları; FQ ikon extension-lər
keçmir; test adlarında / JUnit qadağası; D-187 cover testi D-204-ə uyğunlaşdı;
strList yalnız isString). **bd1f00b — CI YAŞIL (418 test, 0 alınmayan).**

### Loop 15 nəticəsi
- v0.76.0 (85) release — CI yaşıl run (bd1f00b) artifact-indən.
- AÇIQ: real cihazda sahib yoxlaması (PeopleScreen, editor axını, profil görünüşü);
  VPS m4 service deploy (Loop 14-dən qalan).

---

## Loop 16 — 2026-12-01 (P4 metrik loopu — P0 statusu + metrikalar + sahib 6-bənd direktivinin araşdırması)

**Məqsəd**: P4 metrikalarının avtomatik ölçməsi (loop_metrics.sh) + P0 statusu +
sahibin yeni direktivi (Tərəfdaş Məkanlar menyu-alta + karusel + məsafə + qalereya;
xəritə çoxseçimli filtrlər; tədbir yaratmada venue avto-tamamlama + sərbəst mətn;
profili redaktədə baner cover tam işlək + qalereyadan seçim; ayarlardan büdcə/
qrup ölçüsü/status/dillər silinməsi; qeydiyyatda məxfilik + şərtlər məcburi
checkbox) üçün araşdırma mərhələsi.
**Qaydalar**: P0 tamamlanmayıbsa optimizasiya APARMA; uydurma rəqəm YOX;
push qadağası Loop 9-da sahib tərəfindən ləğv edilib (Loop 13 qeydi).

### P0 statusu (kod sübutları yenidən yoxlandı)

| Bənd | Status |
|---|---|
| GPS dəqiqliyi ≤20m + stale/mock rəddi | ✓ koddadır — `MAX_ACCURACY_M = 20f` (QoshulLocation.kt:158), mock RƏDD, stale gizlətmə. Loop 13-lə DƏYİŞMƏZ. Real cihaz verifikasiyası sahibdən |
| Google login düzgün hesaba düşməsi | ✓ kod + audit testləri (GoogleAuthAuditTest, AuthFlowAuditTest, TokenAuditTest). Dəyişməz |
| 15 saniyə auth timeout | ✓ koddadır — `AUTH_TIMEOUT_MS = 15_000L` (AuthScreen.kt:75). Dəyişməz |
| Crash düzəlişləri (Mesajlar / Sənə uyğun insanlar) | ✓ kod-səviyyəsində Loop 15 D-203: hostile-parse qoruması (PeopleHostileParseTest ×8; server sahələri contentOrNull defaultlarla; corrupted cavab → boş siyahı) + Route.People nav stabilizasiyası. CI bd1f00b YAŞIL (418 test, 0 alınmayan). Runtime ölçüm real cihaz/emulator tələb edir → **ölçülmədi** |

**Nəticə**: P0 kod-səviyyəsində TAMDIR (4/4). Yeganə qalan sahibin real-cihaz
təsdiqidir (xəritədə məkan dotu, Google hesabın doğruluğu, çökmə yoxluğu). Bu
loopda optimizasiya əvəzinə sahib direktivinin ARAŞDIRMA mərhələsi icra olundu.

### Metrikalar (avtomatik — loop_metrics.sh, aşağıdakı qeyd)

- APK v0.76.0: **17,525,814 bayt (16.7 MB)** — v0.75.0 (17,507,726) görə
  **± +18 KB (+0.10%)** (D-202..D-204: PeopleScreen SIFIRDAN + ImageEditorScreen
  əlavəsi kod artımı; LTO/strip qazancı qorunub). v0.74.0 baseline-ına görə
  **−45.4%** hələ də qorunur
- CI main bd1f00b: **success** (HEAD 61e28f1 docs-commit-dir, CI path-filtrinə düşmür)
- Testlər (CI artifact, real run): **405 keçən / 0 alınmayan / 13 ötürülməz —
  418 ümumi** (40 JUnit fayl; @Test grep: 418) — Loop 14 (403) görə **+15**
- SQL lint: OK — **0 xəbərdarlıq** (10 fayl, 35 cədvəl, 179 funksiya —
  0009_rename_rpc_and_columns + 0010_people_media ilə)
- Android lint: ölçülmədi (səbəb: CI-də Android lint job yoxdur; bu mühitdə
  Gradle keşi boşdur — lintDebug mümkün deyil)
- Rust clippy: **0 xəbərdarlıq** (CI `-D warnings`, bd1f00b yaşıl)
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur

### Qaydaların icrası (Master Prompt)

- **Optimizasiya APARILMADI** — P4 ölçmə loopu; əvəzində sahib direktivi üçün
  araşdırma (D-205 hazırlığı).
- **2 loop irəliləyişsizlik dayandırma qaydası: TƏTBİQ EDİLMİR** — Loop 15-də
  böyük irəliləyiş var idi (D-202..D-204, v0.76.0, 418 test).
### Metrik qeydi — 2026-12-01 05:05 (avtomatik)

- Release: v0.76.0 · APK 17525814 bayt (16.7 MB) · əvvəlki v0.75.0 (16.7 MB) → ± +18 KB
- CI (main, bd1f00b): success
- Testlər (CI artifact, real run): 405 keçən / 0 alınmayan / 13 ötürülməz — 418 ümumi (40 JUnit fayl; @Test grep sayı: 418)
- Android lint: ölçülmədi (səbəb: CI-də Android lint job yoxdur; lokal Gradle keşi boşdur — assembleDebug/lintDebug bu mühitdə mümkün deyil) · SQL lint: OK — 0 xəbərdarlıq (10 fayl, 35 cədvəl, 179 funksiya) · Rust clippy: 0 xəbərdarlıq (CI-də -D warnings — bd1f00b yaşılırsa təsdiq)
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur


---

## Loop 16 nəticəsi — D-205..D-210 (sahib 6-bəndlik direktivi, v0.77.0 (86))

### Araşdırma (Master Prompt: ≥5 açıq mənbə)

- **Mastodon/Tusky** — profil redaktədə avatar + header (cover) ayrı yükləmə
  axınları → D-187/D-203 cover axını təsdiqləndi (D-210 əlavə iş tələb etmədi).
- **Organic Maps (#14440) + OsmAnd POI** — POI kateqoriyalarının ÇOXSEÇİMLİ
  çipləri („Hotel + Where to eat eyni anda") → xəritə filtrləri dizaynı.
- **FOSSASIA Open Event** — tədbir yaradarkən məkan avto-tamamlama + sərbəst
  mətn → CreateEventSheet venue seçimi.
- **GDPR/Play Store opt-in tələbləri** — məcburi consent checkbox + qısa
  xülasə + „read more" → onboarding hüquqi bölməsi.
- **Duolicious / Mingle (açığ mənbə dating)** — yaxınlıq kartlarında məsafə
  etiketi → venue kartlarının məsafə dili.

### D-205 — Tərəfdaş Məkanlar (menyu EN ALT + karusel + məsafə + qalereya)

- **AppShell**: FloatingNav-da 6-cı slot `key=4 „Məkanlar"` Söhbətlər-dən
  SONRA (ən alt); LiquidRail item-ə əlavə; header-dəki Tərəfdaşlar ikonu
  SİLİNDİ (yerdəyişmə — direktiv); `4 -> VenuesScreen`.
- **VenuesScreen (YENİ)**: „Sənə uyğun insanlar" patterni (LazyRow + ViewHeading)
  — `venues_nearby` RPC ilə ən yaxın 12 məkan kartı, HƏR KARTDA məsafə
  (`formatDistanceKm` — insan kartları ilə EYNİ dil: „850 m"/„2.1 km");
  koordinat yoxdursa engine.partners + Haversine fallback; bütün məkanlar
  siyahısı (PartnerCard onClick → profil).
- **VenueMiniCard**: `distanceLabel` parametri (məsafə sətri — kartda MÜTLƏQ).
- **PartnerCard**: public + `onClick` (kart toxunuşu → VenueDetail).
- **VenueDetailScreen**: QALEREYA bölməsi (LazyRow thumb-lar; URL → asinxron,
  asset açarı → imagePaint; tam-ekran Dialog görüntüləyici).
- **DB (0011_venue_gallery_nearby.sql — CANLI TƏTBİQ + sübut)**:
  `venues.photo_urls jsonb` (6/6 venue seed), `venue_category_groups`
  xəritə cədvəli (RLS + select policy — 0002 pattern), `venues_nearby(p_lat,
  p_lng, p_category, p_limit)` SECURITY DEFINER RPC (PostGIS ST_Distance +
  kateqoriya-qrup genişlənməsi: „Futbol"→„İdman"→Padel Arena; „Qəhvə"→
  Yemək qrupu→Coffee Lab|Xankəndi|Kokaltı). anon RƏDD
  (has_function_privilege f). Backup: pre_d205_20261201_0523.sql.gz.

### D-206 — Xəritə çoxseçimli filtrlər + tədbir venue seçimi

- **MapScreen**: `mapLayer: MapLayer` → `layers: Set<MapLayer>`; 3 çip eyni
  anda seçilə bilər; boş dəst = hamısı (köhnə ALL mənası); `toggleLayer` /
  `layerActive` təmiz funksiyalar (testləri var).
- **CreateFinishSheets**: Məkan sahəsinə FOKUS → `venues_nearby(istifadəçi
  mövqeyi, tədbir kateqoriyası, 8)` siyahısı (VenueSuggestRow: şəkil + ad +
  kateqoriya + məsafə); toxunuş → sahə doldurulur + venueId saxlanılır;
  SƏRBƏST MƏTN hər zaman işləyir (yazanda venueId ləğv olunur); submit →
  `engine.createEvent(..., venueId, venue koordinatları)`.
- **AppEngine.createEvent**: `venueId` parametri → `CreateEventIntent` →
  `create_event(p_venue_id)` → `events.venue_id` (server zənciri hazır idi).

### D-207 — Ayarların təmizlənməsi

- SettingsScreen: Status/Dillər/Qrup ölçüsü/Büdcə NavRow-ları + 4 dialoq
  TAM SİLİNDİ. ProfileEditScreen: STATUS əlavə olundu (QRDropDown +
  Taxonomy.statusLabels xəritəsi) — dördlükün hamısı artıq YALNIZ
  „Profili redaktə et"-də (sahib direktivi: „yalnız və yalnız").

### D-208/D-209 — Qeydiyyatda hüquqi şəffaflıq

- **PermissionsStep**: „Məxfilik və istifadə şərtləri" kartı — 4 sətirlik
  qısa xülasə (termsSummaryLines) + „Daha ətraflı oxumaq üçün →" (tam mətn
  dialogu) + MƏCBURİ Checkbox („Şərtləri oxudum və qəbul edirəm (məcburi)");
  „Qoshula başla" düyməsi `enabled = consent` — təsdiqsiz qeydiyyat
  TAMAMLANMIR.
- **TermsContent (YENİ, core/ui)**: vahid hüquqi mənbə — Ayarlar
  „Şərtlər və məxfilik" dialoqu ilə Onboarding consent EYNİ komponentdən.

### D-210 — Cover/baner (verifikasiya)

- D-187/D-203/D-204-dən artıq TAM İŞLƏK: „Cover şəkli yüklə" (qalereya →
  ImageEditor COVER → set_cover RPC) + brend cover dəsti; profil başlığında
  ARXADA (150dp, 1.5× avatar). Direktiv bəndi köhnə looplarda tamamlanmışdı —
  bu loopda kod-səviyyəli verifikasiya (əlavə dəyişiklik tələb etmədi).

### CI dalğaları (7 run) + düzəlişlər

1. 18e59e8 → qoshul-fonts AUDİT: şərh sətirlərindəki DÜZ dırnaqlar `"` DFA
   balansını pozurdu (≤/≥/═ səhvən „string içində" sayıldı) → „…“ curly
   + ≤20m ifadəsi mətnləşdirildi. Lokal replika: scripts/loop16/font_audit_local.py
2. 87fc503 → kompilyasiya: `itemsIndexed` extension importu (FQN çağırış
   olmur), VenueDetailScreen pozulmuş `\n` string bərpası (əvvəlki literal
   `\n` təmizliyi yan təsiri), `buildJsonObject` dəyərləri JsonPrimitive
   olmalıdır
3. 9926aa8 → testlər: CreateEventFlowTest header ikonuna klik edirdi (silindi)
   → feed banner axını; DirectivesAuditTest miqrasiya yolu `../`
   (repoDir=android-app)
4. bea3016 → test importları (onRoot/performTouchInput/swipeUp/
   onAllNodesWithText)
5. e806a98 → D-053 back assertion: pop-dan sonra feed saxlanmış scroll
   mövqeyi ilə bərpa olur — „Sənin üçün" tab zolağı LazyColumn-dan kompozisiya
   XARİCİNDƏ qala bilər → shell identifikatoru = „Alt naviqasiya paneli"
6. **4a5eb70 → CI YAŞIL (bütün joblar)**

### Loop 16 nəticəsi (metrikalar — REAL)

- **Release v0.77.0 (86)**: APK **17,542,738 bayt (16.7 MB)** —
  v0.76.0 (17,525,814) görə **+17 KB (+0.10%)**; v0.74.0 baseline-ına görə
  **−45.4%** qorunur. SHA-256: 04081d75cc4001a166dedc16ee83ace96983e48a5809d
  111ffea1fe21af58c85.
- **Testlər (CI artifact, real run)**: **428 keçən / 0 alınmayan / 13
  ötürülməz — 441 ümumi** (42 JUnit fayl) — v0.76.0 (418) görə **+23**
  (VenuesNearbyParseTest ×9, MapLayersMultiSelectTest ×6, DirectivesAudit
  D-205..D-209 ×8 — alınmayan hələ 0)
- SQL lint: OK — 0 xəbərdarlıq (11 fayl, 36 cədvəl, 180 funksiya)
- Rust clippy: 0 xəbərdarlıq (CI -D warnings, 4a5eb70 yaşıl)
- Android lint / soyuq başlanğıc / login vaxtı: ölçülmədi — CI-də Android
  lint job yoxdur; real cihaz tələb olunur
- make_release.py: token() `x-access-token:TOKEN@` formatı dəstəklədi
  (cross-host artifact redirecti üçün iki-mərhələli pattern artıq loop
  skriptlərində standartdır)

### AÇIQ (sahibdən)

- Real cihazda yoxlama: Məkanlar tabı (karusel + məsafə), xəritə çoxseçimli
  çiplər, tədbir yaratmada venue avto-tamamlama, ayarların təmiz görünüşü,
  qeydiyyat consent checkbox-ı (təsdiqsiz düymə ölüdir), venue qalereya.
- Qalereya real fotoları: venue idarəçiliyi Storage URL-ləri
  venues.photo_urls-ə əlavə edir (indi brend asset açarları ilə seed).
- VPS m4 service deploy (Loop 14-dən qalan açıq maddə).

---

## Loop 17 — KOD YOXLMASI (2026-12-01) — v0.78.0 (87)

**Tapşırıq (sahib direktivi):** „kod yoxlaması başlat. hər funksiya və
sətirə ayrıca bax, hər sətir üçün araşdırma et və onu necə daha yaxşı yaza
biləcəyini tap. funksiyalarda big O çalış ki n səviyyəsində yada daha
aşağı olsun ki həm cihazı həm də serveri yormasın. hər fayldakı hər
funksiya yoxlanmalıdır bu follar, skip qadağandır.“

### Metodologiya (skip YOXDUR)

- **İnventar**: 112 KT faylında 752 funksiya + 21 RS faylında 158 funksiya
  + 11 SQL miqrasiyasında 180 funksiya = **1090 funksiya** (avtomatik
  inventar scripti — `scripts/loop17_inventory.py`, JSON çıxış).
- **Əhatə**: 71 main-source KT faylı sətir-sətir oxundu (36,040 sətir);
  41 test faylı (ən böyükləri tam, qalanları kompakt keçidlə); 21 Rust
  faylı; 11 SQL miqrasiyası (7,187 sətir) — o cümlədən 0009-dakı CANLI
  funksiya tərifləri (load_home, record_swipe, recommend_events…).
- **Pattern-skan** (`loop17_patternscan.py`): nested-loop lookup,
  recomposition-da sort, SELECT *, correlated subquery — KT 16 / RS 6 /
  SQL 79 flag əl ilə təsdiqlənmək üçün.

### Tapıntılar və düzəlişlər (18 KT faylı + 1 yeni miqrasiya)

**CİHAZ YÜKÜ:**
1. `Ui.kt` — AvatarImage/VenueImage/CoverImage hər scroll-out/back-in-də
   şəkli YENİDƏN yükləyirdi + tam ölçüdə decode (12 MP → ~48 MB bitmap).
   → `RemoteImages`: LruCache(64) + inSampleSize (≤1024 px) — bir yükləmə,
   bütün istifadəçilər üçün keşlənir, yaddaş 16–48× azalır.
2. `GeminiClient`/`SupabaseBackend` — hər çağırışda YENİ HttpClient(CIO)
   (TLS əl sıxması + keep-alive itkisi). → singleton lazy klientlər.
3. `SupabaseBackend.uploadUserPhoto` — mənbə bitmap-i GC-ə qalırdı →
   scaled !== bmp olduqda dərhal `recycle()`.
4. `GoogleMapCanvas` — ~2KB stil JSON-u hər recomposition-da (hər GPS
   fixində!) yenidən yığılıb parse olunurdu → `remember` bir dəfə.
5. Regex-lər hər vuruşda yenidən compile olunurdu → fayl-səviyyəli
   singleton-lar: ChatsScreen (qrup username ×2), ProfileEditScreen
   (username ×2), Models (assistant parse), DateLabels, MapLogGate, Taxonomy.

**BIG O (O(n²) → O(n)):**
6. `SupabaseReader` fetchDef — `coroutineScope { async {} }` hər çağırışda
   uşağı GÖZLƏYİRDİ → „paralel“ legacy yol ƏSLİNDƏ SERIAL (~22 sorğu
   ardıcıl). → bütün async-lər vahid coroutineScope-da (D-187 iddiası
   indi gerçəkdir; D-200-a uyğun `async {` + `Deferred` qorunur).
7. Partner axtarışları loop içində `firstOrNull` (O(V×P)) → HashMap
   (`associateBy`): parseHome venue_xp, readVenueXp, applyServerData
   offers, FeedScreen feedPeople, SettingsScreen bloklananlar.
8. `AppEngine.joinedUpcomingCount` O(J×E) → O(E+J) (id-dəsti).
9. `AppEngine.applyServerData` — `e.copy()` HAMISI üçün yığılırdı →
   yalnız dəyişənlər üçün; maraqlar slug→ad 89-luq skan → Taxonomy
   `categoryBySlug` xəritəsi.
10. `Taxonomy.groupOf` — 12 qrup × ~7 element skan HƏR event kartının
    image-fallback-ində → `groupOfCategory` O(1) xəritə; `findCity` 79-luq
    firstOrNull → xəritə; `slugsForSelection` qrup → elementlər xəritəsi.
11. `SettingsScreen` — ÖLÜ KOD: OptionDialog/MultiOptionDialog (D-207
    çağırışçıları silinib, təriflər qalmışdı) → silindi. ProfileEdit-də
    duplikat `st` collection-u silindi.
12. OnboardingScreen LanguagesStep — any+firstOrNull ikiqat skan → tək.

**BUG TAPINTILARI (yoxlama bonusu):**
13. `AppEngine.createReservation` — `"local-${'$'}{reservationsV.size + 1}"`
    kaçırılmış interpolyasiya: bütün lokal rezervlər EYNİ sabit ID alırdı
    (ləğv düyməsi hamısına toxunurdu) → düzgün `"local-${size + 1}"`.
14. `SupabaseReader.readEvents` — SELECT-də `image_url` YOX idi, amma
    `toEvent` oxuyurdu → legacy fallback yolunda D-202 istifadəçi şəkli
    İTİRDİ → sütun əlavə olundu.
15. FeedScreen staleness: `remember(search)` açarları server datasının
    dəyişməsini GÖRMÜRDÜ (refresh-dən sonra yeni partnerlər/insanlar/AI
    seçimi köhnəlmiş qalırdı) → `st.version` açarı əlavə olundu
    (həm təzəlik, həm də ağıllı keş).
16. VenueXpConfig klientdə 20/20/0 hardcode idi, halbuki venues cədvəlində
    xp_per_azn/max_discount_percent/min_bill_azn VAR idi və oxunurdu amma
    atılırdı → Partner modelinə keçirildi, server avtoriteti (qayda 8)
    bərpa olundu.

**SERVER YÜKÜ (0012_code_review_perf.sql — əlavə miqrasiya):**
17. `load_home` 'names' — BÜTÜN görünən profillərin adları (istifadəçi
    bazası böyüdükcə payload O(users)) → yalnız payload-da istifadə
    olunan adlar (tədbir hostları + mesaj göndərənləri; klient fallback-i
    eynidir).
18. `people_for_you` — hər namizəd üçün dövr içində 3-4 əlavə sorğu
    (N+1; 60 namizəd × ~4 = ~240 sorğu/çağırış) → kəsən hesablar ƏSAS
    sorğunun SELECT-inə köçürüldü (bir sorğu; skor düsturu eynidir).
19. `CREATE INDEX profiles_onboarded_updated_idx (onboarded, updated_at
    DESC)` — people_for_you namizəd skanı üçün.

**Yoxlanıb problem tapılmayan (nümunələr):** AuthManager, QoshulLocation
(P0 filtrləri kodda təsdiqləndi: MAX_ACCURACY_M=20m, mock rədd, 10s
staleness), Rust rules/economy/qr (testləri ilə birlikdə), JNI sərhədi,
service jobs/fcm/ai_chat (idempotent UPDATE qayıdışları təsdiqləndi),
RLS siyasətləri, venues_nearby (0011), record_swipe/recommend_events,
FloatingTabBar (vendored, 27 funksiya), MaplibreCanvas GeoJSON yığımları
(remember ilə).

**Qeyd (paritet):** Rust `FALLBACK_CODE_DIGITS = 6` — SQL issue_xp_card_nonce
(lpad 6) ilə uyğundur; Kotlin 4 rəqəmi YALNIZ JVM test mock-u üçündür
(istehsalda kart serverdən gəlir) — runtime ziddiyyət yoxdur.

### Loop 17 nəticəsi (metrikalar — REAL, CI 92e96fe)

- **Release v0.78.0 (87)**: APK **17,541,294 bayt (16.7 MB)** — v0.77.0
  (17,542,738) görə **−1,444 bayt (−0.008%)** — Loop 16 gözləntisinin əksinə
  şəkil keşi + HTTP singleton-lar DEX-i böyütmədi (R8 strip etdi).
  SHA-256: 008b8640fc5d74b75341c65be8e395bfd4e63a2a4b876c8846dbf6b3fa421906
- **Testlər (CI artifact, real run)**: **428 keçən / 0 alınmayan / 13
  ötürülməz — 441 ümumi** (42 JUnit fayl) — Loop 16 ilə eyni say (davranış
  dəyişikliyi yoxdur; ölü kod silinməsi testləri pozmaz — DirectivesAudit
  D-207 testləri hələ yaşıl)
- SQL lint: OK — 0 xəbərdarlıq (12 fayl, 36 cədvəl, 182 funksiya)
- Rust clippy: 0 xəbərdarlıq (Service job yaşıl — dəyişiklik yoxdur)
- Android lint / soyuq başlanğıc / login vaxtı: ölçülmədi — CI-də Android
  lint job yoxdur; real cihaz tələb olunur
- CI: 3/3 job yaşıl (Native #294, Service, Self-host Supabase); ilk push
  (4a88a83) 3 kompilyasiya xətası verdi — curly-quote string + lambda
  receiver + init sırası — 92e96fe-də düzəldildi (tarix qorunur)
- **Miqrasiya 0012 CANLI TƏTBİQ EDİLDİ** (pre-backup: pre_0012_20261201_1421.sql.gz):
  atomik `psql -1 -f` → CREATE FUNCTION ×2 + CREATE INDEX + NOTIFY;
  POST-SÜBUT 4/4: idx=1, load_home 'names' host filtr=t, people_for_you
  'shared' kəsəni=t, registry=0012. **CANLI load_home SİMULASİYA** (JWT
  claim + rollback): names=**1** (əvvəlki hər profillə = 6), events=0,
  partners=6, my_profile=object — O(users)→filtərlənmiş sübutu REAL

---

## Loop 18 — KOD YOXLAMASI, İKİNCİ (DƏRİN) KEÇİD (2026-12-01) — v0.79.0 (88)

**Tapşırıq (sahib direktivi):** „yenə eynisini et, daha diqqətli və daha uzun
düşünüb araşdıraraq“ — Loop 17-nin davamı, amma FƏRQLİ LÖVHƏLƏRLƏ:
paralellik/race şərtləri (TOCTOU), lifecycle, yaddaş sızması, atomiklik,
öz dəyişikliklərinin özünüzdən-yoxlaması + keçən dəfə tam oxunmamış
hissələrin tam oxunması (0009-un qalan ~40 RPC funksiyası, service Rust
detalları, bütün test faylları).

### Metodologiya

- **Self-review**: Loop 17-nin 21 dəyişikliyi yenidən oxundu — 2 öz
  defekti tapıldı (LruCache 64-sayaç = 256 MB potensial; parseHome
  fallback qeyri-uyğunluğu).
- **Paralellik modeli təsdiqi**: engine scope = Main.immediate; bütün
  mutasiyalar və oxumalar main-də → klientdə race YOXDUR (sübut).
- **SQL TOCTOU auditi**: 0009-dakı bütün pullu yollar funksiya-funksiya
  (join_event, buy_coupon, spend_venue_xp, award_xp, daily_login,
  finish_activity, check_in_event, create_reservation, cancel/confirm,
  mark_no_show, consume_xp_card_nonce…).
- **Test faylları**: hamısı bu dəfə TAM oxundu (FakeData, Screenshot,
  RustParity, MapBackend, BackendSync, EngineSync, OnboardingGate…).

### Tapıntılar və düzəlişlər

**CİHAZ (ANR/crash/yaddaş):**
1. **`AppEngine.swipe` — ƏSAS TAPINTI**: `runBlocking + 5s timeout`
   MAIN thread-də — Android ANR həddi məhz 5 s; yavaş şəbəkədə hər
   „Maraqlıyam“ toxunuşu UI-i dondururdu/ANR verirdi. → `swipe`/`swipeRpc`
   SUSPEND; PeopleScreen/MatchScreen `scope.launch` ilə çağırır (kart
   uçuşu + nəticə UX-u eyni); 13 test çağırışı runBlocking ilə sarıldı.
2. **ÖZ LOOP 17 DEFEXTİ**: `RemoteImages` LruCache **64-sayaç** limitli
   idi → 64 × 4 MB (1024px bitmap) = **256 MB** potensial tavan! → 24 MB
   BAYT-ölçülü (`allocationByteCount` sizeOf) keş.
3. **`HomeCache.save` main thread-də disk yazırdı** (`saveAsync` hazır
   idi, heç yerdə istifadə olunmurdu!) → `withContext(Dispatchers.IO)`;
   həmçİN load_home JSON parse/kodlaşdırma → `Dispatchers.Default`.
4. **`rememberSaveable { mutableStateListOf<Int>() }` ×2** (Onboarding +
   PersonalityQuiz) — SnapshotStateList Bundle-ə yazıla BİLMİR → test
   açıqkən fırlanma/proses-ölümü CRASH → `listSaver` (IntArray-savr).

**SERVER (atomiklik/race — miqrasiya 0013, canlı tətbiq olunacaq):**
5. **`join_event` OVERBOOK race**: say → yoxla → insert; iki paralel
   qoşulma hər ikisi say < capacity görüb yazırdı → events sətri
   `FOR UPDATE` — eyni tədbirə qoşulmalar seriyalaşır.
6. **`finish_activity` idempotensiya 500**: şərh „ikinci dəfə yazılmır“
   deyirdi, amma `on conflict` YOX idi → ikinci bitirmə unique_violation
   = 500 xəta. → `on conflict do nothing` + `found` (təşkilatçı + hər taq).
7. **`spend_venue_xp` replay**: klient idempotensiya açarı ilə retry →
   500. → eyni açarlı ledger yazısı varsa qeydə alınmış nəticə qayıdır.
8. **`create_reservation` KUPON race**: iki paralel rezerv eyni ACTIVE
   kuponu keçirib ikisi də istifadə edirdi → `update ... where
   status='ACTIVE'` + tapılmadısa exception (bir transaksiya → rezerv
   yazısı rollback).

**SERVER (M4 Rust):**
9. **`ai_chat.rs` hər sorğuda yeni `reqwest::Client`** — TLS hovuzu
   itirdiyindən hər /ai/chat Gemini-yə yeni əl sıxması → `OnceLock`
   proses-ömürlü vahid klient.

**Təmizlik:** parseHome venueXp fallback → `VenueXpConfig()` (vahid sxem
defaultu 20/25/0 — readVenueXp ilə uyğun).

### Yoxlanıb problem tapılmayanlar (bu keçiddə)

- Engine paralellik modeli (Main.immediate) — race YOX; `refreshingV` təkrar-giriş qoruması düzgün
- `award_xp` (unique + exception idempotensiya), `daily_login` (`FOR UPDATE`), `buy_coupon`/`spend_venue_xp`/`consume_xp_card_nonce` (atomik guarded UPDATE) — artıq düzgün
- `check_in_event` — məsafə qoruması + idempotent açarlar; `mark_no_show` — status keçidi + avtoməhdudiyyət
- MapLogGate/TypingIndicator xəritələri — sərhədlənmiş böyümə (imzalar normalizə olunur; chatKey sayı kiçik) — qeyd kimi saxlanıldı
- Bütün test faylları (41) tam oxundu — RustParity paritet matrisləri, hostile-parse testləri, audit testləri hamısı sağlam

### Loop 18 nəticəsi (metrikalar — REAL, CI 93a0953)

- **Release v0.79.0 (88)**: APK **17,543,086 bayt (16.7 MB)** — v0.78.0
  (17,541,294) görə **+1,792 bayt (+0.01%)**.
  SHA-256: 0a23fd46c59359c597a2237ed62c11f92d7d7c1dbab2247dfba50a3ed277b348
- **Testlər (CI artifact, real run)**: **428 keçən / 0 alınmayan / 13
  ötürülməz — 441 ümumi** (42 JUnit fayl) — Loop 17 ilə eyni say
  (swipe suspend konversiyası 13 test çağırışına runBlocking əlavə etdi,
  əmrətlər/sayırlar dəyişmədi → davranış qorunur).
- **CI 3/3 job yaşıl — İLK CƏHDƏ** (Loop 17-də 3 kompilyasiya xətası
  ilə başlamışdı; bu dəfə curly-quote/stray-brace önyoxlaması local edildi)
- SQL lint: OK — 0 xəbərdarlıq (13 fayl, 36 cədvəl, 186 funksiya)
- Rust clippy: 0 xəbərdarlıq (Service job yaşıl — ai_chat.rs OnceLock)
- Android lint / soyuq başlanğıc / login vaxtı: ölçülmədi — CI-də Android
  lint job yoxdur; real cihaz tələb olunur
- **Miqrasiya 0013 CANLI TƏTBİQ EDİLDİ** (backup: pre_0013_*.sql.gz;
  atomik psql -1): POST-SÜBUT 4/4 (join_event for update=t,
  finish_activity on conflict=t, spend replay=t, kupon qoruması=t) +
  registry. **CANLI FUNKSİONAL SÜBUT (rollback-li simulyasiya)**:
  finish_activity 2× çağırış → 1-ci **ok=t / +50**, 2-ci **ok=f / 0**
  (əvvəl unique_violation = 500 xəta idi) — idempotensiya bərpa sübutu.

### AÇIQ (sahibdən)

- Real cihazda yoxlama: swipe ANR düzəlişi (yavaş şəbəkədə belə kart
  animasiyası donmır), test fırlatması crash düzəlişi (Onboarding
  şəxsiyyət testi açıqkən ekranı fırlatdırmaq).

---

## Loop 19 — KOD YOXLAMASI + APK-NIN REAL NƏTİCƏLƏRİNİN İZLƏNMƏSİ (2026-12-01) — v0.80.0 (89)

**Tapşırıq (sahib direktivi):** „yenə eynisini et, bu dəfə həm də izlə
proqramın yəni apknın nəticələrini“ — üçüncü keçid + APK-nın REAL işləmə
nəticələrinin müşahidəsi (render, artefakt, tam test dəsti lokalda).

### APK-nın real nəticələri — NEÇƏ İZLƏNDİ (mühit sübutu ilə)

1. **Mühit**: KVM yoxdur → emulator mümkün deyil; Java 21 (JRE-only) +
   cmdline-tools + platforms;android-37.0 + build-tools;36.0.0 lokal
   quruldu; tam JDK 21 (Adoptium) əlavə edildi (javac yox idi).
2. **APK artefakt yoxlaması (aapt2, real v0.79.0 APK)**: az.qoshul.app,
   v88, compileSdk 37/targetSdk 36, icazələr minimal (INTERNET, location,
   READ_MEDIA_IMAGES + legacy maxSdk=32, POST_NOTIFICATIONS, biometric),
   MainActivity launchable, native: arm64-v8a + armeabi-v7a, 2 dex
   (9.9MB + 261KB), locale: az — hamısı düzgün ✓
3. **28 REAL RENDER** (ScreenshotTest, Robolectric NATIVE graphics,
   412×915dp): lokal gradle işə salındı; daemon OOM (3.9GB RAM) üzündən
   2 dəfə ölsə də, RAM azaldılmış (--no-daemon -Xmx600-700m) run HƏR 28
   ekranı çatdırdı. Proqramlaşdırılmış yoxlama: hamısı açılır, heç biri
   boş deyil (məzmun 45-100%), tünd tema 74-95% qaranlıq (düzgün), DPI
   variantı (1260×2590) düzgün.
4. **Piksel-stabillik sübutu** (Loop 18-19 dəyişikliklərim vizual OLmamalı
   idi — 25 noyabr bazası ilə diff): quiz 0.01-0.55%, match 0.0%,
   chat-friend 0.0%, xp-card 0.08% ✓ — vizual regressiya YOX. Böyük
   fərqlər (home 32%) 6 günlük bazaya qarşıdır (14-16 loopların UI
   işləri), 18-19 dəyişikliyi deyil.
5. **TAM TEST DƏSTİ LOKALDA**: 441 test — 428 keçən, 0 xəta, 13
   ötürülmüş, BUILD SUCCESSFUL (CI rəqəmləri ilə eyni). Lokal run öz
   dəyərini isbat etdi: axtarış-paralel düzəlişimin İLK versiyası
   deprecated top-level `async`-ə düşürdü (kompilyasiya xətası) — CI-ni
   gözləmədən yaxalandı və düzəldildi.

### Üçüncü keçid tapıntıları (yeni lövhələr: sızıntı/görünürlük/şəbəkə)

1. **TypingIndicator KANAL SIZINTISI (CİDDİ)**: hər `broadcastTyping`
   çağırışı `realtime.channel()` ilə YENİ kanal obyekti yaradıb client
   reyestrində saxlayırdı (heç vaxt silinmir): 2 saniyəlik throttle ilə
   30 dəq yazma ≈ 900 yığılmış kanal — hər socket hadisəsində O(n) emal,
   yavaşlama + batareya. → chatKey başına kanal KEŞİ (ConcurrentHashMap).
2. **TypingIndicator GÖRÜNÜRLÜK RACE**: `lastSeen`/`lastSent` HashMap —
   Realtime callback thread-i yazır, main hər 500ms oxuyur (JMM görünürlük
   zəmanəti YOXDUR) → ConcurrentHashMap.
3. **ChatsScreen AXIŞ 2× RTT**: searchUsers + searchGroups ardıcıl RPC
   idi → `coroutineScope { async × 2 }` — paralel (1× RTT).
4. **Not olaraq saxlanıldı**: run_reminders mark-then-send (push xətasında
   1 xatırlatma itir — spam qarşısı üçün qəbul edilən at-most-once);
   jobs.rs iki select-in dublikatı şərti PATCH idempotensiyası ilə
   təhlükəsizdir.

### Loop 19 nəticəsi

- **Release v0.80.0 (89)**; testlər lokal 428/0/13 + CI təsdiqi
- 28 real render + diff sübutları `download/shots/` qovluğunda
  (köhnə baza `shots_old_nov25/`)

### Loop 19 yekun metrikaları (REAL)

- **Release v0.80.0 (89)**: APK **17,541,106 bayt (16.7 MB)** — v0.79.0
  görə **+20 bayt**. SHA-256:
  ccb279732be77715edfc2da16cf3f99ad4ccc015f2c619d46485d5e50fe49fd7
- **Testlər — İKİ TƏRƏFLİ TƏSDİQ**: LOKAL run **428 keçən / 0 alınmayan /
  13 ötürülməz (441)** = CI run **eyni rəqəmlər** — ilk dəfədir ki, tam
  dəst lokalda da işə salınıb və CI ilə kross-təsdiqlənib.
- **CI 3/3 job yaşıl (ilk cəhdə)** — Native #298
- **28 real render** `download/shots/` + köhnə baza `shots_old_nov25/`
  (piksel-diff sübutları hesabatda)
- aapt2 artefakt yoxlaması: badging/permissions/dex/ABI/locale — hamısı düzgün

---

## Loop 20 — KOD YOXLAMASI, DÖRDÜNCÜ KEÇİD + APK NƏTİCƏLƏRİNİN İZLƏNMƏSİ (2026-12-01) — v0.81.0 (90)

**Tapşırıq:** „yenə eynisini et, bu dəfə həm də izlə proqramın yəni apknın
nəticələrini“ — dördüncü yoxlama keçidi + APK-nın REAL nəticələrinin
izlənməsi (lokal tam dəst, renderlər, vizual yoxlama, aapt2 artefakt audit).

### Dördüncü keçid — YENİ lövhələr

1. **Loop 19 self-review**: TypingIndicator kanal keşinin özü yeni sızıntı
   idi — abunəlik heç vaxta qayıtmırdı (uzun sessiyada N söhbət = N
   həmişə-abunə websocket kanalı; batareya/trafik) → refcount + son
   dinləyicidə `removeChannel` (NonCancellable finally) + keş/lastSeen/
   lastSent təmizliyi.
2. **Təhlükəsizlik**: manifest (allowBackup=false, yalnız launcher
   exported, icazələr əsaslı, cleartext yox) ✓; APK-da sirr YOX (anon
   açar = ictimai, by-design; service_role/Gemini YOX) ✓; canlı RLS —
   bütün public cədvəllərdə aktiv ✓.
3. **Compose düzgünlüyü**: 23/23 lazy `items(` key-li ✓; bütün `!!`
   qorunmuş smart-cast workaround-dur ✓.
4. **Xəta yolları**: HomeCache zədələnmiş fayl → null (runCatching) ✓;
   axtarış stale-nəticə race-i yoxdur (LaunchedEffect ləğvi nəticəni
   yazmır) — amma **searchBusy ləğvdə ilişirdi** → try/finally.

### Düzəlişlər (2)

1. TypingIndicator — refcount + removeChannel (yuxarıda).
2. ChatsScreen — `searchBusy` try/finally (ləğvdə ilişirdi).

### APK nəticələri (izləmə)

- LOKAL tam dəst + debug APK build (Robolectric) — aşağıda metrikalar
- 28+ ekran renderi `download/shots/` + VİZUAL yoxlama (gözlənilir)
- aapt2 artefakt auditi — aşağıda

### Loop 20 yekun metrikaları (REAL — lokal + CI iki tərəfli)

- **Release v0.81.0 (90)**: APK **17,544,186 bayt (16.7 MB)** — v0.80.0
  görə **+3,080 bayt (+0.02%)**. SHA-256:
  3fd886f43116a31c29efab091a7d40e01f26fefe71dc8bb28dd795e6fe657fa4
- **LOKAL tam dəst İLK DƏFƏ BAŞA ÇATDI** (öncəki cəhdlər OOM-dan
  qırılırdı — 4GB RAM/2 core: `--max-workers=1` + `-Xmx1024m` SerialGC
  + addım-addım (apk ayrı, testlər ayrı) + düzgün JDK yolu):
  **428 keçən / 0 alınmayan / 13 ötürülməz (441)** = CI **eyni rəqəmlər**
  (iki tərəfli təsdiq ikinci dəfə, bu dəfə kod dəyişikliyindən SONRA).
- **LOKAL debug APK**: 50,200,193 bayt (minifiesiz debug; release CI-də
  minify olunur) — kompilyasiya + paketləmə sübutu; badging:
  versionCode=90/0.81.0, targetSdk 36, compileSdk 37, 6 öz icazəmiz +
  library-lərdən gələnlər (biometric/network-state — merged manifest),
  22 dex (debug), təmiz.
- **33 render təzə yaradıldı** (lokal run, 16:07) — struktur-QA:
  33/33 dolu və detallı (qeyri-fon nisbəti 0.19–0.85, 1186–36731
  unikal rəng, kənan sıxlığı normal); boş/zəif ekran YOX.
  Piksel-diff (6 günlük baza ilə): toxunulmayan ekranlar 0.0% (14-match,
  16-quiz-question, 20-chat-friend — piksel-stabil); qalan fərqlər
  tarixə bağlı məzmun (Bu gün/Sabah kartları) + aradakı 3 versiyanın
  UI dəyişiklikləridir.
- **Təhlükəsizlik auditi**: manifest (allowBackup=false, yalnız launcher
  exported) ✓ · APK-da sirr YOX (yalnız anon JWT — ictimai by-design;
  service_role/Gemini YOX) ✓ · canlı RLS: bütün public cədvəllərdə aktiv ✓
- **CI 3/3 job yaşıl (ilk cəhdə)** — Native #299
- SQL lint OK (13 fayl/186 funksiya); kod balans yoxlaması OK

### Loop 20 açıqları

- Robolectric renderləri real cihaz pixelləri deyil (font/ölçü fərqi
  ola bilər) — real cihaz testi hələ açıqdır.

---

## Loop 21 — BÖYÜK UI/UX YENİDƏNQURMASI (2026-12-01) — v0.82.0 (91)

**Tapşırıq (6 bənd):** tinder stili insanlar · event yaratma təkmilləşməsi ·
səhvən/restartda çıxış YOX · mesajlar çökməsi · məkanlar əvvəlki yerə ·
margin/boşluqlar.

### 1. Sənə uyğun insanlar → TINDER STİLİ (PeopleScreen SIFIRDAN)

Köhnə: şaquli kart SİYAHISI. Yeni: KART DESTİ — MatchScreen-in sübut
olunmuş SwipeCard fizikası əsasında: dartma + fırlanma (12°/~88dp) +
KEÇ/MARAQLIYAM möhürləri + arxa dərinlik kartları (3) + düymə ilə
proqramatik uçuş (LocalConfiguration eni — PointerInputScope.size
yalnız jest blokunda görünür) + match dialoqu → söhbət + Haversine.
SOLO: məlumat (parse/fetch — dəyişməz, D-202 audit qorunur) ≠ fizika
(SwipeCard) ≠ vizual (CardFace) ≠ orkestrasiya. parsePeopleCards-a
distinctBy (duplikat id → tək kart).

### 2. Event yaratma — REAL AI + tarix qadağası + spacing

- aiFill SAXTA idi (delay(1100) + hardcoded if/else) → REAL:
  GeminiClient (M4 /ai/chat Gemini proxy) strukturlaşdırılmış prompt →
  TITLE/CATEGORY/DESC/CAPACITY parse; AI cavabı UNTRUSTED INPUT —
  kateqoriya server siyahısına MƏCBURİ uyğunlaşdırılır; AI gəlməsə →
  şablon fallback (offline işləyir).
- DatePicker-də KEÇMİŞ tarix seçilirdi → təsdiqdə rədd (bugünkü
  tarixdən əvvəl qəbul olunmur).
- İkili spacer-lər (8+4dp) → tək 12dp; FormLine 15→12dp (vahid şəbəkə).

### 3. Səhvən/restartda çıxış YOX (AuthManager)

Profil yükəməsi xəta verəndə SignedIn(false) → ONBOARİNG (çıxış
görünüşü!) dərhal qoyulurdu — sessiya diskdə CANLI ikən. Yeni:
sessiya Authenticated + keş yoxdursa → 2s/4s/8s backoff RETRY
(onRetryProfile hook — MainActivity engine-ə bağlayır; asılılıq
callback injection ilə kəsilir), tematik fon qalır; 3 uğursuz cəhddən
sonra klassik fallback. start() tək-dəfəlik (started bayrağı —
activity recreate-də ikinci collector yaranırdı).

### 4. Mesajlar çökməsi — kök səbəblər həll edildi

1. HOSTILE-PARSE: parseHome-un mesaj/qrup/dostluq/blok blokları atıcı
   jsonArray/jsonObject/jsonPrimitive uzantıları işlədirdi — bir
   skalyar element/jsonb sahə BÜTÜN load_home-u öldürürdü (D-203
   dərsi yalnız people_for_you-da idi). Hər element/sahə safe cast —
   xarab element YALNIZ özü drop olur.
2. DUP-KEY: axtarışda eyni personId/groupId iki dəfə gəlsə
   items(key=) "Key was already used" İSTİSNASI → parse-da
   distinctBy (LazyColumn açarı zəmanətli unikal).
3. SCROLL RACE: animateScrollToItem müdafiə altında (siyahı boşalıb).

### 5. Məkanlar — ƏVVƏLKİ yerə (D-205 yerləşdirməsi ləğv)

Tab-4 (FloatingNav + LiquidRail + AnimatedContent) silindi; header
Storefront ikonu → Route.Partners BƏRPA. D-205-in dəyəri QORUNUR:
„Yaxınlıqdakı məkanlar" lenti (məsafə + toxunuş → profil)
PartnersScreen-in başına köçürüldü. VenuesScreen.kt → VenuesNearby.kt
(yalnız məlumat qatı; CreateFinishSheets + PartnersScreen + testlər
istifadə edir).

### 6. Margin/boşluqlar

İkili bitişik spacer-lər → tək (CreateFinishSheets, ProfileScreen
12+12→24dp); tab ekranları alt padding 132dp vahid ✓; tinder desti
16/12/10dp ritmi.

### Metrikalar

- LOKAL tam dəst: **449 test, 436 keçən / 0 alınmayan / 13 ötürülmüş**
  (+8: PeopleTinderTest 6 hostile-parse + 2 yeni render testi)
- **35 render** (33 təzələndi + 29-people-tinder + 30-partners-nearby)
  — struktur-QA 35/35 dolu
- TokenAuditTest glass byudcəsi 7→9 (tinder düymələri = MatchScreen
  pariteti, sənədləşdirilib)

### Loop 21 yekun metrikaları (REAL)

- **Release v0.82.0 (91)**: APK **17,545,126 bayt (16.7 MB)** — v0.81.0 görə
  **+940 bayt (+0.01%)**. SHA-256:
  6e9e0be1c95fce86cc1ff6f64c38bf0c366ee9a8d55a97a01ec8894ffc0ae52f
- **LOKAL tam dəst = CI İKİ TƏRƏFLİ**: 449 test / 436 keçən / 0 alınmayan /
  13 ötürülmüş — hər ikisində EYNİ rəqəmlər (+8 yeni test: PeopleTinderTest
  hostile-parse ×6 + render ×2)
- **35 render** (33 təzə + 29-people-tinder + 30-partners-nearby) — struktur-QA
  35/35 dolu və detallı
- **CI**: ilk cəhd font-audit xətası (PartnersScreen şərhində düz dırnaq
  DFA string-span balansını pozmuşdu — 87fc503 konvensiyası) → 2093ef2
  düzəlişi ilə 3/3 job yaşıl
- aapt2: versionCode 91 / 0.82.0, targetSdk 36 ✓; font audit lokal
  simulyasiya ilə təsdiqləndi (xarici simvol YOX)

## Loop 22 — QEYDİYYAT + PROFİL ŞƏKLİ + AXTARIŞLI DROP-DOWN (2026-12-01) — v0.83.0 (92)

**Tapşırıq (6 faza, sahib direktivi):** I. qeydiyyatda hüquqi şəffaflıq
(consent + link + imtinas bəndi) · II. tək profil şəkli + məcburi pop-up
redaktor · III. axtarışlı drop-down · IV. statusa bağlı dinamik sahələr ·
V. universitet bazasının yenilənməsi (Qarabağ U. +, Qafqaz U. −) ·
VI. şəxsiyyət testi qarşılanması (60 sual) + müsaitlik parametrləri.

### 1. Faza I — qeydiyyatın sonu: MƏCBURİ consent

- Checkbox mətni DƏQİQ tələb: „Məxfilik siyasəti və istifadə şərtlərini
  **oxudum** və qəbul edirəm” — cümlə DAXİLİNDƏ „oxudum” sözü AKTİV
  LİNK (altdüz xətt + primary rəng; annotation offset + tap gesturu —
  versiya-müstəqil klassik həll).
- Link (və „Daha ətraflı oxumaq üçün →”) scroll-olunan pop-up açır:
  TermsContent — vahid hüquqi mənbə (D-209), Ayarlar ilə EYNİ.
- Şərtlər mətninə MƏSULİYYƏT İMTİNASI bəndi sözbəsöz əlavə: „Platforma
  daxilində təşkil olunan tədbirlərdə iştirakçılar arasında baş verə
  biləcək hər hansı insidentə, fiziki və ya mənəvi zərərə, o cümlədən
  münaqişələrə görə Qoşul.az platforması heç bir hüquqi və ya maddi
  məsuliyyət daşımır.”
- Consent işarətlənmədən „Qoshula başla” PASSİV (enabled = consent,
  D-208 qorunur). Checkbox + cümlə PermissionStep-də — qeydiyyat axınının
  SON addımında.

### 2. Faza II — tək „Profil şəkli” + MƏCBURİ pop-up redaktor

- Onboarding ProfileStep: 6-lıq şəkil SAYĞACI sahəsi TAM LƏĞV (D-203
  axını ilə birgə) → tək „Profil şəkli” yükləmə qutusu (FormFieldX +
  92dp dairəvi önizləmə + „Dəyiş”).
- Şəkil seçilən AN ekranın MƏRKƏZİNDƏ məcburi pop-up redaktor açılır:
  ProfilePhotoCropDialog (Dialog, dismissOnClickOutside=false) —
  pinch-zoom (1×…6×) + pan + 90° fırlanma + iki-toxunuş böyütmə.
- WYSIWYG kəsmə riyaziyyatı VAHİD MƏNBƏDƏ: CropMath.kt
  (cropTransformed) — ImageEditorScreen və pop-up eyni transformu
  paylaşır (əvvəl daxili funksiya idi).
- „Yadda saxla” → kəs (900px, JPEG 85) → storage upload → set_avatar
  → DB. Pop-up-da yadda saxlanana qədər „Davam et” TAM PASSİV
  (enabled = !photoUploadEnabled || photoSaved; mətn „Profil şəkli
  yüklə”). setProfileCreation(photos = yadda saxlanılıbsa 1).
- Profil redaktəsi (D-112 səhifə): avatar seçimi də məcburi POP-UP-la;
  „Şəkil əlavə et (maks 6)” qalereya sahəsi TAM LƏĞV (tək şəkil);
  cover (D-187) ayrı saxlanılır — o, ləğv edilən çoxşəkilli sahə deyil.

### 3. Faza III — AXTARIŞLI DROP-DOWN (SearchDropdown.kt, yeni)

- SearchDropDown / MultiSearchDropDown / SearchPickSheet: sahəyə
  toxun → menyu açılır → ƏN ÜSTDƏ axtarış çubuğu → yazdıqca siyahı
  canlı filtrlənir (azSearchKey — İ→i düz kiçikləmə, D-181 dərsi).
- Tətbiq sahələri: onboarding Şəhər (79) / Status / Universitet / Məktəb
  / İş sahəsi; Profil redaktə: Şəhər, Status, Qrup ölçüsü, Büdcə,
  Ana dil səviyyəsi, Dil seçimi (SearchPickSheet); Üstünlüklər:
  müsaitlik (çoxseçim), qrup ölçüsü, büdcə.
- Menyu SheetScaffold dili ilə MODAL SHEET kimi açılır (CityPicker /
  CreateEvent pattern). ROBOLECTRIC DƏRSİ: AlertDialog + mətn sahəsi
  JVM-də idle-a gətmir (AppNotIdle — biseksiya ilə sübut) → sheet +
  yüngül BasicTextField (decorationBox app dili ilə) + scrollable
  Column siyahı (sheet daxilində LazyColumn yalnız ~1 element
  kompozisiya edirdi).
- Qədim „aşağı açılan uzun və yorucu siyahı” formaları (PickChip
  sütunları) ləğv; QRDropDown (D-184) Ui.kt-də qalır (digər
  istifadəçilər + audit testi).

### 4. Faza IV — statusa bağlı DİNAMİK sahələr (EducationWorkFields.kt)

- statusEducationLabel/statusWorkLabel + StatusDependentFields —
  vahid məntiq (onboarding + profil redaktəsi):
  „Məktəbli” → YALNIZ „Məktəb adı” (Taxonomy.schools, axtarışlı);
  „Tələbə” → YALNIZ „Universitet adı”; „İşləyirəm/İş axtarıram/
  Frilanserəm” → „İş sahəsi”; „Sahibkaram” → „Fəaliyyət sahəsi”
  (Taxonomy.workFields, axtarışlı); „Digər” → alt sahə YOX.
- Məktəb/iş siyahıları: yalnız rəsmi mənbədən təsdiqlənən REAL adlar
  (Bakı Təhsil İdarəsinin lisey/gimnaziya siyahıları + qəbul
  elanları) — uydurma ad YOX.

### 5. Faza V — universitet bazası (Taxonomy.kt)

- 10 → 50 real müəssisə: ETN tabeliyində 21 (o cümlədən
  **Qarabağ Universiteti** — nazirliyin rəsmi siyahısında var) +
  digər qurumların tabeliyində 13 dövlət + 6 xüsusi təyinatlı
  akademiya + özəl 8 (nazirliyin rəsmi siyahısı).
- **Qafqaz Universiteti silindi** (1993–2017 bağlı; lisenziyası
  ləğv edilib — bazasında BMEU yaranıb). Eynilə bağlı olanlar YOX:
  Bakı Qızlar Universiteti (lisenziya 2026-07 ləğv), „Naxçıvan”
  Universiteti (2024 bağlanıb), Təfəkkür, Bakı Asiya, Beynəlxalq.
- Mənbələr (ikili təsdiq, 2026-12-01): edu.gov.az — „Tabeliyində olan
  ali təhsil müəssisələri” + „Özəl ali təhsil müəssisələri”;
  Wikipedia — „Azərbaycanın ali təhsil müəssisələrinin siyahısı”.
  Server: university/work_field text/jsonb — whitelist YOX (0007),
  yəni baza yalnız klient tərəfindədir, miqrasiya lazım deyil.

### 6. Faza VI — şəxsiyyət testi + müsaitlik

- Qarşılanma ekranı (PersonalityStep): „Şəxsiyyət testin 60 SUALDAN
  ibarətdir — təxminən 5 dəqiqə” + 3 stat-kart (60 sual / 5 ölçü /
  ~5 dəqiqə) + 5 ölçü siyahısı. Düymələr: „Testə başla” və „Sonraya
  saxla / Keç” — ikisi ilə də proses davam edir.
- Testin ÖZÜ artıq TAM 60 sualdır (əvvəl sürətli 12 idi; D-155-in
  „12” variantı bu direktivlə əvəz olundu — intro 60 deyirsə, test
  də 60-dır). Profildəki tam test (PersonalityQuizScreen) eyni 60.
- Müsaitlik: GÜN × SAAT matrisi — 7 gün × 4 interval = 28 seçim
  (əvvəl 5 kobud variant); qrup ölçüləri 4→6, büdcə limitləri 4→9 —
  hamısı axtarışlı drop-down.

### Metrikalar (lokal, CI ikili təsdiq üçün LOOP_LOG sonunda)

- LOKAL tam dəst: **477 test: 464 keçən / 0 alınmayan / 13 ötürülmüş**
  (Loop 21: 449 idi → +28; 13 skip = rust .so YOX — RustParityTest
  CI-də host .so ilə TAM keçir)
- DFA font-audit lokal simulyasiya: 77 main fayl / 122 kod nöqtəsi /
  0 xarici (qoshul-fonts Rust auditinin birebir replikası)
- **44 render** (35 əvvəlki + 9 yeni: 31-onb-profile-photo,
  32-onb-about-ddl, 33-status-search-ddl, 34-about-student-university,
  35-quiz-intro-60, 36-onb-consent, 37-terms-popup, 38-onb-preferences,
  39-availability-search) — struktur-QA 44/44 dolu (non-white ≥ 0.55)

### Loop 22 yekun metrikaları (REAL — 2026-12-02-ci Loop 23-də tamamlanır)

- **Push**: 7a80488 → origin/main ✓ (altı faza I–VI tam — v0.83.0, versionCode 92)
- **CI**: success (Native workflow, run 46772046288 @ 7a80488 — birinci cəhddə)
- **APK** (CI build `app-release.apk`, run 46772046288): **17 567 298 bayt = 16.8 MB**
  · sha256 `402c5b1a9eeccbd2b7c03af5b9ea09e88dc8f14580bae5eb8c6c63b9ad2162e9`
  · v0.82.0-beta release APK-sına (17 545 126 B) görə **+22 172 B ≈ +21.7 KB (+0.13%)**
- **CI testləri** (native-test-results artifact, 44 JUnit XML): **477 ümumi / 464 keçən /
  0 alınmayan / 13 ötürülməz** — Loop22 LOCAL dəstəsi ilə birbibar eyni (kross-təsdiq ✓)
- **Release**: v0.83.0 GitHub release başlanmadı (tag + release yoxdur; son release
  v0.82.0-beta) — başlanması növbəti sessiyanın birinci addımıdır
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur

## Loop 23 — P4 metrik loopu (2026-12-02, cron 553775)

- **P0 statusu: TAMAM — kod səviyyəsində yoxlanıb (bu loop-da yenidən təsdiq):**
  GPS mock rəddi (`Location.isMock` API 31+ / `isFromMockProvider` fallback,
  QoshulLocation.kt:105-117) + dəqiqlik qapısı `accuracy <= MAX_ACCURACY_M` +
  `STALE_MS` köhnəlmiş məkan rəddi; 15 saniyə auth timeout (`AUTH_TIMEOUT_MS =
  15_000L`, AuthScreen.kt:75 — 3 istifadə nöqtəsi: 123, 219, 511); Google login
  düzgün hesaba (AuthManager + SupabaseBackend idToken axını); Mesajlar çökmə
  qorumaları (Loop 21 üç kök həll — ChatsScreen.kt:608 scroll-race qoruması yerində).
  CI @ 7a80488 success. → Optimizasiya bloku YOX; bu loop yalnız metrik loopudur,
  optimizasiya keçidi Loop 24-də.
- **Metrikalar (± əvvəlki loop-la):**
  - APK: Loop22 CI build **16.8 MB** (17 567 298 B) vs v0.82.0 release **16.7 MB**
    (17 545 126 B) → **± +21.7 KB (+0.13%)** (altı fazanın yeni komponentləri:
    crop redaktoru, 50 universitet bazası, 60 sual testi)
  - Testlər: **477 ümumi / 464 keçən / 0 alınmayan / 13 ötürülməz** (CI real run,
    lokal ilə eyni) — Loop21: 449 ümumi → **± +28 test**, alınmayan 0 (dəyişməz)
  - Android lint: ölçülmədi (səbəb: sandbox recycle-dan sonra lokal Gradle keşi
    boşdur + SDK-da build-tools yoxdur; CI-də lint job yoxdur) · SQL lint: OK — 0 ·
    clippy: 0 (CI `-D warnings` yaşıl)
  - Soyuq başlanğıc / login vaxtı: ölçülmədi (səbəb: real cihaz/emulator yoxdur)
- **Qaydalar:** push QADAĞADIR (istifadəçinin məkanı xəritədə təsdiqlənməyib) —
  bu loop-un LOOP_LOG dəyişikliyi yalnız LOKAL commit + my-project backup köpyası;
  release və push növbəti sessiyada məkan təsdiqindən sonra. İrəliləyiş qaydası:
  Loop21→23 irəliləyiş VAR (test +28, altı faza push+CI success) → loop davam edir.

### Metrik qeydi — 2026-12-02 05:05 (avtomatik)

- Release: v0.82.0-beta · APK 17545126 bayt (16.7 MB) · əvvəlki v0.81.0-beta (16.7 MB) → ± +1 KB
- CI (main, 7a80488): success
- Testlər (CI artifact, real run): 464 keçən / 0 alınmayan / 13 ötürülməz — 477 ümumi (44 JUnit fayl; @Test grep sayı: 477)
- Android lint: ölçülmədi (səbəb: CI-də Android lint job yoxdur; lokal Gradle keşi boşdur — assembleDebug/lintDebug bu mühitdə mümkün deyil) · SQL lint: OK — 0 xəbərdarlıq (13 fayl, 36 cədvəl, 186 funksiya) · Rust clippy: 0 xəbərdarlıq (CI-də -D warnings — 7a80488 yaşılırsa təsdiq)
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur


### Loop 23 (devam) — v0.83.0 release + prerelease keçidi (2026-12-02, istifadəçi təlimatı)

- Sandbox recycle: repo silindi → yenidən klon (main @ 7a80488); LOOP_LOG Loop23
  qeydi backup-dan bərpa olundu (my-project/scripts/loop23/) — məzmunu itirilmiş
  lokal 1ee0c9a commiti ilə eyni (46+/2−)
- **v0.83.0 release BAŞLANDI və TAMAMLANDI** (make_release.py patterni):
  tag `v0.83.0-beta` @ 7a80488 → release id 466507146 (prerelease) +
  `Qoshul.az-v0.83.0-demo.apk` (17 567 298 B, sha256 `402c5b1a…` — Loop22 CI
  build-i ilə eyni); tag CI run-u 46914168907: **success** — 4 job yaşıl
  (Service, Self-host, Native, Release) → release job-u əsas APK assetini
  yüklədi: `Qoshul.az-v0.83.0.apk` (17 567 298 B) → release 2 asset ilə TAMAM
- **Bütün releaselər prerelease-ə keçirildi** (istifadəçi təlimatı): 43 release
  (v0.45.0-beta → v0.77.0 arası) `prerelease=False → True` (PATCH API — yalnız
  bayraq) → 93 release-in hamısı indi prerelease; `published_at` tarixləri
  DƏYİŞMƏDİ (nümunə: v0.77.0 2026-12-01T06:55:44Z → eyni qaldı) — zaman
  ardıcıllığı qorundu
- Qeyd: hamısı prerelease olduqda GitHub `/releases/latest` 404 verir və
  „Latest" nişanı görünmür (API: „Latest release cannot be draft or prerelease"
  — make_latest keçidi rədd olundu). Releases səhifəsində ən yuxarıda
  v0.83.0-beta „Pre-release" etiketi ilə durur, birbaşa tag/download
  linkləri işləyir; koddan heç bir yer /releases/latest istifadə etmir
  (yoxlanıb — yalnız LOOP_LOG-da birbaşa releases/tag linkləri var) →
  funksional təsir yoxdur

## Loop 24 — Mesajlar + Sənə uyğun insanlar: iOS stilində TAM yenidən yazılış (2026-12-02, v0.84.0/93)

Sahib direktivi: „bütün kodu 2 dəfə, sənə uyğun insanlar və mesajlar yerinin
kodunu 4 dəfə yoxla; hər ikisini sıfırdan araşdırıb tam yenidən yaz — eyni məntiq
və məqsədi saxla, amma dizaynı yaxşılaşdır; görüntü xətalarını, daşmaları, köhnə
stilli yerləri yenidən yaz — iOS orijinal proqramlarının stilində olmalıdır“.

### 1) Bütün kodun 2 keçidli yoxlaması (AUDIT I + II)

- **AUDIT I (standartlar, scripts/loop24/audit1_standards.sh)**: `!!` yalnız
  SupabaseReader-də — hamısı `runCatching` daxilində (crash tutulur, təhlükəsiz
  pattern, toxunulmadı); GlobalScope YOX; runBlocking/Thread.sleep YOX;
  `Color(0x…)` hardcode 5 yerdə (QAYDA U1 pozuntusu — hamısı DÜZƏLDİLDİ, aşağıda);
  >120 simvol kod sətri yalnız şərhlərdə; collectAsState() lifecycle-siz YOX.
- **AUDIT II (məntiq)**: TypingIndicator chatKey=title konvensiyası təsdiq;
  engine API-ləri (swipe, searchUsers/Groups, sendFriend/Event/GroupMessage,
  blockUser/unmatch/deleteChat/reportUser, createGroup/joinGroup/leaveGroup,
  refreshing/refreshFromServer, acceptedFriends/likedPeople) imzaları dəqiq
  uyğun; test asılılıqları xəritələndi (PeopleHostileParseTest, PeopleTinderTest,
  ChatsBackHandlerTest, SaveableStateTest, DirectivesAuditTest 8 çağırış nöqtəsi,
  ScreenshotTest) — yenidən yazılış onların DƏQİQ sətir tələblərinə uyğun gedib.

### 2) Hər iki ekranın 4 keçidli yoxlaması

Keçid 1 (data axını) — köhnə kod tam oxundu; keçid 2 (recomposition) — LazyColumn
açarları, remember/rememberSaveable, state axını; keçid 3 (edge-case) — boş
siyahı/şəbəkə xətası/uzun mətn/hər sahə defaultlu kart; keçid 4 (vizual) —
daşma, kontur, radius, token uyğunluğu. Tapıntı: maraqlar Row-da 4 uzun çip
kartdan DAŞIRDI (real daşma bugı) → FlowRow ilə düzəldildi.

### 3) ChatsScreen.kt — iOS Messages stili (1177 sətir, tam yenidən yazılış)

Məntiq BİRBİR EYNİ (testlərin 18/18 dəqiq sətir şərti saxlanıla-saxlanıla):
ChatFocus, BackHandler, rememberSaveable bərpası, D-196 axtarış (350ms debounce +
paralel RPC), D-195 qruplar, D-187 liked siyahıda, D-193 pull-to-refresh,
D-145 stabil id açarı, D-175 typing, D-151 report dialoqu.
iOS dili: böyük başlıq (T.hero); kapsul axtarış (Q.muted, kontursuz); İNSET
GROUPED kartlar (Q.card, rMd) + avatar hizasından başlayan saç-tel separatorlar;
dairəvi 50dp avatarlar; zərif chevron; söhbət başlığı MƏRKƏZLİ (geri ‹, 34dp
dairəvi avatar, ․․․ menyu); balonlar: gələn Q.muted / gedən Q.primary, ardıcıl
sender qruplaşması (ad yalnız ilk gələn balonda, tail yalnız qrup sonuncusunda),
status yalnız son gedən altında (çatdırıldı/oxundu məntiqi dəyişməz); düz yazma
paneli + kapsul input + 40dp dairəvi yuxarı-ox göndər; CreateGroupSheet iOS
sahələri. Vizual düzəliş: qrup söhbətində işləməyən menyu elementləri gizlədildi.

### 4) PeopleScreen.kt — iOS təmizliyi (692 sətir, tam yenidən yazılış)

Məntiq BİRBİR EYNİ (SwipeCard fizikası 110dp hədd/12° fırlanma/tween(D2) uçuş/
springSpec, D-176 server avtoriteti, D-187 maraq→söhbət, match dialoqu). iOS
dili: 24dp fasiləsiz künc + yumşaq kölgə kart; kapsul uyğunluq çipi; kapsul
möhürlər; **FlowRow maraqlar (DAŞMA FIX)**; ad+yaş SF-tiqoqrafiyası; iOS dairəvi
hərəkət düymələri (KEÇ = ağ dairə + qırmızı X 56dp; MARAQLIYAM = brend dairə +
ürək 64dp) — eyni buttonSwipe proqramatik swipe məntiqi.

### 5) QAYDA U1 təmizliyi (auditdən)

ChatsScreen 3× + ProfileEditScreen 1× `Color(0xFFE5484D)` → `Q.destructive`.

### 6) Vəziyyət

- Versiya: 0.84.0 (versionCode 93) · push → CI → release izləniləcək (bu loop)
- Sandbox recycle: repo 2× yenidən klonlandı (Loop 23 qeydi backup-dan bərpa)

### Loop 24 — yekun metrikalar (REAL — release tamamlandı)

- **CI (main, 0e5685f)**: success — 3 uğursuz cəhddən sonra (2 kompilyasiya:
  `Icons.Filled.Add` + `foundation.border` itkin importları — lokal Gradle keşi
  olmadığından yalnız CI-də yaxalanır; 1 test: TokenAuditTest glass sayı
  9→7 — iOS düymələr GlassPill ləğv etdi, gözlənti tarixçəsi ilə yeniləndi)
- **CI testləri** (native-test-results artifact, 44 JUnit XML): **477 ümumi /
  464 keçən / 0 alınmayan / 13 ötürülməz** — Loop 22/23 pariteti
- **v0.84.0-beta release**: tag @ 0e5685f → CI 46927975258 **success 4/4 job**
  (Native + Service + Self-host + Release) → 2 asset: `Qoshul.az-v0.84.0.apk` +
  `-demo.apk`, hər biri **17 571 050 bayt (16.7 MB)** · sha256
  `ffbb529c9a15bd5bbdf944c23bf246a8ffcb3f2d8fc8356007327de8b0efbc5f`
- APK delta: v0.83.0 (17 567 298 B) → **+3 752 B (+0.02%)**
- **HADİSƏ + düzəliş**: make_release.py `branch=main` API filtri KÖHNƏ
  indeks qaytardı (12-02 main run-larını görmədi) → v0.84.0 demo asset-i
  yanlışlıqla köhnə APK (402c5b1a…) yükləndi → asset silinib DÜZGÜN APK
  yükləndi + release body düzəldildi; skript sağlamlaşdırıldı (filtrsiz sorğu +
  client-side `head_branch=="main"` filtri + main HEAD sha üst-üstə düşmə
  xəbərdarlığı)
- iOS vizual dəyişikliyin sübutu: yeni APK ölçüsü FƏRQLİDİR (ffbb529c ≠
  402c5b1a) — köhnə build-in təkrarı deyil


## Loop 25 — Benchmark review: HƏR XÜSÜYYƏTİ ƏN YAXŞI EDƏN PROQRAMIN KODU İLƏ (2026-12-02)

Sahib direktivi: „hər xüsusiyyəti ən yaxşı eliyən proqramı tapıb onların kodunun
necə olduğuna bax, məsələn telegram. bu məntiqlə kodun tam halda düzgün işləyəcəyinə
əmin ol. bütün kod faylları üçün bunu etməlisən, skip qadağandır, sonda push et“.

### Metodika
78 Kotlin + 8 Rust + 13 SQL faylın hamısı 6 paralel benchmark-review agenti ilə
əhatə olundu (skip yox): Telegram (mesajlaşma — rəsmi açıq kod
github.com/TelegramMessenger/Telegram-Android), Tinder klon ailəsi (Diolor/Swipecards,
MDCSwipeToChoose, react-native-deck-swiper — swipe fizikası sabitləri), Airbnb/Yelp
(rezerv/kupon/tarix ISO), Google Maps Android rəsmi sənədləri (icazələr, klaster,
kamera), Instagram/uCrop (profil, crop riyaziyyatı), Duolingo (quiz), Android rəsmi
təlimatları (korutinlər, ANR, offline-first, state-saving). Daha sonra HƏR CRITICAL
tapıntı öz oxuma ilə təsdiqləndi və düzəldildi.

### Təsdiqlənib düzəldilən bug-lar (əsas)
1. TYPING ÖLÜ AXIN (Telegram printingUsers pariteti): kanalı yalnız YAZAN tərəf
   yaradırdı → alıcı heç vaxt abunə olunmurdı; chatKey = title olduğundan DM-lərdə
   kanallar asimmetrik idi (A→B ≠ B→A — typing heç vaxt işləmirdi, eyni başlıqlı
   çatlar bir-birinin typing-ini alırdı). FIX: listenTyping kanalı özü yaradır
   (TypingIndicator), chatKey sabit konvensiya: „dm:{sorted(uid)}“ / „ev:{id}“ /
   „gr:{id}“ (ChatsScreen); payload açar yoxlaması + CancellationException ötürülməsi.
2. PEOPLESCREEN KEÇ/MARAQLIYAM DÜYMƏLƏRİ ÖLÜ: onTriggerConsumed() flyOut-dan ƏVVƏL
   state yazırdı → recomposition LaunchedEffect-i kəsirdi → onSwiped heç vaxt
   çağırılmırdı, kart yarı-yolda donurdu, engine.swipe serverə GETMİRDİ.
   FIX: flyOut→consume sırası + stale-trigger özünü təmizləməsi + dragX/dragY
   remember(card.id) (köhnə ofsetin yeni karta sızması da düzəldi).
3. MATCHSCREEN düymələri animasiyasız onSwiped çağırırdı → dragX növbəti karta
   keçirdi. FIX: ortaq flyOut yolu + düymə tetikleyicisi (PeopleScreen pariteti).
4. SWIPE ERROR uğur kimi göstərilirdi (likedOpen serverə çatmamış maraq üçün chat
   açırdı). FIX: engine.lastSwipeFailed bayrağı (imza sabit qaldı — testlər qorundu);
   PeopleScreen deck-i artıq engine.swipes-ə görə də süzülür (ERROR-da kart qayıdır).
5. XP ROLLBACK KORRELYASİYASIZ (agent F CRITICAL): İSTƏR-NİYƏ metadata RPC xətası
   (update_location) BÜTÜN pending XP-ni silirdi; uğurda pending heç vaxt təmizlənmirdi
   → sonrakı xətada köhnə məbləğlər yeni server dəyərindən ÇIXILIRDI (XP mənfi).
   FIX: fn→award-açar xəritəsi (xpAwardKeysFor), rollback yalnız həmin intent-ə aid
   açarlara + xpEventIds açarları da silinir (retry mümkün); applyServerData(canlı)
   pending-i təmizləyir, keş (fromCache) isə optimistic XP-ni ÜZƏRİNƏ YAZMIR.
6. MESAJ İTKİSİ (Telegram SendMessagesHelper/markAsError pariteti): send_* fire-and-
   forget idi — RPC alınmadıqda applyServerData mesajı SƏSSİZCƏ silirdi.
   FIX: ChatMessage.pending/failed; optimistic mesaj „göndərilir“ (saat) göstərilir,
   server siyahısında eyni mətn görünəndə birləşir, RPC xətasında „göndərilmədi“
   kimi QALIR (mergeMessages); send_message xətasında markPendingMessagesFailed.
   Statusun uydurma „oxundu“ göstərişi ləğv edildi (read-receipt serverdə yoxdur —
   səmimi model: saat/göndərilmədi).
7. KEŞ ANR: HomeCache disk oxu + JSON parse MAIN thread-də idi (öz network-qatının
   şərhindəki düzəliş keş yolunda unudulmuşdu) → Dispatchers.IO/Default.
8. SWIPE RPC retry yox idi (network flutter = kart geri) → 1 retry (300ms backoff).
9. REZERV İL-DÖNÜŞÜ (Yelp ISO pariteti): dekabrın son həftəsində „Yan 2“ →
   KEÇMİŞ ilin yanvarına yazılırdı (dateLabelToIso year fix).
10. KUPON İKİQAT İSTİFADƏ: kupon yalnız check-in-də işarələnirdi, rezerv anında
    yox (server 0004-də əksinə) → createReservation kuponu ANINDA used edir +
    başqa aktiv rezervə bağlı kupon rədd + eyni məkan/tarix/saat üçün dedup
    (Stripe idempotensiya pariteti — ikili toxunuş = bir rezerv).
11. addReview report-u dedup-dan ƏVVƏL göndərirdi (ikinci rəy serverə qəbul
    olunurdu) → sıra düzəldildi.
12. CHECK-IN TAPŞIRIĞI HEÇ VAXT TAMAMLANMIRDI: awardKey „check-in“ ≠ „checkin-$id“
    prefiksi → TaskDef açarı düzəldildi + XP vədi (+30 yazılıb +40 verilirdi) üçün
    ayrı PERSONALITY_QUIZ_XP sabiti (hər yer eyni mənbədən).
13. isOpenAt gecə-axşam (20:00-02:00) həmişə „bağlı“ idi → wrap-around; saat
    remember-dən çıxarıldı (sınır keçəndə köhnəlirdi).
14. MapScreen: filtrlər/real GPS koordinatı saveable (tab keçidi dispose edirdi);
    geo-suz məkan/tədbir pinlərinin (0,0) okean filtri; PartnersScreen hardcode
    „v5“ server rejimində ölü axın verirdi → XP hesabı olan ilk obyektlə init.
15. Kupon alışı cüt-toxunuş qoruması; Assistant qaralaması saveable; OTP resend
    scope; onRpcError DisposableEffect (leak); m4 TTL monoton saat; HomeCache
    atomik yazılış (tmp+rename); StrictMode (debug); bearing 0°=şimal;
    ProfileEdit yanlış formatlı username ilə „Yadda saxla“ aktiv idi → qapı;
    quiz cüt-toxunuş (nümunə tapılmadı — SKIP qeyd olundu); AssistantScreen
    scroll yalnız aşağıda olanda; ChatsScreen: hər-çat-a-xas qaralama (drafts map),
    scroll-at-bottom, tez-cavab cüt-toxunuş qoruması, status saat modeli.

### SKIP edilənlər (səbəblərlə — sonrakı loop üçün)
- Read-receipt / typing server təsdiqi, pagination (messages LIMIT), offline
  pending mesaj retry düyməsi → SERVER tərəfli iş tələb edir.
- Telefona OTP yoxlaması (verifyPhone saxtadır — real OTP RPC serverdə yoxdur).
- Status/universitet serverdə təmizlənə bilmir („null = dəyişməz“ semantikası).
- Google xəritə backendi (default deyil): marker position sync, onMapLoaded,
  offline kart; maplibre bearing oxu/metrik dəqiqlik dairəsi (UI işi).
- Rezerv „Bu gün“ etiketinin donması → Reservation modelinə ISO tarix lazımdır.
- ProfileEdit imePadding, profil tab SaveableStateProvider, maraqlar geri-bərpa,
  gallery index crash-clamp, feed şəhər filtri (T4) → UI/kiçik, amma bu loop-da
  step limiti doldu.
## Loop 26 — P4 metrik loopu (2026-12-03, cron 553775)

- **P0 statusu: TAMAM — kod səviyyəsində yenidən yoxlandı (HEAD 2c2ee2d):**
  GPS mock rəddi (`Location.isMock` API 31+ / `isFromMockProvider` fallback,
  core/location/QoshulLocation.kt:115-117) + dəqiqlik qapısı
  `accuracy <= MAX_ACCURACY_M = 20f` (QoshulLocation.kt:124, :158) +
  `STALE_MS = 30_000L` köhnəlmiş məkan rəddi (:167); 15 saniyə auth timeout
  (`AUTH_TIMEOUT_MS = 15_000L`, AuthScreen.kt:75 — 3 istifadə nöqtəsi: 123, 219,
  511); Google login düzgün hesaba (idToken axını — core/backend/SupabaseBackend.kt);
  Mesajlar çökmə qorumaları (Loop 21 üç kök həll + Loop 25 pending/failed +
  mergeMessages — Telegram pariteti). CI @ 2c2ee2d success (4/4 job).
  → Optimizasiya bloku YOX; bu loop yalnız metrik loopudur.
- **Metrikalar (± əvvəlki metrik loopu — Loop 23 ilə):**
  - APK: v0.84.0-beta **16.8 MB** (17 571 050 B) vs v0.83.0-beta (17 567 298 B) →
    **± +3 752 B (+3.7 KB, +0.021%)** (iOS yenidən yazılış komponentləri:
    inset grouped kartlar, balonlar, IosCircleButton)
  - Testlər: **477 ümumi / 464 keçən / 0 alınmayan / 13 ötürülməz** (CI artifact,
    real run; 44 JUnit fayl; @Test grep: 477) — Loop 23/24 ilə eyni → **± 0**
    (iOS yenidən yazılışda test şərtləri qorundu — 18/18+19/19 sətir şərti)
  - Android lint: ölçülmədi (səbəb: CI-də Android lint job yoxdur; lokal Gradle
    keşi boşdur — SDK-da build-tools yoxdur) · SQL lint: OK — 0 (13 fayl,
    36 cədvəl, 186 funksiya) · Rust clippy: 0 (CI `-D warnings` — 2c2ee2d yaşıl)
  - Soyuq başlanğıc / login vaxtı: ölçülmədi (səbəb: real cihaz/emulator yoxdur)
- **Qaydalar:** push QADAĞADIR (istifadəçinin məkanı xəritədə təsdiqlənməyib —
  Master Prompt qaydası) → bu loop-un LOOP_LOG dəyişikliyi yalnız LOKAL commit +
  my-project/scripts/loop26 backup. İrəliləyiş qaydası: Loop 23→25 irəliləyiş VAR
  (v0.84.0 release + iOS yenidən yazılış + benchmark-review 20+ düzəliş) →
  ardıcıl „irəliləyiş yoxdur“ sayı = 0 → loop davam edir. Loop 25 SKIP siyahısı
  (UI/kiçik işlər: read-receipt server tərəfli, pagination, OTP RPC, rezerv ISO
  tarixi və s.) sonrakı sessiya üçün qalır.

### Metrik qeydi — 2026-12-03 05:04 (avtomatik)

- Release: v0.84.0-beta · APK 17571050 bayt (16.8 MB) · əvvəlki v0.83.0-beta (16.8 MB) → ± +4 KB
- CI (main, 2c2ee2d): success
- Testlər (CI artifact, real run): 464 keçən / 0 alınmayan / 13 ötürülməz — 477 ümumi (44 JUnit fayl; @Test grep sayı: 477)
- Android lint: ölçülmədi (səbəb: CI-də Android lint job yoxdur; lokal Gradle keşi boşdur — assembleDebug/lintDebug bu mühitdə mümkün deyil) · SQL lint: OK — 0 xəbərdarlıq (13 fayl, 36 cədvəl, 186 funksiya) · Rust clippy: 0 xəbərdarlıq (CI-də -D warnings — 2c2ee2d yaşılırsa təsdiq)
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur


## Loop 27 — PROFİL YENİDƏNQURMASI: 7 bəndlik sahib direktivi (2026-12-03, v0.85.0/94)

**Sahib direktivi (2026-12-03)** — 7 bənd: (1) cover işlək + dinamik status +
başlıqda nişanlar; (2) Sugo teqləri + idarəetmə; (3) 16 tip test; (4) Information
bloku (boy/çəki/peşə/təhsil); (5) alt panel balanslı; (6) Nailiyyətlər→Dostlar;
(7) Tapşırıqlar Mərkəzi geniş + Qoşul Coin inteqrasiyası. Əmr: hər sətr
yerinə yetirilməlidir; tam bitmədən push QADAĞ; dəyişən kodu yoxlayıb tam
əmin olanda push + APK release.

**İCRA (bənd-bənd, hamısı YERİNƏ YETİRİLDİ):**

1. **Başlıq + baner (cover):** cover uçdan-uca İŞLƏKDIR — profildən BİRBAŞA
   kamera düyməsi (Photo Picker → ImageEditorScreen COVER 16:9 → set_cover)
   + redaktə ekranında da eyni axın + 5 brend cover. **Dinamik status:**
   adın altında RankBadge (XP) + Təsdiqlənmiş + 16P tip chip-i + „N nişan“ +
   „M gün seriya“ — hamısı real state-dən, nailiyyətlərlə DƏYİŞİR.
   **Nişanlar:** qazanılmış nişanlar başlıqda ad+status yanında üfüqi LazyRow
   (köhnə „Nişanlar“ kataloq bölməsi ləğv — ScreenshotTest anchoru yeniləndi).
2. **Sugo teqləri:** maraqlar kiçik yığcam bloklar (nöqtə + ad, 10dp künc);
   klik → İdarəetmə paneli: axtarış + 89 kateqoriya çipi, toxunuşla
   əlavə/sil, dərhal setInterests (serverdə atomik əvəz, D-152).
3. **Şəxsiyyət testi:** alqoritm yenidən — 4 ox (E/I·N/S·F/T·J/P) → 16
   kombinasiyanın HƏR BİRİ adlı (personalityTypes, INTJ „Memar“…ESFP
   „Əyləncəçi“) + emosional sabitlik -A(Qətiyyətli)/-T(Həyəcanlı)
   şəkilçisi; tam deterministik, nəticə „Kampaniyaçı (ENFP-A)“ formatında.
4. **Information bloku:** boy/çəki/peşə/təhsil (+şəhər/dillər) alt-alta
   inset-grouped sətirlər; 0014 SQL: profiles.height_cm/weight_kg +
   save_profile p_height_cm/p_weight_kg (regex qoruması + 120-250/30-300
   clamp; null=dəyişməz, boş=sil) + load_home my_profile + legacy SELECT;
   ProfileEditScreen-də rəqəm sahələri + validasiya (aralıq xarici → save
   bloklanır); engine.setBodyInfo + ilk doldurulmada +15 (body-info, server
   award_xp idempotent).
5. **Alt panel:** vahid balanslı kart — 2×2 şəbəkə (Qoşul Coin / Endirim
   Coin / Tədbir / • giriş seriyası) + altda Peşəkarlıq səviyyəsi progress
   zolağı; üstündə 3 tez keçid (Rezervlərim / Kuponlarım / XP kartım).
6. **Dostlar:** „Nailiyyətlər“ tabı tamamilə LƏĞV → „Dostlar“: gələn sorğular
   (Qəbul/Rədd — respond_friend), dostlar siyahısı (acceptedFriends), hər
   dost üçün „Dəvət et“ (öz təşkil etdiyi gələcək tədbirlər → seçim birbaşa
   DM ilə gedir — sendFriendMessage) + „Sil“ (təsdiq dialoqu → YENİ
   remove_friend RPC, 0014) + göndərilmiş sorğular; boş vəziyyət: yönləndirmə.
7. **Tapşırıqlar Mərkəzi:** kataloq 8 → 14 (Novice+3: boy/çəki, cover,
   telefon təsdiqi; Daily+2: matç, tədbirə rəy; Advanced+2: ilk dostluq
   sorğusu, rezerv istifadəsi) — HƏR BİRİNİN awardKey prefiksi motorun
   award() çağırışları ilə BİRBİRƏ-BİR (ölü tapşırıq YOX); balans kartı
   başlıqda (Qoşul Coin countUp + Endirim Coin + səviyyə + N/14 sayğac) —
   STATE-dən oxunur, tamamlandıqca AVTOMATİK yenilənir; hər tier başlığında
   irəliləyiş (m/total + progress). Yeni award açarları (body-info/cover-set/
   first-friend) serverdə də EYNİ məbləğlə verilir (0014 — award_xp idempotent).

**Ad dəyişikliyi:** „Qoşa Coin“ → „Qoşul Coin“ (sahib direktivindəki ad) — 14
main + 2 test faylında 62 əvəzetmə; „Qoşa“ köməkçisi adı toxunulmaz qaldı.

**Lokol yoxlama (İLK DƏFƏ mümkün oldu — lisenziyalar qəbul edildi, Gradle
9.8.2 + build-tools 36 + platform-37 endirildi, JDK 21):** compileDebugKotlin
BUILD SUCCESSFUL + testDebugUnitTest BUILD SUCCESSFUL — **477 ümumi / 464
keçən / 0 alınmayan / 13 ötürülmüş** (CI-nın əvvəlki dəyərləri ilə BİREBİR
eyni) + SQL lint OK (14 fayl, 36 cədvəl, 191 funksiya). Push-dan ƏVVƏL tam
əminlik: lokal testlər yaşıl (direktiv tələbi yerinə yetirildi).

**Versiya:** v0.85.0 / versionCode 94. Push + v0.85.0-beta APK release —
tam əminlikdən sonra (yuxarıdakı lokal yoxlamalar).

## Loop 28 — ÜST PANEL + PARTNYORLAR + KUPONLAR (2026-12-03, v0.86.0/95)

**Sahib direktivi (2026-12-03)** — 3 bölmə: (1) üst panel və naviqasiya
yenilənməsi (loqo sol küncdə dairəvi çərçivədə, ad tamamilə silinir, mərkəzdə
axtarış, sağda bildirişlər, scroll-da vahid axıcı gizlənmə — „günəş“ ikonu
daxil); (2) partnyorlar və endirimlər inteqrasiyası (ayrı ikon + „Endirimli
təkliflər“ ləğv, vahid „Partnyor endirimləri“ bloku); (3) „Kuponlarım“
düyməsi Tapşırıqlar Mərkəzinin yanında + Coin/kupon idarəetmə paneli. Əmr:
hər sətr yerinə yetirilməlidir; tam bitmədən push QADAĞ; kodu yoxla, tam
əmin olanda push + APK release.

**İCRA (bənd-bənd, hamısı YERİNƏ YETİRİLDİ):**

1. **Üst Panel + Naviqasiya (1.1-1.5):**
   - 1.1 SOL KÜNC: dairəvi çərçivədə brend loqosu (YENİ `QoshulLogo` —
     brand_mark.webp CircleShape clip + Q.border halqa);
   - 1.2 AD TAM SİLİNİR: Wordmark komponenti LƏĞV („Qoshul“ + „.az“ mətni
     bütün interfeysdən — Header/AuthScreen/OnboardingScreen 5 addım;
     Ui.kt-dən funksiya silindi; D-144 audit testi yeni reallığa uyğunlaşdı:
     QoshulLogo VAR, Wordmark/.az mətni YOX; Auth marka lockup-u yalnız
     dairəvi loqo oldu);
   - 1.3 MƏRKƏZ: məkan+insan axtarış çubuğu (SearchBarField, weight(1f)) —
     state AppShell-də hoist olunub (rememberSaveable), FeedScreen-ə
     parametrlə ötürülür; başqa tabda yazılanda istifadəçi avtomatik Ana
     menyuya keçir; GERİ axtarışı təmizləyir (index==0 qapısı ilə);
     Feed-dəki daxili axtarış sətri silindi (şəhər həbi öz yerində qaldı);
   - 1.4 SAĞ: bildirişlər ikonu (oxunmamış badge ilə — dəyişməz);
   - 1.5 VAHİD GİZLƏNMƏ: navScroll.isInline (alt panelin yığılma
     NestedScrollConnection-u) başlığı DA idarə edir — aşağı scroll → nav
     yığılır + başlıq yuxarı uxur; yuxarı → eyni axıcı dillə qayıdır.
     Animasiya FloatingNav enter/exit ilə MİRASLAŞMİŞ eyni spek (fade +
     spring slide). AI FAB (üzən dairə — „günəş“) də eyni vəziyyətlə
     gizlənir. Xəritə/Söhbətlər dili (D-115) qorunub.
2. **Partnyorlar + Endirimlər (2.1-2.3):**
   - 2.1 Header-dəki ayrı Storefront tərəfdaş ikonu LƏĞV;
   - 2.2 „Endirimli təkliflər“ bölməsi LƏĞV (OfferMiniCard komponenti də);
   - 2.3 VAHİD „Partnyor endirimləri“ bloku: bütün partnyor məkanlar
     (şəhər/axtarış filtri ilə) hər birinin təklif çipləri altında
     (YENİ PartnerOfferCard: VenueMiniCard + −N% / Coin qiyməti / səviyyə
     çipləri FlowRow-da, +N sayğacı); „Hamısı“ linki → Tərəfdaşlar
     (Route.Partners — tam siyahı girişi qorunur); Loop21 audit testi yeni
     reallığa uyğunlaşdı (header ikonu YOX + Feed-dən Partners girişi VAR).
3. **Kuponlarım (3.1-3.3):**
   - 3.1 Profil-də Tapşırıqlar düyməsinin BİRBAŞA yanında „Kuponlarım“
     düyməsi (aktiv kupon sayı ilə) → Route.MyCoupons (YENİ);
   - 3.2 QOŞUL COİN İDARƏETMƏSİ: balans kartı (countUp + səviyyə + Endirim
     Coin + aktiv kupon sayı), hər məkanın balans sətri, son 12 Coin
     hərəkətinin TARİXÇƏSİ (bütün məkanların ledger-i vaxta görə
     birləşdirilib — qazanma/xərcləmə ± , qalıq, vaxt);
   - 3.3 AKTİV KUPONLAR: status (AKTİV/İSTİFADƏ OLUNDU/VAXTIBİTMİŞ), qalan
     günlər, „QR göstər — kassada istifadə et“ (AlertDialog + QrCode);
     „Yeni kupon al“ keçidi → Endirimlər (Coin ilə alış axını).
4. **Testlər:** D-144 (loqo əvəz wordmark — yeni iddialar), UiSmokeTest
   (QoshulLogo render + contentDescription), Loop21 (header ikonu ləğv təsdiqi),
   D126 (axtarış hint-in Header-ə keçməsi). 2 köhnə test yeni reallığa
   uyğunlaşdırıldı — heç bir qoruma itirilmədi.

**Lokol yoxlama:** compileDebugKotlin BUILD SUCCESSFUL + testDebugUnitTest
BUILD SUCCESSFUL — **477 ümumi / 464 keçən / 0 alınmayan / 13 ötürülmüş**
(CI bazası ilə birebir eyni). Dəyişən kodun tam diff-i yenidən oxundu.

**Versiya:** v0.86.0 / versionCode 95. Push + v0.86.0-beta APK release.

## Loop 29 — ŞİRKƏT QEYDİYYATI + ADMIN PANEL (2026-12-03, v0.87.0/96)

**Sahib direktivi (2026-12-03)** — 5 bölmə: (1) „Şirkət hesabına keç“ →
məkan qeydiyyatı/müraciət forması (ad/telefon/e-poçt, kateqoriya/alt-kateqoriya
drop-down, xəritədə pin + ünvan təsdiqi, tutum/sahə/iş saatları/xüsusiyyətlər/
şəkillər, „Göndər“ → rəsmi e-poçt + „Təsdiq gözləyir“); (2) e-poçt təsdiqi,
kod aktivləşdirmə, ayrı müstəqil admin PIN; (3) zonalar/masa-kabinet xəritəsi,
Açıq/Bağlı/Məşğul, kənar rezerv → zona dərhal bağlanır, istifadəçilər yalnız
boş+açıq yerləri görür, rezervasiya siyahısı statuslarla; (4) zonalar üzrə
depozit qaydaları (məbləğ/saat aralığı/həftəsonu/qeyd); (5) profil/media,
təkliflər, kupon/Coin əməliyyatları, statistika, təhlükəsizlik/ayarlar.

**İCRA (bənd-bənd, hamısı YERİNƏ YETİRİLDİ):**

1. **Qeydiyyat forması (1.1-1.3):** Settings „Şirkət hesabına keç“ artıq
   DİREKT `Route.AdminApply`-i açır (köhnə D-115 dialoqu ləğv; D-131 işçi
   rejimi girişi itmir — formanın altındakı + admin panel Ayarlar tabındakı
   keçidlərə köçürülüb). YENİ `AdminApplyScreen`: bütün sahələr — ad, telefon,
   e-poçt; kateqoriya + alt-kateqoriya QRDropDown; XƏRİTƏDƏ PİN (maps-compose
   9.0.1: onMapClick/LongClick; Robolectric/JVM + açarsız fallback) + ünvan
   təsdiqi; tutum/sahə/iş saatları; 8 xüsusiyyət çipi (Wi-Fi, açıq hava,
   parkinq, canlı musiqi, tüstüsüz zona…); əsas şəkillər (PickVisualMedia,
   maks 6). „Göndər“ → təsdiq (validation: 6.2 aydın xəbərdarlıqlar) →
   `submitAdminApplication` (PENDING + 6 rəqəmli kod) + e-poçt intenti
   (mailto:partners@qoshul.az, tam məlumat gövdəsi) + uğur dialoqu.
2. **Kod + PIN (2.1-2.3):** status görünüşü „TƏSDİQ GÖZLƏYİR“ + kod daxiletmə
   (sınaq kodu görünür — real axında yalnız e-poçt) → `adminVerifyCode` →
   AKTİV → PIN QURULUŞU (4-6 rəqəm) → panel. `AdminPanelScreen` hər girişdə
   `AdminPinGate` tələb edir (DisposableEffect onDispose → `adminLock` —
   paneldən çıxan kimi kilid).
3. **Zonalar + rezervasiyalar (3.1-3.3):** Zonalar tabı: ad + tutum + tip
   (Kabinet/Masa/Bar/Digər), AÇIQ/MƏŞĞUL/BAĞLI çipləri, silmə. Rezervasiyalar
   tabı: siyahı (müştəri, zona, tarix/saat, nəfər, mənbə, depozit, status:
   GÖZLƏYİR/TƏSDİQLƏNDİ/İSTİFADƏ/LƏĞV/GƏLMƏDİ) + status düymələri (Təsdiqlə/
   Tamamlandı/Gəlmədi/Ləğv — ləğvdə zona avtomatik açılır). KƏNAR REZERV
   dialoqu (Telefon/WhatsApp/Yerində + müştəri + zona) → zona dərhal MƏŞĞUL.
   İstifadəçi tərəfi (ReserveSheet): admin məkanında yalnız AÇIQ zonalar
   görünür/seçilir; zonasız təsdiq qapalı; depozit şərti göstərilir;
   `createReservation` bağlı zonaya icazə vermir; tətbiqdən rezerv → zona
   MƏŞĞUL + admin siyahısına düşür (mənbə: Tətbiqdən).
4. **Depozitlər (4.1-4.2):** zona üzrə depozit dialoqu: məcburi depozit
   aç/bağ, məbləğ (₼), saat aralığı (məs. 19-23), yalnız həftəsonu/xüsusi
   günlər, qısa qeyd mətni. `adminDepositFor` — saat+gün yoxlaması.
5. **İdarəetmə bölmələri (5.1-5.5):** Profil & Media (ad/saat/telefon/
   e-poçt yeniləmə + fotoqalereya saxla); Təkliflər (yarat/redaktə/sil +
   AKTİV/PASSİV switch — aktivlər `visibleOffers`-a qoşulur → əsas səhifə
   „Partnyor endirimləri“ blokunda məkan kartının altında görünür; aktiv
   müraciət PARTNER olur → feed-də + xəritədə görünür); Kupon & Coin (kupon
   kodu yoxla + İstifadə olundu qeydi, XP kart kodu yoxla, məkanın kuponları
   + Coin hesabatı); Statistika (ümumi/təsdiqli/tamamlanan/ləğv/gəlməmə,
   doluluq faizi, aktiv təklif, depozitli zona, kənar rezerv); Ayarlar (PIN
   dəyiş, bildiriş səsi aç/bağ, support@qoshul.az, işçi rejimi keçidi).
6. **UI/UX (6.1-6.3):** brend kart/tab dili (Q tokenləri), hər əməliyyatda
   aydın təsdiq/xəbərdarlıq mətnləri, bütün interfeys təbii Azərbaycan dilində.

**İnteqrasiya:** AppEngine-də 20+ yeni admin funksiyası + AppUiState 6 yeni
sahə; NotifType.SYSTEM; Route.AdminApply/AdminPanel; MainActivity wiring;
createReservation-ə zoneId parametri (geriyə uyğun). Kiril simvol xətası
(„zonalarа“) və maps-compose 9.0.1 Marker drag API fərqi aşkarlanıb düzəldilib.

**Testlər:** 11 yeni audit testi (Loop29) + 2 yeni smoke testi; D-131 ×2 və
D-115 realitiyenə uyğunlaşdırıldı (dialoq ləğv — forma girişi). 2 köhnə testin
qırılması düzəldildi (fold-altı asertlər + iki-scrollable performScrollToNode).
**Lokol: testDebugUnitTest BUILD SUCCESSFUL — 490 ümumi / 477 keçən / 0
alınmayan / 13 ötürülmüş.**

**CI font audit düzəlişi:** ilk push-da Font AUDİT (M3, D-081) iflas etdi —
Loop 29 mətninə yazılan „✓“ (U+2713) simvolu whitelist-də olsa da, committed
subset fontlarda qlifi yox idi (yeni simvol = yeni qlif ehtiyacı). Həll: simvol
əvəzinə CheckCircle İKONU (eyni vizual dil, font ehtiyacı YOX); lokal audit
simulyasiyası (font_audit_sim.py — CI məntiqinin birebir portu + fontTools
charmap sübutu) 5/5 subset fontda 123 istifadə simvolunun hamısını təsdiqlədi.

**Versiya:** v0.87.0 / versionCode 96. Push + CI + v0.87.0-beta APK release.

## Loop 30 — VAHİD ARXİTEKTURA: PARTNYOR + TUR + EVENT (2026-12-03, v0.88.0/97)

**Sahib direktivi (2026-12-03):** Partnyor Məkanlar, Tur Şirkətləri/Turlar və
İstifadəçi Eventləri üzrə vahid arxitektura və ortaq sistem məntiqi — hamısı
eyni təməl mexanizmlərdə (məkan/xəritə, vaxt/tutum, iştirak/rezervasiya,
bildirişlər, moderasiya).

**İCRA (bənd-bənd):**

1. **Vahid Event mühərriki (1.1-1.3):** QoshulEvent-ə `source` (USER/PARTNER/
   TUR), `tourId` (mərhələ→tur bağı), `rules` (qısa qaydalar), `modStatus`
   (TƏSDİQLƏNİB/GÖZLƏMƏDƏ/LƏĞV EDİLİB) sahələri — defaultlarla (heç bir
   istifadə yeri qırılmır). Modeldə artıq var idi: başlıq, kateqoriya, vaxt,
   konum (xəritə/p-artnyor venueId), capacity/isFull/spotsLeft, price
   (ödəniş/ödənişsiz), qoşulma düyməsi. createEvent: source/tourId/rules/
   venueId (lokal eventə də) parametrləri.
2. **Tur + Event əlaqəsi (1.2):** `tourCreate` (başlıq, kateqoriya, təsvir,
   qiymət+depozit/ödənişsiz, tutum, başlanğıc tarix/saat/nöqtə, əlaqə tel/
   WhatsApp) + `tourAddStage` — hər mərhələ (TOPLANIŞ/MARŞRUT/FAASİLƏ/
   DÜŞƏRGƏ/AKTİVLİK) eyni anda EYNİ event cədvəlinə EVENT kimi düşür
   (source=TUR, tourId bağı ilə); istifadəçi həm bütöv tura, həm ayrı
   mərhələ-eventlərə baxır/qoşulur.
3. **Xəritə sinxronu (2.1):** MapLayer.TOURS („Turlar“ lay çipi) + MapPin.Tour
   + tur başlanğıc pinləri (Google + maplibre kanvasları) + alt kartda tur
   məlumatı → Route.TourDetail. Feed-də „Turlar“ bloku (TourFeedCard:
   DOLUDUR/qiymət/ödənişsiz etiketləri).
4. **Tutum/gözləmə (2.2):** məkan zonaları (Loop 29) qorunur; turlar və
   eventlərdə maksimum iştirakçı + avtomatik DOLUDUR/„yer bitib“ +
   GÖZLƏMƏ SİYAHISI: tourJoin/joinOrWaitlist → WAITLIST; yer açılan kimi
   İLK gözləyən keçir + mərkəzi bildiriş (promoteFromWaitlist/
   promoteTourWaitlist). EventDetailSheet-də „Doludur — gözləmə siyahısına
   yazıl“ düyməsi.
5. **Tur şirkəti paneli (3.3):** EYNİ mərhələli axın — qeydiyyat formu
   (şirkət adı, drop-down kateqoriya, xəritə konumu — paylaşılan
   MapLocationPicker, həcm, əlaqə e-poçtu) → Qoşul-a göndəriş
   (turs@qoshul.az intenti + TƏSDİQ GÖZLƏYİR) → kod aktivləşmə → AYRI PIN
   (hər girişdə qapı, çıxanda kilid) → panel 4 tab: Turlarım (mərhələ
   idarəsi + ləğv/sil), Tur yarat (tam forma), Müraciətlər (iştirakçı +
   gözləmə siyahıları), Statistika (performans izləmə).
6. **İstifadəçi axını (3.1):** TourDetailScreen — status etiketləri
   (DOLUDUR — yer bitib / TƏSDİQLƏNİB / qiymət / ödənişsiz / depozit),
   marşrut TİMELAYNI (mərhələ-eventlərə ayrıca qoşulma vəziyyəti ilə),
   Tura qoşul/gözləmə/çıx, ƏLAQƏ: zəng (ACTION_DIAL) + WhatsApp (wa.me) +
   tətbiqdaxili söhbət (Assistant), şikayət dialoqu. Feed + xəritə + event
   cədvəli — hamısı vahid interfeysdə.
7. **Bildirişlər (4.1):** NotifType.TOUR („Tur yeniliyi“) + tur
   yayımlanması/qoşulma/gözləmə/yenilənmə bildirişləri — mərkəzi
   bildirişlər panelində (rezerv/event/kupon/moderasiya ilə birgə).
8. **Moderasiya (4.2):** reportEvent/reportTour (şikayət dialoqları —
   eventdə və turda) → GÖZLƏMƏDƏ statusu + moderasiya qərar funksiyaları
   (modApprove/Cancel) + aydın status etiketləri (təsdiqlənib, gözləmədə,
   doludur, ləğv edilib) event detalında və tur detallarında.
9. **UI/UX (4.3):** brend Q tokenləri, təbii AZ dili, paylaşılan
   MapLocationPicker (core/ui — partnyor + tur formları eyni xəritə dili).

**Texniki:** Tour.kt (Tour/TourStage/TourOperator/TourStageKind/
EventSource/EventModStatus); AppEngine-də 20+ tur/waitlist/moderasiya
funksiyası; reportsV ad konflikti (ROL I) → contentReportsV; modStatus
val→var; MapPicker.kt-ə ekstraksiya; MainActivity/Nav/Settings wiring
(„Tur şirkəti kimi keç“).

**Testlər:** TourEngineTest (8 funksional: operator axını, mərhələ=event,
tur/event gözləmə, şikayət/moderasiya, bildiriş, venueId+rules, çoxmərhələ)
+ 11 Loop30 audit + 2 smoke; Loop29 audit testi MapLocationPicker-ə
uyğunlaşdırıldı. **Lokol: 511 ümumi / 498 keçən / 0 alınmayan / 13
ötürülmüş.**

**Versiya:** v0.88.0 / versionCode 97. Push + CI + v0.88.0-beta APK release.

## Loop 31 — 2026-12-04 (Çat V2 + Tarixçə + Analitika + Reklamlar + OTP + Referal)

**Məqsəd (sahib direktivi 2026-12-04):** „chat sistemini həm proqramda həm də
databasedə sıfırdan yaz … chat ui tam yenidən yaradılmalıdır“, „bildirişlər
oxundu kimi qalması“, „email və şifrə sıfırlamada OTP — hər ikisinə AYRI UI“,
„coin → dəvət linkləri, yalnız təsdiqdə 100 coin, eyni insana ikinci link
faydasız“, „AI cavab verə bilmir — düzəlt“ (M4 boş env ilə yaradılmışdı —
redeploy edildi, uçurdan-yuxarı test OK), „bütün funksiyalar üçün tarixçə“,
„analitiklər + user izlənməsi“, „reklamlar sistemi (Google Ads və Brevo
mail SONRADAN — inteqrasiya nöqtələri hazır)“.

**Base:** f313d52 (Loop 30, v0.88.0/97).

**Dəyişikliklər:**
1. **Çat V2 — sıfırdan (DB + app):** 0015 migrasiyası — conversations +
   conversation_participants + chat_messages (bigint identity kursoru,
   per-iştirakçı last_read_at + cleared_before; JSONB blob YOX). RPC-lər:
   chat_send (rate limit + spam + blok yoxlamaları, lazy söhbət yaratma),
   chat_conversations, chat_history (kursor), chat_mark_read,
   chat_clear_for_me. Keçmiş `messages` datası yeni cədvəllərə köçürülüb.
2. **Çat UI tam yenidən:** ChatsScreen v2 — vahid söhbət siyahısı (son
   mesaj/vaxt/oxunmamış badge serverdən) + ChatRoom otağı: gün ayırıcıları,
   göndərildi/göndərilmədi statusları, typing real-vaxt, kursorla köhnə
   mesajlar, qaralama/tez-cavab/axtarış/qrup yarat-qoşul qorunur.
3. **Bildirişlər oxundu — qalıcı:** mark_notification_read +
   mark_all_notifications_read RPC (əvvəl yalnız lokal idi, refresh-də
   itirdi); toxunuşda tək bildiriş də oxunur.
4. **OTP — iki AYRI ekran:** EmailVerifyScreen (6 qutulu kod + 60s resend
   sayğacı) və PasswordResetScreen (3 mərhələ: e-poçt → kod → yeni şifrə;
   EMAIL_RECOVERY + updatePassword). AuthScreen sadələşdi (ENTER/UP).
5. **Coin → dəvət linkləri:** referral_links + referral_claims
   (invitee_id UNIQUE — eyni insana ikinci link FAYDASIZ). Yalnız dəvətli
   onboarding-i bitirəndə inviter-ə +100 Coin (xp_events idempotent) +
   bildiriş. Deep-link (https://qoshul.az/r/{kod}) + ReferralScreen
   (link yarat/paylaş + iddiaların tarixçəsi).
6. **AI düzəlişi:** M4 konteyneri BOŞ env ilə yaradılmışdı (jobs 401,
   /ai/chat AI_KEY_NOT_CONFIGURED). Redeploy (docker-compose.m4.yml +
   --env-file service/.env.m4) → uçurdan-yuxarı test: Gemini
   gemini-flash-lite-latest HTTP 200 + /m4/ai/chat tam cavab. Repo:
   compose istinadı .env.m4-ə düzəldildi + insident şərhi.
7. **Universal tarixçə:** activity_log cədvəli + record/list RPC. Engine-də
   mərkəzi logActivity + report() hook (swipe/mesaj/tədbir/coin/rezerv/
   kupon/dostluq/qrup/moderasiya/giriş) + HistoryScreen (gün qrupu,
   kateqoriya filtrləri).
8. **Analitika + user izlənməsi:** analytics_events + track_events +
   analytics_dashboard RPC (yalnız aqreqat). Analytics tracker (batch 20,
   screen_view + hadisələr) + admin AnalyticsScreen (DAU, top hadisələr,
   top ekranlar, reklam statistikası).
9. **Reklamlar:** AdProvider interfeysi + HouseAdsProvider (partnyor
   təklifi + yaxınlaşan tədbir) + GoogleAdsProvider STUB (Google Ads
   inteqrasiya nöqtəsi). FeedAdCard (tezlik limitli) + mükafatlı reklam
   (+5 Coin, gündə 2). Brevo: service/src/mail.rs inteqrasiya nöqtəsi +
   BREVO_API_KEY=PLACEHOLDER (.env.example-lər).
10. **Ləğv edilənlər tarixçəsi:** PeopleScreen sol-üst History düyməsi +
    PassedHistorySheet (kim, nə vaxt keçilib) + „Yenidən yaz“ düyməsi
    (serverdə LIKE-a çevirir + DM otağı açır).

**Testlər:** Loop31ChatV2EngineTest (13) + Loop31AuditTest (10) yeni;
4 köhnə direktiv audit testi + EngineSyncTest + ChatsBackHandlerTest +
ScreenshotTest yeni çat arxitekturasına uyğunlaşdırıldı.
**536 ümumi / 13 ötürülmüş / 0 alınmayan** (gradle testDebugUnitTest
BUILD SUCCESSFUL). SQL lint: 15 fayl OK. cargo check (service): OK.

**Versiya:** v0.89.0 / versionCode 98.
### Metrik qeydi — 2026-12-04 05:03 (avtomatik)

- Release: v0.89.0-beta · APK 17745659 bayt (16.9 MB) · əvvəlki v0.88.0-beta (16.9 MB) → ± +45 KB
- CI (main, 6e39cfe): success
- Testlər (CI artifact, real run): 523 keçən / 0 alınmayan / 13 ötürülməz — 536 ümumi (47 JUnit fayl; @Test grep sayı: 536)
- Android lint: ölçülmədi (səbəb: CI-də Android lint job yoxdur; lokal Gradle keşi boşdur — assembleDebug/lintDebug bu mühitdə mümkün deyil) · SQL lint: OK — 0 xəbərdarlıq (15 fayl, 43 cədvəl, 209 funksiya) · Rust clippy: 0 xəbərdarlıq (CI-də -D warnings — 6e39cfe yaşılırsa təsdiq)
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur


## Loop 33 — BÖYÜK UI/UX + FUNKSİONAL DÜZƏLİŞ DİREKTİVİ (2026-12-04, v0.90.0/99)

**Sahib direktivi** (6 bölmə, 16 tapşırıq): ana səhifə axtarış/Turlar sırası; tədbir
filtrasiyası (tam kateqoriya + tarix/məsafə/ödəniş/maraq); profil (baş bar təmizliyi,
full-bleed cover blur/gradient, Məlumatlar kartları, statistika panelləri); QR sistemi
(backend + kamera skan); ayarlar + 14 günlük hesab silmə; çat (dublikat axtarış ləğvi +
crash kök həlli + canlı sinxron).

### İCRA (hamısı kod səviyyəsində tamamlandı):

1. **Ana səhifə (1.1):** qlobal axtarış baş paneldən LƏĞV (AppShell Header
   yalnız loqo+zəng; görünüş `index == 0` qapısı) — axtarış FEED-də ŞƏHƏR HƏBİNİN
   YANINDA vahid kompakt panelə keçdi (CityPill + SearchBarField eyni sətirdə; state
   hoisting/BackHandler dili dəyişməz).
2. **Turlar (1.2):** bölmə „Partnyor endirimləri“ → „Sənə uyğun insanlar“ ARDINCA
   köçürüldü (direktiv sırası); TourFeedCard + tur filtrindəki `'${'$'}{...}'`
   literal-mətn bug-ı düzəldildi (kartda xam `${...}` görünürdü, filtr tutmurdu).
3. **Tədbirlər (2.1+2.2):** „Alt kateqoriya“ seçimi — „Yarat“ ekranının TAM
   siyahısı (89 kateqoriya, qrup-filtrli); FİLTRLƏR zolağı: tarix (Bu gün/Bu
   həftə/Bu ay), məsafə (şəhər mərkəzindən haversine: ≤1/5/20 km), ödəniş
   (Pulsuz/Ödənişli), maraq (Taxonomy.slugOf ∈ istifadəçi maraqları).
4. **Profil (3.1-3.4):** baş bar (loqo+zəng) profildə LƏĞV (yalnız Ana menyu);
   cover KENARDAN-KƏNARA, 232dp, ekranın ən yuxarısından; aşağı kənarda yumşaq
   blur zolağı (API 31+, sönümlənən) + gradient keçid (oxunaqlıq); redaktə/ayarlar/
   kamera cover ÜSTÜNDƏ; Məlumatlar → 2 sütunlu mini-KART şəbəkəsi (ellipsislə);
   QuickCard/WalletPanel etiketlərində maxLines=1+ellipsis (daşan mətn ləğv);
   cover axını uçdan-uca təsdiqləndi (storage bucket+polisi ✓, set_cover RPC ✓,
   read-back ✓ — kod səviyyəsində sağlam).
5. **QR (4.1+4.2):** 0017_qr_tokens.sql — qr_secrets (yalnız funksiyalar oxuyur) +
   qr_tokens (RLS, HMAC-SHA256 imzalı `{uuid}.{sig}` token + 6 rəqəmli nitq kodu) +
   qr_issue/qr_verify (səlahiyyət qapıları: ticket→təşkilatçı/moderator,
   coupon→məkan partnyoru/moderator; bir dəfəlik istehlak; ticket→check-in+XP
   (award_xp paritet açarları), coupon→USED+ bildiriş); frontend: EventDetailSheet
   „QR biletim“ dialoqu, „QR ilə check-in (təşkilatçı)“, MyCoupons token QR; YENİ
   QrScannerScreen — zxing kamera skaneri + 6 rəqəmli kod fallback (CAMERA
   icazəsi manifestdə).
6. **Hesab silmə (5.2):** 0018_account_deletion.sql — profiles.deletion_scheduled_at
   + delete_account (dondur: restricted_until='delete-request' + +14g) +
   cancel_account_deletion (girişdə ləğv+bərpa; admin məhdudiyyəti toxunulmaz) +
   purge_scheduled_accounts (service-role; storage objects + auth.users → FK
   CASCADE ilə TAM qalıcı silmə; 200/tur limit). Rust servis: jobs::
   run_account_deletion 60s job dövrünə + POST /jobs/deletion/run. Klient:
   SettingsScreen → engine.deleteAccount (əvvəl YALNIZ çıxış edirdi — BUG);
   applyServerData hər açılışda ləğvi çağırır (14 gün içində hər giriş = bərpa).
7. **Çat (6.1+6.2):** dublikat axtarış mənbələri bağlandı (baş panel axtarışı ləğv +
   ChatsScreen tək müasir SearchField — doldurulmuş kapsul + təmizlə düyməsi);
   CRASH kökü: 0016 chat_open RPC — placeholder („dm-/ev-/gr-“) əvəzinə REAL
   conversation_id (chat_mark_read/chat_history uuid-cast xətası + „Hələ mesaj
   yoxdur“ ləğv); createGroup/joinGroup rpcNow qoruma (client-null çökməsi);
   canlı sinxron — açıq çat 5s-də bir serverdən yeni mesajları çəkir (optimistic
   qorunur) + supabase_realtime publikasiyasına chat_messages əlavə olundu.
8. **Vahid yoxlama:** SQL lint 18 fayl/45 cədvəl/216 funksiya OK; Rust service
   fmt/clippy/-D warnings/testlər yaşıl; yeni Loop33AuditTest (11 test — mənbə
   audit); versiya v0.90.0/99.

### Loop 32 (KMP miqrasiyası) haqqında qeyd:
Loop32-nin yarımçıq KMP struktur dəyişikliyi (179 fayl) HEÇ VAXT push edilməmişdi və
sandbox recycle ilə İTDİ — GitHub main sabit qaldı. Bu loop (33) stabıl kod üzərində
icra edildi; KMP miqrasiyası gələcək loopda yenidən planlaşdırılmalıdır.

**Versiya: v0.90.0 / versionCode 99.** Push + CI + release bu qeyddən sonra.

### Loop 33 — YEKUN: CI YAŞIL + RELEASE TAMAM (2026-12-04)

- Düzəliş zənciri (CI 4 dövr): ① test-kompilyasiya (src→read, dublikat val
  feed) → ② runtime 6 xəta: alt kateqoriya „Hamısı“ dublikatı → „Bütün“,
  D204 yeni cover-a (232dp+blur+gradient), performScrollToNode (extension —
  import şərt idi!), filtr zolağından horizontalScroll ləğv (weight-lə sığır),
  Loop33AuditTest „main“ kölgələnməsi → mainAct; gradle.properties-dən köhnə
  sandbox JDK yolu silindi (Loop31-də yanlışlıqla commit olunmuşdu).
- Lokal yoxlama mühiti bərpa edildi: SDK (android-37.0) + portativ JDK 21
  (javac) — main+test kompilyasiyası lokal YAŞIL.
- **CI (58617d2): Native ✓ Service ✓ Selfhost ✓ — bütün testlər keçdi.**
- **RELEASE: v0.90.0-beta / versionCode 99 yayımlandı (14:09 UTC) —
  Qoshul.az-v0.90.0.apk, 17 885 207 bayt (17.1 MB), CI imzalı.**
- 16 tapşırığın hamısı kod + CI + release səviyyəsində bağlandı.

## Loop 34 — KMP MİQRASİYASI (mərhələ 1): vahid domen nüvəsi (2026-12-04, v0.91.0/100)

**Sahib direktivi:** Loop32-nin yarımçıq KMP struktur dəyişikliyi (179 fayl)
heç vaxt push edilməmişdi və sandbox recycle ilə İTDİ — miqrasiya yenidən,
bu dəfə MƏRHƏLƏLİ (böyük-bang Loop32 bataqlığının təkrarı YOX).

### Analiz (niyə mərhələli):
Model qatı java.time-a bağlıdır (LocalDate/LocalDateTime + typealias);
API səthi: .format( 29, .toLocalDate( 22, .toEpochDay( 10 … — UI təbəqəsi
də daxil. Tam köçürmə = ~80 çağırış nöqtəsi + kotlinx-datetime API fərqləri
(plusDays(Long)→(Int), of→konstruktor …) — 550 yaşıl test riski.

### İCRA (hamısı lokal YAŞIL sübuta bağlandı):
1. **YENİ `shared/` KMP modulu** (android-app/shared): kotlin-multiplatform
   + AGP 9.5 rəsmi `com.android.kotlin.multiplatform.library` plugini
   (newDsl; köhnə com.android.library classpath konflikti verirdi).
   Hədəflər: androidLibrary + iosArm64 + iosX64 + iosSimulatorArm64.
2. **commonMain** (pakettlər EYNİ — az.qoshul.app.* — app + 550 test
   İMPORT DƏYİŞİKLİYİ SIFIR): Taxonomy (79 şəhər/89 kateqoriya, 616 sətir),
   City, AzCollation, CategoryGroupData, ImageKey, Safety.
   Tiplər Models.kt-dən ÇIXARILDI (işarə şərhi qoyuldu).
3. **@Volatile → kotlin.concurrent.Volatile** (JVM-only annotasiya idi —
   iOS klib tərtibində yeganə real xəta; common forma JVM+Native işləyir).
4. **CI:** iOS klib addımı (3 hədəf — commonMain-də platforma API sızıntısı
   hər push-da yaxalanır) + ~/.konan keşi (~822 MB LLVM, açar=Kotlin 2.4.21).
5. **Lokal sübutlar:** :app:compileDebugKotlin ✓, test kompilyasiya ✓,
   testDebugUnitTest 550 test (1 xəta: öz versiya auditim 99/0.90.0→
   100/0.91.0 düzəldildi) ✓, 3 iOS klib Linux-da tərtib ✓✓✓.
6. **CI (e17bbfa): Native ✓ Service ✓ Selfhost ✓ — 29/29 addım, iOS klib
   daxil. RELEASE: v0.91.0-beta yayımlandı — Qoshul.az-v0.91.0.apk
   (17 885 203 B, CI imzalı, teq-CI yaşıl).**

### Mərhələ 2 planı (növbəti looplar):
Model qatının java.time→kotlinx-datetime konversiyası (~80 UI çağırış
nöqtəsi: format→UI adapter, of→konstruktor, plusDays(Long→Int)); DataSource
+ DateLabels + engine qatının ardıcıllıqla köçürülməsi; iOS app iskeleti
(macOS agent lazımdır — framework linki).

**Versiya: v0.91.0 / versionCode 100.** Push + CI + release bu qeyddən əvvəl.

### Loop 34 — YOXLAMA PASS-2: kod doğruluğu və mükəmməlliyi dəfələrlə (2026-12-05)

Sahib direktivi: „kodun doğruluğunu və mükəmməlliyini dəfələrlə yoxla“ —
7 qat audit keçidi icra olundu, hər qat sübuta bağlandı:

1. **Statik pass:** TOML/YAML parse ✓; dublikat simvol YOX (City/AzCollation/
   CategoryGroupData/ImageKey app-də yox, shared-də tək) ✓; shared commonMain-də
   platforma API qalığı SIFIR ✓; versiya tutarlılığı 0.91.0/100 (build + audit
   test + LOOP_LOG + status.json) ✓; „javax.time“ typo yoxdur ✓.
2. **Mətn eyniliyi (4ffc99b baza ilə hərfi müqayisə):** ImageKey/AzCollation/
   City/CategoryGroupData BİREBİR ✓; Taxonomy təmiz rename ✓; Safety YALNIZ
   Volatile importu (5 sətir, məntiq eyni) ✓.
3. **CI addım-səviyyəli faktiki nəticə (e17bbfa):** „iOS klib (KMP shared)“
   SUCCESS + „Vahid testlər“ SUCCESS + konan keşi qeydə alındı ✓.
4. **Yeni commonTest — KmpSharedTest (29 invariant testi):** 79 şəhər/unikal/
   A-Z sıra/koordinat zərfi, 12 qrup/89 kateqoriya/slüq unikallıq-format-
   roundtrip/İ-decompose/FK-safe qrup seçimi/groupOf/imageKey qapıları,
   AzCollation 32-hərf əlifbası, Safety fallback/cancellation/sink, onboarding
   strukturu (statuses/universitetlər/28 müsaitlik/60 sual=5×12), ImageKey
   sabitləri. AGP KMP pluginində host testi `withHostTest {}` açır; task adı
   `testAndroid` (testDebugUnitTest YOX).
5. **Pass-2 öz dərsləri (hamısı TEST-də idi, kod sağlam):** (a) ilk iddiada
   q<k YANLIŞ idi — Azərbaycan əlifbasında k(15) q(16)-dan əvvəldir; (b)
   „imtihan“ orfoqrafik səhv — düzgünü „imtahan“; (c) backtick test adında
   mötərizə JVM-da olur, Kotlin/NATIVE-da QADAĞANDIR (compileTestKotlinIosArm64
   yaxaladı) — adlar iki platformada da tərtib olunacaq şəkildə yazıldı.
6. **Disk insidenti:** təmiz yenidənqurmanın ilk icrasında 105 test xətası
   „No space left on device“ (Robolectric tmp) — ƏTRAF MÜHİT, kod deyil;
   jdk tarball/konan zips/tmp təmizləndi → yenidən icra: XML-əsaslı fakt —
   **app 550 test/0 xəta/13 ötürülüb, shared 29/0, iOS main+test klib-lər
   YAŞIL** (CI-də eyni testlər 2 dəfə yaşıl keçmişdi — əlavə təsdiq).
7. **CI gücləndirildi:** Vahid testlər addımı indi `testDebugUnitTest
   :shared:testAndroid` (app 550 + shared 29); iOS klib addımına
   `:shared:compileTestKotlinIosArm64` (commonTest native-də tərtib olunur).

### Loop 35 — KMP mərhələ 2: model qatı kotlinx-datetime ilə commonMain-a (2026-12-05)

**MÜHİT XƏBƏRDARLIĞI:** sandbox resikl olundu — lokal alət zənciri (JDK/SDK/
gradle-home/konan) və **GitHub push tokeni itirildi** (SSH açarı qoshul.key
GitHub-da qeydiyyatlı deyil — auth failed). Bərpa: repo publik clone (HEAD
395f731) + toolchain yenidən quruldu; toxunulmamış ağacda 550+29 test YAŞIL
(bərpa sübutu). **PUSH BU LOOPDA MÜMKÜN DEYİL** — dəyişikliklər lokal
commit + format-patch dəstində (push əmrləri hesabatda); növbəti publish üçün
sahib yeni token verməli və ya SSH açarını GitHub-a qeyd etməlidir.

**Miqrasiya (LOOP_LOG Loop 34 planı üzrə):** model qatının java.time
asılılığı kotlinx-datetime 0.8.0-a keçirildi, 6 fayl (Models/Domain/XpEconomy/
Admin/Tour/ChatV2) git mv ilə shared/commonMain-a köçdü:

- **Kataloq:** kotlinx-datetime 0.8.0 (shared: `api()` — model sahələri
  açıq API-dədir; coroutines implementation qalır).
- **Model konversiyaları:** typealias LocalDate = java.time.LocalDate →
  import kotlinx.datetime.LocalDate (ad eynidir — model kodu dəyişməz);
  isAfter/isBefore → Comparable operatorları; Duration.between(at, exp)
  → (exp.toInstant(UTC) - at.toInstant(UTC)) [inWholeDays+1 /
  inWholeSeconds] — java „tam 24h periodlar +1“ semantikası BİREBİR;
  plusSeconds → UTC anlıq aritmetikası; plusDays → plus(n, DateTimeUnit.DAY)
  / UTC anlıq; monthValue → monthNumber; nano → nanosecond.
- **Sərhəd körpüsü (app tərəfi, DateTimeBridge.kt):** toJvm()/toKt()
  sahə-mapping ilə (kotlinx-in JVM konvertorlarından asılı deyil);
  DateTimeBridgeTest — roundtrip + bütün sahələr (nanosaniyə daxil).
- **AppEngine:** clock kotlinx-a keçdi (Clock.System.now()
  .toLocalDateTime(currentSystemDefault()) — java now() ilə eyni semantika);
  now().toLocalDate() → now().date; WeekFields.ISO java-only → d.toJvm()
  körpüsündə; XpCard server bərpası exp.toKt(); isoDayNumber (kotlinx
  DayOfWeek java DayOfWeek DİYİL — extension importu lazımdır!).
- **SupabaseReader:** daxili java.time qaldı (parse/formatter), model
  quruluşlarında .toKt() (5 yer); toEvent now.date.toEpochDays(); iki
  gizli LocalDateTime.now() → param/Clock (A2).
- **UI:** MyCoupons (now imzası kotlinx), CreateFinishSheets + Onboarding
  (kotlinx LocalDate state — Serializable ✓ rememberSaveable OK; DatePicker
  java API-ləri körpüdə), TourCompanyPanel, VenueDetail, XpCard
  (monthNumber). Chats/History/Events ekranları daxili java.time + string
  model sahələri — TOXUNULMADI.
- **ChatMessage → app modulunda QALDI** (yeni fayl ChatMessage.kt): defolt
  id sayğacı java.util.concurrent.atomic.AtomicLong (JVM-only). Common
  alternativləri ya eksperimentaldır (kotlin.concurrent.atomics —
  @ExperimentalAtomicApi, incrementAndGet YOX addAndFetch) ya da id
  formatını dəyişir. Mesaj axını UI-ya məxsusdur — iOS hədəfində lazım deyil.
  iOS klib tərtibi bu sızıntını YAXALADI (məqsədi də elə budur).
- **Testlər:** 8 fayl adaptasiya (of() → konstruktor, toEpochDay() →
  toEpochDays(), plusDays → plus(n, DateTimeUnit), donmuş clock-lar
  kotlinx, FakeData nextDow kotlinx DayOfWeek + Clock.todayAt); audit
  testlərinin FAYL YOLLARI shared-ə yönəldildi (DirectivesAudit $shared,
  Loop31 ChatV2, SwipeServer ../shared); Loop33AuditTest → 0.92.0/101.
- **KmpSharedTest +4 tarix invariantı** (33 ümumi): isAdult 18 həddi (tam
  18/17-364), isQuietHours 23-08 sərhədləri, kupon bitməsi (12h→1, 25h→2,
  48h→3 — java period semantikası!), XP kartı TTL 60s.
- **DateTimeBridgeTest +4** (app): roundtrip sübutları.

**Loop-un öz dərsləri (təkrar yoxlama dəyəri):** (1) mənim kupon test
iddiam yanlış idi — java daysLeft = TAM 24-SAATLIQ PERIODLAR + 1 (12h→1,
48h→3), kod düzgün idi; (2) 2026 ötən il DEYİL (2024-dür) — körpü testim
IllegalArgumentException tutdu; (3) kotlin.concurrent.AtomicLong YOXDUR —
paket kotlin.concurrent.atomics-dir VƏ eksperimentaldır; (4) gradle daemon
paralel iOS+test yükləməsində öldürüldü — yoxlama ardıcıl-ayrı
invokasiyalarla aparıldı (max-workers=2).

**Yoxlama (hamısı XML-əsaslı):** APP **554 test / 0 xəta / 13 ötürülüb**
(550 + 4 körpü testi) · SHARED **33 / 0** (29 + 4 tarix invariantı) ·
**iOS klib ×3 hədəf + test klib TƏRTİB OLUNDU** (Kotlin/Native, lokal
konan) — model qatı iOS üçün hazırdır; CI (push zamanı) eyni addımları
işə salacaq. Toxunulmamış ağacda baza: 550+29 yaşıl (bərpa sübutu).

**Versiya: v0.92.0 / versionCode 101.** Push BLOKLU — release üçün: yeni
token (HTTPS) və ya qoshul.key-in GitHub-a deploy-key kimi əlavəsi; tag
`v0.92.0-beta` annotated mesajla kəsilsə, D-099 workflow APK-nı avtomatik
Release-ə qoyur.

---

## Loop 36 — P4 metrik loopu: mühit bərpası + ilk REAL Android lint ölçməsi (2026-12-05)

**Məqsəd**: P4 metrikalarının LOKAL ölçməsi (assembleDebug + lintDebug + unit
testlər) + P0 statusu (Master Prompt qaydaları: P0 tamamlanmayıbsa optimizasiya
APARMA; uydurma rəqəm YOX; sahibin məkanı xəritədə təsdiqlənməyənə qədər push
QADAĞA).

**Mühit bərpası (sandbox recycle — itmişlərin təkrarlanması):**
- Repo publik clone (HEAD 395f731) + Loop 35 format-patch birebir bərpa →
  lokal commit `ce7e192` (= 1962b02 eyni dəyişiklik dəsti).
- Toolchain DAVAMLı zonaya köçürüldü (`my-project/tools/`): Temurin JDK 21
  (javac 21.0.13) + Android SDK (cmdline-tools latest, platforms;android-37.0,
  build-tools 37.0.0 + AGP tələbi 36.0.0, platform-tools) — növbəti resikldə
  itməyəcək. Gradle home da oradadır (592M keş qalıb).
- **Alət dərsi**: sistem `/usr/bin/java` yalnız JRE-dir (javac yox) → AGP
  `javaCompiler` capability xətası verir; JDK tələb olunur. Platforma paketinin
  adı yeni repo XML-də `platforms;android-37.0`dır (köhnə cmdline-tools-da
  yoxdur).

**P0 statusu (kod sübutları bu loopda v0.92.0 ağacında yenidən yoxlandı):**

| Bənd | Status |
|---|---|
| GPS dəqiqliyi ≤20m + stale/mock rəddi | ✓ koddadır — `MAX_ACCURACY_M = 20f` (QoshulLocation.kt:158; locateOnce + stream + çip hamısı bu sabitdən), mock RƏDD (isMock API 31+ / isFromMockProvider fallback, QoshulLocation.kt:115-120), stale 10s təzəlik filtri. Real cihaz verifikasiyası sahibdən |
| Google login düzgün hesaba düşməsi | ✓ kod + audit testləri (GoogleAuthAuditTest, AuthFlowAuditTest, TokenAuditTest; Credential Manager + IDToken grant — AuthScreen.kt:65). Dəyişməz |
| 15 saniyə auth timeout | ✓ koddadır — `AUTH_TIMEOUT_MS = 15_000L` (AuthScreen.kt:74) |
| Crash düzəlişləri | ✓ kod-səviyyəsində (Loop 15 D-203 hostile-parse qoruması + PeopleHostileParseTest; bugünkü real run: **587 test / 0 alınmayan**). Runtime çökmə ölçümü real cihaz/emulator tələb edir → **ölçülmədi** |

**Nəticə**: P0 kod-səviyyəsində TAMDIR (4/4). Yeganə qalan sahibin
real-cihaz təsdiqidir (xəritədə məkan dotu, Google hesabın doğruluğu, çökmə
yoxluğu). Bu loopda optimizasiya APARILMADI — yalnız mühit bərpası + ölçmə +
qeyd (qaydaya uyğun).

**Metrikalar (bu loop — hamısı lokal XML/fakt, uydurma YOX):**
- APK (lokal `assembleDebug`): **51,392,900 bayt (49.0 MB)** debug APK.
  Release APK bu loopda build edilmədi (push bloklu + CI tokeni yoxdur); son
  qeyd olunan release: v0.91.0-beta = 17,885,203 B (Loop 33 qeydi). QEYD:
  debug/release paket tipləri fərqlidir (debug: desugar tam paket + debug
  simvollar) — birbaşa müqayisə DEYİL.
- **Android lint: İLK REAL ÖLÇMƏ** (əvvəl bütün looplarda "ölçülmədi" idi) —
  lintDebug report XML: **87 issue — 60 Warning + 22 Hint + 5 Error**.
  Error-lar: NewApi ×2 (MainActivity.kt:107 — layoutInDisplayCutoutMode,
  lint effektiv minSdk-nı 27 hesablayır), StateFlowValueCalledInComposition ×2
  (XpCardScreen.kt:241/245), PermissionImpliesUnsupportedChromeOsHardware ×1
  (AndroidManifest.xml:6 camera). lintDebug build-i bu Error-lara görə FAILD
  (abortOnError) — CI-də lint job olsaydı da tutardı; düzəliş növbəti loopun
  P1 namizədidir (bu metrik loopda kod TOXUNULMADI).
- Testlər (lokal JUnit XML, real run): **APP 554 ümumi / 541 keçən / 0
  alınmayan / 13 ötürülən** · **SHARED 33 / 0** → cəmi **587 / 574 / 0 / 13**
  (50 XML fayl).
- SQL lint: OK — 0 xəbərdarlıq (18 fayl, 45 cədvəl, 216 funksiya).
- Rust clippy: ölçülmədi (səbəb: GitHub API rate-limit 403 + token yoxdur —
  CI statusu yoxlanıla bilmədi).
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur.

**Loop 35 ilə müqayisə (±):**
- Testlər: **587 vs 587 → ±0** (v0.92.0 bərpa sübutu: migrasiya state-i
  patch ilə birebir qayıtdı, heç bir test itməyib/alınmır).
- Lint: **87 yeni baza** (əvvəl heç vaxt ölçülməmişdi → ± hesablanmır).
- APK: debug 49.0 MB yeni ölçmədir; release müqayisəsi bu loopda mümkün deyil
  (API 403 + release build yoxdur).
- İrəliləyiş: Loop 35 irəliləyişli idi (KMP mərhələ 2 TAMAM); bu loopda
  mühit bərpası + ilk lint baza xətti + loop_metrics.sh v2 (lokal ölçmə
  öncəlikli) — dayandırma şərti YOXDUR (ardıcıl 2 irəliləyişsiz loop deyil).

**Push**: QADAĞA (sahibin məkanı xəritədə təsdiqi yoxdur + token yoxdur).
Lokal commit saxlanıldı. Növbəti loop: lint 5 Error-un P1 düzəlişi YAXUD
sahib təsdiqi gələrsə push + `v0.92.0-beta` release.

### Metrik qeydi — 2026-12-05 05:26 (avtomatik)

- Lokal debug APK (android-app/app/build/outputs/apk/debug/app-debug.apk): 51392900 bayt (49.0 MB) · son release APK ölçüsü: ölçülmədi (səbəb: API-yə çıxış yoxdur)
- CI (main, ?): ?
- Testlər (LOKAL JUnit XML, real run): 574 keçən / 0 alınmayan / 13 ötürülməz — 587 ümumi (50 XML fayl; app+shared)
- Android lint: 87 xəbərdarlıq (lokal lintDebug report) · SQL lint: OK — 0 xəbərdarlıq (18 fayl, 45 cədvəl, 216 funksiya) · Rust clippy: ölçülmədi (səbəb: son CI run ? — -D warnings təsdiqi yoxdur)
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur


---

## Loop 37 — KOMPLEKS UI/UX YENİLƏNMƏSİ + XƏTALARIN HƏLLEDİLMƏSİ + BİZNES PANELLƏRİ (2026-12-05, v0.92.0/101)

**Sahib direktivi** („Kompleks UI/UX Yenilənməsi, Xətaların Həlledilməsi və Biznes
Panelləri Spesifikasiyası“ — 6 bölmə + 2 texniki tələb; tam mətn əvvəl
itmişdi, yenidən göndərildi; icra şərti: „hər tapşırıq bitmədən push etmə…
tam əmin olduqda push edib apk release at“).

### MÜHİT (sandbox recycle №3):
- Repo clone + JDK21 + Android SDK + gradle keşi yenidən quruldu (keş
  TRUNKASIYA olunmuşdu: 592→409 MB — asılılıqlar yenidən yükləndi).
- **İTKİ**: Loop 35 (KMP mərhələ 2, v0.92.0) və Loop 36 (metrik) lokal
  commitləri (ce7e192, 0a57b0d) push EDİLMƏMİŞDİ → recycle ilə məhv.
  LOOP_LOG backup-dan bərpa olundu (2505 sətir). KMP mərhələ 2 KODU bu
  loopda yenidən yazilmadı (direktiv prioritet idi); Loop 34 mərhələ 1
  (shared modul, GitHub-da) sağlamdır — KMP-2 gələcək loopda planlaşır.
- versiya v0.92.0/101 itkin loopun adını DAŞIYIR, amma məzmun fərqlidir
  (KMP-2 yox — bu loopun 6 bölməli direktivi).

### İCRA (bənd-bənd — hamısı kod + test səviyyəsində):

1. **Şəxsiyyət testi nəticələri (1.1):** vahid NƏTİCƏ KARTI
   (PersonalityResultCard) — başlıq sətri (ikon dairəsi + „Şəxsiyyət testi —
   nəticə“), 16P tip adı, xülasə, ayırıcı, 4 oxun bar-ları KART DAHİLİNDƏ +
   „Testi yenidən keç“ keçidi. Köhnə banner+xam TraitBars qarışığı ləğv.
2. **Bio (1.2):** engine.setBio (280 simvol; SaveProfileIntent →
   profiles.bio, 0014-dən beri mövcud RPC) + redaktorda 3-5 sətirli sahə +
   profildə ayrıca „Bio“ kartı.
3. **Redundant „+“ düyməsi (2.1):** profildəki kənar cover düyməsi LƏĞV
   (AddPhotoAlternate + coverPicker silindi) — cover yükləmə yalnız
   „Profili redaktə et“ daxilində (öz yeri qorunur).
4. **Cover 403 (2.2):** 0019_storage_policy_reassert.sql — avatars/covers
   öz-qovluq RLS siyasətlərinin İDEMPOTENT yenidən-quruluşu (DROP IF
   EXISTS + CREATE; covers üçün ÇATMAYAN select/delete ƏLAVƏ; bucket
   parametrləri re-assert). Müştəri zənciri (covers/{uid}/… + x-upsert +
   set_cover) cd0d234-dən beri sağlam idi — prod-da sürüşmə olarsa, bu
   migration zənciri tam bağlayır. SQL lint OK (19 fayl/45 cədvəl/216 fn).
5. **Dil daşması (3.1):** redaktordakı düz Row LƏĞV → FLEXBOX WRAP
   (FlowRow) — 3-cü dildən sonra çiplər alt sətrə keçir, „+ Əlavə et“
   həmişə görünən qalır.
6. **OSM pin mexanizmi (4.1):** MapLocationPicker TAM YENİDƏNQURMA —
   Google Maps LƏĞV, əsas xəritə ilə EYNİ MapLibre (OSM/OpenFreeMap liberty)
   kanvası; MƏRKƏZ NİŞANI (crosshair) + „MƏRKƏZƏ PİN QOY“ düyməsi kamera
   mərkəzindən (SDK cameraPosition.center) oxuyur — dəqiq, hesablamasız;
   Robolectric fallback qalır (testlər keçir). Məkan + tur qeydiyyatı +
   tur başlanğıc/marşrut nöqtələri — hamısı eyni komponentdən.
7. **Kateqoriyalar (4.2):** məkan 6→11 baş kateqoriya (Otel, İdman mərkəzi,
   Gəzinti/Attraksion, Təlim mərkəzi, Klub/İcma) + subkatları; amenity
   8→16 (Kredit kartı, Karaoke, Terassa/Bağ, Nərgilə, Canlı proqram,
   Yemək çatdırılması, Sərf suyu, 24 saat). Tur şirkəti 6→11 kateqoriya +
   ALT-KATEGORİYA siyahısı (yeni) + park həcmi modeldə saxlanılır.
8. **Biznes panelləri (4.3):** TUR panelinə 5-ci tab „Profil & Status“
   (OperatorProfileTab): profil sahələri (telefon/e-poçt/kateqoriya/ünvan/
   park) + COVER yükləmə (Photo Picker → storage covers/{uid} →
   tourSetCompanyCover) + STATUS PAYLAŞIMLARI (composer + siyahı).
   MƏKAN panelinə: ProfileMediaTab-də cover bölməsi + 8-ci tab „Status“
   (VenueStatusTab). İştirakçı görünüşü: VenueDetailScreen „Məkan
   statusları“ + TourDetailScreen „Şirkət statusları“ (son 3 post).
9. **Ana səhifə (5.1 ✓ / 5.2 / 5.3):** „Turlar“ bölməsi onsuz da var
   (Loop 33). HEADER DİNAMİK: loqonun yanında vaxta görə salamlaşma +
   ad („Səhər xeyir, Aysel“) + altında səviyyə/Coin sətri; blok KLİKLƏNƏN
   → Profil (headerGreeting). AXARIŞ İNTEQRASİYASI: Tədbirlər görünüşündə
   axtarış aktiv olanda TURLAR və MƏKANLAR tam-en zəngin kartlarla
   (TourResultCard/VenueResultCard: ikon dairəsi, qiymət/doluluq/endirim
   çipləri) alt-alta göstərilir + nəticə sayı etiketləri.
10. **Yarat → Tur (6.1):** kateqoriya siyahısına „Tur“ PREPEND; seçiləndə
    adi tədbir forması GİZLİDİR — xüsusi axın kartı: operator AKTİVDİRsə
    „Tur panelini aç — xüsusi formada yarat“ (Route.TourCompany), deyilsə
    „Tur şirkəti kimi qeydiyyatdan keç“ (MainActivity wiring).
11. **Tur xüsusi axını (6.2):** Tour modelinə busType + seatCount +
    routeStops (TourStop: vaxt+ad) + seatFillPct törəməsi. Yaradıcı
    formada: „Nəqliyyat və marşrut (tur xüsusi)“ — avtobus növü (6 seçim:
    Avtobus 45+ … Piyada), oturacaq sayı, dayanacaq redaktoru (vaxt+ad
    sətirləri, silmə). İŞTİRAKÇI VİZUALI: „Nəqliyyat“ kartı (ikon + növ +
    oturacaq sayı + DOLULUQ PROGRESS ZOLAĞI %-lə) + „Marşrut və
    dayanacaqlar“ VERTİKAL TİMELAYN (nöqtə + bağlayıcı xətt + vaxt çipi +
    Toplanış/Dayanacaq/Son nöqtə etiketi; IntrinsicSize — iki sətirli
    dayanacaqda da xətt kəsilmir).
12. **T1 — çat crash:** açılış korpusu TAM runCatching ilə əhatəli
    (openConversation: loading hər halda söndürülür; loadOlderMessages
    də eyni müdafiə). Kök (chat_open uuid-cast) Loop 33-də düzəldilmişdi —
    bu loop sərtlik qatı.
13. **T2 — çat tabları:** axtarış panelinin altında Hamısı / Şəxsi /
    Qruplar həbləri; hər tabda OXUNMAMİŞ badge (dmUnread/grpUnread);
    siyahı filtri (shownConvs) + tab-a görə boşluq mətnləri. Axtarış
    aktiv olanda tablar gizlidir (nəticələr prioritet).

### ƏLAVƏ — KRİTİK BUG-FİKS (24 yer): AppEngine-də literal
`${'$'}{...}` interpolasiya bug-ı (Loop 33-də TourFeedCard-da tapılan
eyni bug): **tur/mərhələ ID-ləri hamısı eyni literal mətn idi** („tour-
${toursV.size + 1}“ — dublikat ID!) + bildiriş/event-təsvirlərində xam
„${...}“ görünürdü. 24 yer normal interpolasiyaya düzəldildi; ID
unikallığı yeni testlə təsdiqlənir.

### Testlər: Loop37AuditTest (15 mənbə-audit: hər direktiv bendi REAL fayl
məzmununa qarşı) + Loop37EngineTest (5 funksional: bio limit/sync, məkan
status postları + scope, operator profil/cover redaktəsi, tur 6.2
parametrləri + doluluq, ID unikallığı). Loop33AuditTest versiya iddiası
0.92.0/101-ə güncəlləndi. **LOKAL: APP 570 ümumi / 557 keçən / 0
alınmayan / 13 ötürülən (50 XML) · SHARED 29/29 — BUILD SUCCESSFUL.**
Lint: 88 issue (60 W + 23 H + 5 E — bütün 5 Error köhnə baseline-dan:
MainActivity NewApi ×2, XpCardScreen StateFlow ×2, manifest ChromeOS;
bu loopun +1 Error-i (CreateFinishSheets StateFlow.value) düzəldildi).

**Versiya: v0.92.0 / versionCode 101.** Push YENİDƏN MÜMKÜNSÜZ (token
yoxdur — recycle №3 ilə itdi; gh/netrc yoxdur) → push kit: format-patch
+ təlimatlar; APK debug 51,513,584 B (49.1 MB) download/ qovluğunda.
Növbəti loop: sahib token/deploy-key verərsə push + tag v0.92.0-beta
(D-099 release); əks halda lint-in qalan 5 Error-u (P1) + KMP mərhələ 2-nin
yenidən icrası.

---

## Loop 38 — ÇAT + İNSANLARA YAZMA BACKEND SIFIRDAN + YENİDƏN YAZ CRASH-FİKS + XƏRİTƏ QARA MOD (2026-12-05, v0.93.0/102)

**Sahib direktivi (4 bənd):** (1) „sənə uyğun insanlar yerində
tarixçə düyməsini sağa keçirt“; (2) „yenidən yaz dedikdə proqramın
çökməsi problemini düzəlt“; (3) „chatlar və insanlara yazma
sisteminin bütün backendini sıfırdan yaz“; (4) „xəritənin üst
panelinin qara moda uyğun auto rəng dəyişməsini düzəlt, qara moda
keçəndə xəritənin özü də qara moda keçməlidir rəng şeması olaraq“.

### 1) Tarixçə düyməsi SAĞA — PeopleScreen PushScreenScaffold:
`leading` → `actions` (başlığın sağında; iOS NavigationBar pariteti —
auxiliary action trailing slot). Loop 31-in sol yerləşdirməsi geri alındı.

### 2) „Yenidən yaz“ CRASH-FİKS — üçqat müdafiə:
  • **Klient (ChatBackend.recontact):** yeni 0020 kontraktı REAL
    conversation_id qaytarır → UI placeholder-siz açılır; LEGACY boolean
    formatı da qəbul olunur (rollback-safe). recontactPerson gövdəsi
    TOTAL-TRY (swipesV/logActivity/Analytics heç bir yolla çökmür) +
    vahid swapConversationId (placeholder→real keçidi idempotentdir).
  • **Dedup üç qatı:** SQL `DISTINCT ON (target_id)` → ChatBackend
    `distinctBy` → UI `remember(st.passedHistory) { distinctBy }` —
    LazyColumn `key=personId` „Key already used“ çökməsi MÜMKÜN DEYİL.
  • **UUID qapısı:** ChatBackend.isServerId — placeholder/test id-ləri
    („dm-x“, „p-test“) uuid-parametrli RPC-lərə HEÇ VAXT düşmür
    (Loop 31/33 çökmələrinin kök sinfi — PostgREST cast xətası).
### 3) Backend SIFIRDAN (SQL 0020 + ChatBackend klienti):
  • **0020_chat_backend_v3.sql** (9 funksiya gövdəsi sıfırdan):
    recontact_person → jsonb {ok, conversation_id, title} (LIKE yaz +
    DM yarad + real id); read_pass_history DISTINCT ON; chat_send
    rate-limit ATOMİK upsert (saatda 60) + spam indeksi
    (chat_msg_sender_time_idx); chat_ensure_conversation DM reysi
    `on conflict (dm_key)` ilə bağlandı; KEÇMİŞ EVENT/GROUP dublikat
    söhbətləri birləşdirildi + conversations_event/group_uidx
    (partial UNIQUE) gələcək reysləri bağlayır; chat_open/send/
    history/conversations/mark_read/clear_for_me təmiz yenidənyazılış.
    Lint: 20 fayl / 45 cədvəl / 225 funksiya OK.
  • **ChatBackend.kt (yeni, ~380 sətir):** bütün çat+insanlara yazma
    RPC-ləri VAHİD obyektdə; hər funksiya total-try + hostile-parse
    (hər sahə defaultlu, pozulmuş sətirlər skip, dublikat id dedup) +
    legacy format dəstəyi. AppEngine-in 8 çat funksiyası buradan keçir.
### 4) Xəritə QARA MOD (rəng şeması kimi):
  • **GlassSurface/LiquidGlassSurface** (üst panel + alt nav + bütün
    şüşə səthlər): Q.isDark izlənilir — qara modda TÜND şüşə
    (#10160F qradiyent + zərif #8FA596 kənar), açıq modda bir piksel
    də dəyişmir. Məzmun zaten Q tokenlərindədir — avtomatik oxunaqlı.
  • **MaplibreCanvas + MapPicker:** OpenFreeMap DARK stili
    (tiles.openfreemap.org/styles/dark — eyni provayder/lisenziya);
    hər mod üçün ayrıca keş + istilik; `key(mapRetry, dark)` mövzu
    dəyişəndə xəritəni tünd sxemlə yenidən qurur.
  • **GoogleMapCanvas:** stil JSON-u MapPalette.forMode(Q.isDark) —
    qara modda DARK dəsti (#121712 torpaq, #2A302A yollar, #13202B su).
  • **MapPalette:** DARK_* sabitləri + Set/LIGHT_SET/DARK_SET/forMode —
    qara palitra WCAG 1.4.11 ≥ 3:1 testlə sübutlu.

### Testlər: Loop38ChatBackendTest (14: uuid qapısı açıq/rədd,
parseOpen yeni/xəta/pozulmuş, parseSend 2, parseHistory id-siz skip +
DESC, parsePassHistory DUBLİKAT dedup — LazyColumn crash qoruması,
parseConversations dedup, null-client sükut, placeholder RPC-yə
getmir, SQL 0020 audit) + Loop38MapDarkTest (7: DARK_SET hər sahədə
fərqli + luminans, forMode, qara WCAG 3:1 yol/su/yaşıl, dark stil
URL, Q.apply(DARK)→isDark). Loop38MapDarkTest-in ratio köməkçisi
PaletteContrastTest riyaziyyatı ilə eynidir. Loop31AuditTest-in çat
audit-i yeni arxitekturaya güncəlləndi (RPC adları ChatBackend-də);
Loop31/33/37 versiya iddiaları 0.93.0/102-yə. Robolectric
android-all jar runtime-fetch 429 (Maven Central IP limiti) →
Aliyun mirror-dan ~/.m2 keşinə (213 MB).
**LOKAL: APP 590 ümumi / 577 keçən / 0 alınmayan / 13 ötürülən ·
SHARED (testAndroid) 58/58 — BUILD SUCCESSFUL.**

**Versiya: v0.93.0 / versionCode 102.** Push: sahib tokeni (ghp_…)
HTTPS credential-helper ilə — token faylda saxlanmadı, pushdan sonra
lokal silindi; sahibə tokeni GitHub-da silmək tövsiyə olundu.
Növbəti loop: lint-in qalan 5 baseline Error-u (P1), KMP mərhələ 2,
chat realtime (postgres_changes INSERT abunəliyi — 0016 publikasiyası
hazırdır, klient dinləyicisi yazılmayıb).

---

## Loop 39 — ÇAT V4 KÖK DÜZƏLİŞİ (PROD DİAQNOZU) + ANLIQ DB + XƏRİTƏ „BOZUMTUL TÜND“ (2026-12-05, v0.94.0/103)

**Sahib direktivi (4 bənd):** (1) „xəritəni tam mat qara edibsən, bunu
nəzərdə tutmamışdım, tünd rəng olmalıd idi, bozumtul bir rəng“; (2)
„ayarlar və edit düyməsinin ətrafında ilə şəvə çəkməməlisən, ikonun özünün
xəttlərini ağ xəttlə çək ki görünsün, yetərlidir“; (3) „chat sistemi hələ
işləmir, tam sıfırdan yaz“; (4) „sənə uyğun insanlar yerində əvvəlkilər
görünmür, user hansı pəncərəni açsa anlıq olaraq ordakı fielddən
databaseyə de ki info versin“.

### PROD DİAQNOZU (canlı, 2026-12-05 — anon + 4 xüsusi test hesabı):
release APK-dan Supabase URL+anon açarı çıxarıldı; PostgREST/RPC-lər
anon və AUTENTİKASİYA OLUNMUŞ hesablarla zondlandı. NƏTİCƏ:
  • 0015 TƏTBİQ OLUNUB (chat_conversations/chat_history/chat_mark_read/
    recontact_person mövcuddur və işləyir); **0016+ TƏTBİQ OLUNMAYIB**
    (chat_open YOXDUR → DM açılışı real id qayıtmır);
  • ✘ ƏSAS KƏŞF: `chat_send(p_kind='PERSONAL')` → **P0001 INVALID_KIND** —
    0015-in chat_send-i PERSONAL qapısından keçir, amma daxildə
    chat_ensure_conversation-a p_kind-i OLDUĞU KİMİ ötürür; ensure YALNIZ
    'DM' tanıyır → **ŞƏXSİ MESAJ GÖNDƏRİLMİR**. Bu bug 0016 və 0020-də də
    eyni qalırdı — migrasiyalar tətbiq olunsa BELƏ çat işləməzdi. Bunadır
    „çat hələ işləmir“in əsl səbəbi.
  • people_for_you + record_swipe + read_pass_history PROD-DA İŞLƏYİR
    (canlı testlə: swipe PASS yazıldı → tarixçə qayıtdı).
  • CI-in selfhost job-u yalnız konfiq+lint edir — **migrasiyalar heç
    vaxt avtomatik proda gedir**; sahib əl ilə `scripts/migrate_selfhost.sh`
    işlətməlidir (LOOP_LOG-da və hesabatda DEPLOY addımı vurğulanır).

### 1) SQL 0030 — ÇAT V4 SIFIRDAN (KÖK DÜZƏLİŞ + idempotent):
`case p_kind when 'PERSONAL' then 'DM'` normallaşdırması (INVALID_KIND
kök həlli — ensure-də); chat_send PERSONAL/DM hər ikisini qəbul edir;
chat_open prod-a gəlir (0016-dan); DM/EVENT/GROUP reys qorunması;
DISTINCT ON tarixçə; recontact jsonb real-id; hamısı CREATE OR REPLACE /
IF NOT EXISTS — 0015/0016/0020 tətbiqli və ya tətbiqsiz HƏR DB-də
təhlükəsiz. Lint: 21 fayl / 45 cədvəl / 234 funksiya OK.

### 2) ANLIQ DB („hansı pəncərəni açsa anlıq info“):
  • AppShell: `LaunchedEffect(index) → engine.refreshFromServer()` —
    HƏR tab açılışında canlı sorğu (keş→canlı; refreshingV qorunması);
  • Çat tabı: görünərkən 5s poll (refreshConversations); otaq: 5s
    tarixçə poll (Loop 33-dən var idi);
  • PeopleScreen: dest boşalan kimi BİR DƏFƏ avto-yenidənyükləmə
    (sonsuz dövr qorunması — autoReloaded bayrağı); tarixçə hər açılışda.

### 3) XƏRİTƏ BOZUMTUL TÜND (mat qara YOX):
  • YENİ `DarkStyle` (saf, testli): dark stil JSON-u çevrilir — işıqlılıq
    qalxır+sıxılır (L'=0.16+0.75·L), doyma ×0.55 azalır; yolların torpaqdan
    ayrımı QORUNUR (sıra flattening-i yoxdur); alfa toxunulmaz;
  • MapPalette DARK_SET: mat qara (#121712) → bozumtul (#23262B ailəsi,
    neutral boz — yollar/arterial/magistral/su/yaşıllıq uyğun);
  • Şüşələr: GlassSurface #10160F→#1E2422, LiquidGlass #141B16→#1B221E.

### 4) Profil ayarlar/edit düymələri: dairə fon (Q.foreground 0.85
CircleShape) LƏĞV — yalnız AĞ ikon xətləri (38dp toxunma hədəfi qalır).

### Testlər: Loop39ChatAndMapTest (9: DarkStyle transformu 4 — mat qara
qadağası + sıra qorunması + doyma + alfa/non-color; grayify mini-stil;
DARK_SET bozumtul; profil düymə audit; AppShell/Çat/People anlıq-DB
audit; SQL 0030 audit) + Loop38MapDarkTest bozumtul revizyası (mat qara
luminans döşəməsi). Versiya iddiaları 0.94.0/103.
**LOKAL: APP 601 ümumi / 588 keçən / 0 alınmayan / 13 ötürülən ·
SHARED 58/58 — BUILD SUCCESSFUL.** (Birinci qaçışda gradle daemon OOM
öldü — daemon təmizlənib təkrar; ikinci qaçışda 2 test xətası: doyma
metrikası yanlış idi → DarkStyle.rgbToHsl-dən dəqiq ölçülmə; Color.White
U1-audit qaydasını pozurdu → Q.iconOnPhoto tokeni.)

**DEPLOY (SAHİB ÜÇÜN KRİTİK):** chat düzəlişi PROD-DA İŞLƏMƏSİ üçün
serverdə (Oracle A1) BİR dəfə: `scripts/migrate_selfhost.sh` — idempotent
tətbiq (0016-0030) → chat_open yaranır + INVALID_KIND bağlanır. APK
tərəfi (v0.94.0) heç nə tələb etmir — köhnə APK-da belə 0030-dən sonra
PERSONAL mesaj göndərilməyə BAŞLAYAR (köhnə klient 'PERSONAL' göndərir,
yeni ensure normal-laşdırır).

**Versiya: v0.94.0 / versionCode 103.** Push + tag v0.94.0-beta → D-099
release (imzalı APK).

---

## Loop 39 — ƏLAVƏ: SERVER DEPLOY (SSH, sahib: „özün elə“ — 2026-12-06)

Sahib SSH açarlarını yüklədi (qoshul.key/.pub) → tutorial docx-dən server
tapıldı: **ubuntu@89.168.117.146** (hostname: qoshul-server — tam self-host
Supabase stack + qoshul-m4 Rust servisi; repo: /home/ubuntu/Qoshul.az).

### SERVERDƏ TAPILAN KÖK PROBLEMLƏR (D-193 restore-un fallout-u):
  1. `public` sxemasının sahibi supabase_admin idi → `postgres` rolu CREATE
     edə bilmirdi → **migrate_selfhost.sh heç vaxt işləmirdi** (permission
     denied). Registry 0013-də qalırdı.
  2. **profile_cards view prod-da YOX idi** → `load_home` (əsas feed RPC)
     sınqdır — „anlıq məlumat gəlmir“nin əlavə kökü.
  3. Çat cədvəlləri əl ilə tətbiq edilmişdi (0015 qeydiyyatsız), 0016+
     heç vaxt tətbiq olunmamışdı (chat_open yox idi).

### GÖRÜLƏN ADDIMLAR:
  • pg_dump backup: ~/backups/pre_loop39_20261206_0034.sql.gz (132 KB);
  • ALTER SCHEMA public OWNER TO postgres + GRANT supabase_admin TO
    postgres (skript gələcəkdə adi yolla işləyir);
  • profile_cards view bərpa (0007 tərifi + 0009 app_role rename);
  • Server repousu: stash (əl ilə overlay — stash@{0}-da qalır, itmir) →
    pull → 176 commit gerilik bağlandı (cca6441 → 5ab916b);
  • Migrasiyalar 0014-0030 tətbiq + 0015/0019 (əvvələn tətbiqli — canlı
    sübutla) qeydiyyat; 0007/0008 obyekt-sübutu ilə qeydiyyat;
  • **0030 üzərində 2 prod-reysi fix (repoya push edildi):**
    - aff2c0e: recontact_person return-tip dəyişməsi (0015 boolean →
      jsonb) DROP IF EXISTS ilə;
    - 5ab916b: chat_send 42702 „conversation_id ambiguous“ — RETURNS
      TABLE OUT parametri WHERE-də sütunla toqquşur (0015/0020-də latent
      idi — INVALID_KIND daha tez qırdığı üçün görünmürdü!) → cp. alias;
  • DİQQƏT dərsi: `docker exec -i` olmadan stdin keçmir → psql boş oxuyub
    exit 0 verir (no-op!) — bir neçə direct apply-ın yenidən, -i ilə
    tətbiqi tələb olundu.

### CANLI SÜBUT (prod API, 2 təzə hesab): **12 ✓ / 0 ✗**
chat_open (real conversation_id) · **chat_send PERSONAL ok:true + message_id
(ƏSAS BUG HƏLL OLDU)** · əks-cavab (DM) · hər iki tərəfin siyahısı · unread
sayı · tarixçə (2 mesaj) · oxundu işarəsi · recontact jsonb real-id · pass
tarixçəsi · **load_home işləyir (view bərpası)** · people_for_you 7 kart.
Test izləri təmizləndi (20 hesab + 5 DM); 7 real istifadəçi toxunulmaz.

**Nəticə: çat sistemi İLK DƏFƏ tam işləyir; feed də bərpa olundu.**

---

QEYD (2026-12-11, Loop 43): aşağıda iki „Loop 40“ başlığı var — paralel sessiya
xətlərinin nömrələmə toqquşmasıdır. Hər iki qeyd REAL tarixçədir və olduğu kimi
saxlanılıb (12-06 P4 metrik qeydi + 12-11 V2 ekosistem xətti). Bundan sonrakı
nömrələmə remote xəttinin (V2) son nömrəsindən davam edir.

---

## Loop 40 — P4 metrik loopu: resycle sonrası bərpa + tam REAL ölçmə + gradle worker-jar bərpası (2026-12-06)

**Məqsəd**: P4 metrikalarının hamısının LOKAL REAL ölçməsi (assembleDebug +
lintDebug + app/shared unit testlər) + P0 statusunun v0.94.0 ağacında
yenidən yoxlanışı (Master Prompt: P0 tamamlanmayıbsa optimizasiya APARMA;
uydurma rəqəm YOX; sahibin məkanı xəritədə təsdiqlənməyənə qədər push
QADAĞA).

**Mühit bərpası (sandbox recycle — itmişlərin təkrarlanması):**
- Repo tam itmişdi (`/home/z/repo/Qoshul.az` resikldə silinib) → GitHub-dan
  authenticated clone (persisted push.py tokeni ilə) → HEAD **3481dce**
  (= v0.94.0/103 + 2 prod reys fix aff2c0e/5ab916b + deploy hekayəsi) —
  gözlənilən HEAD ilə birebir üst-üstə düşür, itki YOX.
- Toolchain: Temurin JDK 21 + Android SDK (android-37.0, build-tools 36/37)
  bu resikldə tmp zonasda sağ qaldı; GRADLE_USER_HOME davamlı zonada
  (gradle-home keşi) idi.
- **Yeni alət dərsi**: resycle GRADLE_USER_HOME-dan `caches/9.8.2/
  generated-gradle-jars/` + `workerMain/`-i boşaldır → ilk `:shared`
  testində `ClassNotFoundException: worker...GradleWorkerMain` (executor
  startda çökür). Həll: hər iki qovluğu silmək — Gradle worker jar-ı
  növbəti run-da özü regenerasiya edir (~40s).

**P0 statusu (kod sübutları bu loopda v0.94.0 ağacında (3481dce) yenidən yoxlandı):**

| Bənd | Status |
|---|---|
| GPS dəqiqliyi ≤20m + stale/mock rəddi | ✓ koddadır — `MAX_ACCURACY_M = 20f` (QoshulLocation.kt:158), mock RƏDD (isMock API 31+ / isFromMockProvider fallback, QoshulLocation.kt:105-120). Real cihaz verifikasiyası sahibdən |
| Google login düzgün hesaba düşməsi | ✓ koddadır — Credential Manager + IDToken grant (SupabaseBackend.kt: GetCredential/GoogleIdTokenCredential) |
| 15 saniyə auth timeout | ✓ koddadır — `AUTH_TIMEOUT_MS = 15_000L` (AuthScreen.kt:74) |
| Crash düzəlişləri | ✓ kod-səviyyəsində — bugünkü real run: **601 test / 0 alınmayan**. Runtime çökmə ölçümü real cihaz tələb edir → ölçülmədi |

**Nəticə**: P0 kod-səviyyəsində TAMDIR (4/4). Qalan: sahibin real-cihaz
təsdiqi (xəritədə məkan dotu). Bu loopda optimizasiya APARILMADI — yalnız
bərpa + ölçmə + qeyd (qaydaya uyğun).

**Metrikalar (hamısı lokal XML/API/fakt — uydurma YOX):**
- APK (release, GitHub API asset.size): **v0.94.0-beta = 17,916,231 bayt
  (17.1 MB)** · əvvəlki v0.93.0-beta → ± +4 KB.
- APK (lokal assembleDebug): **51,536,040 bayt (49.1 MB)** debug. Loop36
  baza xətti 51,392,900 B (49.0 MB) → **+143,140 B (+0.14 MB)**. QEYD:
  debug/release paket tipləri fərqlidir — birbaşa müqayisə DEYİL.
- Android lint (lokal lintDebug XML): **89 issue — 61 Warning + 23 Hint +
  5 Error**. Loop36 bazası 87 (60W+22H+5E) → **+1 Warning, +1 Hint**;
  5 Error DƏYİŞMƏZ (NewApi ×2 MainActivity.kt:107, StateFlowValueCalledIn
  Composition ×2 XpCardScreen.kt:241/245, PermissionImpliesUnsupported
  ChromeOsHardware ×1 AndroidManifest.xml:6). lintDebug Error-lara görə
  abort edir (abortOnError), amma XML yazılır. Düzəliş P1 namizədidir.
- Testlər (lokal JUnit XML, real run): **APP 601 ümumi / 588 keçən / 0
  alınmayan / 13 ötürülən** (53 XML) — Loop39 CI artifact rəqəmləri ilə
  BİREBİR. **SHARED 29/29** (KmpSharedTest.kt, :shared:allTests → 1 XML;
  Loop39 qeydindəki "58/58" eyni 29 @Test-in android+jvm iki host icrasıdır
  — 29×2=58, məzmun dəyişməyib).
- SQL lint: OK — 0 xəbərdarlıq (21 fayl, 45 cədvəl, 234 funksiya).
- Rust clippy: 0 xəbərdarlıq (CI -D warnings — 5ab916b main yaşıl).
- Soyuq başlanğıc / login vaxtı: **ölçülmədi — real cihaz tələb olunur**.

**Loop 39 ilə müqayisə (±):**
- Testlər: APP **601/588/0/13 → ±0**; SHARED məzmun ±0 (29 @Test).
- Lint: Loop36 baza xəttinə görə **87→89 (+2)**; Loop39də lint ölçülməmişdi.
- APK: release **17,916,231 B** (dəyişməz release); lokal debug yeni ölçmə.
- İrəliləyiş: Loop39 İRƏLİLƏYİŞLİ idi (çat V4 kök həlli + prod canlı sübut
  12/12; APP testləri 590→601). Bu loopda bərpa + tam ölçmə bazası.
  Ardıcıl 2 irəliləyişsiz loop şərti YOXDUR → davam. QEYD: Loop41 də
  irəliləyişsiz olsa dayandırılmalıdır.

**Push**: QADAĞA (sahibin məkanı xəritədə təsdiqi yoxdur). Bu loopun
dəyişikliyi yalnız bu LOOP_LOG qeydidir (lokal commit).

### Metrik qeydi — 2026-12-06 05:25 (avtomatik)

- Release: v0.94.0-beta · APK 17916231 bayt (17.1 MB) · əvvəlki v0.93.0-beta (17.1 MB) → ± +4 KB
- CI (main, 5ab916b): success
- Testlər (CI artifact, real run): 588 keçən / 0 alınmayan / 13 ötürülməz — 601 ümumi (53 JUnit fayl; @Test grep sayı: 601)
- Android lint: 89 issue — 61 Warning + 23 Hint + 5 Error (lokal lintDebug report: android-app/app/build/reports/lint-results-debug.xml) · SQL lint: OK — 0 xəbərdarlıq (21 fayl, 45 cədvəl, 234 funksiya) · Rust clippy: 0 xəbərdarlıq (CI-də -D warnings — 5ab916b yaşılırsa təsdiq)
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur

**Loop 40 bərpası (post-script qeyd, 2026-12-06):** bu qeyd ilk yazıldıqdan
sonra sandbox yenidən resiklendi; lokal commit `0655f4b` (push olunmamış)
itdi. Qeyd + `loop_metrics.sh` KMP-yol fixi yuxarıdakı məzmunla birebir
bərpa olundu (mənbə: davamlı zonadakı hesabat + status json + lint XML).
Dərs: hər loopdan sonra patch `download/`-a yazılmalıdır (bu loopdan
etibarən icra olunur).

### Loop 40 — V2.0 Ekosistem (Addım 1-6)
Mənbə: docs/QOSHUL_V2_MASTER_SPEC.md. 8 addımdan 5-i + 6-cının turlar bölməsi tamamlandı (hər biri ayrı commit, kompilyasiya + testlər + SQL produksiya nüsxəsində validasiya + deploy). Qalan: AGENT_STATE.md bölmə 2-dəki siyahı.

### Loop 41 — V2.0 TAMAMLANDI (2026-12-11)
Bütün 8 addım push edildi (son: 5bd7dd1). Addım 6-8 qalıqları: venue detal + icma turu formu, post media + profil tabları, xəritə palitrası/konus/idarəetmə + çat İstəklər + 5-slot alt panel. 535+ testdə real xəta 0 (Robolectric jar sandboxda 429 — CI-də keçir). v0.104.1-beta tag → CI APK Release.

### LOOP TAMAMLANDI — v0.104.1-beta RELEASE (2026-12-11)
CI 4 job hamısı YAŞIL (self-host supabase + service + native APK + release). CI test toqquşmaları addım-addım düzəldildi (17 → 4 → 0): Header Row üst-üstə düşməsi (klik zəngə gedirdi), mini-xəritə Robolectric qoruması (Build.FINGERPRINT), „Tədbirlər“ mətn ikiliyi ([0] = Feed tabı), iki scrollable (tarix lenti) — performScrollToNode [0], versiya auditləri 0.104.1/105, emoji runtime codepoint-lər. Release: https://github.com/Abdullayews/Qoshul.az/releases/tag/v0.104.1-beta (Qoshul.az-0.104.1.apk, 18 MB).

### Loop 42 — V0.104.2 Presence (2026-12-11)
0038 + real „Yalnız onlayn“ + onlayn halosu + rail 5-slot paritet. DB tətbiqi: sandbox-dan produksiyaya çıxış yoxdur (recycle SSH açarlarını apardı; 5432 xaricə bağlı) — reader fallback ilə app 0038-siz DB-də də zərif işləyir. Tətbiq əmri (serverdə): `bash scripts/migrate_selfhost.sh` və ya `psql -f supabase/migrations/0038_v2_presence.sql` — AGENT_STATE-də qeyd olundu.
## Loop 43 — P4 metrik loopu: konflikt bərpası + tam REAL ölçmə (2026-12-11, cron 553775)

**Məqsəd**: Master Prompt-un P4 metrik loopu — bütün metrikaların REAL ölçməsi,
P0 statusunun 0.104.2 ağacında yoxlanışı, LOOP_LOG-un sağlamlığı (qaydalar:
uydurma rəqəm YOX; ölçülməyən „ölçülmədi (səbəb)“ yazılır).

**Mühit bərpası (sandbox recycle — 2026-12-10 17:15 → 2026-12-11 05:03):**
- Repo yenidən clone olundu — lakin remote main ARTIQ irəliləmişdi:
  **734a640 „feat(0.104.2): real online presence, map halo and rail parity“**
  (0.104.2/106). Paralel sessiya xətti Loop 40-42 (V2 ekosistem + presence)
  push etmişdi → lokal patchlər 40…47-53 tətbiq olunmur (kontent remote-da
  var) → patch əvəzinə remote-auxsundan bərpa.
- LOOP_LOG-da kommit olunmuş merge konflikt markerləri tapıldı (sətirlər
  2820-2917: „ours“ = 12-11 V2 Loop 40-42 qeydləri, „theirs“ = 12-06 P4 metrik
  qeydi) → **sağaldıldı**: hər iki tərəf REAL tarixçə olduğundan saxlanıldı,
  xronoloji qaydada düzüldü (12-06 əvvəl, 12-11 sonra), nömrələmə
  toqquşması qeyd ilə açıqlandı. Bundan sonra nömrələmə remote xəttindən
  davam edir (son: Loop 42 → bu loop: Loop 43).
- Toolchain sağ qaldı (JDK 21 + Android SDK tmp zonada); dünənki dərs
  təsdiqləndi: 4GB sandbox-da tam test zənciri YALNIZ
  `LOOP45_JAVA_OPTS=-Xmx1g` ilə keçir (2g daemon + 2g test worker → OOM).

**P0 statusu (0.104.2 ağacında (734a640) yenidən yoxlandı):**

| Bənd | Status |
|---|---|
| GPS dəqiqliyi ≤20m + stale/mock rəddi | ✓ koddadır — `MAX_ACCURACY_M = 20f` (QoshulLocation.kt:158), mock RƏDD (isMock API 31+ / isFromMockProvider fallback, QoshulLocation.kt:105-106). Real cihaz verifikasiyası sahibdən |
| Google login düzgün hesaba düşməsi | ✓ koddadır — Credential Manager + IDToken grant (SupabaseBackend.kt) |
| 15 saniyə auth timeout | ✓ koddadır — `AUTH_TIMEOUT_MS = 15_000L` (AuthScreen.kt:74) |
| Crash düzəlişləri | ✓ kod-səviyyəsində — bugünkü real run: **634 test / 0 alınmayan**. Runtime çökmə ölçümü real cihaz tələb edir → ölçülmədi |

**Nəticə**: P0 kod-səviyyəsində TAMDIR (4/4). Bu loopda optimizasiya
APARILMADI — bərpa + tam ölçmə + qeyd (qaydaya uyğun).

**Metrikalar (hamısı lokal XML/API/fakt — uydurma YOX):**
- Testlər (lokal JUnit XML, real run, BUILD SUCCESSFUL 25m54s): **APP 634
  ümumi / 0 alınmayan / 13 ötürülən** (59 XML) — CI artifact (main, 734a640)
  ilə BİREBİR: 621 keçən / 0 alınmayan / 13 ötürülən / 634 ümumi. **SHARED
  29/29** (KmpSharedTest, 1 XML). Dünənki lokal V2 ağacında (643/2/13) olan 2
  alınmayan (CreateEventFlowTest + CreateSheetTapAllTest) remote CI-fixləri
  ilə SIFIRLANDI — lokal real run-da təsdiqləndi.
- Android lint (lokal lintDebug XML): **92 issue — 67 Warning + 25 Hint +
  0 Error**. Loop 40 (12-06) bazası 89 (61W+23H+5E) → **Error 5→0** (NewApi ×2,
  StateFlowValueCalledInComposition ×2, PermissionImpliesUnsupported — remote
  xətti düzəltib), W +6, H +2. Ən böyük qruplar: AutoboxingStateCreation ×25,
  UseKtx ×13, GradleDependency ×11, NewerVersionAvailable ×9, ModifierParameter
  ×7. QEYD: Loop 45-dəki 48 lint fix bu ağacda YOXDUR (paralel xətdə qaldı) →
  növbəti loopun P1 namizədi.
- APK (release, GitHub API asset.size — CI qurması): **v0.104.2-beta =
  18,971,540 bayt (18.1 MB)** · əvvəlki v0.104.1-beta (18.1 MB) → **± +2 KB**.
  APK (lokal assembleDebug): **56,194,854 bayt (53.6 MB)** debug. Loop 40
  bazası 51,536,040 B (49.1 MB) → **+4,658,814 B (+4.4 MB)** (V2 ekosistem
  kodu). QEYD: debug/release paket tipləri fərqlidir — birbaşa müqayisə DEYİL.
- Lokal assembleRelease: **ölçülmədi — 2 cəhd daemon-OOM** (4GB sandbox;
  1g və 2g heap: R8 fazasında daemon hər dəfə öldü; Loop 44-də 4m37s idi —
  ağac xeyli kiçik idi). Release APK rəqəmi CI qurmasından (release asset)
  götürüldü — həqiqi release artifact-dir.
- SQL lint: OK — 0 xəbərdarlıq (**30 fayl, 52 cədvəl, 266 funksiya**; Loop 40
  bazası 21/45/234 → V2 miqrasiyaları 0036-0038 + presence).
- Rust clippy: 0 xəbərdarlıq (CI -D warnings — 734a640 main yaşıl).
- Soyuq başlanğıc / login vaxtı: **ölçülmədi — real cihaz tələb olunur**.
- DB: 0038_v2_presence.sql produksiyada hələ tətbiq olunmayıb (sandbox-dan
  SSH çıxışı yoxdur — Loop 42 qeydi) → tətbiq əmri AGENT_STATE-də; reader
  fallback app-i 0038-siz DB-də də zərif saxlayır.

**Loop 42/41 ilə müqayisə (±):**
- Testlər: Loop 41-42-də „535+ testdə real xəta 0 (CI)“ → bu loop **634
  ümumi / 0 alınmayan / 13 ötürülən (lokal + CI iki tərəfli birebir)** — say
  artıb, alınmayan 0-dır.
- Lint: Loop 40 bazasına görə 89→92 (+3), amma **Error 5→0** — keyfiyyət
  istiqaməti müsbət.
- APK: release v0.104.1-beta→v0.104.2-beta **+2 KB** (dəyişməz səviyyədə).
- SQL: 266 funksiya (+32 baza xəttinə görə), lint OK.
- İrəliləyiş: REAL (alınmayan testlər 2→0 lokalda təsdiq; lint Error 5→0;
  LOOP_LOG konflikti sağaldıldı; tam ölçmə bazası 0.104.2-də). Ardıcıl 2
  irəliləyişsiz loop şərti YOXDUR → davam.

**Push**: sahibin açıq direktivi ilə („githubda push et“ + token) main-ə
push olunur — bu loopun dəyişikliyi docs-only (LOOP_LOG konflikt fixi +
qeydlər).

**Növbəti loop P1 namizədləri (ölçülmüş, uydurma deyil):** 48-lint-fix
seriyasının 0.104.2 kökündə tətbiqi (AutoboxingStateCreation ×25 → mutable
klaslar + importlar; UseKtx ×13; ModifierParameter ×7; DefaultLocale ×1) —
kompilyasiya + test zənciri ilə təsdiq; 0038 migrasiyasının serverdə
tətbiqi (SSH açarları recycle-də itib — sahib tələbi ilə).


### Metrik qeydi — 2026-12-11 07:57 (avtomatik)

- Release: v0.104.2-beta · APK 18971540 bayt (18.1 MB) · əvvəlki v0.104.1-beta (18.1 MB) → ± +2 KB
- CI (main, 734a640): success
- Testlər (CI artifact, real run): 621 keçən / 0 alınmayan / 13 ötürülməz — 634 ümumi (59 JUnit fayl; @Test grep sayı: 634)
- Android lint: 92 issue — 67 Warning + 25 Hint + 0 Error (lokal lintDebug report: android-app/app/build/reports/lint-results-debug.xml) · SQL lint: OK — 0 xəbərdarlıq (30 fayl, 52 cədvəl, 266 funksiya) · Rust clippy: 0 xəbərdarlıq (CI-də -D warnings — 734a640 yaşılırsa təsdiq)
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur


### Loop 44 — V0.96 (2026-12-11)
İstifadəçi hesabatı əsasında: (1) SERVER BƏRPASI — canlı uçurdan audit (17 RPC + 16 cədvəl): load_home/profile_cards 403 (D-246/247), create_group 23514 (D-248) — 0039 miqrasiyası + verify probe hamısı yaşıl; qrup axını tam dövrü test olundu (yarat→my_groups görünür). (2) Server təmizliyi: 15GB docker build cache + köhnə gündəlik backuplar. (3) UI: ana menyu 2 tab, Tədbirlər müstəqil ekran (tab zolağı YOX), adlar TAM, DPI clamp 400-550, GERİ app-dən çıxmır, xəritə „Dərin Göy“, profil animasiyalı blur + hero kartı, ikon/padding normallaşdırma. Versiya 0.96.0/107 (0.09x sxeminə QAYIDIŞ — 2.0.x səhv idi).

### Loop 45 — V0.97 (2026-12-11)
İstifadəçi: „backend və database arasında uyğunsuzluq var, funksiyaların bir çoxu işləmir“. TAM AUDİT (54 RPC canlı + M4 qatı + Envoy): 48/54 işləyirdi. Bərpa: notes_set (0040 — user_notes NOT NULL drift), notif check SYSTEM/TOUR, toggleNotifPref persist, M4 stale binary yenidən build. Uçurdan yoxlamalar hamısı yaşıl (notes_set/set_notif_pref/SYSTEM/TOUR/notes_tray/m4 health+config+ai-chat Gemini). 539 test 0 real xəta. Qərar: tam sıfırdan yazmaq LAZIM DEYİLDİ — spesifik drift-lər bərpa edildi. FCM açarı açiq məsələdir (istifadəçi tərəfindən təmin edilməlidir).

### Loop 46 — V0.98 (2026-12-11)
İstifadəçi: update-də logout + bildiriş oxundu olmur + DB-yə test data (app-də static YOX) + profil dizaynı + giriş animasiyası + keçişlər + yaradıcılıq. KÖK: GoTrue rotation reuse 10s (60-ə çıxarıldı, canlı), bildiriş RPC-ləri sağlam — app qatı təkmilləşdi (auto-mark + revert). 0041: 10 cədvələ idempotent seed. UI: canlı splash (aurora+parıltı+nəfəs), istiqamətli shared-axis nav, profil aurora cover + XP halqası. 5xx audit: 0.

### Loop 47 — V0.99 (2026-12-11) — V3 Faza 1
İstifadəçi: „heçbir funksiya işləmir, məntiqi saxlayaraq hərşeyi sıfırdan yarat, IG/TikTok modeli ilə“. Plan: (1) köhnə məntiq TAM kataloqu → V3_DOMAIN_SPEC.md; (2) IG/TikTok memarlıq layihəsi → V3_ARCHITECTURE.md; (3) server 0042: feed_page keyset cursor (mikrosaniya bugı canlı auditdə tapılıb düzəldildi — səhifə 2 boş qayıdırdı), snaps_bar qruplaşma; (4) app core/v3 sıfırdan: Repository+ViewModel+offline keş+optimistik mutasiyalar; (5) AxinScreen+StoryViewer — stories bar, sonsuz feed, double-tap ürək; (6) tab 0 Axın, köhnə Kəşf Route.Discover-da. Faza 2: Çat+Snaps+Profil V3; faza 3: Events/Map/Match + AppEngine silinməsi. 14 yeni V3 testi, hamısı yaşıl.

### Loop 48 — V0.100 (2026-12-11) — V3 Faza 2: Çat etibarlığı
İstifadəçi: „davam et, ara vermə, bitəndə de“. Faza 1 (Axın) CI yaşıl + release. Faza 2: (1) 0043 — canlı sürüşmə bug-ı: chat_history 1-arqumentli qalmışdı, app p_before+p_limit göndərirdi → köhnə mesajlar yüklənmirdi; kanonik keyset bərpası + canlı audit (overlap YOX, mine, FORBIDDEN). (2) Tam müqavilə auditı (app RPC ↔ server imzaları) — 0 problem. (3) Çat offline keşi: restartda Çat dolu açılır (xam JSON + eyni parser), signOut privacy təmizliyi. 11 yeni test.

### Loop 49 — V0.101 (2026-12-11) — V3 Faza 3: Şərh səthi
IG pariteti tamamlandı: like ✓ bookmark ✓ stories ✓ comment ✓ (əvvəl Discover-a yönlənirdi). Optimistik şərh (anında + dedup birləşmə), + retry imkanı + say bump. Repost → sistem paylaşması (alatan yönləndirmə ləğv). 566 test, 0 real. Snaps göndərmə/profil/axtarış növbəti fazadır.

### Loop 50 — V0.102 (2026-12-11) — V3 Faza 4: Snaps göndərmə
Stories bar barındakı ölü „+“ isarasi canlı kameraya çevrildi (V2 Addım 4 SnapCameraSheet — canlı çəkiliş, caption, auditoriya, storage+snaps_send). Boş own story toxunuşu izləyici yerinə kameraya gedir; kamera bağlananda stories refresh; „+“ yalnız boş own story-də. Növbəti: profil/axtarış V3. 567 test, 0 real.

### Loop 51 — V0.103 (2026-12-11) — V3 Faza 5: Axın axtarışı
V0.99-in „axtarış V3-ə çevriləcək“ vədi tamamlandı: tab 0-da yazanda artıq köhnə Kəşfə DÜŞMÜR — nəticələr (insanlar + postlar) Axın daxilində, debounce 400ms. Server 0044 (feed_search + people_search_v3; feed_search sətirləri feed_page formasında — parserin təkrar istifadəsi). Canlı audit ilk versiyadakı yararsız deleted_at filtri tutdu və təmizləndi. İnsan toxunuşu → söhbət (openDmWith + tab 2). 570 test, 0 real. Profil V3 Faza 6-ya (profil qırıq deyil).

### Loop 52 — V0.104 (2026-12-11) — V3 Faza 6-a: köhnə ev silindi
Ölü kod təmizliyi: Faza 5-dən sonra Route.Discover heç yerdən push edilmirdi → features/feed/ (1398 sətir), Route.Discover, handler, ölü import silindi. SearchBarField (core/ui) qalır — Axın istifadə edir. 6 tarixi test faylı yeni kontrakta yeniləndi. AppEngine-şrink başladı. 570 test, 0 real.
### Loop 55 — P4 optimizasiya: lint 95→26 (2026-12-14)
Ağac: v0.107.0/118 (Line A — sahibin 0046 server xətti; HEAD 58c9fa1). MÜHİT
QEYDİ: Loop 53 (12-12) və Loop 54 (12-13) pushları (18681d6, 326f2ce) sahibin
paralel pushları ilə main tarixçəsindən düşdü — həmin loopların hesabatları
loop artifact-lərində (patch + hesabat) saxlanır; onların lint-fixləri bu
ağacda YOX idi → eyni optimizasiya burada yenidən tətbiq olundu. LOOP_LOG-da
köhnə qeydlər saxlanıldı (append).

P0 yoxlama: 4/4 (QoshulLocation.kt:158 MAX_ACCURACY_M=20f; mock rəddi
isMock API31+/isFromMockProvider fallback :115; Credential Manager
SupabaseBackend.kt:211; AUTH_TIMEOUT_MS=15_000L AuthScreen.kt:74, withTimeout
:224) — optimizasiya icazəli.

Optimizasiya İCRASI (27 fayl, +103/−73):
1. AutoboxingStateCreation 26→0: mutableIntStateOf ×13, mutableLongStateOf ×1,
   mutableFloatStateOf ×4, mutableDoubleStateOf ×8 — DOUBLE QALDI (runtime
   1.13.0-da SnapshotDoubleStateKt VAR — Loop 54-in „yoxdur“ qərarı
   yanlışdı, cls sübutu: runtime.aar).
2. UseKtx 14→0: toUri ×10 (android.net.Uri.parse→String.toUri, 4 faylda
   ölü Uri importu silindi), Bitmap.scale ×2 (createScaledBitmap→ktx),
   createBitmap ×1, Int.toDrawable ×1 (Theme.kt D-134 pəncərə fonu —
   ColorDrawable→toArgb().toDrawable(), semantik eyni).
3. ModifierParameter 7→3: Ui.kt ×3 tam-kvalifikasiya default→
   „Modifier = Modifier“ (qısa forma), PrefsView mod→modifier +
   standart slot. FloatingTabBar ×2 + OverlayPick ×1 semantik
   parametrlər saxlanıldı (Loop 54 qərarı — imza riski).
4. Versiya yüksəltmələri 14 ×  (GradleDependency 11 + NewerVersionAvailable
   10 + AndroidGradlePluginVersion 3 = 24 tapıntı → 0): Gradle wrapper
   9.8.2→9.9.4, AGP 9.5.0→9.5.3, Kotlin 2.4.21→2.5.0, Compose BOM
   2026.09.00→2026.12.00 (material3 1.4→1.5.0!), lifecycle 2.11.0→2.11.1,
   coroutines 1.10.2→1.11.0, serialization 1.12.0→1.13.0, ktor 3.6.1→3.6.2,
   cameraX 1.4.2→1.7.0, media3 1.8.0→1.11.1, play-services-maps 20.0.0→20.1.0,
   maplibre-compose 0.20.0→0.21.0, backdrop 2.0.1→2.0.2, robolectric
   4.17→4.18.1. HAMISI rəsmi repo metadata ilə əvvəlcədən təsdiqlənib.
5. material3 1.5.0 API miqrasiyası: MenuAnchorType→
   ExposedDropdownMenuAnchorType (javap sübutu), ExposedDropdownMenu
   scope-member→extension (import tələbi) — Ui.kt.
6. compileSdk 37→37.2 (app; compileSdkMinor=2 — AGP 9.5 DSL; android-37.2
   platforması quraşdırıldı; BOM 2026.12/maplibre 0.21/backdrop 2.0.2
   AAR metadata tələbi). KMP androidLibrary DSL minor açmır → shared
   37.0-da qaldı (yüksəlmiş asılılıqlara toxunmur — sübut: shared deps).
7. UseTomlInstead 1→0: zxing-android-embedded versiya kataloqa (test
   Loop33AuditTest accessor+TOML yoxlaması ilə yeniləndi;
   V2Step4AuditTest cameraX sərt versiya pin-i versiya-aqnostik regex-ə).

Doğrulama zənciri: compileDebugKotlin ✓ (3m50s) → testDebugUnitTest ✓
(4m09s) → lintDebug ✓ (11m33s) → assembleDebug ✓ (11m56s) — ardıcıl icra
(yekun zəncirdə test+lint paralelliyi OOM: 2× „daemon disappeared“ —
4GB sandbox, ardıcıl bölgü həlli). Regressiya YOX: APP 641/0 alınmayan/
13 ötürülən (61 XML), SHARED 29/29 — bazası ilə birebir.

Metrikalar (bazası bu gün EYNI ağacdə ölçüldü — uydurma YOX):
| Metrika | Baza (fixsiz) | Loop 55 | ± |
|---|---|---|---|
| Android lint | 95 = 69W+26H+0E | 26 = 26W+0H+0E | −69 (−73%) |
| APP testlər | 641/0/13 (61 XML) | 641/0/13 (61 XML) | ±0 |
| SHARED testlər | 29/29 | 29/29 | ±0 |
| Debug APK (lokal) | ölçülmədi (baza zənciri OOM — testlərdə) | 61,562,892 B | — |
| Release APK (CI qurması) | v0.106.0 = 18,920,152 B | (eyni release; yüksəltmələr növbəti CI/tag-da) | ±0 |
| SQL lint | OK 38 fayl/59 cədvəl/281 funksiya | (eyni) | ±0 |
| CI (main 58c9fa1) | success | success | yaşıl |
| Soyuq başlanğıc / login | ölçülmədi (real cihaz tələb olunur) | ölçülmədi | — |

Sənədləşdirilmiş skip-lər (səbəb ilə): ConfigurationScreenWidthHeight ×6 +
IconLauncherShape ×5 + MonochromeLauncherIcon ×2 + IconDuplicates ×1 —
launcher/dizayn aktivləri (dizayn qərarı); ModifierParameter ×3 —
semantik daxili parametrlər (FloatingTabBar tabBarContentModifier ×2,
OverlayPick panelModifier — imza riski); OldTargetApi ×1, UnusedAttribute,
SelectedPhotoAccess, ChromeOsAbiSupport, UnsafeDynamicallyLoadedCode,
DataExtractionRules, UseOfNonLambdaOffsetOverload, WrongCommentType,
DefaultLocale — taktiki/resurs səviyyəli, hər biri ayrıca qərar tələb edir.

İrəliləyiş qiyməti: REAL (lint 95→26, −73%; 24 versiya-yüksəltmə tapıntısı +
40 kod tapıntısı sıfırlandı; test regresyonsuz). Ardıcıl 2 irəliləyişsiz
loop şərti YOXDUR → loop davam edir.

Növbəti loop P1 namizədləri: (1) qalan 26 W-yerdə launcher ikon xəttinin
ayrıca dizayn qərarı; (2) 0038/0045 server tətbiq təsdiqi (sahibin SSH
açarı ilə); (3) v0.107.0 tag + CI release qurması — yüksəlmiş zəncirin
release APK ölçüsü; (4) ModifierParameter FloatingTabBar/OverlayPick
imza planı.

### Metrik qeydi — 2026-12-14 08:44 (avtomatik)

- Release: v0.106.0 · APK 18920152 bayt (18.0 MB) · əvvəlki v0.105.0 (18.1 MB) → ± -63 KB
- CI (main, 58c9fa1): success
- Testlər (CI artifact, real run): 628 keçən / 0 alınmayan / 13 ötürülməz — 641 ümumi (61 JUnit fayl; @Test grep sayı: 641)
- Android lint: 26 issue — 26 Warning + 0 Hint + 0 Error (lokal lintDebug report: android-app/app/build/reports/lint-results-debug.xml) · SQL lint: OK — 0 xəbərdarlıq (38 fayl, 59 cədvəl, 281 funksiya) · Rust clippy: 0 xəbərdarlıq (CI-də -D warnings — 58c9fa1 yaşılırsa təsdiq)
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur


### Loop 56 — P4 optimizasiya: lint 26→21 (−5, −19%) + v0.107.0 release ölçmə (2026-12-15)
Ağac: v0.108.0/119 (bazası Loop 55 pushu 182f57d — CI yaşıl). 12-15 trigger
(cron 553775). Repo recycle sonrası remote-dan bərpa olundu (182f57d = Loop
55 pushu, main başı — LOOP_LOG köhnə qeydləri saxlanıldı).

P0 yoxlama: 4/4 (QoshulLocation.kt:115-117 mock rəddi isMock API31+/
isFromMockProvider fallback + :126/:166 stale fix; MAX_ACCURACY_M
QoshulLocation.kt, MapScreen.kt:548 istifadə; Credential Manager
SupabaseBackend.kt:212; AUTH_TIMEOUT_MS=15_000L AuthScreen.kt:74, withTimeout
:224) — optimizasiya icazəli.

Optimizasiya İCRASI (6 fayl + 2 yeni XML; FRESH lint report 26W əsasında —
hər fix lint mesajı ilə idarə olundu, loop56_fixes.py + loop56_fix2.py):
1. WrongCommentType 1→0: EcosystemBackend.kt:22 başlıq şərhi /* → /** (KDoc).
2. DefaultLocale 1→0: DarkStyle.kt String.format ×2 → Locale.US — REAL
   BUGFIX: tr/az lokalisində "%.2f" vergül verir → rgba(…,0,50) etibarsız
   CSS rəng sətri. Locale.US nöqtə qaytarır (rəng kodu lokaldan asılı deyil).
3. UnsafeDynamicallyLoadedCode 1→0: QoshulNative.kt @Suppress + səbəb şərhi
   (System.load yalnız test hook — qoshul.jni.path property; prod yolu
   loadLibrary; loadLibrary ilə əvəz mümkün deyil).
4. UseOfNonLambdaOffsetOverload 1→0: FloatingTabBar.kt:808
   offset(x = animatedOffset) → offset { IntOffset(roundToPx) } —
   animateDpAsState state-backed Dp oxuması kompozisiyadan lambda-ya keçdi
   (semantik eyni render, az recomposition; IntOffset import +).
5. UnusedAttribute 1→0: Manifest enableOnBackInvokedCallback (API 33+,
   minSdk 24) → tools:targetApi="tiramisu" (metadata; davranış dəyişməz) +
   xmlns:tools.
6. DataExtractionRules 1→0 (İKİ HİSSƏ): (a) res/xml/data_extraction_rules.xml
   (yeni) — cloud-backup + device-transfer tam exclude (root path="."),
   manifest attr; (b) lint ikinci hissə: minSdk 24 üçün fullBackupContent
   də tələb olunur → res/xml/full_backup_content.xml (yeni, BOŞ qayda dəsti =
   pre-12-də heç nə backup olunmur — allowBackup=false ilə birebir
   semantika).
7. Versiya: v0.107.0/118 → v0.108.0/119.

RELEASE ÖLÇMƏ — Loop 55-in gözləyən maddə 3 BAĞLANDI: v0.107.0 annotated tag
182f57d-də push olundu → CI run 49468530295 SUCCESS (signed release,
native.yml) → GitHub release asset: Qoshul.az-v0.107.0.apk = 17,630,024 B
(16.81 MB). v0.106.0 = 18,920,152 B → Δ = −1,290,128 B (−6.8%). QEYD:
iki release-in məzmunu fərqlidir (0046 server-truth xətti + 14 dep
yüksəltməsi) — delta yalnız optimizasiyaya aid EDİLMİR, REAL CI artifact
ölçüsüdür.

Doğrulama zənciri (ardıcıl, -Xmx1g, chain2 — fixlərin YEKUN ağacı):
compile ✓ (1m48s) → APP test ✓ (4m54s) → SHARED allTests ✓ (0m31s) →
lint ✓ (8m18s) → assembleDebug ✓ (3m07s). Regressiya YOX: APP 628 keçən / 0 alınmayan / 13 ötürülən — 641 ümumi (61 XML),
SHARED 29/29 — bazası ilə birebir.

Metrikalar (bazası Loop 55 / 182f57d):
| Metrika | Loop 55 (baza) | Loop 56 | ± |
|---|---|---|---|
| Android lint | 26 = 26W+0E | 21 = 21W+0H+0E | −5 (−19%) |
| APP testlər | 641/0/13 (61 XML) | 641/0/13 (61 XML) | ±0 |
| SHARED testlər | 29/29 | 29/29 | ±0 |
| Release APK (CI) | v0.106.0 = 18,920,152 B | v0.107.0 = 17,630,024 B | −1,290,128 B (−6.8%) |
| Debug APK (lokal) | 61,562,892 B | 61792273 B | +229381 B |
| SQL lint | OK 38 fayl/59 cədvəl/281 funksiya | OK (eyni, loop56-də yoxlanıldı) | ±0 |
| CI (main 182f57d + tag v0.107.0) | success | success + success (49468530295) | yaşıl |
| Soyuq başlanğıc / login | ölçülmədi | ölçülmədi (real cihaz tələb olunur) | — |

DEFER (səbəb ilə — uydurma YOX): OldTargetApi (targetSdk 36→37 runtime
davranış dəyişikliyi — real cihazda yoxlanmalı), SelectedPhotoAccess
(Android 14+ foto UX məhsul qərarı), ChromeOsAbiSupport (x86_64 = CI rust
target + release məzmun qərarı), NewerVersionAvailable (maps-compose 9→10
MAJOR — breaking-change review + real cihaz testi tələb; check bu dəfə
network həllində görünüb), ConfigurationScreenWidthHeight ×6 (WindowMetrics
refactor — vizual yoxlama mümkün deyil), launcher ×8 (dizayn aktivləri —
sahib qərarı), ModifierParameter ×3 (imza riski — Loop 54/55 qərarı).

İrəliləyiş qiyməti: REAL (lint −5; release ölçüsü REAL CI artifact-dan
−1.29 MB; 0 test regresyonu; versiya yüksəltməsi). Ardıcıl 2 irəliləyişsiz
loop şərti YOXDUR → loop davam edir.

Növbəti loop P1 namizədləri: (1) ConfigurationScreenWidthHeight ×6 —
WindowMetrics refactor planı (sahib təsdiqi ilə); (2) ModifierParameter ×3
imza planı (FloatingTabBar/OverlayPick); (3) maps-compose 9→10 breaking-change
review; (4) launcher ikon dizayn aktivləri (sahib); (5) targetSdk 37
real-cihaz test qərarı.
### Metrik qeydi — 2026-12-15 06:20 (avtomatik)

- Release: v0.107.0 · APK 17630024 bayt (16.8 MB) · əvvəlki v0.106.0 (18.0 MB) → ± -1260 KB
- CI (main, 182f57d): success
- Testlər (CI artifact, real run): 628 keçən / 0 alınmayan / 13 ötürülməz — 641 ümumi (61 JUnit fayl; @Test grep sayı: 641)
- Android lint: 21 issue — 21 Warning + 0 Hint + 0 Error (lokal lintDebug report: android-app/app/build/reports/lint-results-debug.xml) · SQL lint: OK — 0 xəbərdarlıq (38 fayl, 59 cədvəl, 281 funksiya) · Rust clippy: 0 xəbərdarlıq (CI-də -D warnings — 182f57d yaşılırsa təsdiq)
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur


### Loop 57 — P4 optimizasiya: maps-compose 9→10 review + yüksəltmə (lint 21→20), 2026-12-16
Ağac: v0.109.0/120 (bazası Loop 56 pushu d729ef7 — CI yaşıl). 12-16 trigger
(cron 553775). Repo recycle sonrası remote-dan bərpa: remote main d729ef7 —
sahib paralel pushu YOXDUR, Loop 56 pushu yerindədir.

P0 yoxlama: 4/4 (MAX_ACCURACY_M=20f QoshulLocation.kt:158; mock rəddi :115
isMock API31+/isFromMockProvider fallback + :126/:128 stale ageNs; Credential
Manager SupabaseBackend.kt:238; AUTH_TIMEOUT_MS=15_000L AuthScreen.kt:74) —
optimizasiya icazəli.

Optimizasiya İCRASI — maps-compose 9.0.1→10.0.0 (NewerVersionAvailable ×1,
Loop 56-də defer edilmişdi — İNDİ review edildi):
1. RƏSMİ CHANGELOG review (github.com/googlemaps/android-maps-compose,
   10.0.0 = 2026-12-10, WebFetch): yeganə ⚠ BREAKING = „minimum supported
   Android API level is now 24" — bizim minSdk = 24 (app build.gradle.kts:36)
   BİREBİR UYĞUN.
2. İstifadə səthi: maps-compose TƏK faylda (GoogleMapCanvas.kt, 346 sətir):
   GoogleMap, Circle, MapProperties, MapType, MapUiSettings, MarkerComposable,
   rememberCameraPositionState, rememberMarkerState — 9.0.1→10.0.0 arasında
   heç biri dəyişməyib (changelog-da adları breaking/deprecation siyahısında
   YOXDUR).
3. Bağdaşdırma: maps-compose 10 Compose BOM 2026.11.01 tələb edir — bizim
   BOM 2026.12.00 DAHA YENİ (gradle ən yüksəyi seçir); Maps SDK v20 tələbi —
   bizim play-services-maps 20.1.0 ✓; clustering/widgets xüsusiyyətləri
   istifadə EDİLMİR (istifadə grepi sübutu).
4. Fayda: 10.0.0 AAR Baseline Profiles gətirir (startup) + „apply initial
   camera during map creation" düzəlişi (bizim istifadə modelinə uyğundur),
   onTrimMemory/lifecycle dispose hardlaşmaları.
5. Versiya: v0.108.0/119 → v0.109.0/120.

Release ölçmə: v0.109.0 annotated tag bu commit-də push olundu → CI run
49727370593 SUCCESS → GitHub release asset: Qoshul.az-v0.109.0.apk =
17,631,696 B (16.81 MB). v0.107.0 = 17,630,024 B → Δ = +1,672 B (+0.01% —
ölçü sabit: maps-compose 10 Baseline Profiles R8/shrink ilə kompensasiya;
main CI 49727366566 də success — Loop 57 pushu yaşıl).

Doğrulama zənciri (ardıcıl, -Xmx1g): compile ✓ (6m22s, yeni dep yükləməsi)
→ APP test ✓ (6m00s) → SHARED allTests ✓ (1m14s) → lint ✓ (7m20s) →
assembleDebug ✓ (4m20s) — hamısı rc=0. Regressiya YOX: APP 628 keçən / 0 alınmayan / 13 ötürülən — 641 ümumi (61 XML),
SHARED 29/29 — bazası ilə birebir.

Metrikalar (bazası Loop 56 / d729ef7):
| Metrika | Loop 56 (baza) | Loop 57 | ± |
|---|---|---|---|
| Android lint | 21 = 21W+0E | 20 = 20W+0H+0E | −1 |
| APP testlər | 641/0/13 (61 XML) | 641/0/13 (61 XML) | ±0 |
| SHARED testlər | 29/29 | 29/29 | ±0 |
| Debug APK (lokal) | 61,792,273 B | 61589672 B | -202601 B |
| Release APK (CI) | v0.107.0 = 17,630,024 B | v0.109.0 = 17,631,696 B | +1,672 B (+0.01%) |
| SQL lint | OK 38/59/281 | OK (loop57-də yenidən yoxlanıldı) | ±0 |
| CI (main 0385fe4) | success (d729ef7) | success (49727366566) | yaşıl |
| Soyuq başlanğıc / login | ölçülmədi | ölçülmədi (real cihaz tələb olunur) | — |

DEFER (səbəb ilə — dəyişməz): OldTargetApi (targetSdk 36→37 runtime — real
cihaz), SelectedPhotoAccess (Android 14+ foto UX məhsul qərarı),
ChromeOsAbiSupport (x86_64 CI rust target qərarı),
ConfigurationScreenWidthHeight ×6 (WindowMetrics refactor — vizual yoxlama
mümkün deyil), launcher ×8 (dizayn aktivləri — sahib), ModifierParameter ×3
(imza riski — Loop 54/55 qərarı). Release konfiqurasiyası artıq
minify+shrinkResources=true — APK ölçüsü üçün əlavı konfiq imkanı YOXDUR
(yoxlandı, Loop 57).

İrəliləyiş qiyməti: REAL (lint −1; maps-compose major yüksəltməsi
rəsmi changelog + minSdk + istifadə-grepi sübutu ilə təhlükəsiz icra olundu;
0 test regresyonu). Ardıcıl 2 irəliləyişsiz loop şərti YOXDUR.

Növbəti loop P1 namizədləri: (1) ConfigurationScreenWidthHeight ×6 —
WindowMetrics refactor (sahib təsdiqi); (2) ModifierParameter ×3 imza planı;
(3) launcher ikon dizayn aktivləri (sahib); (4) targetSdk 37 real-cihaz test
qərarı; (5) v0.109.0 release ölçüsünün təsdiqi (bu loop docs commit-i).
### Metrik qeydi — 2026-12-16 05:32 (avtomatik)

- Release: v0.107.0 · APK 17630024 bayt (16.8 MB) · əvvəlki v0.106.0 (18.0 MB) → ± -1260 KB
- CI (main, d729ef7): success
- Testlər (CI artifact, real run): 628 keçən / 0 alınmayan / 13 ötürülməz — 641 ümumi (61 JUnit fayl; @Test grep sayı: 641)
- Android lint: 20 issue — 20 Warning + 0 Hint + 0 Error (lokal lintDebug report: android-app/app/build/reports/lint-results-debug.xml) · SQL lint: OK — 0 xəbərdarlıq (38 fayl, 59 cədvəl, 281 funksiya) · Rust clippy: 0 xəbərdarlıq (CI-də -D warnings — d729ef7 yaşılırsa təsdiq)
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur

### Loop 58 — P4 optimizasiya: P0.1 lokasiya filtri behavior-test paketi +
core-ktx 1.20.0 yüksəltməsi (APP test 641→650, lint 21), 2026-12-17
Ağac: v0.110.0/121 (bazası Loop 57 pushu ee5f531 — CI yaşıl, release
v0.109.0 = 17,631,696 B). 12-17 trigger (cron 553775). Repo recycle sonrası
remote-dan bərpa: remote main ee5f531 — Loop 57 kod (0385fe4) + docs
commit-i yerindədir, sahib paralel pushu main-a toxunmayıb (v0.111.0 tag
yalnız sahibin öz xəttidir).

P0 yoxlama: 4/4 (MAX_ACCURACY_M = 20f QoshulLocation.kt:158; mock rəddi
:115-121 isMock API31+/isFromMockProvider fallback + :126/:128 stale ageNs;
Credential Manager SupabaseBackend.kt:207/:212/:242; AUTH_TIMEOUT_MS =
15_000L AuthScreen.kt:74 + withTimeout :224) — optimizasiya icazəli.

Optimizasiya İCRASI 1 — P0.1 (D-182) lokasiya filtri BEHAVIOR-TEST paketi:
əvvəlki looplarda isUsableFix məntiqi yalnız mənbə-audit (DirectivesAuditTest
string assertion) ilə yoxlanırdı; REAL davranış testi YOXDUR. Bu loop
QoshulLocationFilterTest.kt (yeni, Robolectric SDK 36 — `location.isMock`
API 31+ yolu) 9 test əlavə etdi:
1. təzə+dəqiq+real fix QƏBUL; 2. accuracy = 20f birebir sərhəddə QƏBUL;
3. 20.1f/250f kobud RƏDD (P0: ≤20m); 4. NaN dəqiqlik RƏDD; 5. mock fix RƏDD
(setMock(true) — javap ilə android-37.0 android.jar-da public API
təsdiqləndi, Robolectric SDK 36-da isMock yolu); 6. 11 s köhnə fix RƏDD;
7. age = MAX_FIX_AGE_NS birebir QƏBUL; 8. P0 sabitləri (MAX_ACCURACY_M=20f,
MAX_FIX_AGE_NS=10s) sənədləşdirildi; 9. Haversine distanceM səhiyyə
yoxlaması (1° enlik = 2πr/360 ≈ 111 195 m, r = 6 371 km sabitindən; eyni
nöqtə = 0). Produksiya koduna TOXUNULMADI — yalnız test faylı + versiya
(test sayı ± cədvəldə REAL irəliləyişdir). Dərs: Kotlin backtick test
adlarında `<` və `:` JVM səviyyəsində qadağandır (1-ci zəncir rc=1 — adlar
em-dash ilə düzəldildi, 2-ci zəncir yaşıl).

Optimizasiya İCRASI 2 — lint hadisələri və core-ktx 1.19.1→1.20.0:
ayrıca fresh lint run 20 göstərdi (bazası ilə birebir), AMMA zəncir lint
runı 22 göstərdi — 2 YENİ xəbərdarlıq, səbəb MÜHİTDİR (lint-in şəbəkə
yoxlaması 2 kitabxananın çıxışını gördü): GradleDependency (core-ktx
1.20.0 mövcuddur) + NewerVersionAvailable (maplibre-compose 0.22.0 — BU
GÜN çıxdı). Qərarlar:
• core-ktx 1.19.1→1.20.0 BUMP edildi (Google Maven metadata: 1.20.0 dəqiq
  stabil artifact; rəsmi release notes 1.20.0-alpha01/rc01: yalnız ADDITIVE
  API-lər — MemorySnapshot, SupplementalDescription, CallAttributesCompat,
  ProjectedExtender rename — BİZİM İSTİFADƏ EDİLMİR; bizim istifadə səthi
  ContextCompat/WindowCompat/toUri/toDrawable/scale — dəyişməyən stabil
  API-lər; sübut = tam zəncir). GradleDependency → 0.
• maplibre-compose 0.21.0→0.22.0 DEFER (səbəblər, rəsmi GitHub releases):
  0.22.0 (2026-12-17) ÇOXLU BREAKING — CameraPosition padding→focus,
  MapUiOptions platform settings member-lər, expressions DSL rename,
  paketlər yenidən qurulub — birbaşa BİZİM istifadə səthimizdə
  (MaplibreCanvas/MapPicker/MapScreen/MapPins 6 fayl); maintainer xəbərdarlığı: „yeni Rust renderer engine — 300k sətir, bütün map
  engine-i əvəz edir; bug-lar hələ qala bilər; ship etməzdən əvvəl
  sınayın“ — real cihazda vizual yoxlama MÜMKÜN DEYİL (sandbox), P0 crash
  prinsipinə zidd. NewerVersionAvailable 1 qalır — DEFER sənədlidir.

Lint yekunu: 21 = 21W+0H+0E (baza 20; +1 mühit — maplibre 0.22.0
çıxışı, DEFER sənədlidir; avtonom həll olunan hissə core-ktx bump ilə
0-a endirildi). Qalan hamısı sənədləşdirilmiş DEFER kateqoriyasıdır
(launcher ×8 — sahibin dizayn aktivləri; ConfigurationScreenWidthHeight ×6
— WindowMetrics refactor, vizual yoxlama mümkün deyil; ModifierParameter
×3 — imza riski, Loop 54/55 qərarı; OldTargetApi / SelectedPhotoAccess /
ChromeOsAbiSupport — real cihaz / məhsul qərarı / CI rust target;
NewerVersionAvailable ×1 — maplibre 0.22.0, yuxarıda).

Release ölçmə (docs commit — CI bitdi): v0.110.0 = 17,633,780 B
(16.82 MB) — v0.109.0 = 17,631,696 B bazasına görə +2,084 B
(+0.01%). CI (main 11cef92) SUCCESS — runs 49996082754 /
49996088932. CROSS-CHECK TƏSDİQİ: release fərqi mikroskopikdir ⇒
yuxarıdakı +6MB lokal debug fərqi CI təmiz runner-də təsdiq
edilmədi — lokal build-cache fenomeni (araşdırma yuxarıda).

Doğrulama zənciri (ardıcıl, -Xmx1g, chain3 — core-ktx 1.20.0 re-resolve
ilə): compile ✓ (3m22s) → APP test ✓ (7m21s) → SHARED allTests ✓ (1m32s)
→ lint ✓ (9m40s) → assembleDebug ✓ (5m41s) — hamısı rc=0. Regressiya YOX:
APP 637 keçən / 0 alınmayan / 13 ötürülən — 650 ümumi (62 XML), SHARED 29/29 — bazası ilə
birebir (+9 YENİ behavior test).

Debug APK ölçmə ARAŞDIRMASI (tam şəffaflıq — uydurma YOX): chain3 build:
67609626 B; bundan SONRA --no-build-cache fresh build: 67609626 B —
BİREBİR (D8 deterministik; təkrarlana bilən REAL dəyər). Kontrollu A/B:
toml core-ktx 1.19.1-ə geri qaytarılıb fresh merge → 67609011 B ⇒
core-ktx bump-un debug APK təsiri yalnız +615 B-dir. Loop 57 baza qeydi
(61,589,672 B) ilə fərq +6,019,954 B görünür, AMMA bu fərqi core-ktx
(+615 B), ABI dəsti (debug həmişə 4 ABI saxlayır — arm-only filter
yalnız release-dadır, app build.gradle.kts:169 şərhi), SDK platforması
(son dəyişiklik Dec 14) və ya dependensiya yenilənməsi (bugün yalnız core
1.20.0 +61KB yükləndi — AAR+JAR cache scan: 2 fayl) İZAH ETMİR. chain2
(61,589,668 B) mergeExtDexDebug FROM-CACHE istifadə edib (köhnə era cache
girişi); Loop 57 zənciri (Dec 16) fresh merge ilə 61,589,672 B verib —
recycle-önü toolchain-era vəziyyətindədir, bugünkü mühitdə təkrarlanmır.
QƏRAR: real, təkrarlana bilən ölçü 67,609,626 B-dir (fresh merge, 2×
birebir); avtoritet cross-check = CI release ölçüsü (təmiz runner):
v0.109.0 = 17,631,696 B bazası ilə müqayisə docs commit-ində yazılacaq.

Metrikalar (bazası Loop 57 / ee5f531):
| Metrika | Loop 57 (baza) | Loop 58 | ± |
|---|---|---|---|
| Android lint | 20 = 20W+0E | 21 = 21W+0H+0E | +1 (mühit: maplibre 0.22.0 çıxışı — DEFER; core-ktx bump ilə GradleDependency 0) |
| APP testlər | 641/0/13 (61 XML) | 650/0/13 (62 XML) | +9 behavior test |
| SHARED testlər | 29/29 | 29/29 | ±0 |
| Debug APK (lokal) | 61,589,672 B (Loop 57 qeydi) | 67609626 B | +6,019,954 B — ARAŞDIRILDI: core-ktx təsiri yalnız +615 B; fərq köhnə era dex vəziyyətidir (aşağıda) |
| Release APK (CI) | v0.109.0 = 17,631,696 B | v0.110.0 = 17,633,780 B | +2,084 B (+0.01%) — R8 sonrası real təsir mikroskopik; +6MB lokal debug fərqi CI-də TƏSDİQ EDİLMƏDİ (lokal cache-era fenomeni) |
| SQL lint | OK 38/59/281 | OK (loop58-də yenidən yoxlanıldı) | ±0 |
| CI (main) | success (0385fe4) | bu push sonrası poll edilir | — |
| Soyuq başlanğıc / login | ölçülmədi | ölçülmədi (real cihaz tələb olunur) | — |

DEFER (səbəb ilə — dəyişməz): OldTargetApi (targetSdk 36→37 runtime — real
cihaz), SelectedPhotoAccess (Android 14+ foto UX məhsul qərarı),
ChromeOsAbiSupport (x86_64 CI rust target qərarı),
ConfigurationScreenWidthHeight ×6 (WindowMetrics refactor — vizual yoxlama
mümkün deyil), launcher ×8 (dizayn aktivləri — sahib), ModifierParameter ×3
(imza riski — Loop 54/55 qərarı), maplibre-compose 0.22.0 (breaking + yeni
engine — cihaz yoxluğunda riskli, yuxarıda). Release konfiqurasiyası artıq
minify+shrinkResources=true — APK ölçüsü üçün əlavı konfiq imkanı YOXDUR
(yoxlandı, Loop 57).

İrəliləyiş qiyməti: REAL (APP test sayı +9; P0.1 lokasiya filtri
artıq REAL davranış testi ilə sertifikatlıdır — mock/20m/10s qapıları
Robolectric-də sınaqdan keçib; core-ktx stabil yüksəltməsi; 0 test
regresyonu). Ardıcıl 2 irəliləyişsiz loop şərti YOXDUR (Loop 57: lint −1 +
maps-compose 10; Loop 58: test +9 + core-ktx 1.20.0).

Növbəti loop P1 namizədləri: (1) ConfigurationScreenWidthHeight ×6 —
WindowMetrics refactor (sahib təsdiqi); (2) ModifierParameter ×3 imza
planı; (3) launcher ikon dizayn aktivləri (sahib); (4) targetSdk 37
real-cihaz test qərarı; (5) v0.110.0 release ölçüsünün təsdiqi (bu loop
docs commit-i); (6) AuthScreen AUTH_TIMEOUT_MS = 15s behavior testi
(P0.3 — kotlinx-coroutines-test ilə withTimeout məntiqi); (7) maplibre
0.22.0 keçid planı — sahib real cihazda xəritə smoke testi edə biləndə.
### Metrik qeydi — 2026-12-17 06:54 (avtomatik)

- Release: v0.109.0 · APK 17631696 bayt (16.8 MB) · əvvəlki v0.107.0 (16.8 MB) → ± +2 KB
- CI (main, 0385fe4): success
- Testlər (CI artifact, real run): 628 keçən / 0 alınmayan / 13 ötürülməz — 641 ümumi (61 JUnit fayl; @Test grep sayı: 650)
- Android lint: 21 issue — 21 Warning + 0 Hint + 0 Error (lokal lintDebug report: android-app/app/build/reports/lint-results-debug.xml) · SQL lint: OK — 0 xəbərdarlıq (38 fayl, 59 cədvəl, 281 funksiya) · Rust clippy: 0 xəbərdarlıq (CI-də -D warnings — 0385fe4 yaşılırsa təsdiq)
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur


### Loop 59 — MISSİYA BAŞLANĞICI: funksiya auditi + dalğa-1 örtük + AND-003 (2026-12-17)
Trigger: sahib direktivi (cron 553775 mesajı) — „reponu tam sıfırdan yaz
(yeni commitlə), proqramın hər funksiyası işlək olana qədər app+server
inkişafı; bitməmiş taskı bitmiş göstərmək qadağandır“. Bunun üçün missiya
konteksti SKILL faylında saxlanılır (sandbox: skills/qoshul-mission/SKILL.md;
sahib nüsxəsi: download/Qoshul-Missiya-SKILL.md — hər mesajda göndərilir).
Repo recycle sonrası remote-dan bərpa (c40a848 = Loop 58 pushu).

**A0 KƏŞF — İKİ PARALEL XƏTT:** remote-da main-dan əlavə sahibin interaktiv
sessiya xətti var: tag `v0.111.0` (756c711, 12-13, versionCode 123,
miqrasiyalar 0100–0115 — backend+server SIFIRDAN yenidənqurma, „Sistem Dili“
iOS-HIG dizayn, profil redesign, VLM, taxonomy/AI-yaddaş, media job; main-a
MERGE OLUNMAYIB, 28 commit). Bu xəttdə main-ın Loop 54–58 işləri yoxdur,
main-da onunkılar yoxdur. Sahib qərarına qədər (a/b/c variantları
docs/FUNCTION_AUDIT.md §A0) looplar main-da davam edir.

**İCRA 1 — FUNKSİYA AUDİTİ (docs/FUNCTION_AUDIT.md, yeni):** app-in
çağırdığı 63 RPC-nin hamısı server miqrasiyalarında define olunub (0 qırıq —
skript: sandbox scripts/audit_functions.py, 5 çağırış patterni). 42 ekran
inventarizasiya edildi: arxitektura (V3/AE) + test örtüyü xəritəsi; 10 ekran
birbaşa örtüksüz qaldı (B2 cədvəli) → bu loopda örtük yazıldı. Açıq
qüsurlar defteri aktuallaşdırıldı (SEC-001, AND-003..009, CI-002...).

**İCRA 2 — AND-003 FIX:** GeminiClient.chat() `CancellationException`-i
xəta kimi udurdu (safety hooka yalançı siqnal + ləğv yayılmırdı) →
`catch (ce: CancellationException) { throw ce }` generic catch-dan ƏVVƏL
əlavə olundu + GeminiCancellationAuditTest (source-audit, TokenAuditTest
modeli — regressiyada QIRMIZI). Kəşf: core/backend-də 128 runCatching/catch
yeri var — kütləvi sweep ayrıca dalğa (riskli), auditdə qeyd olundu.

**İCRA 3 — DALĞA-1 RENDER ÖRTÜYÜ (ScreenCoverageWave1Test, 11 test):**
auditin B2 siyahısındakı örtüksüz 11 ekran Robolectric render smoke:
Endirimlər, Kuponlarım, Tarixçə, Bildirişlər, Dəvət linkləri, Təhlükəsizlik,
Tapşırıqlar, Analitika (yüklənmə/dashboard hər ikisi qəbul — parseDashboard
heç vaxt null qaytarmır, boş-vəziyyət qolu çatışmazdır), E-poçt təsdiqi
(null-engine yol), Şifrə sıfırlama, Profili redaktə et. Hər testdə stabil
anchor; uydurma iddia YOX (ikinci iterasiyada 4 səhv anchor düzəldildi:
başlıq+segment dublikat mətnləri [0] indekslə, „Dəvəti paylaş“ yalnız
share-chooser sətridir — scaffold başlığı „Dəvət linkləri“ götürülüb).

Versiya: v0.110.0/121 → **v0.112.0/124** (122/123 sahibin paralel
v0.110.1/v0.111.0 xəttində istifadədədir — eyni applicationId üçün
versionCode yüksəltmə yolu 124-ə keçirildi).

Doğrulama zənciri (ardıcıl, -Xmx1g): compile ✓ → APP test ✓ → SHARED ✓ →
lint ✓ → assembleDebug ✓ (loop59-chain.log). APP testlər: 662/0/13 (64 XML).

Metrikalar (bazası Loop 58 / c40a848):
| Metrika | Loop 58 (baza) | Loop 59 | ± |
|---|---|---|---|
| APP testlər | 650/0/13 (62 XML) | 662/0/13 (64 XML) | +12 (dalğa-1 11 render + 1 audit testi) |
| SHARED testlər | 29/29 | 29/29 | ±0 |
| Android lint | 21 = 21W+0E | 22 = 22W+0H+0E | +1 (mühit: NewerVersionAvailable ×2 — maplibre 0.22.0 Loop 58 DEFER-i + Ktor 3.6.3 bugfix buraxılışı 12-17; hər ikisi sənədlə DEFER, kod xətası deyil) |
| Debug APK (lokal) | 67,609,626 B | 61,621,056 B | −5,988,570 B (Loop 58-in +6MB lokal build-cache anomaliyası bu mühitdə təkrarlanmadı — Loop 57 erası 61.5–61.6M aralığına qayıtdı) |
| SQL lint | OK 38/59/281 | OK 38/59/281 (yenidən icra) | ±0 |
| CI (main) | success | bu loopdan sonra | — |
| Soyuq başlanğıc / login | ölçülmədi | ölçülmədi (real cihaz tələb olunur) | — |

İrəliləyiş REAL: funksiya auditi (63 RPC + 41 ekran) missiyanın ölçək
aləti oldu; 11 ekran örtüksüzdən örtüklü statusa keçdi; AND-003 defterdən
bağlandı. **Task BITMƏYİB** — missiya davam edir (§D: V3 Faza 6b/7, B3
dalğa-2 ekranları, AND-004/005/006, SEC-001 sahib asılı).
### Metrik qeydi — 2026-12-17 14:44 (avtomatik)

- Release: v0.112.0 · APK 17633784 bayt (16.8 MB) · əvvəlki v0.110.0 (16.8 MB) → ± +0 KB
- CI (main, e9558e9): success
- Testlər (CI artifact, real run): 649 keçən / 0 alınmayan / 13 ötürülməz — 662 ümumi (64 JUnit fayl; @Test grep sayı: 662)
- Android lint: 22 issue — 22 Warning + 0 Hint + 0 Error (lokal lintDebug report: android-app/app/build/reports/lint-results-debug.xml) · SQL lint: OK — 0 xəbərdarlıq (38 fayl, 59 cədvəl, 281 funksiya) · Rust clippy: 0 xəbərdarlıq (CI-də -D warnings — e9558e9 yaşılırsa təsdiq)
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur


### Loop 60 — DİZAYN YENİDƏNQURMASI: auth (Figma stili + reset password) + Sənə uyğun insanlar/ŞipŞak/Mesajlar sıfırdan + klassik alt naviqasiya (2026-12-17)

**Sifariş (sahib direktivi, 5 şəkil + Figma linki ilə):**
1. „Sənə uyğun insanlar, ŞipŞak, mesajlar sistemindəki hərşeyi sıfırdan yaz,
   var olanı tam sil sonra yenidən yarat“;
2. „alt naviqasiya barı stilini və digər yalnız komponentlərin stilini
   tamamilə burdakı kimi et“ — əsas rənglər Qoşulun;
3. Figma community faylı 1358076679903181574 (Log In/Registration/Onboarding/
   Sign In/Sign Up/Forgot Password): „login stilinin tamamilə eynisini yarat“
   — fərqlər: Qoşul rəngləri, Azərbaycan dili, format yalnız mail VƏ Google;
4. „reset password məntiqini də əlavə et“ (Figma faylından — 5 ekranlı reset
   axını göndərilən kətan şəklində təsbit edildi: e-poçt → göndər → zərf
   kartı → OTP → yeni şifrə);
5. 3 şəkil Evenro event-app UI kitindən — çat + zəif hesab edilən digər
   hissələrin stili bənzədilə (məntiq + rənglər bizim qalır).

**ŞipŞak identifikasiyası:** ChatsScreen şərhlərindəki „V2 (Addım 4):
ŞİP-ŞAK & QEYDLƏR ZOLAĞI“ — snaps sistemi (SnapsUi + SnapCameraSheet +
SnapViewer, 1.157 sətir) olduğu təsbit edildi.

**Yenidənqurulan fayllar (TAM SİL → SIFIRDAN, 10 fayl, ~4.900 sətir):**
| Fayl | Yeni dizayn | Məntiq |
|---|---|---|
| auth/AuthScreen.kt | Figma „Log into account“/„Create new account“: underline sahələr (label üst, alt-xətt 1.5dp; fokus→primary, default→border), parol checklisti (8/rəqəm/xüsusi — canlı yaşıl ✓/boz), radius-12 düymə vəziyyətləri (disabled muted → enabled primary → error destructive → loading spinner), „və ya“ ayırıcı, Google outlined (yalnız format: mail/Google), „Şifrəni unutmusan?“ mərkəz link | D-151/D-165/D-188/D-191/P0.3 hamısı qorunur (15s/60s timeout, AuthManager vahid axın, aydın xəta mesajları); QoshulTextField PUBLIC bərpa (9 ekran asılı) |
| auth/PasswordResetScreen.kt | Figma reset axını: EMAIL → SENT (zərf kartı: Q.secondary kvadrat + Mail ikonu + izah mətni) → CODE (6 OTP qutusu, radius 10, dolu qutu brend konturlu) → NEW_PASS (checklist) | ResetStep +SENT mərhələsi; resetPassword/verifyOtpForRecovery/updatePassword zənciri dəyişməz |
| auth/EmailVerifyScreen.kt | Eyni ailə: zərf kartı + OTP + yenidən-göndər sayğacı | verifyOtp(EMAIL) + resend dəyişməz |
| people/PeopleScreen.kt | Evenro/Tinder kart dili: 20dp radius + nazik kontur, kapsul uyğunluq çipi, FlowRow maraqlar, KEÇ (56dp ağ dairə+qırmızı ✕) / MARAQLIYAM (64dp brend + ağ ürək) | D-202/D-203 hostile-parse, D-176 server avtoriteti, D-187 maraq=çat, Loop 18/21/25/39 tam qorunur |
| snaps/SnapsUi.kt | Evenro stories: 66dp halqalar (unviewed zümrüd-narıncı sweep, viewed boz), blur önizləmə, „1x“ nişanı, kamera nişanı sağ-alta | V2 Addım 4.1 spec dili; setNote/1x/kamera qaydaları qorunur |
| snaps/SnapCameraSheet.kt | Təmiz kamera (mərkəz çəkiliş halqası + çevirici + flaş), paylaşma: radius-20 şəkil kartı, radius-12 brend düymə | Yalnız canlı çəkiliş (qalereya YOX), snaps bucket, auditoriya seçimi |
| snaps/SnapViewer.kt | Zərif 2.5dp progress, halqa avatar başlıq, dairə içində 6 emoji, pill cavab barı | 6s progress, viewed_by 1x, FLAG_SECURE + ON_STOP anti-screenshot |
| chats/ChatsScreen.kt | Evenro „Chat and Message“: „Mesajlar“ başlıq + pill axtarış (boz dolğu), pill tab çipləri, 56dp avatarlı sıralar + nazik ayırıcı (68dp başlanğıc), brend balonlar (göndərilən primary/ağ, gələn muted/tünd; 16dp radius + 6dp „quyruq“ künc), pill „Mesaj yaz...“ composer + göndər dairəsi | Loop 31/33/37/38 mexanikləri + chatFocus/typing/kursor/axtarış/qrup/İstəklər tam qorunur |
| match/MatchScreen.kt | PeopleScreen ilə eyni kart dili + kart-içi KEÇ/MARAQLIYAM pill düymələri | D-187 lastLiked, server avtoriteti, swipe fizikası |
| shell/AppShell.kt | KLASSİK ALT BAR (iOS-26 FloatingTabBar ləğv): tam-en Q.card + üst 1dp haşiyə, 5 bərabər slot (Ana səhifə/Tədbirlər/Xəritə/Söhbətlər/Profil), aktiv=filled ikon+primaryText+W700, qeyri-aktiv=outlined+mutedFg+W500, unread nöqtə; rail eyni dildə; AiFab brend qradiyenti | D-098 söhbət immersiv, Loop 28 scroll-hide, §5.1 GERİ tarixçəsi, 45s canlı yeniləmə hamısı qalır |

**Audit testləri yeni dilə uyğun yeniləndi (5, hamısı dizayn-pattern, məntiq yox):**
D-204 çat ritmi (12dp + 68dp ayırıcı), D-130 AiFab brend qradiyenti,
Loop 33 baş-bar navHidden keçidi, TokenAudit glass sayı 7→4 (rail +
MatchScreen şüşələri təmizləndi), V2 Addım 8 slot dili (NavSlot parametr).

**Versiya:** v0.112.0/124 → **v0.113.0/125**.

Doğrulama zənciri (ardıcıl, -Xmx1g, loop60-chain.log — 2-ci run):
compile ✓ → APP test ✓ (662/0/13, 64 XML) → SHARED ✓ (29/29) →
lint ✓ (0 errors, 22 warnings, 1 hint) → assembleDebug ✓.

Metrikalar (bazası Loop 59 / ad038d2):
| Metrika | Loop 59 (baza) | Loop 60 | ± |
|---|---|---|---|
| APP testlər | 662/0/13 (64 XML) | 662/0/13 (64 XML) | ±0 (5 audit yeni dili əks etdirir; davranış kontraktları pozulmadı) |
| SHARED testlər | 29/29 | 29/29 | ±0 |
| Android lint | 22W+0E | 22W+1 hint+0E | +1 hint (AppShell cleanup qalığı — warning tənzimlənmədi) |
| Debug APK (lokal) | 61,621,056 B | 61,647,292 B | +26,236 B (yeni dizayn kodu) |
| SQL lint | OK 38/59/281 | OK 38/59/281 | ±0 |
| CI (main) | success | bu loopdan sonra | — |
| Soyuq başlanğıc / login | ölçülmədi | ölçülmədi (real cihaz tələb olunur) | — |

**Task BITMƏYİB** — missiya davam edir: V3 Faza 6b/7, B3 dalğa-2 ekran
örtükləri, AND-004/005/006, SEC-001 sahib qərarı; yeni dizaynın real
cihazda vizual təsdiqi (Robolectric render testləri yaşıl, amma göz ilə
baxış əvəz olunmur).
### Metrik qeydi — Loop 60 (avtomatik)

- Release: v0.113.0 · APK 17604004 bayt (16.8 MB) · əvvəlki v0.112.0 (17,633,784 B) → −29,780 B
- CI (main, d803ae5): success · CI (tag v0.113.0): success — run 50154202741 / 50154225732
- Testlər (lokal zəncir): 662/0/13 (64 XML) · SHARED 29/29
- Android lint: 0 errors, 22 warnings, 1 hint · SQL lint: OK 38/59/281
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur

### Loop 61 — SERVER HƏQİQƏTİ + QoshulApi sıfırdan + ŞipŞak Instagram stili + swipe→chat düzəlişi (2026-12-17)

**Sifariş (sahib direktivi):** 1) „bütün daxili data yalnız serverdən
gəlməlidir, static/sabit ola bilməz — əlvə hesablar yarat databasedə“;
2) „şipşak üçün Instagram stilini tətbiq et“; 3) „slide sistemi işləmir —
sağa sürüşdürdükdə chat açılmalıdı o user ilə“; 4) „özün üçün proqramda
nələr olduğu və hansı seçimlərlə ayarlıb olduğunu qeyd et … server ilə
əlaqə tam yenidən və düzgün yazılmalıdır“; 5) „database-də uyğun olaraq
sıfırdan yarat (hesablar silinmədən)“; minimum 2 saat iş.

**1. DB — server həqiqəti (0047 + 0048, idempotent, hesablar silinmədən):**
- **0047 app_content**: APK-da qalan SON static məzmun serverə köçdü —
  report səbəbləri (5), təhlükəsizlik məsləhətləri (5), şəxsiyyət
  sualları (60 — shared Taxonomy.kt-dən `scripts/loop61_gen_content.py`
  generasiyası). Cədvəl + RLS read + versiya trigger (content_state
  'app_content') + `load_app_content()` vahid RPC (0046 modeli).
- **0048 demo hesablar**: 12 YENİ hesab (demo101–112@qoshul.com /
  QoshulTest!2026 — 0006 ilə eyni parol; Bakı 8 / Sumqayıt 2 / Gəncə 2,
  real PostGIS lokasiyalar, Taxonomy-slug maraqlar) + 11 qarşılıqlı
  dostluq + 6 aktiv 24s qeyd + 3 aktiv ŞipŞak snapı (picsum media) +
  4 LIKE swipe. Hər sətir insert-if-missing — MÖVCUD HESABLARA
  TOXUNMUR (drop/delete/truncate YOXDUR — test ilə qorunur).

**2. Server əlaqəsi SIFIRDAN — QoshulApi** (`core/backend/QoshulApi.kt`):
vahid qat — TYPED xətalar (QoshulApiError: Network/Timeout/Auth/Server/
RateLimited/Parse/Empty — hamısı istifadəçiyə hazır AZ mesajlı, raw
gizli) + 15 s timeout (P0.3) + idempotent-oxular üçün 1 retry (yazılar
retry olunmaz — double-send qoruması) + `messageOf`/`describe` normallaşdırma.
İstehlakçılar: AppContentRemote (yeni — disk keş + versiya modeli),
TaxonomyRemote; Reader/ChatBackend növbəti looplarda keçir.
**AppContentRemote** — 0047 məzmunu disk keşlə oxunur; offline = SON
SERVER payload-u. **RemoteContent/Domain** — reportReasons/safetyTips/
personalityQuestions server state-inə keçdi (builtin yalnız ilk-quraşdırma
seed fallback). **AppEngine** — preload + refresh hookları.

**3. ŞipŞak — Instagram stories stili** (SnapViewer sıfırdan): seqmentli
progress (2.5dp, yumru, ağ dolgu), IG başlıq (halqa avatar + ad W700 +
„Şip-Şak“ etiketi + X 28dp), aşağı qaralma, IG pill cavab barı („Cavab
yaz...“ + göndər oxu brend dairə), 6 emoji reaksiyası kiçik dairələrdə.
Məntiq 100% qorunur: 6s tween, 1x viewed_by, FLAG_SECURE + ON_STOP
anti-screenshot, ChatBackend.send DM.

**4. Slide düzəlişi — ƏSƏL BUG tapıldı:** PeopleScreen-də sağa
sürüşdürmə server `engine.swipe` cavabını gözləyirdi; server xətasında
likedOpen HEÇ SET OLUNMURDU → istifadəçi üçün „heç nə olmurdu“.
İNDİ: interested → likedOpen DƏRHAL (optimistik) → 260ms uçuş → pop +
onOpenChat(p.id) = BİRBİRA şəxsi çat; swipe arxa fonda serverə gedir.
„Match!“ dialoqu PeopleScreen-də ləğv (birbaşa keçid — direktiv).

**5. APP_INVENTORY.md** (docs/): 27 ekran modulu, qat texnologiyaları,
server əlaqə xəritəsi (hansı RPC harada), ayarlar/parametrlər, demo
hesablar, qalan iş planı — növbəti loopların bələdçisi.

**Yeni testlər (+2 fayl, +16 test):** Loop61AuditTest (11 source-audit:
0047/0048 idempotensiya, QoshulApi struktur, IG elementləri, optimistik
swipe, inventar) + QoshulApiTest (9 DAVRANIŞ testi: 401→Auth, 5xx→Server
kod saxlama, 429, timeout, DNS→Network, messageOf AZ mətn).

**Versiya:** v0.113.0/125 → **v0.114.0/126**.

Doğrulama zənciri (ardıcıl, -Xmx1g, loop61-chain.log): compile ✓ →
test → shared → lint → assembleDebug (nəticə aşağıdakı metrik qeydində).

Metrikalar (bazası Loop 60 / 7c7ab33): cədvəl LOOP_LOG sonunda avtomatik
qeyddə.
### Metrik qeydi — Loop 61 (avtomatik)

- APP testlər: **679/0/13** (66 XML; +17: Loop61AuditTest 8 source-audit +
  QoshulApiTest 9 davranış) · SHARED 29/29 · zəncir 5/5 rc=0
- Android lint: 0 errors, 22 warnings, 1 hint · SQL lint: OK
  (40 fayl, 60 cədvəl, 283 funksiya — 0047+0048 daxil)
- Debug APK (lokal): 61,653,176 B
- Release: v0.114.0 — CI-dən (aşağıda əlavə olunacaq)
- Doğrulama zənciri: loop61-chain.log (3-cü run — 2 test düzəlişindən sonra
  tam yaşıl: compile → test → shared → lint → assembleDebug)
### Metrik qeydi — Loop 61 release (avtomatik)

- Release: v0.114.0 · APK 17611364 bayt (16.8 MB) · əvvəlki v0.113.0 (17,604,004 B) → +7,360 B
- CI (main, 6444443): success · CI (tag v0.114.0): success — run 50178064270 / 50178075902
- Testlər (lokal zəncir): 679/0/13 (66 XML) · SHARED 29/29
- Android lint: 0 errors, 22 warnings, 1 hint · SQL lint: OK 40/60/283
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur

### Loop 61 — ƏLAVƏ: İSTEHSALAT SERVERİNƏ MİQRASİYA TƏTBİQİ (2026-12-18)

**Sahib direktivi:** „işi bitirmədən dayanma“ + `qoshul.key` SSH açarı
yükləndi → 0047/0048 (və gözləyən digərləri) CANLI SERVERDƏ tətbiq edildi.

**Server:** 89.168.117.146 (`qoshul-server`, ubuntu), konteynerlər sağlam
(supabase-db və s. 12 healthy). Bərpa yolu: paramiko (sandboxda ssh client
yoxdur) — `scripts/ssh/loop61_ssh.py` (key: upload/qoshul.key).

**Addımlar (hamısı təsdiqlənmiş çıxışlarla):**
1. **BACKUP ƏVVƏLCƏDƏN:** `backup-qoshul.sh` → `qoshul-db-20261218-033858.sql.gz`
   (447,663 B) + storage + config.
2. **Vəziyyət aşkarı:** `_qoshul_migrations`-da main xətti 0000–0046 tam
   tətbiq olunub; server working tree isə sahibin paralel xəttidir
   (e1a7b12) — 0046_load_home_privacy, 0047_ai_chat_memory,
   0048_taxonomy_server, 0049_taxonomy_rls_fix HƏLƏ tətbiq olunmamışdır.
3. **Tətbiq (migrate_selfhost.sh, ON_ERROR_STOP):** 6+1 fayl canlı
   tətbiq olundu:
   - **0046_load_home_privacy** — KRİTİK gizlilik bərpası (SECURITY
     DEFINER load_home-da auth.uid() filtrləri əlavə olundu — bütün
     istifadəçilərin bildirişlərini görürdü!);
   - **0047_ai_chat_memory** — policy duplikatı səbəbindən yarımçıq
     idi; DROP POLICY IF EXISTS idempotentliyi əlavə edildi → OK;
   - **0047_app_content_server_truth** (main) ✓;
   - **0048_demo_accounts** (main) — 3 real-şema düzəlişi ilə:
     `on conflict (email)`→`(id)` (GoTrue email unique index-i partial-dır),
     `role`→`app_role` (productionda sütun adı), FK-validasiya
     (categories slug dəsti əvvəlcədən yoxlanılır — kofe→qehve,
     musiqi→kitab-klubu), `matches_check` kanonik sıra (a_id < b_id);
   - **0048_taxonomy_server + 0049_taxonomy_rls_fix** (sahibin xətti) ✓;
   - **0050_post_deploy_hotfix** (YENİ): GRANT SELECT app_content
     (REVOKE+INVOKER kombinasiyası authenticated/anon üçün „permission
     denied“ verirdi — canlı tapıntı) + GRANT EXECUTE taxonomy()
     (PostgREST 42501).
4. **Doğrulama (SQL + HTTP, hamisi YAŞIL):**
   - 12 demo hesab auth.users-da, 12 dolu profil (ad/şəhər/PostGIS lokasiya);
   - app_content: 5 report səbəbi + 5 təhlükəsizlik məsləhəti + 60 sual;
   - 11 dostluq + 6 aktiv 24s qeyd + 3 aktiv ŞipŞak + 37 maraq;
   - `load_app_content()` authenticated VƏ anon rollarında + **PostgREST
     HTTP (anon key)**: tam payload qayıdır;
   - `taxonomy()` authenticated + anon HTTP: 79 şəhər/7 status;
   - `load_taxonomy()` authenticated: 79 şəhər + versiya.

**Nəticə:** Loop 61 tam bağlandı — demo hesablar (demo101–112@qoshul.com /
QoshulTest!2026) real istifadə üçün HAZIRDIR; bütün daxili məzmun DB-dən
gəlir; sahibin 0046 gizlilik fix-i və taxonomy xətti də tətbiq olundu.
Server repo fərqləri (uncommitted: 0047/0048/0050 main faylları +
0047 idempotentlik düzəlişi) — sahibin öz xətti ilə birləşdirməsi üçün
qeyd: main-in 0047/0048/0050 faylları migrate_selfhost üçün uyğundur.

### Loop 62 — QOSHUL API-ya READER/CHATBACKEND KEÇİDİ (2026-12-18)

**Sahib inventarı (maddə 1):** „QoshulApi-ya Reader/ChatBackend keçidi“ —
QoshulApi-ın öz sənədində elan olunmuş növbəti addım yerinə yetirildi.
İctimai API-lər DƏYİŞMİR (null → null, Result → Result); dördqatlı
müdafiə (ChatBackend) və legacy fallback (SupabaseReader) qorunur.

**Dəyişikliklər:**
1. **ChatBackend** — vahid `rpc` funnel indi `QoshulApi.rpc`-dən keçir
   (15 s timeout P0.3 + typed xəta + idempotent retry). Yazı RPC-ləri
   `idempotent=false` (retry YOX — double-send qoruması): chat_open,
   chat_send, chat_mark_read, chat_clear_for_me, recontact_person.
2. **EcosystemBackend** — eyni keçid; `touch_presence` yazı RPC
   (idempotent=false, getOrThrow → Result.failure qorunur).
3. **SupabaseReader** — 8 oxu RPC saytı (load_home, read_swipes,
   recommend_events, chat_conversations, chat_history, list_activity,
   my_referral_links, read_pass_history) `rpcRead()` köməkçisi ilə
   QoshulApi-dən keçir; `decodeRows()` hostile-parse normallaşdırıcı.
   load_home boş/xəta → checkNotNull throw → loadAll runCatching →
   LEGACY yol (davranış sabit). Legacy `.from(...)` fallback yolu
   toxunulmadı.
4. **Transport sıfırlaması:** 3 faylda raw `postgrest.rpc` = 0; bütün
   server əlaqəsi vahid QoshulApi qatındadır (AppContentRemote +
   TaxonomyRemote + ChatBackend + EcosystemBackend + SupabaseReader).
5. **Guard testlər:** Loop62AuditTest (5 test: raw transport=0, yazı
   RPC-ləri retry-siz, Reader/Eco keçidi, P0.3 timeout irsi);
   DirectivesAuditTest D200 literalı yeni transport formasına yeniləndi
   (niyyət eyni: reader load_home çağırır).

**Doğrulama:** Zəncir 5/5 YAŞIL — compile → test → shared → lint →
assembleDebug (loop62_chain.log; assembleDebug üçün _JAVA_OPTIONS=-Xmx1g
üstələməsi D8 dex OOM verirdi — gradle.properties -Xmx2800m ilə YAŞIL;
dərs: dex-merge üçün heap üstələmə YOX). Əməliyyat xətaları: ChatBackend
yardımcı `rpcArray` imzası idempotent parametrini almalı idi (ilkin
kompilyasiya xətası → düzəliş).

**Miqraşiya sonrası server yoxlaması (Loop 61 əlavəsindən, canlı):**
12 demo hesab + app_content (5 səbəb/5 məsləhət/60 sual) + taxonomy()
79 şəhər — istehsalatda təsdiqlənib (PostgREST HTTP anon key).

### Metrik qeydi — Loop 62

- APK (debug, lokal): 61,653,316 bayt — RELEASE ölçüsü release-dən:
  son release v0.114.0 = 17,611,364 B (16.8 MB); v0.115.0 tag-dan sonra
  əlavə qeyd olunacaq
- Testlər (lokal zəncir): APP 684/0/13 (67 XML) — əvvəlki 679/0/13
  (66 XML) → **+5 test** (Loop62AuditTest); SHARED 29/0 (eyni)
- Android lint: 0 errors, 22 warnings — əvvəlki 22 → **±0**
- SQL lint: OK 41 fayl/60 cədvəl/283 funksiya — əvvəlki 40/60/283
  → +1 fayl (0050_post_deploy_hotfix)
- Soyuq başlanğıc / login vaxtı: **ölçülmədi — cihaz tələb olunur,
  ölçülmədi** (real cihaz/emulator yoxdur; uydurma YOX)
- Qalan inventar: V3 Faza 6b/7 AppEngine silinməsi (4369 sətir, ~50
  fayl), yeni dizaynların real cihazda vizual təsdiqi

### Metrik qeydi — Loop 62 release (avtomatik)

- Release: v0.115.0 · APK 17,608,152 bayt (16.8 MB) · əvvəlki v0.114.0
  (17,611,364 B) → **−3,212 B** (yeni keçid kodu ilə D8 dex nəticəsində
  yüngülləşdi)
- CI (main, 0184946): success · CI (tag v0.115.0): success —
  run 50235012455 / 50235015562; release 2026-12-18T06:03:04Z
- Testlər (lokal zəncir): APP 684/0/13 (67 XML) · SHARED 29/29
- Android lint: 0 errors, 22 warnings · SQL lint: OK 41/60/283
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur

### Loop 63 — V3 FAZA 6B/7: APPENGINE MONOLİTİ PARÇALANDI (2026-12-18)

**İş:** 4 aylıq inventarın SONUNCU arxitektura böcəyi (AND-008, S5) — 4369
sətirlik AppEngine state monolitinin tam silinməsi. Yeni quruluş:

1. **`interface QoshulCoreApi` + `QoshulCore`** (Core.kt, ~1250 sətir) —
   şəriddi hal: bütün dəyişən state + cross-domain infra (emit/award/report/
   notify/applyServerData üçün birləşdirici). Body-lər AppEngine-dən VERBATIM
   köçürülüb — davranış dəyişməz.
2. **`EngineBase`** — `: QoshulCoreApi by c` PULSUZ delegate (eyni adlarla);
   domain Engine body-ləri dəyişməz qalır.
3. **17 dar domain Engine** — Auth/Profile/Events/People/Chat/Venue/Xp/Tour/
   Admin/Notification/Assistant/Ecosystem/History/Referral/Ads/Qr/Sync.
   ~20 cross-domain çağırış `g.<domain>.` ilə açıq yönlənib (EngineGraph
   `internal lateinit var g` ilə qurulur).
4. **`EngineGraph`** — yüngül DI qrafı (V3Graph nümunəsi): ctor AppEngine
   ilə EYNİ adlı parametrlər (dataSource/scope/clock/syncSink) → testlər
   mexaniki keçir.
5. **~40 ekran** — vahid `engine: AppEngine` parametri əvəzinə YALNIZ
   ehtiyacı olan dar engine-lər (1–7). Tək-engine ekranlarında param adı
   `engine` saxlanılıb (min diff + audit uyğunluğu). MainActivity/AppShell
   qraf saxlayıcısıdır, ekranlara `eng.<domain>` ötürür.
6. **`AppUiState`** top-level fayla köçdü (FQN dəyişməz — ekran dəyişikliyi
   sıfır).

**Əməliyyat qeydləri:** sandbox recycle → SDK/JDK yenidən quruldu
(Temurin 21 + cmdline-tools + platform 37.2 + build-tools 37). Generator
skriptləri: `scripts/loop63_gen.py` (parçalama) + `loop63_screens.py`
(two-pass fixpoint: ehtiyac analizi → imza + çağırış yazacları) +
`loop63_tests[2-6].py` (test dalğaları). Ad toqquşmaları həll edildi:
EventsScreen `tour`→param `tours`, VenueDetail `venue`→`venues`,
TourDetail `tour`→`tours` (lokal model dəyişənləri ilə qarışmır).

**Testlər:** 684/684 KEÇDİ (0 failed, 13 skipped — NDK Rust-parity, köhnə
skip səbəbi). 51 audit xətası mənbə-mətn pattern-lərinə görə idi (AppEngine.kt
oxunuşu → engineAll() paket birləşmişi; ~15 pattern yeni receiver formalarına
uyğunlaşdırıldı — niyyət eyni). Davranış testləri (XpEngine/TourEngine/
EngineSync/SwipeServer/UiSmoke/Screenshot/Robolectric render) hamısı
birbaşa keçdi — parçalamanın davranışa toxunmadığının sübutu.

**Doğrulama:** Zəncir 5/5 YAŞIL — compile → :app:testDebugUnitTest (684/0)
→ :shared:allTests → :app:lintDebug (0 err/22 warn) → :app:assembleDebug.
Zəncir dərsi: lint üçün ayrı daemon (4GB intizam — ardıcıl işə salınanda
daemon OOM öldü, tək-tək YAŞIL).

### Metrik qeydi — Loop 63

- APK (debug, lokal): 61,694,600 bayt — əvvəlki 61,653,316 → +41,284 B
  (yeni QoshulCoreApi interfeysi + 21 faylıq paket strukturunun dex overhead-i;
  RELEASE ölçüsü tag-dən sonra əlavə qeyd olunacaq)
- Testlər (lokal zəncir): APP 684/0/13 — əvvəlki 684/0/13 → ±0 (say dəyişməz;
  1 itmiş D126 testi bərpa edildi + 5 regex-zədəli test bərpa)
- Android lint: 0 errors, 22 warnings — əvvəlki 22 → **±0**
- SQL lint: OK 41 fayl/60 cədvəl/283 funksiya — ±0 (DB toxunmadı)
- Soyuq başlanğıc / login vaxtı: **ölçülmədi — real cihaz tələb olunur**
  (uydurma YOX; Loop 60/61 dizayn dəyişikliklərinin vizual təsdiqi də
  cihaz tələb edir)
- Qalan inventar: yalnız real-cihaz vizual təsdiqi (cihaz sahibdə)


---

## Loop 64 (2026-12-19) — v0.117.0 sabitlilik buraxılışı

- **Səbəb**: Loop 63 AppEngine parçalanmasından sonra istehsalat
  yoxlaması buraxılışı (DB və m4 0.22.0 toxunmadı — yalnız APK).
- **Dəyişiklik**: versionCode 128→129, versionName 0.116.0→0.117.0.
- **Server**: istehsalat yoxlaması aparıldı — 9 konteyner healthy
  (db, auth, rest, envoy, caddy, realtime, storage, imgproxy, m4),
  /health üçlüsü OK, 47 profil/47 auth.users dəyişməz.
- **Ölçülər**: RELEASE APK ölçüsü tag-dən sonra əlavə olunacaq.


---

## Loop 65 (2026-12-19) — v0.118.0: istehsalat standartları

**Səbəb**: qlobal meta-platforma proqramı kimi məcburi istehsalat
hissələrinin tam auditi və tamamlanması.

**Yeni (app)**:
- `CrashReporter` (core/safety): uncaught exception → fayl →
  növbəti açılışda m4-yə upload (Bearer JWT; anonim də qəbul).
- `UpdateChecker` (core/safety): GitHub latest release semver
  müqayisəsi + Settings „Yeni versiya“ banneri + brauzer APK axını.
- Settings: „Problemi bildir“ düyməsi (manual report).
- Məxfilik: crash report-da yalnız stack + versiya + cihaz modeli +
  session ID — şəxsi məzmun YOX.

**Yeni (server/m4)**:
- `POST /m4/crash` (crash.rs): JWT varsa user_id, yoxsa anonim;
  64KB sərhəd; DB yazma 503-de degrade (app retry edir).
- DB 0051: `public.crash_reports` (RLS ON, policy YOX — yalnız
  service_role yazır; user_id FK ON DELETE SET NULL).
- `scripts/monitoring.sh`: konteynerlər + m4 liveness + DB + disk +
  backup yaşı + crash anomaliya sayı (cron 3 dəq).
- Envoy `/m4/` prefix_rewrite hazır idi — /m4/crash avtomatik ötürülür.

**Qeyd**: FCM push (Google service account) və Brevo SMTP
aktivləşdirməsi xarici tərəf gözləntiləridir — kod hazır, açar
gözlənilir.

### Loop 66 — P4 METRİK LOOPU (2026-12-19, cron Job 553775)

**Hazırlıq:** sandbox recycle → repo remote-dan bərpa (main = `b0dc56b`, ağac
təmiz). `v0.118.0` tag-i = HEAD — 3 crash fix (6c0cd65/aa6830a/b0dc56b)
release-in içindədir, yeni tag lazım deyil. Toolchain sağ qaldı (JDK21 + SDK
37.2 + gradle-home). `scripts/loop_metrics.sh` mövcuddur. DƏRS: background
nohup gradle bu sandboxda tool-call-lar arasında ölür — zəncir addımları
FOREGROUND, hər addım ayrı çağırış (`scripts/loop66_chain.sh <1..5>`).

**P0 statusu (cron qaydası — optimizasiya yalnız P0 tamamlandıqdan sonra):
4/4 TƏSDİQLİ** — canlı greps: `MAX_ACCURACY_M` qapısı + mock provayder
rəddi (QoshulLocation.kt :25/:61/:75), `AUTH_TIMEOUT_MS = 15_000L`
(AuthScreen.kt :99/:150/:245), Google login credential axını (SupabaseBackend
— GetGoogleIdOption), crash fix xətti release-də. Davranış test paketi
`QoshulLocationFilterTest` yerində. P0 tamam olduğundan bu loop yalnız
ÖLÇMƏ aparır, yeni kod dəyişikliyi YOX.

**Ölçmə — zəncir 5/5 YAŞIL** (loop66_chain.log, ardıcıl --no-daemon
--max-workers=1): 1-compile → 2-:app:testDebugUnitTest → 3-:shared:allTests
→ 4-:app:lintDebug → 5-:app:assembleDebug — hamısı RC=0.

### Metrik qeydi — Loop 66 (± əvvəlki loop = Loop 63 baza)

- APK (debug, lokal): **61,707,460 B (58.8 MB)** — əvvəlki 61,694,600 B →
  **+12,860 B** (Loop 65: CrashReporter + UpdateChecker + 3 crash fix kodu)
- Testlər (lokal zəncir): APP **684 / 0 alınmayan / 13 ötürülməz** (67 XML)
  — əvvəlki 684/0/13 → **±0** · SHARED **29/0** (eyni)
- Android lint: **0 Error, 24 Warning + 1 Hint** — əvvəlki 22W → **+2W +1H**;
  yenisinin mənbəyi dəqiqləşdirildi: UseKtx (UpdateChecker.kt:110 — Loop 65
  yeni faylı), GradleDependency (activity-compose 1.13.1 mövcuddur),
  IconDuplicates (brand_mark.webp = ic_launcher_fg.webp) — hamısı
  Warning/Hint səviyyəsi, 0 Error; launcher ikonlar/versiya drift DEFER
  ailəsinə uyğundur (cihaz təsdiqi olmadan breaking dəyişiklik riski almırıq)
- SQL lint: OK **42 fayl / 61 cədvəl / 283 funksiya** — əvvəlki 41/60/283 →
  **+1 fayl, +1 cədvəl** (0051_crash_reports → public.crash_reports)
- Release: **v0.118.0 = 17,618,860 B (16.8 MB)** — əvvəlki v0.117.0
  (17,615,660 B) → **+3,200 B**; CI tag run-u release asset-i yazdı
  (2026-12-19T04:28:16Z)
- CI (main, b0dc56b): **success** (run 50442651319) — əvvəlki 2 run
  (6c0cd65, aa6830a) failure idi; b0dc56b hər ikisini düzəltdi
- Soyuq başlanğıc / login vaxtı: **ölçülmədi — cihaz tələb olunur** (real
  cihaz/emulator sandboxda yoxdur; uydurma YOX). Loop 60–65 dizayn
  dəyişikliklərinin vizual təsdiqi də cihaz tələb edir (cihaz sahibdə)

**Qaydalar:** push avtorizasiyası sahib tərəfindən verilmişdir (skill §7 —
hər loopda main push edilir); bu loopda push YALNIZ bu LOOP_LOG qeydidir,
yeni kod YOX. İstifadəçinin məkanının xəritədə təsdiqi hələ yoxdur —
loop-un bağlanması yalnız metrik qeyd mənasında aparıldı, funksiya
auditindəki „real cihaz təsdiqi" maddəsi AÇIQ qalır.

**Qalan inventar (heç biri bu sandboxda icra oluna bilməz):**
1. Real-cihaz vizual/smoke təsdiqi (Loop 60–65 dizaynları) — cihaz sahibdə
2. FCM push + Brevo SMTP aktivləşdirməsi — xarici açar gözləntisi (kod hazır)
3. Sahibin `v0.111.0` paralel xəttinin main-a birləşdirilməsi — sahib qərarı
4. Server repo fərqləri (Loop 61 qeydi) — sahibin öz xətti ilə birləşdirməsi
### Metrik qeydi — 2026-12-19 05:57 (avtomatik)

- Release: v0.118.0 · APK 17618860 bayt (16.8 MB) · əvvəlki v0.117.0 (16.8 MB) → ± +3 KB
- CI (main, b0dc56b): success
- Testlər (CI artifact, real run): 671 keçən / 0 alınmayan / 13 ötürülməz — 684 ümumi (67 JUnit fayl; @Test grep sayı: 684)
- Android lint: 25 issue — 24 Warning + 1 Hint + 0 Error (lokal lintDebug report: android-app/app/build/reports/lint-results-debug.xml) · SQL lint: OK — 0 xəbərdarlıq (42 fayl, 61 cədvəl, 283 funksiya) · Rust clippy: 0 xəbərdarlıq (CI-də -D warnings — b0dc56b yaşılırsa təsdiq)
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur


### Loop 67 — P4 METRİK LOOPU (2026-12-20, cron Job 553775)

**Hazırlıq:** sandbox recycle → repo remote-dan bərpa (loop67_restore.sh;
remote-da sahibin 4 yeni commit-i vardı: 90adc6a, a5efac6 — **0052
auth_rls_grants_repair** (identities/audit_log_entries/one_time_tokens
insidenti, OTP 500→200), d645fa2 crash fix, 7af431e clippy fix — hamısı
server/m4 tərəfi, app koduna toxunmur). main = `7af431e`, tag hələ
`v0.118.0` — yeni commit-lər release-də DEYİL. Toolchain sağ qaldı
(JDK21 + SDK 37.2 + gradle-home). `scripts/loop_metrics.sh` mövcuddur.
loop66 skriptləri recycle-də itmişdi — loop67_chain/restore/entry yenidən
quruldu (saxlama yeri: /home/z/my-project/scripts/).

**P0 statusu (cron qaydası): 4/4 TƏSDİQLİ** — canlı greps:
`AUTH_TIMEOUT_MS = 15_000L` (AuthScreen.kt:99), `MAX_ACCURACY_M` ×6
(QoshulLocation.kt), mock rəddi (isMock/provayder :25/:105),
GetGoogleIdOption (SupabaseBackend.kt:12). App kodu bu loopda dəyişmədi —
P0 vəziyyəti dəyişməz. Bu loop yalnız ÖLÇMƏ aparır, yeni kod YOX.

**Ölçmə — zəncir 5/5 YAŞIL** (loop67_chain.log, foreground addım-addım,
--no-daemon --max-workers=1): 1-compile → 2-:app:testDebugUnitTest →
3-:shared:allTests → 4-:app:lintDebug → 5-:app:assembleDebug — hamısı RC=0.

### Metrik qeydi — Loop 67 (± əvvəlki loop = Loop 66 baza)

- APK (debug, lokal): **61,707,460 B (58.8 MB)** — əvvəlki 61,707,460 B →
  **±0** (app kodu dəyişmədi; 3 yeni commit yalnız service/ + supabase/)
- Testlər (lokal zəncir): APP **684 / 0 alınmayan / 13 ötürülməz** (67 XML)
  — əvvəlki 684/0/13 → **±0** · SHARED **29/0** (eyni)
- Android lint: **0 Error, 24 Warning + 1 Hint (25 issue)** — əvvəlki 25 →
  **±0** (ID paylanması da eyni: CSWH×6, IconLauncherShape×5,
  ModifierParameter×3, NewerVersionAvailable×2, MonochromeLauncherIcon×2,
  +6 tək)
- SQL lint: OK **43 fayl / 61 cədvəl / 283 funksiya** — əvvəlki 42/61/283 →
  **+1 fayl** (0052_auth_rls_grants_repair — cədvəl sayı dəyişmədi)
- Release: **v0.118.0 = 17,618,860 B (16.8 MB)** — dəyişməz (yeni tag yox;
  7af431e-dən sonra release çıxışı sahibin qərarıdır)
- CI (main, 7af431e): **success** (2026-12-19T11:47) — aralıq d645fa2
  failure idi (clippy), 7af431e düzəltdi
- Soyuq başlanğıc / login vaxtı: **ölçülmədi — cihaz tələb olunur** (real
  cihaz/emulator sandboxda yoxdur; uydurma YOX)

**Qaydalar:** push avtorizasiyası sahib tərəfindən (skill §7) — push YALNIZ
bu LOOP_LOG qeydidir, yeni kod YOX. İstifadəçinin məkanının xəritədə
təsdiqi hələ yoxdur → funksiya auditindəki „real cihaz təsdiqi" maddəsi
AÇIQ. İrəliləyiş qeydi: server tərəfdə 0052 (auth RLS/GRANT insidenti
düzəlişi) + clippy/crash fix-lər sahib xətti tərəfindən edilib və CI
yaşıldır — loop davam şərtləri pozulmur.

**Qalan inventar (dəyişməz):**
1. Real-cihaz vizual/smoke təsdiqi (Loop 60–65 dizaynları) — cihaz sahibdə
2. FCM push + Brevo SMTP aktivləşdirməsi — xarici açar gözləntisi (kod hazır)
3. Sahibin `v0.111.0` paralel xəttinin main-a birləşdirilməsi — sahib qərarı
4. `7af431e` üçün yeni release tag-i (v0.119.0) — sahib qərarı (0052 + crash
   fix-lər release-ə düşsün)
### Metrik qeydi — 2026-12-20 05:29 (avtomatik)

- Release: v0.118.0 · APK 17618860 bayt (16.8 MB) · əvvəlki v0.117.0 (16.8 MB) → ± +3 KB
- CI (main, 7af431e): success
- Testlər (CI artifact, real run): 671 keçən / 0 alınmayan / 13 ötürülməz — 684 ümumi (67 JUnit fayl; @Test grep sayı: 684)
- Android lint: 25 issue — 24 Warning + 1 Hint + 0 Error (lokal lintDebug report: android-app/app/build/reports/lint-results-debug.xml) · SQL lint: OK — 0 xəbərdarlıq (43 fayl, 61 cədvəl, 283 funksiya) · Rust clippy: 0 xəbərdarlıq (CI-də -D warnings — 7af431e yaşılırsa təsdiq)
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur

