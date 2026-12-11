package com.nfd.multi.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import android.os.Build
import com.nfd.multi.R
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import kotlinx.coroutines.delay

// ======================================================================
// TEMA — Kaca Elegan (file desain Baru 6).
// Satu tema aktif di v0.1.0 (tanpa pemilih tema). Struktur dibuat siap
// tambah tema: tema baru tinggal ditambah sebagai entri NfdTheme di
// NfdThemes.all — layar TIDAK boleh hard-code warna di luar palet ini.
// ======================================================================

/** Semua token warna satu varian tema. Nilai persis dari file Baru 6. */
data class NfdPalette(
    val ink: Color,
    val inkSoft: Color,
    val glass: Color,
    val glassStrong: Color,
    val glassSoft: Color,
    val edge: Color,
    val edgeSoft: Color,
    val shadow: Color,
    val gold: Color,
    val gold2: Color,
    val sage: Color,
    val rose: Color,
    val field: Color,
    val track: Color,
    val btn: Color,
    val btnInk: Color,
    val bubbleMe: Color,
    val bubbleThem: Color,
    val ok: Color,
    val warn: Color,
    val bad: Color,
    // Latar: gradasi linear + 4 cahaya radial (posisi = file desain).
    val bgStart: Color,
    val bgMid: Color,
    val bgEnd: Color,
    val glow1: Color,
    val glow2: Color,
    val glow3: Color,
    val glow4: Color,
)

/** Satu tema = varian terang + gelap (mengikuti sistem). */
data class NfdTheme(
    val id: String,
    val label: String,
    val light: NfdPalette,
    val dark: NfdPalette,
)

object NfdThemes {
    val kacaElegan = NfdTheme(
        id = "kaca-elegan",
        label = "Kaca Elegan",
        light = NfdPalette(
            ink = Color(0xFF2C2620),
            inkSoft = Color(0xFF6F6455),
            glass = Color(0xFFFFFFFF).copy(alpha = 0.60f),
            glassStrong = Color(0xFFFFFFFF).copy(alpha = 0.74f),
            glassSoft = Color(0xFFFFFFFF).copy(alpha = 0.34f),
            edge = Color(0xFFFFFFFF).copy(alpha = 0.65f),
            edgeSoft = Color(0xFF3C301E).copy(alpha = 0.10f),
            shadow = Color(0xFF543E20).copy(alpha = 0.16f),
            gold = Color(0xFFA87C2A),
            gold2 = Color(0xFFD3A94F),
            sage = Color(0xFF5D7D5A),
            rose = Color(0xFFB4563F),
            field = Color(0xFFFFFFFF).copy(alpha = 0.55f),
            track = Color(0xFF2C2620).copy(alpha = 0.10f),
            btn = Color(0xFF2C2620),
            btnInk = Color(0xFFF6EFE3),
            bubbleMe = Color(0xFFA87C2A).copy(alpha = 0.30f),
            bubbleThem = Color(0xFFFFFFFF).copy(alpha = 0.62f),
            ok = Color(0xFF4C7A45),
            warn = Color(0xFFA86A12),
            bad = Color(0xFFB03A2E),
            bgStart = Color(0xFFF6F1E7),
            bgMid = Color(0xFFEFE7DA),
            bgEnd = Color(0xFFE9DFD2),
            glow1 = Color(0xFFEED9A4).copy(alpha = 0.65f),
            glow2 = Color(0xFFBCD8C0).copy(alpha = 0.60f),
            glow3 = Color(0xFFE3C07A).copy(alpha = 0.58f),
            glow4 = Color(0xFFA8C39A).copy(alpha = 0.55f),
        ),
        dark = NfdPalette(
            ink = Color(0xFFF0E9DC),
            inkSoft = Color(0xFFCFC6B4),
            glass = Color(0xFF1E1A28).copy(alpha = 0.72f),
            glassStrong = Color(0xFF262134).copy(alpha = 0.80f),
            glassSoft = Color(0xFFFFFFFF).copy(alpha = 0.10f),
            edge = Color(0xFFFFFFFF).copy(alpha = 0.16f),
            edgeSoft = Color(0xFFFFFFFF).copy(alpha = 0.10f),
            shadow = Color(0xFF000000).copy(alpha = 0.45f),
            gold = Color(0xFFD9B36A),
            gold2 = Color(0xFFECD096),
            sage = Color(0xFF9DC08F),
            rose = Color(0xFFD96A3F),
            field = Color(0xFFFFFFFF).copy(alpha = 0.07f),
            track = Color(0xFFFFFFFF).copy(alpha = 0.12f),
            btn = Color(0xFFECD096),
            btnInk = Color(0xFF241D10),
            // v0.1.1: bubbleThem 0.08 nyaris tak terlihat di tema gelap
            // (pesan tampil seperti dinding teks polos tanpa bubble) —
            // naik ke 0.24 supaya gelembung kaca benar-benar kelihatan.
            bubbleMe = Color(0xFFD9B36A).copy(alpha = 0.35f),
            bubbleThem = Color(0xFFFFFFFF).copy(alpha = 0.24f),
            ok = Color(0xFF9DC08F),
            warn = Color(0xFFE3B566),
            bad = Color(0xFFE0653F),
            bgStart = Color(0xFF1B1723),
            bgMid = Color(0xFF16131D),
            bgEnd = Color(0xFF100E16),
            glow1 = Color(0xFFE8A94F).copy(alpha = 0.70f),
            glow2 = Color(0xFFD9B36A).copy(alpha = 0.62f),
            glow3 = Color(0xFF9DBE8F).copy(alpha = 0.58f),
            glow4 = Color(0xFFC9A227).copy(alpha = 0.55f),
        ),
    )

