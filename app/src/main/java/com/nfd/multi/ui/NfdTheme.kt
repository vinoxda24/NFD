package com.nfd.multi.ui

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
    val glowAlpha: Float = 0.75f, // 0..1 — intensitas glow artwork
    val scrimAlpha: Float = 0.42f, // 0.30..0.85 — ketebalan scrim gelap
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
            scrimAlpha = parts[3].coerceIn(0.30f, 0.85f),
            // Simpanan lama (4 nilai) = default ikut perangkat.
            dynamicTheme = if (parts.size >= 5) parts[4] > 0.5f
            else Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
        )
    }

    fun save(context: android.content.Context, lab: GlassLab) {
        context.applicationContext
            .getSharedPreferences(GLASS_LAB_PREFS, android.content.Context.MODE_PRIVATE)
            .edit()
            .putString(GLASS_LAB_KEY, "${lab.blurDp},${lab.glassAlpha},${lab.glowAlpha},${lab.scrimAlpha},${if (lab.dynamicTheme) 1f else 0f}")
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

// ---- Tipografi: SEMUA Neue Einstellung (font Bos, 9 weight) ----
// Judul tebal = Bold/ExtraBold, isi = Regular/Medium, label kecil =
// Light/Regular. Playfair Display, Jost, dan DM Mono dari desain
// Baru 6 sudah diganti semua — tidak ada sisa.
val NeueEinstellung = FontFamily(
    Font(R.font.neue_einstellung_thin, FontWeight.Thin),
    Font(R.font.neue_einstellung_extralight, FontWeight.ExtraLight),
    Font(R.font.neue_einstellung_light, FontWeight.Light),
    Font(R.font.neue_einstellung_regular, FontWeight.Normal),
    Font(R.font.neue_einstellung_medium, FontWeight.Medium),
    Font(R.font.neue_einstellung_semibold, FontWeight.SemiBold),
    Font(R.font.neue_einstellung_bold, FontWeight.Bold),
    Font(R.font.neue_einstellung_extrabold, FontWeight.ExtraBold),
    Font(R.font.neue_einstellung_black, FontWeight.Black),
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
        // v0.1.3: pil solid (tombol, chip terpilih, lingkaran tab
        // aktif) JANGAN pakai lavender pucat — di tema gelap,
        // dyn.primary itu pastel terang (tone 80). Pakai primary
        // skema terang (tone 40) sebagai aksen KUAT + onPrimary-nya
        // supaya teks tetap kontras terbaca. gold/gold2 tetap pakai
        // dyn.primary (aksen teks/border, pastel tidak masalah).
        val dynStrong = dynamicLightColorScheme(context)
        // v0.1.3 JANGAN PINK (aturan keras Bos): bila aksen dinamis
        // jatuh di keluarga merah/merah muda, fallback ke emas tema
        // Kaca Elegan — tidak ada warna pink di app.
        val accent = if (isPinkish(dyn.primary)) basePalette.gold else dyn.primary
        val accentStrong = if (isPinkish(dynStrong.primary)) basePalette.btn else dynStrong.primary
        val accentStrongInk = if (isPinkish(dynStrong.primary)) basePalette.btnInk else dynStrong.onPrimary
        basePalette.copy(
            btn = accentStrong,
            btnInk = accentStrongInk,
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
        MaterialTheme(colorScheme = scheme) { content() }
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
    // Artwork berganti tiap 24 detik + crossfade 500ms (teknik Salt
    // saat album berganti): palet A/B saling bertukar dominasi warna.
    var artB by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(24_000)
            artB = !artB
        }
    }
    // Perbaikan v0.1.1: alpha lapis lama 0.25 x glowAlpha 0.5, dikali
    // alpha warna 0.24-0.30, lalu ketutup scrim 0.62 — efektif ~1%,
    // makanya background kelihatan hitam polos di video Bos. Sekarang
    // lapis 0.85 x glowAlpha (default 0.75) + warna artwork terang
    // (emas hangat tema Kaca Elegan) + scrim 0.42: cahaya berputar
    // benar-benar terlihat, teks tetap terbaca (kaca 0.72).
    val layerAlpha = 0.85f * lab.glowAlpha
    val l1a by animateColorAsState(if (artB) p.glow2 else p.glow1, tween(500), label = "art1a")
    val l1b by animateColorAsState(if (artB) p.glow1 else p.glow3, tween(500), label = "art1b")
    val l2a by animateColorAsState(if (artB) p.glow4 else p.glow2, tween(500), label = "art2a")
    val l2b by animateColorAsState(if (artB) p.glow3 else p.glow4, tween(500), label = "art2b")
    val l3a by animateColorAsState(if (artB) p.glow1 else p.glow3, tween(500), label = "art3a")
    val l3b by animateColorAsState(if (artB) p.glow2 else p.glow1, tween(500), label = "art3b")
    // Saturasi 2,5x (teknik Salt) diterapkan ke warna cahaya di
    // SaltLayer — graphicsLayer Compose tidak punya colorFilter.
    Box(modifier = modifier.fillMaxSize()) {
        // Lapis artwork Salt (di atas wallpaper, di bawah scrim).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .blur(lab.blurDp.dp),
        ) {
            // Artwork dasar (ala cover album Salt yang di-blur kuat):
            // gradien diagonal HANYA emas/sage hangat tema Kaca Elegan
            // (p.glow1-4 — tidak pernah ikut warna dinamis, bukan
            // pelangi, bukan pink). Di balik kartu kaca ada cahaya
            // warna lembut di seluruh latar — bukan hitam polos.
            // 3 lapis Salt berputar di atasnya.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(p.glow1, p.glow2, p.glow3, p.glow4)
                                .map { it.saturated().copy(alpha = 0.55f) },
                            start = Offset.Zero,
                            end = Offset.Infinite,
                        ),
                    ),
            )
            SaltLayer(angle = angle1, colors = listOf(l1a, l1b), centerX = 0.88f, centerY = -0.06f, radiusFrac = 0.85f, alpha = layerAlpha)
            SaltLayer(angle = angle2, colors = listOf(l2a, l2b), centerX = -0.10f, centerY = 0.22f, radiusFrac = 0.75f, alpha = layerAlpha)
            SaltLayer(angle = angle3, colors = listOf(l3a, l3b), centerX = 0.55f, centerY = 1.08f, radiusFrac = 0.65f, alpha = layerAlpha)
        }
        // Scrim tebal — keterbacaan nomor satu.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(p.bgEnd.copy(alpha = lab.scrimAlpha)),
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
