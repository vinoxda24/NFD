package com.nfd.multi.ui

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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import android.app.Activity
import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
            // v0.1.8: bubble agak lebih transparan (perintah Bos) —
            // sedikit tembus, teks tetap terbaca.
            bubbleMe = Color(0xFFA87C2A).copy(alpha = 0.22f),
            bubbleThem = Color(0xFFFFFFFF).copy(alpha = 0.50f),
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
            // v0.1.8: agak ditransparanin lagi (perintah Bos) — 0.24
            // jadi 0.18, tetap kelihatan, sedikit tembus.
            bubbleMe = Color(0xFFD9B36A).copy(alpha = 0.26f),
            bubbleThem = Color(0xFFFFFFFF).copy(alpha = 0.18f),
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
    val blurDp: Float = 25f, // 0..40 — besar blur kaca (Haze kartu/top bar; dock pakai bottomBlurDp)
    val glassAlpha: Float = 0.72f, // 0.30..0.90 — opasitas permukaan kaca
    // v0.1.7: lapis cahaya latar DIHAPUS (perintah Bos), tapi field
    // ini dipakai ulang: "Blur latar" kini mengatur blur wallpaper
    // di belakang jendela (blurBehindRadius 0..300 px, lihat
    // NfdTheme) — digeser langsung kelihatan di seluruh app.
    val glowAlpha: Float = 0.75f, // 0..1 — blur latar/wallpaper
    val scrimAlpha: Float = 0.60f, // 0..1 — ketebalan scrim gelap
    // v0.1.6: rentang diperlebar 0..1 (dulu 0.30..0.85 — 100% tidak
    // pernah tercapai) + default dinaikkan 0.42 -> 0.60 supaya
    // background lebih gelap dan teks lebih terbaca di semua halaman.
    /** v0.1.6: "Blur latar bawah". v0.1.7: dipakai ulang — mengatur
     *  blur latar di BELAKANG DOCK (hazeChild bar dock, lihat Dock
     *  di NfdScreens). Digeser langsung kelihatan: isi di balik
     *  dock makin buram/tajam. 0..40 dp. */
    val bottomBlurDp: Float = 16f,
    /** Tema Warna Dinamis ala Salt: aksen ngikut warna sistem
     *  (Material You, Android 12+). Default menyala di 12+, mati
     *  di bawahnya. */
    val dynamicTheme: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
) {
    companion object { val Default = GlassLab() }

    /** v0.1.9: LANTAI blur kaca — jangan pernah 0. Bukti video Bos:
     *  slider "Besar blur" digeser ke 0 → blurRadius Haze 0 → tidak
     *  ada blur sama sekali dan kaca hilang total (panel jadi lembar
     *  datar, isi di belakang tampil tajam). Lantai 4 dp menjaga kaca
     *  tetap kaca di nilai slider berapa pun. Berlaku juga untuk blur
     *  latar di belakang dock. */
    val blurDpEfektif: Float get() = maxOf(blurDp, 4f)
    val bottomBlurDpEfektif: Float get() = maxOf(bottomBlurDp, 4f)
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
// v0.1.9 (koreksi Bos): SATU pengecualian — tulisan "NFD" di top
// bar pakai BOLD. Karena itu file Bold didaftarkan di sini dengan
// FontWeight.Bold; semua teks lain tetap SemiBold eksplisit.
val NeueEinstellung = FontFamily(
    Font(R.font.neue_einstellung_semibold),
    Font(R.font.neue_einstellung_bold, FontWeight.Bold),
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
    // v0.1.7: "Blur latar" (glowAlpha) NYATA — ngikut blur wallpaper
    // di belakang jendela (blurBehindRadius, API 31+). Dulu slider
    // ini mengatur intensitas lapis cahaya Salt; sejak cahaya
    // dihapus slidernya tidak mengubah apa pun (bukti video Bos:
    // semua slider maksimal tapi blur tidak kelihatan berubah).
    // Kini 0% = wallpaper tajam, 100% = wallpaper blur maksimal —
    // langsung kelihatan saat slider digeser, di seluruh app.
    // (Nilai awal 80 tetap dipasang di MainActivity.configureSystemBars
    // sebelum komposisi pertama; efek ini yang mengambil alih.)
    val activity = context as? Activity
    LaunchedEffect(lab.glowAlpha) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // v0.1.12: blur jendela +50% (200 -> 300 px), sejalan
            // dengan wallpaperBlur di NfdBackground (25 -> 37.5 dp).
            activity?.window?.attributes = activity.window.attributes.apply {
                blurBehindRadius = (lab.glowAlpha * 300).toInt()
            }
        }
    }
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
 * v0.1.8 — AKAR MASALAH BLUR (temuan audit kode, bukan klaim):
 * Haze hanya bisa blur konten DI DALAM hierarki Compose. Wallpaper
 * HP ada DI BELAKANG jendela (bukan di hierarki), dan NfdBackground
 * lama cuma scrim datar + gradien putih datar — blur warna datar =
 * tidak kelihatan sama sekali. Itu sebabnya semua slider maksimal
 * pun tidak ada yang berubah (bukti video Bos), kecuali panel Lab
 * Kaca yang kebetulan menimpa daftar bertekstur. Perbaikan: wallpaper
 * HP digambar DI DALAM hierarki sebagai lapis dasar NfdBackground
 * (WallpaperManager.getDrawable, tanpa izin khusus), jadi Haze punya
 * tekstur nyata untuk di-blur di semua kartu/pil/panel/dock.
 */
