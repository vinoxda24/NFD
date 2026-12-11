package com.multimuse.ai.ui

import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.widget.ImageView
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.multimuse.ai.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** v1.9.206 (P7): cache bitmap avatar di memori (per URI, maks 24) —
 *  scroll pergi-balik tidak lagi decode ulang dari disk tiap recompose. */
private object AvatarBitmapCache {
    private val map = object : LinkedHashMap<String, android.graphics.Bitmap>(32, 0.75f, true) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, android.graphics.Bitmap>
        ): Boolean = size > 24
    }

    @Synchronized
    fun get(key: String): android.graphics.Bitmap? = map[key]

    @Synchronized
    fun put(key: String, bitmap: android.graphics.Bitmap) {
        map[key] = bitmap
    }
}

/** Decode tersampel maks ~256px di IO, memakai cache di atas. */
private suspend fun decodeAvatarBitmap(
    context: android.content.Context,
    uriString: String
): android.graphics.Bitmap? = withContext(Dispatchers.IO) {
    AvatarBitmapCache.get(uriString)?.let { return@withContext it }
    runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(Uri.parse(uriString))?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        var sample = 1
        while (bounds.outWidth / sample > 256 || bounds.outHeight / sample > 256) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        context.contentResolver.openInputStream(Uri.parse(uriString))?.use {
            BitmapFactory.decodeStream(it, null, opts)
        }?.also { AvatarBitmapCache.put(uriString, it) }
    }.getOrNull()
}

/** Avatar akun: foto profil pilihan pengguna bila ada, selain itu logo M. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AccountAvatar(
    account: MuseAccount?,
    label: String,
    size: Dp,
    ringColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    uriOverride: String? = null,
    // v1.9.175: avatar di chat tanpa border ring (permintaan Bos);
    // daftar/kartu/popup profil tetap memakai ring.
    showRing: Boolean = true,
    shape: Shape = CircleShape,
    shadowElevation: Dp = 0.dp
) {
    val context = LocalContext.current
    // v1.9.177: baca revision state supaya avatar recompose begitu
    // marker [foto-profil] diterapkan, dan ambil foto tersimpan
    // langsung di sini (uriOverride dari parent bisa basi karena
    // parent tidak recompose saat foto berubah di latar belakang).
    val photoRevision = com.multimuse.ai.ProfilePhotoStore.revision
    val storedUri = remember(photoRevision, label, account?.detectedName) {
        com.multimuse.ai.ProfilePhotoStore.get(context, label)
            ?: account?.detectedName?.let {
                com.multimuse.ai.ProfilePhotoStore.get(context, it)
            }
    }
    // v1.9.206 (P7): decode di IO (produceState), bukan sinkron di
    // remember saat composition — v1.9.174 mengklaim sudah diperbaiki,
    // tapi decode 2× (bounds + sampled) masih jalan di main thread.
    val uriString = storedUri ?: uriOverride ?: account?.avatarUri
    val bitmap by produceState<android.graphics.Bitmap?>(
        initialValue = null, uriString
    ) {
        value = uriString?.let { decodeAvatarBitmap(context, it) }
    }
    Box(
        modifier = modifier
            .size(size)
            .shadow(shadowElevation, shape, clip = false)
            .clip(shape)
            .then(if (showRing) Modifier.border(2.dp, ringColor, shape) else Modifier)
            .then(
                if (onClick != null || onLongClick != null) Modifier.combinedClickable(
                    onClick = { onClick?.invoke() },
                    onLongClick = { onLongClick?.invoke() }
                ) else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        // v1.9.206: salin ke val lokal — smart cast tidak berlaku untuk
        // delegated property (produceState) di cabang else-if di bawah.
        val staticBitmap = bitmap
        if (uriString != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            AndroidView(
                factory = { ctx ->
                    ImageView(ctx).apply {
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        tag = uriString
                        runCatching {
                            val source = ImageDecoder.createSource(ctx.contentResolver, Uri.parse(uriString))
                            val drawable = ImageDecoder.decodeDrawable(source)
                            setImageDrawable(drawable)
                            (drawable as? AnimatedImageDrawable)?.start()
                        }.onFailure { bitmap?.let { setImageBitmap(it) } }
                    }
                },
                // v1.9.206 (P7): decode ulang HANYA bila URI berubah.
                // Sebelumnya tiap recomposition men-decode full-res +
                // restart AnimatedImageDrawable (GIF berkedip/berat).
                update = { view ->
                    if (view.tag != uriString) {
                        view.tag = uriString
                        runCatching {
                            val source = ImageDecoder.createSource(view.context.contentResolver, Uri.parse(uriString))
                            val drawable = ImageDecoder.decodeDrawable(source)
                            view.setImageDrawable(drawable)
                            (drawable as? AnimatedImageDrawable)?.start()
                        }.onFailure { bitmap?.let { view.setImageBitmap(it) } }
                    } else if (view.drawable == null) {
                        bitmap?.let { view.setImageBitmap(it) }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else if (staticBitmap != null) {
            Image(
                bitmap = staticBitmap.asImageBitmap(),
                contentDescription = label,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Image(
                painter = painterResource(R.drawable.ic_muse_logo),
                contentDescription = label,
                modifier = Modifier.fillMaxSize().padding(2.dp),
                contentScale = ContentScale.Fit
            )
        }
    }
}
