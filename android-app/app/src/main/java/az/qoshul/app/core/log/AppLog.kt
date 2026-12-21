package az.qoshul.app.core.log

/*
 * ════════════════════════════════════════════════════════════════════
 * Loop 68 (sahib direktivi 2026-12-21) — TƏTBİQ DAXİLİ DİAQNOSTİKA LOGU.
 *
 * Məqsəd: proqram istifadə olunarkən baş verən hər şey bir faylda olsun ki,
 * növbəti diaqnostikada sorunlu anın TAM şəkli bərpa olunsin: hansı
 * ekranda, hansı sorğu, hansı cavab, hansı xəta, şəbəkə vəziyyəti,
 * yaddaş, sessiya statusu.
 *
 * Komponentlər (hamısı bu paketdə):
 *   LogCat/LogFormat — kateqoriya + sətir formatı
 *   LogRedactor      — sirr/şəxsi mətn maskası (vahid nöqtə)
 *   LogStore         — fayl + rotasiya (3 × 1.5 MB) + yaddaş halqası
 *   LogRateLimiter   — təkrar sellənməsinə qarşı
 *   NetLogger        — Ktor: hər HTTP sorğu/cavab
 *   LogExport        — Download/qoshul_logs.txt
 *
 * İstifadə: AppLog.nav("push Ayarlar"), AppLog.err("yükləmə", e) …
 * Başlamadan əvvəl (JVM testləri) bütün çağırışlar səssiz no-op-dur.
 * ════════════════════════════════════════════════════════════════════
 */