    /** Daftar semua tema. Tema baru ditambah di sini saja. */
    val all: List<NfdTheme> = listOf(kacaElegan)

    /** Tema aktif v0.1.0: hanya Kaca Elegan. */
    val current: NfdTheme get() = kacaElegan
}

val LocalNfdPalette = compositionLocalOf<NfdPalette> { NfdThemes.kacaElegan.light }
val LocalHazeState = compositionLocalOf<HazeState?> { null }

/** Lab Kaca (seperti Velix): pengaturan efek kaca + background. */
data class GlassLab(
    val blurDp: Float = 25f, // 0..40 — besar blur kaca + artwork (Salt: 25)
    val glassAlpha: Float = 0.72f, // 0.30..0.90 — opasitas permukaan kaca
    val glowAlpha: Float = 0.75f, // 0..1 — intensitas lapis blur latar netral (dulu glow artwork; v0.1.4 glow warna dibuang)
    val scrimAlpha: Float = 0.60f, // 0..1 — ketebalan scrim gelap
    // v0.1.6: rentang diperlebar 0..1 (dulu 0.30..0.85 — 100% tidak
    // pernah tercapai) + default dinaikkan 0.42 -> 0.60 supaya
    // background lebih gelap dan teks lebih terbaca di semua halaman.
    /** v0.1.6: "Blur latar bawah" — blur lapis latar di area bawah
     *  layar (di belakang dock), TERPISAH dari "Blur latar"
     *  (glowAlpha = intensitas lapis blur umum). 0..40 dp. */
    val bottomBlurDp: Float = 16f,
    /** Tema Warna Dinamis ala Salt: aksen ngikut warna sistem
     *  (Material You, Android 12+). Default menyala di 12+, mati
     *  di bawahnya. */
    val dynamicTheme: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
) {
    companion object { val Default = GlassLab() }
}

private const val GLASS_LAB_PREFS = "nfd_prefs"
private const val GLASS_LAB_KEY = "glass_lab_v2"

