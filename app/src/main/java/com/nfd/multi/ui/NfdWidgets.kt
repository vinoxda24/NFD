package com.nfd.multi.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.os.Build

// ---- Komponen kecil persis file desain Baru 6 ----

/** Tombol pil. solid = gelap/emas (file: .btn.solid), ghost = kaca. */
@Composable
fun NfdButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    solid: Boolean = false,
    enabled: Boolean = true,
    /** v0.1.1: true = latar ikut warna dinamis sistem (Material You,
     *  Android 12+); tidak tersedia = fallback emas tema. */
    dynamic: Boolean = false,
) {
    val p = NfdColors
    // Warna dinamis Material You: primary dari wallpaper/sistem.
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val dynScheme = if (dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else null
    val solidBg = dynScheme?.primary ?: p.btn
    val solidInk = dynScheme?.onPrimary ?: p.btnInk
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .then(
                if (solid) Modifier.background(solidBg)
                else Modifier
                    .background(p.glassStrong, RoundedCornerShape(999.dp))
                    .border(1.dp, p.edge, RoundedCornerShape(999.dp))
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontFamily = NeueEinstellung,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            color = if (solid) solidInk else p.ink,
            // v0.1.1: teks pil tidak boleh wrap/potong ("Sinkron kuota").
            maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Chip filter pil (file: .chip). */
@Composable
fun NfdChip(
    text: String,
    on: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = NfdColors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .then(
                if (on) Modifier.background(p.btn)
                else Modifier
                    .background(p.glassSoft, RoundedCornerShape(999.dp))
                    .border(1.dp, p.edgeSoft, RoundedCornerShape(999.dp))
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontFamily = NeueEinstellung,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            color = if (on) p.btnInk else p.ink,
            // v0.1.1: teks chip satu baris, tidak wrap di tengah kata.
            maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Kolom input pil (file: .field). */
@Composable
fun NfdField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
) {
    val p = NfdColors
    Box(
        modifier = modifier
            .background(p.field, RoundedCornerShape(999.dp))
            .border(1.dp, p.edgeSoft, RoundedCornerShape(999.dp))
            .padding(horizontal = 18.dp, vertical = 10.dp),
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = TextStyle(
                fontFamily = NeueEinstellung, fontWeight = FontWeight.Normal,
                fontSize = 15.sp, color = p.ink,
            ),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontFamily = NeueEinstellung, fontSize = 15.sp, color = p.inkSoft,
                    )
                }
                inner()
            },
        )
    }
}

/** Bar kuota dengan gradasi sage→emas (file: .track/.fill). */
@Composable
fun QuotaBar(percent: Int, modifier: Modifier = Modifier) {
    val p = NfdColors
    val pct = percent.coerceIn(0, 100)
    val fill = when {
        pct >= 85 -> Brush.horizontalGradient(listOf(p.bad, p.rose))
        pct >= 70 -> Brush.horizontalGradient(listOf(p.warn, p.gold2))
        else -> Brush.horizontalGradient(listOf(p.sage, p.gold2))
    }
    Box(
        modifier = modifier
            .height(8.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(p.track),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(pct / 100f)
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(fill),
        )
    }
}

/** Titik status kecil (file: .dot). */
@Composable
fun StatusDot(status: String, modifier: Modifier = Modifier) {
    val p = NfdColors
    val color = when (status) {
        "aktif" -> p.ok
        "batas" -> p.warn
        else -> p.inkSoft.copy(alpha = 0.5f)
    }
    Box(
        modifier = modifier
            .size(9.dp)
            .clip(CircleShape)
            .background(color),
    )
}

/** Label pil status (file: .pill-tag). */
@Composable
fun StatusPill(status: String, modifier: Modifier = Modifier) {
    val p = NfdColors
    val (text, color) = when (status) {
        "aktif" -> "Aktif" to p.ok
        "batas" -> "Dekat batas" to p.bad
        else -> "Istirahat" to p.warn
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(p.glassSoft)
            .border(1.dp, p.edgeSoft, RoundedCornerShape(999.dp))
            .padding(horizontal = 11.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontFamily = NeueEinstellung,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            color = color,
        )
    }
}

