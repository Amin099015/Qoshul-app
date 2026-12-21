import java.io.File
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// M1 (D-079): local.properties → BuildConfig. PLACEHOLDER dəyərlər = MOCK.
// local.properties .gitignore-dadır (heç vaxt repo-ya düşmür).
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

// D-148: daimi release imza konfiqi — key.properties (CI secret-dən yazılır,
// .gitignore-dadır; lokal build-də yoxdursa debug imzası fallback qalır).
// Bu, hər APK-nın EYNİ sertifikatla çıxmasını təmin edir → Android update
// axını (INSTALL_FAILED_UPDATE_INCOMPATIBLE yox) + Google Cloud OAuth
// klienti üçün sabit SHA-1 fingerprint.
val releaseKeyProps: Properties? = run {
    val f = rootProject.file("key.properties")
    if (!f.exists()) return@run null
    val p = Properties().apply { f.inputStream().use { load(it) } }
    val sf = p.getProperty("storeFile") ?: return@run null
    if (!File(sf).exists()) null else p
}

android {
    namespace = "az.qoshul.app"
    compileSdk = 37
        compileSdkMinor = 2  // Loop 55: BOM 2026.12/maplibre 0.21/backdrop 2.0.2 tələbi

    defaultConfig {
        applicationId = "az.qoshul.app"
        minSdk = 24
        targetSdk = 36
        // D-202..D-204 (Loop 15): v0.76.0 = 85 — RPC fel_isim rename (fn_→x, 0009;
        // profiles.role→app_role, group_members.role→group_role) + APK
        // optimallaşdırma (D-201: .so sıxışdırma + locale filter + rust LTO).
        // Loop 24: v0.84.0 = 93 — Mesajlar (iOS Messages stili: inset grouped
        // kartlar, dairəvi avatarlar, kapsul axtarış, mərkəzli söhbət başlığı,
        // tail-li balonlar, iOS yazma paneli) + Sənə uyğun insanlar (iOS dairəvi
        // hərəkət düymələri, FlowRow maraq daşması fix) — məntiq BİRBİİR EYNİ.
        // Loop 27: v0.85.0 = 94 — profil yenidənqurması (7 bəndlik direktiv):
        // dinamik status + başlıqda nişanlar, Sugo maraq teqləri + idarəetmə,
        // 16 tip şəxsiyyət testi, Information bloku (boy/çəki, 0014), vahid
        // alt panel, Dostlar tabı (dəvət/sil), Tapşırıqlar 8→14, Qoşul Coin.
        // Loop 28: v0.86.0 = 95 — üst panel + naviqasiya (3 bəndlik direktiv):
        // dairəvi loqo + adın tam silinməsi, axtarışın header mərkəzinə
        // keçməsi, scroll-da vahid gizlənmə animasiyası (FAB daxil), vahid
        // „Partnyor endirimləri“ bloku, Kuponlarım paneli (Coin + kupon).
        // Loop 29: v0.87.0 = 96 — Şirkət Qeydiyyatı + Admin Panel: müraciət
        // forması (xəritə pin, kateqoriya, tutum, şəkillər), təsdiq kodu +
        // müstəqil admin PIN, zonalar (Açıq/Bağlı/Məşğul), kənar rezerv,
        // depozit qaydaları, təklif/kupon/Coin idarəetməsi, statistika.
        // Loop 30: v0.88.0 = 97 — Vahid arxitektura: partnyor məkanlar +
        // tur şirkətləri/turlar + istifadəçi eventləri eyni mexanizmlər
        // üzərində (vahid Event mühərriki, xəritə layları, gözləmə
        // siyahıları, mərkəzi bildirişlər, şikayət/moderasiya).
        // Loop 37: v0.92.0 = 101 — Kompleks UI/UX yenilənməsi: profil (bio +
        // şəxsiyyət nəticə kartı + dil FlowRow + cover axını), OSM pin
        // seçicisi, geniş kateqoriyalar, biznes panelləri (cover + status
        // paylaşımları), dinamik başlıq, axtarışa tur/məkan inteqrasiyası,
        // Yarat→Tur xüsusi axını (avtobus/oturacaq/marşrut/dayanacaq) +
        // çat tabları (Hamısı/Şəxsi/Qruplar) + 24 literal-interpolasiya bug-fix.
        // Loop 38: v0.93.0 = 102 — Çat + insanlara yazma backend-i SIFIRDAN
        // (ChatBackend: uuid qapısı + total try + hostile parse; SQL 0020:
        // recontact jsonb real-id, pass_history DISTINCT ON, reys düzəlişləri)
        // + „Yenidən yaz“ crash fix + xəritə QARA MOD (şüşə panellər tünd,
        // OpenFreeMap dark stili, MapPalette DARK dəsti, Google dark JSON)
        // + tarixçə düyməsi sağa keçirildi.
        // + tarixçə düyməsi sağa keçirildi.
        // Loop 39: v0.94.0 = 103 — ÇAT V4 kök düzəlişi (prod diaqnoz:
        // chat_send('PERSONAL')→INVALID_KIND + chat_open prod-da yox idi;
        // SQL 0030: PERSONAL≡DM normallaşdırma + chat_open + hamısı
        // idempotent) + ANLIQ DB (hər tab açılışında canlı sorğu, çat poll
        // 5s, people avto-yeniləmə) + xəritə BOZUMTUL tünd (DarkStyle
        // transformu — mat qara YOX; DARK_SET + şüşələr bozumtul)
        // + profil ayarlar/edit düymələri: dairə ləğv, ağ ikonlar.
        // Loop 59: versionCode 124 (122/123 sahibin v0.110.1/v0.111.0
        // paralel xəttində istifadə olunub — eyni applicationId üçün
        // yüksəltmə yolu üçün 124-ə keçilir; versiya adı 0.112.0).
        // Loop 60 (2026-12-17, sahib direktivi: auth Figma stili + reset
        // password + Sənə uyğun insanlar/ŞipŞak/Mesajlar sıfırdan yeni
        // dizayn + klassik alt naviqasiya barı): versionCode 125, 0.113.0.
        // Loop 61 (server həqiqəti + QoshulApi + demo hesablar + ŞipŞak
        // Instagram stili + swipe→chat birbaşa): versionCode 126, 0.114.0.
        // Loop 62 (QoshulApi-ya Reader/ChatBackend keçidi — bütün server
        // əlaqəsi vahid qatdan: 15 s timeout + typed xəta + idempotent
        // retry): versionCode 127, 0.115.0.
        // Loop 63 (V3 Faza 6b/7 — AppEngine monoliti silindi: QoshulCore +
        // 17 domain Engine + EngineGraph; ekranlar dar engine alır):
        // versionCode 128, 0.116.0.
        // Loop 64 (2026-12-19 — sabitlilik buraxılışı: Loop 63
        // parçalanmasından sonra istehsalat yoxlaması; DB/m4 toxunmadı):
        // versionCode 129, 0.117.0.
        // Loop 65 (istehsalat standartları): CrashReporter (self-host
        // crash yığımı — m4 /m4/crash) + UpdateChecker (GitHub latest
        // release self-update) + Settings „Yeni versiya“ banneri +
        // „Problemi bildir“ düyməsi: versionCode 130, 0.118.0.
        // Loop 68 (2026-12-21 — sahib direktivi: „proqram istifadə olunarkən
        // olan hərşeyin loglarını saxla“): tətbiq daxili diaqnostika log
        // sistemi (core/log: həyat dövrü, naviqasiya, auth, HTTP sorğu/cavab,
        // RPC, Realtime, SDK, xəta, çökmə + Download/qoshul_logs.txt avtomatik
        // güzgü + Ayarlar „Diaqnostika logları“): versionCode 131, 0.119.0.
        versionCode = 132
        versionName = "0.120.0"
        // D-201 (APK ölçüsü): yalnız EN/AZ kitabxana lokalizasiyaları —
        // resources.arsc-dan onlarla artıq dil kəsilir (app stringləri
        // values/-da sabit Azərbaycan dilidir, toxunulmur).
        resourceConfigurations += listOf("en", "az")
        vectorDrawables { useSupportLibrary = true }
        // — M1: Supabase konfiqi (D-078/D-079; server inteqrasiyası 2026-11-24) —
        // Mənbə öncəliyi: local.properties → env (CI secret) → PLACEHOLDER (MOCK).
        // D-149: CI-də native.yml SUPABASE_URL/SUPABASE_ANON_KEY
        // ötürür; secret qoyulmayınca PLACEHOLDER qalır → BackendConfig MOCK-a
        // düşür (crash yoxdur — D-079 səssiz fallback prinsipi).
        buildConfigField(
            "String", "SUPABASE_URL",
            "\"" + (localProps.getProperty("SUPABASE_URL")
                ?: System.getenv("SUPABASE_URL") ?: "PLACEHOLDER_SUPABASE_URL") + "\"",
        )
        buildConfigField(
            "String", "SUPABASE_ANON_KEY",
            "\"" + (localProps.getProperty("SUPABASE_ANON_KEY")
                ?: System.getenv("SUPABASE_ANON_KEY") ?: "PLACEHOLDER_SUPABASE_ANON_KEY") + "\"",
        )
        // D-150: Google native sign-in — WEB client ID (CredentialManager
        // setServerClientId). Android client ID (paket+SHA-1) Google Cloud-da
        // qalır, kodda YOX; Supabase client_id siyahısında WEB ID birinci.
        buildConfigField(
            "String", "GOOGLE_WEB_CLIENT_ID",
            "\"" + (localProps.getProperty("GOOGLE_WEB_CLIENT_ID")
                ?: System.getenv("GOOGLE_WEB_CLIENT_ID") ?: "") + "\"",
        )
        // — D-108/D-109: Google Maps SDK — köhnə ƏSAS backend. D-183
        // (2026-11-28, master prompt P1): MAP_BACKEND default „maplibre“ —
        // Google keçidlə yalnız aşkar seçimlə qayıdır (local.properties /
        // env MAP_BACKEND=google). MAPS_API_KEY söndürülmür: hər iki kanvas
        // kompayl olunur (bitrot yox), runtime seçimi resolveMapBackend.
        buildConfigField(
            "String", "MAP_BACKEND",
            "\"" + (localProps.getProperty("MAP_BACKEND")
                ?: System.getenv("MAP_BACKEND") ?: "maplibre") + "\"",
        )
        // D-183 (P1 §5.3): tile/style mənbəyi TƏK konfiqurasiya dəyərindən
        // oxunur — APK yeniləməsi olmadan dəyişdirilə bilər
        // (local.properties → env CI → default OpenFreeMap bright).
        // OpenFreeMap: pulsuz, açarsız, OSM əsaslı; attribution tələbi:
        // „© OpenStreetMap contributors“ + OpenFreeMap linki (xəritədə
        // attribution çipində göstərilir — D-183 MapChrome).
        buildConfigField(
            "String", "MAP_STYLE_URL",
            "\"" + (localProps.getProperty("MAP_STYLE_URL")
                ?: System.getenv("MAP_STYLE_URL")
                ?: "https://tiles.openfreemap.org/styles/bright") + "\"",
        )
        // D-177 (ikinci dalğa): şəkil yükləmə backendi (0011 avatars bucket)
        // hələ tam aktiv deyil — false olanda onboarding şəkil addımı və
        // profil avatar dəyişmə UI GİZLƏDİLİR (yarımçıq axın yoxdur).
        // Storage API tamam olanda true alınacaq.
        buildConfigField(
            "boolean", "PHOTO_UPLOAD_ENABLED",
            (localProps.getProperty("PHOTO_UPLOAD_ENABLED")
                ?: System.getenv("PHOTO_UPLOAD_ENABLED") ?: "true"),
        )
        val mapsApiKey = localProps.getProperty("MAPS_API_KEY")
            ?: System.getenv("MAPS_API_KEY") ?: ""
        buildConfigField("boolean", "MAPS_KEY_PRESENT", mapsApiKey.isNotBlank().toString())
        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // D-148: daimi release imzası (key.properties varsa); yoxdursa
            // lokal build üçün debug fallback qalır. CI-də secret həmişə var.
            signingConfig = (releaseKeyProps?.let { props ->
                signingConfigs.create("qoshulRelease").apply {
                    storeFile = File(props.getProperty("storeFile"))
                    storePassword = props.getProperty("storePassword")
                    keyAlias = props.getProperty("keyAlias")
                    keyPassword = props.getProperty("keyPassword")
                }
            }) ?: signingConfigs.getByName("debug")
            // MapLibre nüvə .so ~13.4 MB/ABI (D-048): release-da real telefon ABI-ları;
            // x86_64 (yalnız emulator) buraxılır — debug variantında qalır.
            // Play-də app bundle per-device çatdırır; birbaşa APK üçün universal phone build.
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true // java.time minSdk 24-də (LocalDate və s.)
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests {
            // Robolectric: Compose UI testləri JVM-də (widget-test pariteti, D-042)
            isIncludeAndroidResources = true
        }
    }
    // Robolectric 4.17 + JDK 21: SharedSecrets/FileDescriptor daxili API-lərinə
    // açıq giriş tələb olunur (əks halda FileDescriptorInterceptor IllegalAccessException)
    testOptions.unitTests.all { test ->
        test.jvmArgs(
            "--add-opens=java.base/java.lang=ALL-UNNAMED",
            "--add-opens=java.base/java.util=ALL-UNNAMED",
            "--add-opens=java.base/java.io=ALL-UNNAMED",
            "--add-opens=java.base/java.lang.reflect=ALL-UNNAMED",
            "--add-opens=java.base/java.text=ALL-UNNAMED",
            "--add-opens=java.base/jdk.internal.access=ALL-UNNAMED",
            "--add-opens=java.base/jdk.internal.misc=ALL-UNNAMED",
            // M2 (D-080): host Rust .so — RustParityTest üçün; yoxdursa testlər
            // assumeTrue ilə skip edir (Kotlin fallback 165 test ilə örtülüdür)
            "-Dqoshul.jni.path=../rust-core/target/release",
        )
    }
    packaging {
        // D-201 (APK ölçüsü, Loop 14): .so-lar SIKIŞDIRILMIŞ saxlanılır.
        // Əvvəl AGP default (useLegacyPackaging=false) 25.7 MB native .so-nu
        // (libmaplibre-native-c 13.4+9.0 MB + jni 1.9 MB + qoshul 1.4 MB)
        // SIKIŞDIRILMAMIŞ (u==c) saxlayırdı — APK-nın 80%-i. Sıxışdırma
        // endirmə ölçüsünü ~10-12 MB azaldır (32.1 → ~20 MB, −35%); quraşdırma
        // zamanı .so-lar /data-ya açılır (klassik davranış, minSdk 24 təhlükəsiz).
        jniLibs {
            useLegacyPackaging = true
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            // D-186 (P4.1, DÜZƏLİŞ): maplibre 126 dil qovluğunu exclude etmək
            // cəhdi REVERT edilib — iki səbəblə:
            // 1) packaging.resources.excludes yalnız java resursları üçündür,
            //    AAR assetlərinə (composeResources) tətbiq olunmur — v0.63.0
            //    APK-da 128 qovluq qaldı, ölçü dəyişmədi;
            // 2) əsas səbəb — qənaət YOXDUR: du -k blok ölçüsü (1 MB) aldatdı;
            //    ZIP-də real sıxılmış ölçü 7.3 KB / 32 MB = 0.02%-dir (hər
            //    .cvr faylı 67 baytdur). Bu qənaətə Variant API artifact
            //    transformu yazmaq mənasızdır. Detallar: docs/perf_baseline.md
        }
    }
}