object GlassLabStore {
    fun load(context: android.content.Context): GlassLab {
        val raw = context.applicationContext
            .getSharedPreferences(GLASS_LAB_PREFS, android.content.Context.MODE_PRIVATE)
            .getString(GLASS_LAB_KEY, null) ?: return GlassLab.Default
        val parts = raw.split(",").mapNotNull { it.toFloatOrNull() }
        if (parts.size < 4) return GlassLab.Default
        return GlassLab(
            blurDp = parts[0].coerceIn(0f, 40f),
            glassAlpha = parts[1].coerceIn(0.30f, 0.90f),
            glowAlpha = parts[2].coerceIn(0f, 1f),
            scrimAlpha = parts[3].coerceIn(0f, 1f),
            // Simpanan lama (4 nilai) = default ikut perangkat.
            dynamicTheme = if (parts.size >= 5) parts[4] > 0.5f
            else Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
            // Simpanan lama (<=5 nilai) = default blur bawah 16 dp.
            bottomBlurDp = if (parts.size >= 6) parts[5].coerceIn(0f, 40f)
            else GlassLab.Default.bottomBlurDp,
        )
    }

    fun save(context: android.content.Context, lab: GlassLab) {
        context.applicationContext
            .getSharedPreferences(GLASS_LAB_PREFS, android.content.Context.MODE_PRIVATE)
            .edit()
            .putString(GLASS_LAB_KEY, "${lab.blurDp},${lab.glassAlpha},${lab.glowAlpha},${lab.scrimAlpha},${if (lab.dynamicTheme) 1f else 0f},${lab.bottomBlurDp}")
            .apply()
    }
}

/** State Lab Kaca yang hidup selama app jalan (dialog mengubahnya). */
object GlassLabState {
    var current by mutableStateOf(GlassLab.Default)
        private set

    fun load(context: android.content.Context) {
        current = GlassLabStore.load(context)
    }

    fun update(context: android.content.Context, next: GlassLab) {
        current = next
        GlassLabStore.save(context, next)
    }
}

val LocalGlassLab = compositionLocalOf<GlassLab> { GlassLab.Default }

/** Palet aktif di titik ini. */
val NfdColors: NfdPalette
    @Composable get() = LocalNfdPalette.current

// ---- Tipografi: SEMUA Neue Einstellung SemiBold (font Bos) ----
// v0.1.5 (perintah final Bos): SEMUA teks di app pakai SemiBold,
// tanpa kecuali — termasuk kata judul. Caranya: FontFamily hanya
// berisi file SemiBold, jadi weight apa pun yang diminta dirender
// sebagai SemiBold. Playfair Display, Jost, dan DM Mono dari
// desain Baru 6 sudah diganti semua — tidak ada sisa.
val NeueEinstellung = FontFamily(
    Font(R.font.neue_einstellung_semibold),
)