/** Judul halaman (file: .view-head h2 + p). */
@Composable
fun SectionHead(title: @Composable () -> Unit, subtitle: String = "") {
    val p = NfdColors
    // v0.1.1: susun VERTIKAL seperti .view-head Baru 6 saat layar
    // sempit (flex-wrap: wrap) — judul dapat lebar penuh sehingga
    // tidak terjepit jadi "Grup & broadca st"; subtitle di bawahnya.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) { title() }
        if (subtitle.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                fontFamily = NeueEinstellung,
                fontSize = 15.sp,
                color = p.inkSoft,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Judul serif dengan kata emas miring (file: h2 em). */
@Composable
fun SerifTitle(before: String, gold: String, after: String = "") {
    val p = NfdColors
    // v0.1.1: SATU Text (AnnotatedString) supaya judul tidak pernah
    // terpotong di tengah kata — dulu Row 3 Text, "broadcast" bisa
    // wrap jadi "broadca st" saat lebar dijepit SectionHead lama.
    Text(
        text = buildAnnotatedString {
            append(before)
            withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = p.gold)) {
                append(gold)
            }
            append(after)
        },
        fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp, color = p.ink,
        maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
    )
}

/** Gelembung pesan (file: .msg). */
@Composable
fun MessageBubble(
    from: String?,
    text: String,
    me: Boolean,
    sys: Boolean,
    fromColor: Color? = null,
    modifier: Modifier = Modifier,
    /** v0.1.1: sorot emas saat chat melompat ke pesan ini. */
    highlighted: Boolean = false,
    /** v0.1.1: kutipan di atas bubble — ketuk = lompat ke pesan dikutip. */
    replyToLabel: String? = null,
    replyToText: String? = null,
    onQuoteClick: (() -> Unit)? = null,
) {
    val p = NfdColors
    if (sys) {
        Text(
            text = text,
            fontFamily = NeueEinstellung,
            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
            fontSize = 13.sp,
            color = p.inkSoft,
            textAlign = TextAlign.Center,
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
        )
        return
    }
    val shape = if (me) {
        RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp)
    } else {
        RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp)
    }
    Box(
        modifier = modifier
            .fillMaxWidth(0.88f)
            .background(
                if (me) (if (highlighted) p.gold2.copy(alpha = 0.45f) else p.bubbleMe)
                else p.bubbleThem,
                shape,
            )
            .then(
                when {
                    highlighted -> Modifier.border(2.dp, p.gold, shape)
                    !me -> Modifier.border(1.dp, p.edgeSoft, shape)
                    else -> Modifier
                }
            )
            .padding(horizontal = 16.dp, vertical = 11.dp),
    ) {
        androidx.compose.foundation.layout.Column {
            if (replyToLabel != null && replyToText != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(p.glassSoft)
                        .then(if (onQuoteClick != null) Modifier.clickable(onClick = onQuoteClick) else Modifier)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                ) {
                    Column {
                        Text(
                            text = replyToLabel,
                            fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp, color = p.gold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = replyToText,
                            fontFamily = NeueEinstellung, fontSize = 13.sp, color = p.inkSoft,
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(7.dp))
            }
            if (from != null) {
                Text(
                    text = from.uppercase(),
                    fontFamily = NeueEinstellung,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    color = fromColor ?: p.inkSoft,
                    letterSpacing = 0.14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
            Text(
                text = text,
                fontFamily = NeueEinstellung,
                fontSize = 15.sp,
                lineHeight = 23.sp,
                color = p.ink,
            )
        }
    }
}

/**
 * v0.1.1: cari id pesan yang dikutip (label + isi kutipan) — pesan
 * kutipan hanya menyimpan label + isi, tanpa id. Cocokkan dari akhir
 * daftar (pesan terbaru dulu); isi kutipan dipotong 200 karakter
 * saat encode, jadi cocokkan prefix (min. 8 karakter supaya tidak
 * salah kena pesan pendek). Null bila tidak ketemu.
 */
fun findQuotedMessageId(
    messages: List<LocalGroupMessage>,
    label: String?,
    quoted: String?,
): String? {
    if (label.isNullOrBlank() || quoted.isNullOrBlank()) return null
    val q = quoted.trim()
    for (i in messages.indices.reversed()) {
        val m = messages[i]
        if (!m.senderLabel.equals(label, ignoreCase = true)) continue
        val clean = com.nfd.multi.BridgeQuote.displayText(m.text)
        if (clean == q) return m.id
        if (q.length >= 8 && (clean.startsWith(q) || q.startsWith(clean))) return m.id
    }
    return null
}
