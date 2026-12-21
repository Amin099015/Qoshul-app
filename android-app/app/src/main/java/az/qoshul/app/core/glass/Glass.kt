package az.qoshul.app.core.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import az.qoshul.app.core.theme.Q

/**
 * Liquid Glass — Flutter `core/widgets/glass.dart` portu (D-025 minimal).
 *
 * 4 prinsip (Apple iOS 26 HIG): lensing · işıq qatı (qradiyent) · spekulyar
 * kənar (ağ kontur) · funksional qat (yalnız naviqasiya/kontrol səthləri).
 * 5 səth: alt nav pill · xəritə filtr paneli · xəritə alt kartı · sayğac
 * həbləri · match fəaliyyət düymələri.
 *
 * D-037 (native qərarı): Flutter BackdropFilter Compose-da birbaşa ekvivalent
 * yoxdur (Modifier.blur YALNIZ öz məzmununu blur edir, arxanı yox).
 * Bu port Flutter-in `GlassQuality.blur=false` ucuz fallback vizual dili ilə
 * işləyir: yarı-şəffaf ağ + işıq qradiyenti + spekulyar kənar — bütün
 * cihazlarda deterministik, RenderEffect xərci yox. Geri qalan fərq
 * (əsl lensing) Phase 8+ qiymətləndirməsinə qalıb (Haze / RenderEffect öz
 * qatı) — docs/decisions.md D-037.
 */
object GlassQuality {
    /** Native portda həmişə "ucuz" vizual dil (yuxarıdakı qərar). */
    const val blur: Boolean = false
}

/**
 * Əsas şüşə səthi: yarı-şəffaf ağ + işıq qradiyenti (sol-üstdən sağ-alta) +
 * spekulyar kənar.
 *
 * Loop 38 (sahib direktivi: „xəritənin üst panelinin qara moda uyğun auto
 * rəng dəyişməsini düzəlt“): şüşə səthi MÖVZUNU İZLƏYİR — qara modda
 * tünd şüşə (tünd qradiyent + zərif açıq kənar — iOS dark-glass dili),
 * açıq modda əvvəlki ağ şüşə BİR PIKSEL də dəyişmir. Məzmun zaten Q
 * tokenlərindədir (Q.foreground, Q.mutedFg…) — qara modda mətn avtomatik
 * açıq olur, oxunaqlılıq qorunur.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    sigma: Dp = 14.dp, // D-037: parametr saxlanılır (API pariteti), vizual təsirsiz
    /** İşıq qatının gücü (0–1) — Apple "Clear/Tinted" rejimlərinin qarşılığı. */
    luminance: Float = 0.5f,
    content: @Composable () -> Unit,
) {
    val dark = Q.isDark
    val lo = (luminance - 0.14f).coerceAtLeast(0f)
    val hi = (luminance + 0.10f).coerceAtMost(1f)
    // Loop 38: qara şüşə bazası → Loop 39 (sahib direktivi: „tam mat qara
    // yox — tünd, bozumtul“): BOZUMTUL tünd ton (#1E2422) — xəritənin yeni
    // bozumtul-tünd stili ilə eyni ailə; açıq modda təmiz ağ (dəyişməz).
    val base = if (dark) Color(0xFF1E2422) else Color.White
    // D-237 (Loop 68 — „daha canlı, glassmorphism ön planda“): şüşə səthi
    // brend işıq qatı alır — yaşıl→kəhrəba diaqonal tint (çox aşağı alfa,
    // mətn oxunaqlılığına toxunmur) + iki tonlu spekulyar kənar.
    // D-292: tint gücü artırıldı (0.10→0.16 / 0.07→0.11) + üçüncü qat —
    // zümrüd „daxili işıq“ ləkəsi (sol-üst) və kəhrəba „saat“ bağışığı
    // (sağ-alt) → şüşə canlı görünür, amma mətn kontrastı qorunur.
    val tintHead = Q.primary.copy(alpha = if (dark) 0.24f else 0.16f)
    val tintTail = Q.accent.copy(alpha = if (dark) 0.18f else 0.11f)
    val glow = if (dark) Color(0xFF2E7D5B) else Color(0xFF7BE3A6)
    val rimHead = if (dark) {
        Color(0xFFCFE8D6).copy(alpha = 0.55f)
    } else {
        Color.White.copy(alpha = 0.92f)
    }
    val rimTail = if (dark) {
        Color(0xFF8FA596).copy(alpha = 0.20f)
    } else {
        Color.White.copy(alpha = 0.34f)
    }
    Box(
        modifier = modifier
            .shadow(
                elevation = 12.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.12f),
            )
            .background(
                Brush.linearGradient(
                    start = Offset.Zero,
                    end = Offset.Infinite,
                    colors = listOf(base.copy(alpha = hi), base.copy(alpha = lo)),
                ),
                shape,
            )
            .background(
                Brush.linearGradient(
                    start = Offset.Zero,
                    end = Offset.Infinite,
                    colors = listOf(tintHead, Color.Transparent, tintTail),
                ),
                shape,
            )
            // D-292: daxili işıq ləkəsi (zümrüd) — şüşənin „canlı“ dərinliyi
            .background(
                Brush.radialGradient(
                    colors = listOf(glow.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset.Zero,
                    radius = 620f,
                ),
                shape,
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    start = Offset.Zero,
                    end = Offset.Infinite,
                    colors = listOf(rimHead, rimTail),
                ),
                shape,
            )
    ) { content() }
}