/** Pembungkus tema aplikasi: palet (terang/gelap ikut sistem) + Haze + Lab Kaca. */
@Composable
fun NfdTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { GlassLabState.load(context) }
    val dark = isSystemInDarkTheme()
    val basePalette = if (dark) NfdThemes.current.dark else NfdThemes.current.light
    // Tema Warna Dinamis ala Salt: bila saklar menyala (default di
    // Android 12+), aksen emas diganti warna dinamis sistem
    // (Material You); mati = emas Kaca Elegan. Di bawah S, saklar
    // nonaktif dan aksen selalu emas.
    val lab = GlassLabState.current
    val palette = if (lab.dynamicTheme && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val dyn = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        // v0.1.4: aksen/pil/tombol/lingkaran tab aktif KEMBALI ke
        // v0.1.2 (commit 4a38f75) — dyn.primary/dyn.onPrimary dari
        // skema dinamis sistem, persis warna yang Bos bilang benar.
        // Perubahan v0.1.3 (primary skema terang tone 40) dibatalkan:
        // itu yang bikin aksen jadi lavender. Pink-guard v0.1.3
        // TETAP, tapi fallback-nya BUKAN emas/kuning lagi (itu yang
        // bikin v0.1.3 malah kuning): bila aksen dinamis jatuh ke
        // pink, fallback ke UNGU DINAMIS v0.1.2 (purpleFallback) —
        // tidak ada kuning/emas di mana pun.
        val accent = if (isPinkish(dyn.primary)) purpleFallback(dyn.primary) else dyn.primary
        val accentInk = dyn.onPrimary
        basePalette.copy(
            btn = accent,
            btnInk = accentInk,
            gold = accent,
            gold2 = accent,
        )
    } else basePalette
    val hazeState = remember { HazeState() }
    val scheme = if (dark) {
        darkColorScheme(
            primary = palette.gold2, onPrimary = palette.btnInk,
            background = palette.bgEnd, surface = palette.glassStrong,
            onBackground = palette.ink, onSurface = palette.ink,
        )
    } else {
        lightColorScheme(
            primary = palette.gold, onPrimary = palette.btnInk,
            background = palette.bgEnd, surface = palette.glassStrong,
            onBackground = palette.ink, onSurface = palette.ink,
        )
    }
    CompositionLocalProvider(
        LocalNfdPalette provides palette,
        LocalHazeState provides hazeState,
        LocalGlassLab provides GlassLabState.current,
    ) {
        // v0.1.5: semua teks SemiBold — tipografi default pun pakai
        // NeueEinstellung (yang kini hanya berisi file SemiBold),
        // jadi teks WebView/header/dialog tanpa fontFamily eksplisit
        // ikut SemiBold. (Typography di versi Compose ini tidak punya
        // parameter defaultFontFamily, jadi tiap style di-copy dengan
        // fontFamily NeueEinstellung — ukuran default tiap style tetap.)
        val baseTypography = Typography()
        val nfdTypography = Typography(
            displayLarge = baseTypography.displayLarge.copy(fontFamily = NeueEinstellung),
            displayMedium = baseTypography.displayMedium.copy(fontFamily = NeueEinstellung),
            displaySmall = baseTypography.displaySmall.copy(fontFamily = NeueEinstellung),
            headlineLarge = baseTypography.headlineLarge.copy(fontFamily = NeueEinstellung),
            headlineMedium = baseTypography.headlineMedium.copy(fontFamily = NeueEinstellung),
            headlineSmall = baseTypography.headlineSmall.copy(fontFamily = NeueEinstellung),
            titleLarge = baseTypography.titleLarge.copy(fontFamily = NeueEinstellung),
            titleMedium = baseTypography.titleMedium.copy(fontFamily = NeueEinstellung),
            titleSmall = baseTypography.titleSmall.copy(fontFamily = NeueEinstellung),
            bodyLarge = baseTypography.bodyLarge.copy(fontFamily = NeueEinstellung),
            bodyMedium = baseTypography.bodyMedium.copy(fontFamily = NeueEinstellung),
            bodySmall = baseTypography.bodySmall.copy(fontFamily = NeueEinstellung),
            labelLarge = baseTypography.labelLarge.copy(fontFamily = NeueEinstellung),
            labelMedium = baseTypography.labelMedium.copy(fontFamily = NeueEinstellung),
            labelSmall = baseTypography.labelSmall.copy(fontFamily = NeueEinstellung),
        )
        MaterialTheme(
            colorScheme = scheme,
            typography = nfdTypography,
        ) { content() }
    }
}

/**
 * Background Salt Player ("dark flowing light") di balik kartu kaca:
 * 3 lapis artwork berputar berlawanan arah (lapis 1 +360°/100 dtk,
 * lapis 2 -360°/70 dtk, lapis 3 -360°/40 dtk, LinearInterpolator),
 * saturasi 2.5x, blur 20, artwork berganti tiap 24 dtk + crossfade
 * 500ms, di atas wallpaper HP yang tembus SAMAR (window translusen)
 * + scrim gelap 0.42. Pelajaran M use v0.1.7 semalam: scrim 0.20
 * terlalu tembus sampai mengganggu — NFD pakai scrim 0.42 + kaca
 * pekat (0.72) + glow hangat terang, supaya cahaya kelihatan DAN
 * teks tetap terbaca. Wallpaper hanya aksen samar di belakang,
 * bukan tembus banget. Tidak ada lagi persegi gradasi opak: latar
 * dasar dibiarkan transparan sampai ke wallpaper.
 */