import android.app.Activity
import android.app.ActivityManager
import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.res.Configuration
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.StatFs
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object AppLog {

    private const val TAG = "QoshulLog"
    private const val DIR = "logs"
    private const val STATE_FILE = "session.state"
    private const val COUNTER_FILE = "session.n"
    private const val EXPORT_MAX_BYTES = 2_400_000L
    private const val MAX_MSG = 6_000

    @Volatile
    private var app: Application? = null

    @Volatile
    private var store: LogStore? = null

    /** Bu prosesin sessiya nömrəsi (hər açılışda +1). */
    @Volatile
    var sessionNo: Int = 0
        private set

    /** Əvvəlki sessiya ön planda ikən bitibsə `true` (çökmə ehtimalı). */
    @Volatile
    var prevSessionEndedAbnormally: Boolean = false
        private set

    val ready: Boolean
        get() = store != null

    /** Application.onCreate-in İLK sətri olmalıdır. */
    fun init(application: Application) {
        if (store != null) return
        try {
            app = application
            val dir = File(application.filesDir, DIR)
            val s = LogStore(dir)
            s.start()
            store = s
            s.addDirect(LogCat.LIFE, sessionHeader(application, dir))
            application.registerActivityLifecycleCallbacks(lifecycle)
            application.registerComponentCallbacks(memory)
            installConnectivity(application)
        } catch (t: Throwable) {
            Log.w(TAG, "AppLog başladıla bilmədi", t)
        }
    }

    /**
     * Çökmə handler-i: stack trace + son sətirlər loqa yazılır, fayl
     * dərhal Download-a güzgülənir, sonra zəncirin əvvəlki handler-i
     * (CrashReporter → sistem) çağırılır.
     */
    fun installCrashHandler() {
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            runCatching { onCrash(t, e) }
            prev?.uncaughtException(t, e)
        }
    }

    // ── kateqoriya API-si (istənilən thread; qeyri-bloklayan) ──

    fun life(m: String) = add(LogCat.LIFE, m)
    fun nav(m: String) = add(LogCat.NAV, m)
    fun auth(m: String) = add(LogCat.AUTH, m)
    fun db(m: String) = add(LogCat.DB, m)
    fun rt(m: String) = add(LogCat.RT, m)
    fun sys(m: String) = add(LogCat.SYS, m)
    fun sdk(m: String) = add(LogCat.SDK, m)
    fun perf(m: String) = add(LogCat.PERF, m)
    fun jni(m: String) = add(LogCat.JNI, m)

    fun net(m: String, rateKey: String? = null) = add(LogCat.NET, m, rateKey)

    /** İstifadəçi əməliyyatı: `user("Ayarlar", "Logları paylaş düyməsi")`. */
    fun user(action: String, detail: String? = null) =
        add(LogCat.USER, if (detail.isNullOrBlank()) action else "$action · $detail")

    /** Xəta: qısa stack (səbəb zənciri ilə). */
    fun err(m: String, t: Throwable? = null) =
        add(LogCat.ERR, if (t == null) m else "$m — ${LogFormat.throwable(t)}")

    /** Eksport mətni: başlıq + son ~2.4 MB loq. */
    fun exportText(): String {
        val s = store ?: return "(log sistemi başlamayıb)\n"
        runCatching { s.flushSync() }
        val sb = StringBuilder(2048)
        sb.append("QOSHUL DİAQNOSTİKA LOGU · eksport ").append(LogFormat.stamp(System.currentTimeMillis()))
        val a = app
        if (a != null) {
            sb.append("\napp ").append(az.qoshul.app.BuildConfig.VERSION_NAME)
                .append(" (").append(az.qoshul.app.BuildConfig.VERSION_CODE).append(")")
                .append(" · android ").append(Build.VERSION.RELEASE).append(" (API ")
                .append(Build.VERSION.SDK_INT).append(") · ").append(Build.MANUFACTURER)
                .append(' ').append(Build.MODEL)
            sb.append("\n").append(memoryLine(a)).append(" · batareya ").append(battery(a))
            sb.append(" · sessiya #").append(sessionNo)
        }
        sb.append("\n------------------------------------------------------------\n")
        sb.append(runCatching { s.snapshotTail(EXPORT_MAX_BYTES) }.getOrElse { "loq oxunmadı: $it" })
        return sb.toString()
    }

    // ── daxili ──

    private fun add(cat: LogCat, m: String, rateKey: String? = null) {
        store?.add(cat, LogFormat.clip(m, MAX_MSG), rateKey = rateKey)
    }

    private fun onCrash(t: Thread, e: Throwable) {
        val s = store ?: return
        val sb = StringBuilder(6_000)
        sb.append("+====== ÇÖKMƏ (uncaught) ======+\n")
        sb.append("thread: ").append(t.name).append(" (id ").append(t.id).append(")\n")
        sb.append(LogFormat.throwableFull(e)).append('\n')
        val a = app
        if (a != null) {
            sb.append(memoryLine(a)).append(" · batareya ").append(battery(a)).append('\n')
        }
        sb.append("-- son 120 loq sətri (çökmədən əvvəl) --\n")
        for (line in s.recent(120)) sb.append(line).append('\n')
        s.addDirect(LogCat.ERR, sb.toString())
        s.flushSync()
        // Download-a dərhal yaz — istifadəçi tətbiqi yenidən açmasa belə faylda çökmə var
        if (a != null) runCatching { LogExport.exportBlocking(a) }
    }

    private fun sessionHeader(application: Application, dir: File): String {
        val stateFile = File(dir, STATE_FILE)
        val counterFile = File(dir, COUNTER_FILE)
        val prev = runCatching { stateFile.readText().trim() }.getOrDefault("")
        prevSessionEndedAbnormally = prev == "fg" || prev == "boot"
        sessionNo = (runCatching { counterFile.readText().trim().toIntOrNull() }.getOrNull() ?: 0) + 1
        runCatching {
            counterFile.writeText(sessionNo.toString())
            stateFile.writeText("boot")
        }
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val pkg = runCatching {
            application.packageManager.getPackageInfo(application.packageName, 0)
        }.getOrNull()
        val cfg = application.resources.configuration
        val debug = (application.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val night = (cfg.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

        val sb = StringBuilder(1_400)
        sb.append("+============ QOSHUL SESSİYA #").append(sessionNo)
            .append(" ============+\n")
        sb.append("başlanğıc : ").append(LogFormat.stamp(System.currentTimeMillis())).append('\n')
        sb.append("app       : ").append(az.qoshul.app.BuildConfig.VERSION_NAME).append(" (")
            .append(az.qoshul.app.BuildConfig.VERSION_CODE).append(") debug=").append(debug)
            .append(" · az.qoshul.app\n")
        sb.append("android   : ").append(Build.VERSION.RELEASE).append(" (API ")
            .append(Build.VERSION.SDK_INT).append(") · qurğusu: ").append(Build.MANUFACTURER)
            .append(' ').append(Build.MODEL).append(" [").append(Build.DEVICE).append("]\n")
        sb.append("ekran     : ").append(cfg.screenWidthDp).append('×').append(cfg.screenHeightDp)
            .append("dp @ ").append(cfg.densityDpi).append("dpi · font=").append(cfg.fontScale)
            .append(" · ").append(if (night) "tünd rejim" else "işıqlı rejim").append('\n')
        sb.append("dil       : ").append(cfg.locales.get(0)?.toString() ?: "?")
            .append(" · saat zonası: ").append(TimeZone.getDefault().id).append('\n')
        sb.append("yaddaş    : ").append(memoryLine(application).removePrefix("yaddaş ")).append('\n')
        sb.append("batareya  : ").append(battery(application)).append('\n')
        val freeBytes = runCatching { StatFs(dir.absolutePath).availableBytes }.getOrDefault(0L)
        sb.append("disk      : ").append(freeBytes / (1024L * 1024 * 1024)).append(" GB boş\n")
        if (pkg != null) {
            sb.append("quraşdırma: ").append(fmt.format(Date(pkg.firstInstallTime)))
                .append(" · son yenilənmə ").append(fmt.format(Date(pkg.lastUpdateTime))).append('\n')
        }
        sb.append("əvvəlki sessiya: ").append(
            when (prev) {
                "fg", "boot" -> "ANORMAL bitib (ön planda ikən — çökmə və ya sistem tərəfindən bağlanma)"
                "bg" -> "təmiz (fon vəziyyətində)"
                else -> "məlum deyil (ilk açılış)"
            }
        ).append('\n')
        sb.append("analitika sessiyası: ").append(runCatching { az.qoshul.app.core.analytics.Analytics.sessionId }.getOrDefault("-"))
            .append('\n')
        sb.append("+----------------------------------------------+")
        return sb.toString()
    }

    private fun memoryLine(c: Context): String {
        val rt = Runtime.getRuntime()
        val usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)
        val maxMb = rt.maxMemory() / (1024 * 1024)
        val mi = ActivityManager.MemoryInfo()
        runCatching {
            (c.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.getMemoryInfo(mi)
        }
        val availGb = String.format(Locale.US, "%.1f", mi.availMem / 1073741824.0)
        return "yaddaş app ${usedMb}/${maxMb} MB · sistemdə ${availGb} GB boş" +
            (if (mi.lowMemory) " (SİSTEM YADDAŞI AZDİR!)" else "")
    }

    private fun battery(c: Context): String = runCatching {
        val i: Intent? = c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        if (level < 0 || scale <= 0) return "?"
        val pct = level * 100 / scale
        val status = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val plugged = i?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val src = when {
            (plugged and BatteryManager.BATTERY_PLUGGED_USB) != 0 -> "USB"
            (plugged and BatteryManager.BATTERY_PLUGGED_AC) != 0 -> "şəbəkə adapteri"
            plugged != 0 -> "adaptersiz"
            else -> ""
        }
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        "$pct% " + (if (charging) "(dolur: $src)" else "(batareya)")
    }.getOrDefault("?")

    private fun setState(s: String) {
        val a = app ?: return
        runCatching { File(a.filesDir, "$DIR/$STATE_FILE").writeText(s) }
    }

    private fun installConnectivity(application: Application) {
        runCatching {
            val cm = application.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return
            val initial = cm.activeNetwork?.let { describeNetwork(cm, it) } ?: "bağlantı yoxdur"
            net("şəbəkə ilkin vəziyyət: $initial")
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    net("şəbəkə QOŞULDU: " + describeNetwork(cm, network))
                }

                override fun onLost(network: Network) {
                    net("şəbəkə KƏSİLDİ (sonuncu: " + describeNetwork(cm, network) + ")")
                }
            })
        }
    }

    private fun describeNetwork(cm: ConnectivityManager, n: Network): String {
        val caps = runCatching { cm.getNetworkCapabilities(n) }.getOrNull() ?: return "məlumatsız"
        val t = ArrayList<String>(3)
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) t.add("wifi")
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) t.add("ethernet")
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) t.add("vpn")
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) t.add("mobil")
        if (t.isEmpty()) t.add("naməlum")
        val internet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        return t.joinToString("+") + " · internet=" + (if (internet) "var" else "YOXDUR") +
            " · doğrulanıb=" + validated + " · ~" + caps.linkDownstreamBandwidthKbps + " kbps"
    }

    private fun name(a: Activity): String = a.javaClass.simpleName

    private val lifecycle = object : Application.ActivityLifecycleCallbacks {
        override fun onActivityCreated(a: Activity, b: Bundle?) {
            life("${name(a)} created (intent=${LogFormat.clip(LogFormat.oneLine(a.intent?.action), 60)})")
        }

        override fun onActivityStarted(a: Activity) {
            setState("fg")
            life("${name(a)} start → ÖN PLANDA · ${memoryLine(a)} · batareya ${battery(a)}")
        }

        override fun onActivityResumed(a: Activity) {
            life("${name(a)} resume")
        }

        override fun onActivityPaused(a: Activity) {
            life("${name(a)} pause")
        }

        override fun onActivityStopped(a: Activity) {
            setState("bg")
            life("${name(a)} stop → FONDA")
            (a.applicationContext as? Application)?.let { LogExport.mirrorAsync(it) }
        }

        override fun onActivitySaveInstanceState(a: Activity, b: Bundle) {
            life("${name(a)} saveInstanceState")
        }

        override fun onActivityDestroyed(a: Activity) {
            life("${name(a)} destroyed (konfiqurasiya dəyişir=${a.isChangingConfigurations})")
        }
    }

    private val memory = object : ComponentCallbacks2 {
        override fun onTrimMemory(level: Int) {
            val label = when {
                level >= ComponentCallbacks2.TRIM_MEMORY_COMPLETE -> "COMPLETE (proses sonlandırıla bilər)"
                level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> "RUNNING_CRITICAL"
                level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> "RUNNING_LOW"
                level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE -> "RUNNING_MODERATE"
                level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> "BACKGROUND"
                else -> "UI_HIDDEN ($level)"
            }
            sys("trimMemory $label · " + (app?.let { memoryLine(it) } ?: ""))
        }

        override fun onLowMemory() {
            sys("LOW MEMORY xəbərdarlığı")
        }

        override fun onConfigurationChanged(c: Configuration) {
            val night = (c.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            sys(
                "konfiqurasiya dəyişdi: ${c.screenWidthDp}×${c.screenHeightDp}dp @ ${c.densityDpi}dpi" +
                    " · font=${c.fontScale} · ${if (night) "tünd" else "işıqlı"}" +
                    " · ${c.locales.get(0)} · orientasiya=${when (c.orientation) {
                        Configuration.ORIENTATION_LANDSCAPE -> "uzanq"
                        Configuration.ORIENTATION_PORTRAIT -> "şaquli"
                        else -> "müəyyən deyil"
                    }}"
            )
        }
    }
}