object WallpaperBitmap {
    var bitmap by mutableStateOf<Bitmap?>(null)
        private set
    private var loaded = false

    suspend fun load(context: Context) {
        if (loaded) return
        loaded = true
        bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val drawable = WallpaperManager.getInstance(context).getDrawable()
                    ?: return@runCatching null
                val src: Bitmap? = if (drawable is BitmapDrawable) {
                    drawable.bitmap
                } else {
                    val w = drawable.intrinsicWidth.coerceAtLeast(1)
                    val h = drawable.intrinsicHeight.coerceAtLeast(1)
                    Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { bmp ->
                        drawable.setBounds(0, 0, w, h)
                        drawable.draw(Canvas(bmp))
                    }
                }
                val srcBitmap = src ?: return@runCatching null
                // Turunkan ke maks 1080 px lebar — cukup untuk latar.
                val scale = 1080f / srcBitmap.width.coerceAtLeast(1)
                if (scale < 1f) Bitmap.createScaledBitmap(
                    srcBitmap,
                    (srcBitmap.width * scale).toInt(),
                    (srcBitmap.height * scale).toInt(),
                    true,
                ) else srcBitmap
            }.getOrNull()
        }
    }
}


/** v0.1.13 (FerDo): blur wallpaper NYATA di bitmap.
 * Akar "tidak berubah": Modifier.blur Compose hanya bekerja di
 * API 31+ dan diam-diam no-op di bawahnya; menaikkan radiusnya
 * (+50% v0.1.12) tidak akan pernah kelihatan di perangkat itu.
 * Sekarang bitmap wallpaper di-downscale lalu di-box-blur manual
 * (3 pass) sesuai slider — bekerja di semua API, dan hasilnya
 * di-cache per langkah slider 5% supaya tidak blur ulang tiap frame. */
suspend fun blurredWallpaper(src: Bitmap, glowAlpha: Float): Bitmap =
    withContext(Dispatchers.Default) {
        val targetW = 270
        val scale = targetW.toFloat() / src.width.coerceAtLeast(1)
        var bmp = if (scale < 1f) Bitmap.createScaledBitmap(
            src, targetW, (src.height * scale).toInt().coerceAtLeast(1), true,
        ) else src.copy(Bitmap.Config.ARGB_8888, true)
        // +50% dari v0.1.12 dipertahankan: radius maks ~37.5dp setara
        // ~28px di lebar 270 pada slider 100%.
        val radius = (glowAlpha * 28f).toInt()
        if (radius < 1) return@withContext bmp
        repeat(3) { bmp = boxBlurPass(bmp, radius) }
        bmp
    }