@Composable
fun NfdBackground(modifier: Modifier = Modifier) {
    val p = NfdColors
    val lab = LocalGlassLab.current
    val transition = rememberInfiniteTransition(label = "salt")
    val angle1 by transition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(100_000, easing = LinearEasing)),
        label = "salt1",
    )
    val angle2 by transition.animateFloat(
        initialValue = 0f, targetValue = -360f,
        animationSpec = infiniteRepeatable(tween(70_000, easing = LinearEasing)),
        label = "salt2",
    )
    val angle3 by transition.animateFloat(
        initialValue = 0f, targetValue = -360f,
        animationSpec = infiniteRepeatable(tween(40_000, easing = LinearEasing)),
        label = "salt3",
    )
    // v0.1.4: GLOW WARNA DIBUANG TOTAL, diganti BLUR saja (perintah
    // Bos — background v0.1.3 jadi coklat kekuningan karena glow
    // emas). Tidak ada lagi gradien warna/glow di background: 3
    // lapis Salt kini bentuk blur NETRAL (putih/abu-abu samar, tanpa
    // hue) yang berputar pelan + blur kuat, di atas wallpaper
    // (jendela translusen + blurBehindRadius di MainActivity) —
    // gelap + blur, tanpa kuning/pelangi/pink/lavender. Kartu kaca
    // tetap di atas background blur ini. Slider "Blur latar" di Lab
    // Kaca mengatur intensitas lapis blur ini (field glowAlpha
    // dipakai ulang, format prefs tidak berubah).
    val layerAlpha = 0.85f * lab.glowAlpha
    // v0.1.6: SKALA "Blur latar" DIPERBAIKI ("masa segitu udah
    // full") — dulu warna lapis netral cuma alpha 0.15/0.12 tetap,
    // jadi di 100% pun efeknya cuma ~0.13 dan terasa lemah. Kini
    // alpha warna ikut membesar bersama glowAlpha: 0% = tidak ada,
    // 50% ~ 0.12, 75% ~ 0.25, 100% ~ 0.43 — tengah terasa bedanya,
    // 100% benar-benar penuh (blur maksimal yang kuat). Pita blur
    // bawah ikut skala yang sama karena satu lapis latar.
    val neutralA = Color.White.copy(alpha = 0.08f + 0.42f * lab.glowAlpha)
    val neutralB = Color(0xFF9AA0A8).copy(alpha = 0.06f + 0.34f * lab.glowAlpha)
    Box(modifier = modifier.fillMaxSize()) {
        // Lapis blur netral (di atas wallpaper, di bawah scrim).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .blur(lab.blurDp.dp),
        ) {
            SaltLayer(angle = angle1, colors = listOf(neutralA, neutralB), centerX = 0.88f, centerY = -0.06f, radiusFrac = 0.85f, alpha = layerAlpha)
            SaltLayer(angle = angle2, colors = listOf(neutralB, neutralA), centerX = -0.10f, centerY = 0.22f, radiusFrac = 0.75f, alpha = layerAlpha)
            SaltLayer(angle = angle3, colors = listOf(neutralA, neutralB), centerX = 0.55f, centerY = 1.08f, radiusFrac = 0.65f, alpha = layerAlpha)
        }
        // v0.1.6: LAPIS BLUR LATAR BAWAH — pita blur netral di area
        // bawah layar (di belakang dock), blur-nya diatur slider
        // "Blur latar bawah" di Lab Kaca (field bottomBlurDp),
        // TERPISAH dari blur umum (blurDp) dan intensitas latar
        // (glowAlpha). Makin besar nilainya, makin lembut/melebar
        // cahaya latar di belakang dock; 0 = pita tajam.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(240.dp)
                .blur(lab.bottomBlurDp.dp),
        ) {
            SaltLayer(angle = 0f, colors = listOf(neutralA, neutralB), centerX = 0.5f, centerY = 1.15f, radiusFrac = 0.75f, alpha = layerAlpha)
        }
        // Scrim tebal — keterbacaan nomor satu.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(p.bgEnd.copy(alpha = lab.scrimAlpha)),
        )
        // v0.1.6: BACKGROUND JADI KACA (frosted glass, perintah Bos)
        // — selubung kaca milky translusen di atas scrim: permukaan
        // kaca buram di atas wallpaper, seperti kartu kaca. Blur
        // NYATA-nya sudah ada: wallpaper di-blur window
        // (blurBehindRadius di MainActivity) + lapis Salt di-blur
        // blurDp; selubung ini yang memberi kesan kaca buram.
        // Wallpaper tetap tembus samar di balik kaca, teks tetap
        // terbaca karena scrim gelap di bawah selubung ini.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.08f),
                            Color.White.copy(alpha = 0.03f),
                            Color.White.copy(alpha = 0.06f),
                        ),
                    ),
                ),
        )
    }
}

