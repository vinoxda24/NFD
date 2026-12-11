package com.multimuse.ai.ui

import android.content.Context
import android.view.ViewGroup
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.delay
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Layar akun (WebView muse.ai).
 *
 * v1.9.202: header WebView dibuat seperti screenshot (Rio/REX) — bar gelap
 * #1E2126 di atas WebView: tombol home bulat di kiri, pill akun di tengah
 * (avatar bulat, nama, % kuota biru, chevron dropdown untuk pindah akun),
 * lalu ikon cari (biru), refresh, dan menu titik-tiga di kanan.
 * Menggantikan floating quick-bar/pill yang melayang di atas WebView.
 * Area chat (avatar + nama + status, bubble gelap) dan composer bawah
 * adalah isi halaman muse.ai di dalam WebView itu sendiri — tidak diubah.
 * Semua fungsi lama dipertahankan lewat menu: pindah akun, sinkron kuota,
 * kasih titel, Chats/Search/Settings, dan kembali ke daftar akun.
 */
@Composable
fun WebViewWorkspaceScreen(
    activeAccount: MuseAccount,
    allAccounts: List<MuseAccount>,
    renderEpoch: Int,
    webViewFactory: (Context, MuseAccount, (Int) -> Unit) -> WebView,
    onBackToAccounts: () -> Unit,
    onSwitchAccount: (MuseAccount) -> Unit,
    onSyncUsage: (WebView) -> Unit,
    onWebAction: (String) -> Unit,
    onSetTitle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var loadProgress by remember(activeAccount.id) { mutableIntStateOf(0) }
    var currentWebView by remember(activeAccount.id) { mutableStateOf<WebView?>(null) }
    var switcherMenuExpanded by remember(activeAccount.id) { mutableStateOf(false) }
    var overflowMenuExpanded by remember(activeAccount.id) { mutableStateOf(false) }
    var showTitleDialog by remember(activeAccount.id) { mutableStateOf(false) }
    var titleInput by remember(activeAccount.id, activeAccount.title) {
        mutableStateOf(activeAccount.title)
    }
    val latestOnBackToAccounts by rememberUpdatedState(onBackToAccounts)
    val latestOnSwitchAccount by rememberUpdatedState(onSwitchAccount)
    val latestOnSyncUsage by rememberUpdatedState(onSyncUsage)
    val latestOnWebAction by rememberUpdatedState(onWebAction)

    // v1.9.204: IME stabil — perbaikan chat lompat-lompat di video Bos
    // (akun skyzthz, v1.9.203). Penyebab: imePadding() v1.9.203 mengikuti
    // inset keyboard yang BERANIMASI — nilainya berubah tiap frame saat
    // keyboard meluncur, jadi tinggi Box WebView berubah berkali-kali,
    // halaman muse.ai reflow + scroll-anchor dihitung ulang tiap kali:
    // chat meloncat dan pesan tampak berulang. Di sini tinggi keyboard
    // hanya di-commit SETELAH stabil: LaunchedEffect restart tiap ada
    // perubahan inset, jadi delay 120ms hanya selesai saat inset tenang
    // (keyboard sudah buka/tutup penuh), lalu satu transisi halus 220ms
    // (animateDpAsState) yang mengecilkan Box SEKALI — WebView resize
    // sekali, scroll web stabil, kolom ketik tetap naik di atas keyboard.
    val density = LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    var settledImeBottomPx by remember { mutableIntStateOf(0) }
    LaunchedEffect(imeBottomPx) {
        delay(120)
        settledImeBottomPx = imeBottomPx
    }
    val settledImeBottomDp = with(density) { settledImeBottomPx.toDp() }
    val animatedImeBottomDp by animateDpAsState(
        targetValue = settledImeBottomDp,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "imeBottom"
    )

    BackHandler {
        val webView = currentWebView
        if (webView != null && webView.canGoBack()) {
            webView.goBack()
        } else {
            latestOnBackToAccounts()
        }
    }

    // v1.9.141: satu-satunya inset sistem di layar akun ada di sini.
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MuseColors.ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header WebView seperti screenshot: home bulat | pill akun |
        // cari, refresh, menu. Tetap di atas, WebView mengisi sisanya.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MuseColors.WebViewHeaderBg)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Tombol home bulat (kembali ke daftar akun).
            Surface(
                onClick = { latestOnBackToAccounts() },
                shape = CircleShape,
                color = MuseColors.WebViewHeaderSurface,
                border = BorderStroke(1.dp, MuseColors.WebViewHeaderBorder),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = "Kembali ke daftar akun",
                        tint = MuseColors.WorkspaceTextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Pill akun: avatar bulat, nama, % kuota biru, chevron.
            // Ketuk untuk pindah akun (dropdown).
            Box {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MuseColors.WebViewHeaderSurface,
                    border = BorderStroke(1.dp, MuseColors.WebViewHeaderBorder),
                    modifier = Modifier.clickable { switcherMenuExpanded = true }
                ) {
                    Row(
                        modifier = Modifier
                            .height(44.dp)
                            .padding(start = 6.dp, end = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AccountAvatar(
                            account = activeAccount,
                            label = activeAccount.label,
                            size = 32.dp,
                            ringColor = activeAccount.accentColor,
                            showRing = false
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = activeAccount.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = MuseColors.WorkspaceTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        activeAccount.usageQuota?.weeklyUsedPercent?.let { pct ->
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MuseColors.QuotaBlue,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Pindah akun",
                            tint = MuseColors.WorkspaceTextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = switcherMenuExpanded,
                    onDismissRequest = { switcherMenuExpanded = false },
                    containerColor = MuseColors.SurfaceElevated
                ) {
                    allAccounts.forEach { account ->
                        val isCurrent = account.id == activeAccount.id
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (isCurrent) "${account.label} (Aktif)" else account.label,
                                    color = if (isCurrent) MuseColors.Yellow else MuseColors.WorkspaceTextPrimary
                                )
                            },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(account.accentColor)
                                )
                            },
                            onClick = {
                                switcherMenuExpanded = false
                                latestOnSwitchAccount(account)
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            IconButton(
                onClick = { latestOnWebAction("hatch-nav-search") },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Cari di muse.ai",
                    tint = MuseColors.QuotaBlue,
                    modifier = Modifier.size(24.dp)
                )
            }

            IconButton(
                onClick = { currentWebView?.reload() },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Muat ulang halaman",
                    tint = MuseColors.WorkspaceTextPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Box {
                IconButton(
                    onClick = { overflowMenuExpanded = true },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Menu akun",
                        tint = MuseColors.WorkspaceTextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                DropdownMenu(
                    expanded = overflowMenuExpanded,
                    onDismissRequest = { overflowMenuExpanded = false },
                    containerColor = MuseColors.SurfaceElevated
                ) {
                    DropdownMenuItem(
                        text = { Text("Sinkronkan kuota", color = MuseColors.WorkspaceTextPrimary) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.QueryStats,
                                contentDescription = null,
                                tint = MuseColors.MintPrimary
                            )
                        },
                        onClick = {
                            overflowMenuExpanded = false
                            currentWebView?.let { latestOnSyncUsage(it) }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Pindah akun cepat", color = MuseColors.WorkspaceTextPrimary) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = MuseColors.Yellow
                            )
                        },
                        onClick = {
                            overflowMenuExpanded = false
                            switcherMenuExpanded = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Chats", color = MuseColors.WorkspaceTextPrimary) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.ChatBubbleOutline,
                                contentDescription = null,
                                tint = MuseColors.WorkspaceTextPrimary
                            )
                        },
                        onClick = {
                            overflowMenuExpanded = false
                            latestOnWebAction("hatch-chat-switcher-trigger")
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Settings", color = MuseColors.WorkspaceTextPrimary) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.MoreHoriz,
                                contentDescription = null,
                                tint = MuseColors.WorkspaceTextPrimary
                            )
                        },
                        onClick = {
                            overflowMenuExpanded = false
                            latestOnWebAction("hatch-dock-more")
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Kasih titel", color = MuseColors.WorkspaceTextPrimary) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.MoreHoriz,
                                contentDescription = null,
                                tint = MuseColors.WorkspaceTextPrimary
                            )
                        },
                        onClick = {
                            overflowMenuExpanded = false
                            showTitleDialog = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Kembali ke daftar akun", color = MuseColors.WorkspaceTextPrimary) },
                        leadingIcon = {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                tint = MuseColors.WorkspaceTextPrimary
                            )
                        },
                        onClick = {
                            overflowMenuExpanded = false
                            latestOnBackToAccounts()
                        }
                    )
                }
            }
        }

        // WebView muse.ai mengisi sisa layar (chat + composer dari web).
        // v1.9.203 pakai imePadding() di Box ini — kolom ketik naik, tapi
        // chat lompat-lompat (video Bos, akun skyzthz). v1.9.204 ganti ke
        // padding bawah dari IME yang sudah stabil + satu animasi halus
        // (lihat blok v1.9.204 di atas): tinggi WebView berubah SEKALI
        // per buka/tutup keyboard, bukan tiap frame animasi keyboard.
        // Header di atas tidak ikut terpengaruh; AndroidView di dalam
        // tidak dibuat ulang saat padding berubah (key hanya akun+epoch).
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(bottom = animatedImeBottomDp)
        ) {
            key(activeAccount.id, renderEpoch) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        webViewFactory(ctx, activeAccount) { newProgress ->
                            loadProgress = newProgress
                        }.apply {
                            if (url.isNullOrBlank() || url == "about:blank") {
                                loadUrl(activeAccount.targetUrl)
                            }
                            currentWebView = this
                        }
                    },
                    update = { webView ->
                        currentWebView = webView
                        webView.resumeTimers()
                        webView.onResume()
                    },
                    onRelease = { webView ->
                        webView.onPause()
                        (webView.parent as? ViewGroup)?.removeView(webView)
                    }
                )
            }

            if (loadProgress in 1..99) {
                LinearProgressIndicator(
                    progress = { loadProgress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .align(Alignment.TopCenter),
                    color = MuseColors.MintPrimary,
                    trackColor = MuseColors.ObsidianBg
                )
            }
        }
    }

    if (showTitleDialog) {
        AlertDialog(
            onDismissRequest = { showTitleDialog = false },
            title = { Text("Kasih titel") },
            text = {
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { if (it.length <= 32) titleInput = it },
                    singleLine = true,
                    label = { Text("Titel ${activeAccount.label}") },
                    placeholder = { Text("Kosongkan untuk menghapus") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onSetTitle(titleInput)
                    showTitleDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showTitleDialog = false }) { Text("Batal") }
            }
        )
    }
}