// Kotlin 2.4: köhnə kotlinOptions DSL silinib — compilerOptions istifadə olunur
kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    // Loop 34 (KMP mərhələ 1): vahid domen nüvəsi — Taxonomy, City,
    // AzCollation, CategoryGroupData, Safety (commonMain; iOS klib CI-də)
    implementation(project(":shared"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    // U2.3 (UI-12): həqiqi lifecycle-aware collection — lifecycle 2.11.0 ref (D-078 pin siyasəti)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    // V2 (Addım 4): Şip-Şak canlı kamerası — CameraX (9:16 capture)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    // V2 (Addım 5): tədbir karuselində qısa video (inline player)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.ui)
    // Baseline profile quraşdırıcısı — API 24-27-də profile install üçün (D-043);
    // transitive 1.4.0 gəlirdi, açıq pin 1.4.1 (son stable)
    implementation(libs.androidx.profileinstaller)

    // Vektor xəritə — MapLibre Compose 0.20 (D-048): OpenFreeMap stili, açarsız;
    // FFI nüvə .so ~1 MB/ABI, OpenGL backend (Vulkan runtime-a ehtiyac yoxdur)
    implementation(libs.maplibre.compose.android)
    runtimeOnly(libs.maplibre.compose.runtime.opengl.android)

    // D-107: əsl liquid glass — Kyant0/backdrop 2.0.1 (Apache-2.0; Echo-Music
    // recipesi: blur+lens+spekulyar kənar; RenderEffect API 31+, aşağıda
    // fallback solid görünüş — LiquidGlassNav.kt gate)
    implementation(libs.kyant0.backdrop)

    // D-108/D-109: Google Maps SDK — həmişə kompayl olunur (bitrot
    // olmasın), çalışma vaxtı resolveMapBackend (BuildConfig.MAP_BACKEND +
    // MAPS_KEY_PRESENT) ilə seçilir; google rejimi MAPS_API_KEY tələb edir
    // (local.properties və ya CI secret).
    implementation(libs.google.maps.compose)
    implementation(libs.google.play.services.maps)

    // — M1: Supabase backend (D-068 pin → D-166 v3) —
    // supabase-kt = core (SupabaseClient); modullar ayrıca (CI fəslindən).
    // D-166: gotrue-kt 2.6.1 → auth-kt 3.9.0 (v3; namespace .auth).
    implementation(libs.supabase.kt)
    implementation(libs.supabase.auth)
    // D-151: sessiya persistence (SettingsStorage)
    implementation(libs.multiplatform.settings)
    implementation(libs.supabase.postgrest)
    // D-175: Realtime — typing broadcast (chat „yazır...“ yalnız real-time)
    implementation(libs.supabase.realtime)
    implementation(libs.ktor.client.cio)
    implementation(libs.kotlinx.serialization.json)

    // D-150: Google native sign-in — Credential Manager (modern API;
    // köhnə GoogleSignInClient deprecated və bəzən null idToken verir —
    // supabase-kt #442). googleid = GetGoogleIdOption/GoogleIdTokenCredential.
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.google.identity.googleid)

    // Loop 33 (direktiv 4.2): QR kamera skaneri — zxing (Apache-2.0);
    // minSdk 24 uyğundur, öz CaptureActivity-si CAMERA icazəsini idarə edir.
    implementation(libs.journeyapps.zxing)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    // (D-041→D-081: ZXing silindi — dekod sübutu Rust-da quircs ilə, tests/qr_decode.rs)
    // Compose UI testləri JVM-də (Robolectric) — Flutter widget-test pariteti (D-042)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