/** Satu lapis artwork Salt: cahaya radial lembut yang berputar pelan. */
@Composable
private fun SaltLayer(
    angle: Float,
    colors: List<Color>,
    centerX: Float,
    centerY: Float,
    radiusFrac: Float,
    alpha: Float,
) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                rotationZ = angle
                scaleX = 1.6f
                scaleY = 1.6f
                this.alpha = alpha
            },
    ) {
        val w = size.width
        val h = size.height
        drawCircle(
            brush = Brush.radialGradient(
                colors = colors.map { it.saturated() } + Color.Transparent,
                center = Offset(w * centerX, h * centerY),
                radius = w * radiusFrac,
            ),
            center = Offset(w * centerX, h * centerY),
            radius = w * radiusFrac,
        )
    }
}

/** Saturasi warna 2,5x (teknik Salt Player) via HSV. */
private fun Color.saturated(factor: Float = 2.5f): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(toArgb(), hsv)
    hsv[1] = (hsv[1] * factor).coerceIn(0f, 1f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

/**
 * JANGAN PINK (aturan keras Bos v0.1.3): warna masuk keluarga
 * merah/merah muda bila hue di 330-360/0-15 dengan saturasi cukup
 * (pink, merah muda, magenta kemerahan) — bukan ungu (hue ~270)
 * dan bukan oranye/terakota (hue 15-30).
 */
private fun isPinkish(color: Color): Boolean {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    val hue = hsv[0]
    val sat = hsv[1]
    return (hue >= 330f || hue <= 15f) && sat > 0.35f
}

/**
 * v0.1.4: fallback UNGU DINAMIS (bukan emas/kuning): bila aksen
 * dinamis jatuh ke pink, putar hue-nya ke ungu (270°) dengan
 * saturasi/value yang sama — tetap "ungu dinamis v0.1.2", tidak
 * ada kuning/emas di mana pun.
 */
private fun purpleFallback(color: Color): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    hsv[0] = 270f
    return Color(android.graphics.Color.HSVToColor(hsv))
}

/**
 * Kartu kaca: blur latar belakang asli (Haze) + tint kaca + border
 * terang + bayangan lembut. Bukan panel solid.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val p = NfdColors
    val lab = LocalGlassLab.current
    val hazeState = LocalHazeState.current
    val glassModifier = if (hazeState != null) {
        Modifier
            .clip(shape)
            .hazeChild(state = hazeState) {
                blurRadius = lab.blurDp.dp
                backgroundColor = p.glass.copy(alpha = lab.glassAlpha)
                noiseFactor = 0f
            }
    } else {
        // Fallback tanpa Haze: permukaan translusen + border terang.
        Modifier.background(p.glass.copy(alpha = lab.glassAlpha), shape)
    }
    Box(
        modifier = modifier
            .then(glassModifier)
            .border(1.dp, p.edge, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        content()
    }
}

/** Radius kartu kaca standar file desain (26dp untuk panel besar). */
fun glassShape(radius: Dp = 22.dp): Shape = RoundedCornerShape(radius)