private fun boxBlurPass(src: Bitmap, radius: Int): Bitmap {
    val w = src.width; val h = src.height
    val pixels = IntArray(w * h); src.getPixels(pixels, 0, w, 0, 0, w, h)
    val tmp = IntArray(w * h); val out = IntArray(w * h)
    fun blurLine(get: (Int) -> Int, set: (Int, Int) -> Unit, n: Int) {
        var r = 0; var g = 0; var b = 0
        val win = radius * 2 + 1
        for (i in -radius..radius) { val c = get(i.coerceIn(0, n - 1)); r += (c shr 16) and 0xFF; g += (c shr 8) and 0xFF; b += c and 0xFF }
        for (x in 0 until n) {
            set(x, (0xFF shl 24) or ((r / win) shl 16) or ((g / win) shl 8) or (b / win))
            val cOut = get((x - radius).coerceIn(0, n - 1)); val cIn = get((x + radius + 1).coerceIn(0, n - 1))
            r += ((cIn shr 16) and 0xFF) - ((cOut shr 16) and 0xFF)
            g += ((cIn shr 8) and 0xFF) - ((cOut shr 8) and 0xFF)
            b += (cIn and 0xFF) - (cOut and 0xFF)
        }
    }
    for (y in 0 until h) blurLine({ x -> pixels[y * w + x] }, { x, c -> tmp[y * w + x] = c }, w)
    for (x in 0 until w) blurLine({ y -> tmp[y * w + x] }, { y, c -> out[y * w + x] = c }, h)
    return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
}


/** v0.1.15: bila wallpaper tidak terbaca (live wallpaper/izin OEM),
 * background tetap punya tekstur Salt untuk di-blur — bukan polos. */
fun saltArtworkBitmap(): Bitmap {
    val w = 270; val h = 540
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(android.graphics.Color.rgb(18, 16, 28))
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    val blobs = listOf(
        Triple(60f, 110f, android.graphics.Color.rgb(214, 164, 92)),
        Triple(220f, 200f, android.graphics.Color.rgb(124, 108, 196)),
        Triple(90f, 380f, android.graphics.Color.rgb(86, 150, 140)),
        Triple(230f, 470f, android.graphics.Color.rgb(196, 120, 84)),
    )
    for ((x, y, c) in blobs) {
        paint.shader = android.graphics.RadialGradient(x, y, 170f, c, android.graphics.Color.TRANSPARENT, android.graphics.Shader.TileMode.CLAMP)
        canvas.drawCircle(x, y, 170f, paint)
    }
    return bmp
}

/**
 * Background kaca + blur di balik kartu kaca (v0.1.7: CAHAYA
 * DIHAPUS TOTAL, perintah Bos). Dulu ada 3 lapis cahaya radial
 * Salt yang berputar + pita cahaya di bawah (blur netral putih/
 * abu-abu) — semuanya dibuang, tidak ada lagi titik cahaya/glow
 * di background. Yang tersisa: wallpaper HP yang tembus SAMAR
 * (window translusen + blurBehindRadius 120 di MainActivity) +
 * scrim gelap + selubung kaca milky translusen yang DIPERKUAT
 * (v0.1.7) supaya kesan kaca buram merata di seluruh layar —
 * bukan gelap polos. Kaca + blur saja, tanpa cahaya apa pun;
 * teks tetap terbaca karena scrim gelap.
 */