/** Şüşə həblər (çip/düymə) — xəritə filtr çipləri və match düymələri üçün. */
@Composable
fun GlassPill(
    modifier: Modifier = Modifier,
    dense: Boolean = false,
    horizontal: Dp = 12.dp,
    vertical: Dp = 8.dp,
    content: @Composable () -> Unit,
) {
    GlassSurface(
        modifier = modifier,
        // D-098 (UI-7 dairəviləşdirmə): 10/14 → 14/18dp
        shape = RoundedCornerShape(if (dense) 14.dp else 18.dp),
        sigma = 12.dp,
        luminance = if (dense) 0.34f else 0.4f,
    ) {
        Box(modifier = Modifier.padding(horizontal = horizontal, vertical = vertical)) {
            content()
        }
    }
}

/**
 * D-060: "0.1x liquid glass" (istifadəçi direktivi 2026-11-01: "bottom
 * navigation bar boyları normaldır amma şəffaflıq səhv deyiləcək qədər
 * çoxdur. 0.1x liquid glass efekti də əlavə et ona").
 *
 * Şəffaflıq geri çəkildi: fon indi demək olar OPAX ağdır — [intensity]=0.1
 * üçün alfa 0.962→0.938 (əvvəl 0.62→0.38 idi — məzmun barın içindən
 * görünürdü). Şüşə dili yalnız 10% gücdə yaşayır: zərif diaqonal işıq
 * qradiyenti + spekulyar kənar (0.55 → 0.22 alfa) + yumşaq kölgə.
 *
 * [intensity] 0..1 aralığında "şüşələnmə" dərəcəsi: 0 = tam solid ağ
 * həb, 0.1 = köhnə alt nav rejimi (D-060), 0.35 = YENİ alt nav
 * (UI-7 D-098: "liquid glass stilində" direktivi), 1.0 = köhnə
 * GlassSurface-ə bərabər şəffaflıq. Ölçülər (hündürlük/padding/ikon)
 * DİYİŞDİRİLMİR — direktivdə "boyları normaldır".
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    /** Şüşələnmə gücü (0..1). */
    intensity: Float = 0.1f,
    /** D-292: brend işıq qatı (zümrüd→kəhrəba) — yeni „canlı şüşə“ rejimi. */
    tinted: Boolean = true,
    content: @Composable () -> Unit,
) {
    val g = intensity.coerceIn(0f, 1f)
    // Solid ağ (1.0) → köhnə şüşə (0.62/0.38) arası xətti qarışım.
    // Loop 38: QARA MODDA baza AĞ yox, TÜND olur → Loop 39: BOZUMTUL tünd
    // (#1B221E) — mat qara deyil (sahib direktivi); kənar zərif yaşım
    // (#8FA596) — alt nav qara rejimdə ağ zolaq KİMİ görünmür.
    val dark = Q.isDark
    val baseHi = 1f - 0.38f * g   // 0.1 → 0.962
    val baseLo = 1f - 0.62f * g   // 0.1 → 0.938
    val rim = 0.18f + 0.37f * g   // 0.1 → 0.217 (spekulyar kənar)
    val base = if (dark) Color(0xFF1B221E) else Color.White
    val rimColor = if (dark) {
        Color(0xFF8FA596).copy(alpha = rim * 0.75f)
    } else {
        Color.White.copy(alpha = rim)
    }
    Box(
        modifier = modifier
            .shadow(
                elevation = (8.dp + 16.dp * g), // 0.1 → 9.6dp yumşaq kölgə
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.10f),
                spotColor = Color.Black.copy(alpha = 0.14f),
            )
            .background(
                Brush.linearGradient(
                    start = Offset.Zero,
                    end = Offset.Infinite,
                    colors = listOf(
                        base.copy(alpha = baseHi),
                        base.copy(alpha = baseLo),
                    ),
                ),
                shape,
            )
            // D-292: brend işıq qatı — alt nav/bafta da canlı şüşə dilində
            .then(
                if (tinted) Modifier.background(
                    Brush.linearGradient(
                        start = Offset.Zero,
                        end = Offset.Infinite,
                        colors = listOf(
                            Q.primary.copy(alpha = if (dark) 0.22f else 0.14f),
                            Color.Transparent,
                            Q.accent.copy(alpha = if (dark) 0.16f else 0.10f),
                        ),
                    ),
                    shape,
                ) else Modifier,
            )
            .border(1.dp, rimColor, shape)
    ) { content() }
}
