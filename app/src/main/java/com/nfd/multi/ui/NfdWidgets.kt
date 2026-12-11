package com.nfd.multi.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---- Komponen kecil persis file desain Baru 6 ----

/** Tombol pil. solid = gelap/emas (file: .btn.solid), ghost = kaca. */
@Composable
fun NfdButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    solid: Boolean = false,
    enabled: Boolean = true,
) {
    val p = NfdColors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .then(
                if (solid) Modifier.background(p.btn)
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
            color = if (solid) p.btnInk else p.ink,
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Box(modifier = Modifier.weight(1f)) { title() }
        if (subtitle.isNotBlank()) {
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = subtitle,
                fontFamily = NeueEinstellung,
                fontSize = 15.sp,
                color = p.inkSoft,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Judul serif dengan kata emas miring (file: h2 em). */
@Composable
fun SerifTitle(before: String, gold: String, after: String = "") {
    val p = NfdColors
    // Dibangun manual supaya kata emas bisa miring.
    androidx.compose.foundation.layout.Row {
        Text(
            text = before,
            fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold,
            fontSize = 28.sp, color = p.ink,
        )
        Text(
            text = gold,
            fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold,
            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
            fontSize = 28.sp, color = p.gold,
        )
        if (after.isNotEmpty()) {
            Text(
                text = after,
                fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold,
                fontSize = 28.sp, color = p.ink,
            )
        }
    }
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
            .then(
                if (me) Modifier.background(p.bubbleMe, shape)
                else Modifier
                    .background(p.bubbleThem, shape)
                    .border(1.dp, p.edgeSoft, shape)
            )
            .padding(horizontal = 16.dp, vertical = 11.dp),
    ) {
        androidx.compose.foundation.layout.Column {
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