@Composable
fun NfdBackground(modifier: Modifier = Modifier) {
    val p = NfdColors
    val lab = LocalGlassLab.current
    val context = LocalContext.current
    LaunchedEffect(Unit) { WallpaperBitmap.load(context) }
    // v0.1.8: "Blur latar" (glowAlpha) blur wallpaper DI DALAM
    // hierarki — langsung kelihatan saat slider digeser, di semua
    // halaman, tidak tergantung blurBehindRadius OEM. 0% = tajam,
    // 100% = 37.5 dp. (blurBehindRadius di NfdTheme tetap dipasang
    // sebagai pelengkap untuk wallpaper di belakang jendela.)
    // v0.1.12 (koreksi Bos: "background utama +50%" maksudnya
    // BLUR, bukan kontras/visibilitas): blur maksimal naik 50%,
    // 25 dp -> 37.5 dp — di nilai slider yang sama, background
    // utama 50% lebih blur. Gema wallpaper tetap 0.20.
    val wallpaper = WallpaperBitmap.bitmap ?: remember { saltArtworkBitmap() }
    val glowStep = (lab.glowAlpha * 20).toInt()
    val blurred by produceState<Bitmap?>(null, wallpaper, glowStep) {
        value = wallpaper?.let { blurredWallpaper(it, glowStep / 20f) }
    }
    val bgBitmap = blurred ?: wallpaper
    Box(modifier = modifier.fillMaxSize()) {
        // v0.1.11 (perintah Bos, bukti video): LAPIS DASAR GELAP
        // OPAK — warna dasar gelap Salt, dekat-hitam. Sebelumnya
        // lapis paling bawah TIDAK ADA: bila wallpaper belum
        // termuat (atau ada area transparan) dan scrim diturunkan
        // ke ~3%, di balik wallpaper hanya ada jendela translusen
        // + selubung putih di atas — latar tampil putih/terang.
        // Dasar gelap opak ini menjamin background tetap redup di
        // semua nilai scrim (0–100%): wallpaper + scrim + selubung
        // kaca selalu duduk di atas hitam, tidak pernah putih.
        // Bukan warna palet (bgEnd terang = krem di mode terang),
        // melainkan hitam pekat tetap.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0B0A10)),
        )
        // Lapis dasar: wallpaper HP asli — tekstur nyata untuk Haze.
        // Tanpa ini, di balik kartu kaca cuma warna datar dan blur
        // tidak pernah kelihatan (akar masalah v0.1.7).
        if (bgBitmap != null) {
            Image(
                bitmap = bgBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        // Scrim gelap — keterbacaan nomor satu.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(p.bgEnd.copy(alpha = lab.scrimAlpha)),
        )
        // v0.1.8: gema wallpaper (alpha 0.20, ikut blur yang sama)
        // di ATAS scrim — supaya tekstur tetap ada untuk di-blur
        // walau scrim 100%: tanpa ini scrim opak menutup wallpaper
        // total dan blur jadi tidak kelihatan lagi. Ini wallpaper
        // Bos sendiri, bukan cahaya/glow tambahan.
        if (bgBitmap != null) {
            Image(
                bitmap = bgBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.38f,
                modifier = Modifier.fillMaxSize(),
            )
        }
        // v0.1.7 (koreksi): SELUBUNG KACA DIPERKUAT supaya background
        // utama benar-benar kelihatan seperti kaca buram yang MERATA
        // di seluruh layar — bukan gelap polos. Selubung milky ini
        // yang memberi kesan frosted glass yang konsisten di mana
        // pun (termasuk area wallpaper gelap), tanpa cahaya/glow.
        // Blur NYATA-nya dari window (blurBehindRadius di
        // MainActivity); wallpaper tetap tembus samar di balik kaca.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.07f),
                            Color.White.copy(alpha = 0.05f),
                            Color.White.copy(alpha = 0.06f),
                        ),
                    ),
                ),
        )
    }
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
                blurRadius = lab.blurDpEfektif.dp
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

/**
 * v0.1.12: SEMUA permukaan kaca ngikutin Glass Lab — bukan cuma dock.
 * Bukti video Bos: kartu/pil/bubble lain kelihatan datar, tidak berubah
 * saat slider Lab Kaca digeser. Akarnya: banyak permukaan masih pakai
 * warna kaca palet mentah (p.glassStrong/p.glassSoft/p.field) tanpa
 * Haze dan tanpa membaca Lab Kaca sama sekali — hanya dock, top bar,
 * dan GlassCard yang terhubung.
 *
 * Aturan baru: tiap permukaan kaca memakai salah satu dari dua ini —
 * [Modifier.nfdGlass] (blur Haze + opasitas ngikut slider, untuk
 * permukaan yang duduk langsung di atas background/konten) atau
 * [GlassLab.scaledGlassAlpha] (opasitas ngikut slider saja, untuk
 * permukaan yang bersarang di dalam kartu kaca lain atau dirender di
 * window terpisah seperti dialog/menu — Haze tidak bisa blur di sana).
 * Pada nilai slider default, hasilnya IDENTIK dengan sebelumnya.
 */
fun GlassLab.scaledGlassAlpha(base: Color): Color {
    val factor = (glassAlpha / GlassLab.Default.glassAlpha).coerceIn(0f, 1.25f)
    return base.copy(alpha = (base.alpha * factor).coerceIn(0f, 1f))
}

/** Permukaan kaca standar v0.1.12: blur "Besar blur" + tint yang
 *  opasitasnya ngikut "Opasitas kaca". Tanpa Haze = tint saja. */
@Composable
fun Modifier.nfdGlass(shape: Shape, tint: Color): Modifier {
    val lab = LocalGlassLab.current
    val hazeState = LocalHazeState.current
    return then(
        if (hazeState != null) {
            Modifier
                .clip(shape)
                .hazeChild(state = hazeState) {
                    blurRadius = lab.blurDpEfektif.dp
                    backgroundColor = lab.scaledGlassAlpha(tint)
                    noiseFactor = 0f
                }
        } else {
            Modifier.background(lab.scaledGlassAlpha(tint), shape)
        }
    )
}
