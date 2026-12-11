package com.nfd.multi.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.os.Build
import android.widget.Toast
import com.nfd.multi.BridgeQuote
import com.nfd.multi.ProfilePhotoStore
import com.nfd.multi.ProxyManager
import com.nfd.multi.ui.glass.LiquidGlassView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild

// ======================================================================
// LAYAR UTAMA NFD — tata letak persis file desain Baru 6:
// topbar pil kaca, hero, 4 kartu statistik, 5 halaman, dock kaca bawah.
// ======================================================================

enum class NfdTab(val label: String, val icon: ImageVector) {
    AGEN("Agen", Icons.Rounded.Group),
    AKUN("Akun", Icons.Rounded.Person),
    GRUP("Grup", Icons.Rounded.GridView),
    OBROLAN("Obrolan", Icons.Rounded.ChatBubbleOutline),
    AKTIVITAS("Aktivitas", Icons.Rounded.BarChart),
}

enum class NfdAccountFilter(val label: String) {
    SEMUA("Semua"), AKTIF("Aktif"), BATAS("Dekat batas"), ISTIRAHAT("Istirahat"),
}

data class FeedItem(val time: String, val who: String, val text: String)

/** Status akun untuk filter (file desain: aktif / batas / istirahat). */
fun accountStatusOf(a: MuseAccount): String = when {
    a.sessionExpired || a.status == AccountStatus.NEW -> "istirahat"
    (a.usageQuota?.weeklyUsedPercent ?: 0) >= 85 -> "batas"
    else -> "aktif"
}

fun hexColor(hex: String): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(Color(0xFFA87C2A))

/** Semua aksi layar → mesin (MainActivity). */
class NfdActions(
    val onSyncQuotas: () -> Unit,
    val onOpenAccount: (MuseAccount) -> Unit,
    val onAddAccount: (String, String) -> Unit,
    val onRenameAccount: (MuseAccount, String) -> Unit,
    val onDeleteAccount: (MuseAccount) -> Unit,
    val onResetAccount: (MuseAccount) -> Unit,
    val onAgentsChanged: (List<NfdAgent>) -> Unit,
    val onSendGroupMessage: (LocalGroup, String) -> Unit,
    val onRunQa: (LocalGroup, String) -> Unit,
    val onSetQaMode: (LocalGroup, Boolean) -> Unit,
    val onCreateGroup: (String, List<String>) -> Unit,
    val onUpdateGroup: (LocalGroup, String, List<String>) -> Unit = { _, _, _ -> },
    val onDeleteGroup: (LocalGroup) -> Unit = {},
    val onToggleGroupPin: (LocalGroup) -> Unit = {},
    val onSetRelayRounds: (LocalGroup, Int) -> Unit = { _, _ -> },
    val onSetTransportMode: (LocalGroup, String) -> Unit = { _, _ -> },
    val onStartAutoMode: (LocalGroup) -> Unit = {},
    val onStopAutoMode: () -> Unit = {},
    val onEditGroupMessage: (LocalGroup, LocalGroupMessage, String) -> Unit = { _, _, _ -> },
    val onExportBackup: () -> Unit = {},
    val onImportBackup: () -> Unit = {},
    val onOpenGroupChat: (LocalGroup, String?) -> Unit,
    val onChangeAccountPhoto: (MuseAccount) -> Unit = {},
    val onChangeGroupPhoto: (LocalGroup) -> Unit = {},
    val onChangeSenderPhoto: (String) -> Unit = {},
    val onSendAgentMessage: (NfdAgent, String) -> Unit,
    val onRunDiscussion: (String) -> Unit,
    val onClearAgentLog: (NfdAgent) -> Unit,
    val onStopRelay: () -> Unit,
)

@Composable
fun NfdHome(
    accounts: List<MuseAccount>,
    agents: List<NfdAgent>,
    groups: List<LocalGroup>,
    groupMessages: List<LocalGroupMessage>,
    dailyActivity: List<DailyActivityPoint>,
    feedItems: List<FeedItem>,
    selectedTab: NfdTab,
    onTabSelected: (NfdTab) -> Unit,
    syncing: Boolean,
    relayRunningGroupId: String?,
    autoRunningGroupId: String? = null,
    relayStatusText: String,
    telemetry: HomeTelemetry = HomeTelemetry(),
    actions: NfdActions,
) {
    val p = NfdColors
    val hazeState = LocalHazeState.current
    var showGlassLab by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxSize()) {
        // Lapisan sumber blur: latar + konten scroll.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (hazeState != null) Modifier.haze(state = hazeState) else Modifier)
        ) {
            NfdBackground()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                TopBar(
                    selectedTab = selectedTab,
                    onTabSelected = onTabSelected,
                    onSyncQuotas = actions.onSyncQuotas,
                    syncing = syncing,
                )
                // SATU scrollable vertikal per layar (perbaikan crash
                // v0.1.1): halaman mengatur scroll-nya sendiri di dalam
                // Box berbatas ini — TIDAK bersarang di LazyColumn.
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 14.dp, end = 14.dp, top = 6.dp),
                ) {
                    when (selectedTab) {
                            NfdTab.AGEN -> AgenPage(
                                agents = agents,
                                accounts = accounts,
                                onAgentsChanged = actions.onAgentsChanged,
                                onChangeAccountPhoto = actions.onChangeAccountPhoto,
                                onOpenGlassLab = { showGlassLab = true },
                                searchQuery = "",
                            )
                            NfdTab.AKUN -> AkunPage(
                                accounts = accounts,
                                onOpenAccount = actions.onOpenAccount,
                                onSyncQuotas = actions.onSyncQuotas,
                                syncing = syncing,
                                onAddAccount = actions.onAddAccount,
                                onRenameAccount = actions.onRenameAccount,
                                onDeleteAccount = actions.onDeleteAccount,
                                onResetAccount = actions.onResetAccount,
                                onChangeAccountPhoto = actions.onChangeAccountPhoto,
                                onExportBackup = actions.onExportBackup,
                                onImportBackup = actions.onImportBackup,
                                onOpenGlassLab = { showGlassLab = true },
                                searchQuery = "",
                            )
                            NfdTab.GRUP -> GrupPage(
                                groups = groups,
                                groupMessages = groupMessages,
                                agents = agents,
                                accounts = accounts,
                                relayRunningGroupId = relayRunningGroupId,
                                autoRunningGroupId = autoRunningGroupId,
                                relayStatusText = relayStatusText,
                                onSendGroupMessage = actions.onSendGroupMessage,
                                onRunQa = actions.onRunQa,
                                onSetQaMode = actions.onSetQaMode,
                                onCreateGroup = actions.onCreateGroup,
                                onUpdateGroup = actions.onUpdateGroup,
                                onDeleteGroup = actions.onDeleteGroup,
                                onToggleGroupPin = actions.onToggleGroupPin,
                                onSetRelayRounds = actions.onSetRelayRounds,
                                onSetTransportMode = actions.onSetTransportMode,
                                onStartAutoMode = actions.onStartAutoMode,
                                onStopAutoMode = actions.onStopAutoMode,
                                onOpenGroupChat = actions.onOpenGroupChat,
                                onChangeGroupPhoto = actions.onChangeGroupPhoto,
                                onStopRelay = actions.onStopRelay,
                                onOpenGlassLab = { showGlassLab = true },
                                searchQuery = "",
                            )
                            NfdTab.OBROLAN -> ObrolanPage(
                                agents = agents,
                                accounts = accounts,
                                groups = groups,
                                groupMessages = groupMessages,
                                onSendAgentMessage = actions.onSendAgentMessage,
                                onRunDiscussion = actions.onRunDiscussion,
                                onClearAgentLog = actions.onClearAgentLog,
                                onOpenGlassLab = { showGlassLab = true },
                                searchQuery = "",
                            )
                            NfdTab.AKTIVITAS -> AktivitasPage(
                                accounts = accounts,
                                agents = agents,
                                groupMessages = groupMessages,
                                dailyActivity = dailyActivity,
                                feedItems = feedItems,
                                telemetry = telemetry,
                                onOpenGlassLab = { showGlassLab = true },
                                searchQuery = "",
                            )
                        }
                }
            }
        }
        // Dock kaca bawah (file: .dock) — melayang di atas konten.
        // v0.1.4: lencana angka tab DIMUNCULIN LAGI (perintah Bos,
        // membatalkan hapus badge v0.1.3) — tiap tab membawa jumlah
        // (Agen/Akun/Grup) seperti pil tab Muse Multi; angka = isi
        // halaman itu (grup privat tidak dihitung di tab Grup, sama
        // seperti daftar GrupPage).
        Dock(
            selectedTab = selectedTab,
            onTabSelected = onTabSelected,
            tabCounts = mapOf(
                NfdTab.AGEN to agents.size,
                NfdTab.AKUN to accounts.size,
                NfdTab.GRUP to groups.count { it.privateAccountId == null },
            ),
            modifier = Modifier.align(Alignment.BottomCenter),
        )
        if (showGlassLab) {
            GlassLabDialog(onDismiss = { showGlassLab = false })
        }
    }
}

@Composable
private fun TopBar(
    selectedTab: NfdTab,
    onTabSelected: (NfdTab) -> Unit,
    onSyncQuotas: () -> Unit,
    syncing: Boolean,
) {
    val p = NfdColors
    val lab = LocalGlassLab.current
    val wide = LocalConfiguration.current.screenWidthDp > 860
    val hazeState = LocalHazeState.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 10.dp, top = 10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (hazeState != null) {
                        Modifier
                            .clip(CircleShape)
                            .hazeChild(state = hazeState) {
                                blurRadius = lab.blurDpEfektif.dp
                                backgroundColor = p.glass.copy(alpha = lab.glassAlpha)
                                noiseFactor = 0f
                            }
                    } else Modifier.background(p.glass.copy(alpha = lab.glassAlpha), CircleShape)
                )
                .border(1.dp, p.edge, CircleShape)
                // v0.1.7: ikon setingan PINDAH dari kanan atas ke depan
                // judul halaman — padding ujung disamakan kiri/kanan
                // (16dp) supaya pil "Sinkron kuota" rapi dan pas di
                // ujung kanan, tanpa ruang kosong bekas ikon.
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // v0.1.9 (koreksi Bos): tulisan "NFD" di top bar
                // DIKEMBALIKAN — jangan dihapus. Fontnya diganti
                // BOLD (Neue Einstellung Bold, didaftarkan di
                // NfdTheme). "N" warna ink, "FD" warna emas,
                // tanpa italic — warnanya tetap seperti semula.
                Text(
                    text = "N",
                    fontFamily = NeueEinstellung, fontWeight = FontWeight.Bold,
                    fontSize = 17.sp, color = p.ink,
                )
                Text(
                    text = "FD",
                    fontFamily = NeueEinstellung, fontWeight = FontWeight.Bold,
                    fontSize = 17.sp, color = p.gold,
                )
                Spacer(modifier = Modifier.weight(1f))
                if (wide) {
                    NfdTab.entries.forEach { tab ->
                        val on = tab == selectedTab
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .then(if (on) Modifier.background(p.btn) else Modifier)
                                .clickable { onTabSelected(tab) }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = tab.label,
                                fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = if (on) p.btnInk else p.inkSoft,
                                maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
                // v0.1.6: pil "Sinkron kuota" jadi KACA (perintah Bos,
                // screenshot 19471_86_6cvq.jpg) — bukan solid lavender
                // lagi: kaca blur nyata + border tipis, teks tetap
                // terbaca. Tombol solid lain tidak diubah.
                // v0.1.9: ikon pencarian + gerigi DIHAPUS dari top
                // bar halaman utama (perintah Bos, screenshot
                // 19534_7_x6q5.jpg) — keduanya cuma ada di chat
                // saja. Pencarian + gerigi tetap ada di header chat
                // grup/chat per akun.
                NfdButton(
                    text = if (syncing) "Menyinkron…" else "Sinkron kuota",
                    onClick = onSyncQuotas,
                    glass = true,
                    enabled = !syncing,
                )
            }
        }
    }
}

// ======================================================================
// DOCK KACA BAWAH (file desain: .dock) — 5 tab, aktif = pil emas.
// ======================================================================

@Composable
private fun Dock(
    selectedTab: NfdTab,
    onTabSelected: (NfdTab) -> Unit,
    modifier: Modifier = Modifier,
    tabCounts: Map<NfdTab, Int> = emptyMap(),
) {
    // v0.1.10: dock pakai Liquid Glass AGSL (port
    // react-native-liquid-glassmorphism, MIT) di API 33+ — refraksi tepi +
    // rim + specular di atas capture backdrop; sentuh + tilt NYALA
    // (perintah final Bos). API <33 tetap jalur Haze lama di bawah.
    // Haze TIDAK dihapus — tetap dipakai permukaan lain + fallback.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        LiquidGlassDock(
            selectedTab = selectedTab,
            onTabSelected = onTabSelected,
            tabCounts = tabCounts,
            modifier = modifier,
        )
        return
    }
    val p = NfdColors
    val lab = LocalGlassLab.current
    val hazeState = LocalHazeState.current
    // v0.1.3: ikon dock support dynamic + lencana angka v0.1.4
    // dimunculin lagi. v0.1.6: latar pil tab aktif jadi KACA
    // (perintah Bos) — bukan solid lavender lagi: translusen +
    // blur nyata Haze seperti kartu kaca + border tipis. Ikon+label
    // aktif pakai aksen penuh (p.gold) supaya terbaca jelas di atas
    // kaca dan tetap beda dari tab tidak aktif (aksen redup alpha
    // 0.55). Saat saklar Tema Warna Dinamis mati, kembali ke warna
    // Kaca Elegan (aksen emas). Bentuk pil tetap horizontal v0.1.6
    // (padding 14/1dp, ramping dan presisi). Dock sendiri (latar,
    // blur, bentuk) tidak diubah.
    val dynamic = lab.dynamicTheme && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (hazeState != null) {
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .hazeChild(state = hazeState) {
                                // v0.1.7: blur latar BELAKANG DOCK ngikut
                                // slider "Blur latar bawah"
                                // (bottomBlurDp) — bukan "Besar blur".
                                // Digeser langsung kelihatan: isi di
                                // balik dock makin buram/tajam.
                                blurRadius = lab.bottomBlurDpEfektif.dp
                                backgroundColor = p.glass.copy(alpha = lab.glassAlpha)
                                noiseFactor = 0f
                            }
                    } else Modifier.background(p.glass.copy(alpha = lab.glassAlpha), RoundedCornerShape(999.dp))
                )
                .border(1.dp, p.edge, RoundedCornerShape(999.dp))
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NfdTab.entries.forEach { tab ->
                val on = tab == selectedTab
                // v0.1.1: tiap tab weight(1f) — ukuran pil SERAGAM dan
                // tidak meluber (dulu SpaceEvenly tanpa batas, label
                // "Aktivitas" bisa kepotong di HP sempit).
                // v0.1.6: PIL TAB AKTIF HORIZONTAL (koreksi Bos,
                // screenshot 19467_84_n6sr.jpg) — pil di v0.1.4/v0.1.5
                // bentuknya oval TEGAK (terlalu tinggi, kurang lebar).
                // Padding vertikal diperkecil (1dp) dan horizontal
                // diperbesar (14dp): pil melebar mengelilingi ikon+label
                // dengan proporsi horizontal yang pas (~52x33dp),
                // ramping dan presisi, bukan tegak. Warna aksen tetap
                // v0.1.2. wrapContentWidth tetap supaya pil tidak bisa
                // melar selebar slot.
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onTabSelected(tab) }
                        .padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        modifier = Modifier
                            .wrapContentWidth()
                            .clip(RoundedCornerShape(999.dp))
                            .then(
                                if (on) {
                                    if (hazeState != null) {
                                        Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .hazeChild(state = hazeState) {
                                                blurRadius = lab.blurDpEfektif.dp
                                                backgroundColor = p.glass.copy(alpha = lab.glassAlpha)
                                                noiseFactor = 0f
                                            }
                                            .border(1.dp, p.edge, RoundedCornerShape(999.dp))
                                    } else {
                                        Modifier
                                            .background(p.glass.copy(alpha = lab.glassAlpha), RoundedCornerShape(999.dp))
                                            .border(1.dp, p.edge, RoundedCornerShape(999.dp))
                                    }
                                } else Modifier
                            )
                            .padding(horizontal = 14.dp, vertical = 1.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (on) {
                                p.gold
                            } else {
                                if (dynamic) p.gold.copy(alpha = 0.55f) else p.inkSoft
                            },
                            modifier = Modifier.size(26.dp),
                        )
                        // v0.1.6: angka badge di tab aktif pakai p.gold2
                        // (aksen dinamis) supaya terbaca di atas pil kaca.
                        val count = tabCounts[tab]
                        if (count != null) {
                            Text(
                                text = if (count > 99) "99+" else "$count",
                                fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp,
                                color = p.gold2,
                                maxLines = 1, softWrap = false,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 9.dp, y = (-3).dp),
                            )
                        }
                    }
                    // v0.1.8: label teks dock DIHAPUS (perintah Bos,
                    // screenshot 19519_97_gs4s.jpg) — dock hanya ikon
                    // saja, ikon dibesarkan 18dp -> 26dp. Badge angka
                    // tetap tampil.
                    }
                }
            }
        }
    }
}

// v0.1.10: DOCK LIQUID GLASS AGSL (API 33+) — latar dock bukan lagi
// Haze, melainkan LiquidGlassView (port RN liquid-glassmorphism, MIT):
// capture backdrop sekali per frame (SharedBackdrop + hash gating) lalu
// shader AGSL membiaskan tepi pil. Ikon dock dirender sebagai anak
// ComposeView di DALAM glass view supaya sentuhan sampai ke
// dispatchTouchEvent-nya (bloom + magnifier) dan konten tetap tajam di
// atas kaca. Pil tab aktif di sini latar polos translusen (bukan
// hazeChild — di dalam glass view tidak ada sumber Haze).
// Pemetaan GlassLab -> shader: "Blur latar bawah" dipetakan 0..40dp ke
// blur ringan 3..12dp (shader ini dirancang untuk blur ringan; blur
// berat menghancurkan detail yang dibutuhkan lensa), tint = warna kaca
// palet dengan alpha slider "Opasitas kaca", dim = 0 (dock tidak pernah
// pakai scrim — scrim 100% membunuh refraksi).
@Composable
private fun LiquidGlassDock(
    selectedTab: NfdTab,
    onTabSelected: (NfdTab) -> Unit,
    modifier: Modifier = Modifier,
    tabCounts: Map<NfdTab, Int> = emptyMap(),
) {
    val p = NfdColors
    val lab = LocalGlassLab.current
    // State yang dibaca komposisi dalam ComposeView (anak LiquidGlassView);
    // di-update dari blok update AndroidView supaya ikon/badge/palet ikut
    // berubah tanpa membuat ulang glass view.
    val tabState = remember { mutableStateOf(selectedTab) }
    val countsState = remember { mutableStateOf(tabCounts) }
    val paletteState = remember { mutableStateOf(p) }
    val dynamicState = remember { mutableStateOf(lab.dynamicTheme && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) }
    val glassAlphaState = remember { mutableStateOf(lab.glassAlpha) }
    val selectState = rememberUpdatedState(onTabSelected)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            factory = { ctx ->
                LiquidGlassView(ctx).apply {
                    setCornerRadiusDp(999) // pil; di-clamp ke setengah sisi terpendek
                    setVariantClear(false)
                    setIntensityValue(60)
                    setRefractionValue(true)
                    setThicknessValue(1f)
                    setEdgeReflectionStrengthValue(0.5f)
                    // Bos (final, "Hidup in"): sentuh + tilt NYALA seperti repo asal.
                    setInteractiveValue(true)
                    setTiltValue(true)
                    setDimValue(0f)
                    setBlurRadiusDpValue(3f + (lab.bottomBlurDpEfektif / 40f) * 9f)
                    setTint(p.glass.copy(alpha = lab.glassAlpha).toArgb())
                    addView(ComposeView(ctx).apply {
                        setContent {
                            DockTabsRow(
                                selectedTab = tabState.value,
                                onTabSelected = { selectState.value(it) },
                                tabCounts = countsState.value,
                                palette = paletteState.value,
                                dynamic = dynamicState.value,
                                glassAlpha = glassAlphaState.value,
                            )
                        }
                    })
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(999.dp))
                .border(1.dp, p.edge, RoundedCornerShape(999.dp)),
            update = { view ->
                tabState.value = selectedTab
                countsState.value = tabCounts
                paletteState.value = p
                dynamicState.value = lab.dynamicTheme && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                glassAlphaState.value = lab.glassAlpha
                view.setBlurRadiusDpValue(3f + (lab.bottomBlurDpEfektif / 40f) * 9f)
                view.setTint(p.glass.copy(alpha = lab.glassAlpha).toArgb())
            },
        )
    }
}

// Isi dock (ikon + badge tiap tab) — dipakai di dalam ComposeView anak
// LiquidGlassView (v0.1.10) maupun bisa dipakai ulang di tempat lain.
// Sama persis dengan isi Dock() Haze, kecuali pil tab aktif berlatar
// polos translusen (bukan hazeChild).
@Composable
private fun DockTabsRow(
    selectedTab: NfdTab,
    onTabSelected: (NfdTab) -> Unit,
    tabCounts: Map<NfdTab, Int>,
    palette: NfdPalette,
    dynamic: Boolean,
    glassAlpha: Float,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NfdTab.entries.forEach { tab ->
            val on = tab == selectedTab
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onTabSelected(tab) }
                    .padding(vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .wrapContentWidth()
                        .clip(RoundedCornerShape(999.dp))
                        .then(
                            if (on) {
                                Modifier
                                    .background(palette.glass.copy(alpha = glassAlpha), RoundedCornerShape(999.dp))
                                    .border(1.dp, palette.edge, RoundedCornerShape(999.dp))
                            } else Modifier
                        )
                        .padding(horizontal = 14.dp, vertical = 1.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (on) {
                                palette.gold
                            } else {
                                if (dynamic) palette.gold.copy(alpha = 0.55f) else palette.inkSoft
                            },
                            modifier = Modifier.size(26.dp),
                        )
                        val count = tabCounts[tab]
                        if (count != null) {
                            Text(
                                text = if (count > 99) "99+" else "$count",
                                fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp,
                                color = palette.gold2,
                                maxLines = 1, softWrap = false,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 9.dp, y = (-3).dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AgenPage(
    agents: List<NfdAgent>,
    accounts: List<MuseAccount>,
    onAgentsChanged: (List<NfdAgent>) -> Unit,
    onChangeAccountPhoto: (MuseAccount) -> Unit = {},
    onOpenGlassLab: () -> Unit = {},
    searchQuery: String = "",
) {
    val p = NfdColors
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("") }
    var pickedColor by remember { mutableStateOf(AGENT_COLORS[0]) }
    var pickedAccount by remember { mutableStateOf(accounts.firstOrNull()?.label ?: "") }
    var deleteTarget by remember { mutableStateOf<NfdAgent?>(null) }
    // v0.1.8: pencarian top bar — filter kartu agen by nama/peran.
    val shownAgents = agents.filter {
        searchQuery.isBlank() ||
            it.name.contains(searchQuery, ignoreCase = true) ||
            it.role.contains(searchQuery, ignoreCase = true)
    }
    // Menu long-press kartu agen: Edit, Hapus, Tambah (satu-satunya
    // penempatan menu opsi — bukan tombol titik tiga di header).
    var menuAgent by remember { mutableStateOf<NfdAgent?>(null) }
    var editTarget by remember { mutableStateOf<NfdAgent?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SectionHead(
            title = { SerifTitle("Agen ", "pilihanmu") },
            onOpenGlassLab = onOpenGlassLab,
        )
        // Kartu agen, 2 kolom.
        shownAgents.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { agent ->
                    AgentCard(
                        agent = agent,
                        mappedAccount = accounts.firstOrNull { it.label == agent.accountLabel },
                        onToggle = {
                            onAgentsChanged(agents.map { if (it.id == agent.id) it.copy(on = !it.on) else it })
                        },
                        onLongPress = { menuAgent = agent },
                        onAvatarClick = {
                            accounts.firstOrNull { it.label == agent.accountLabel }?.let { onChangeAccountPhoto(it) }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (row.size < 2) Spacer(modifier = Modifier.weight(1f))
            }
        }
        // Form tambah agen (file: .addpanel).
        GlassCard(shape = RoundedCornerShape(26.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                SerifTitle("Agen ", "baru")
                Spacer(modifier = Modifier.height(10.dp))
                Text("Nama agen", fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = p.inkSoft, letterSpacing = 0.5.sp)
                Spacer(modifier = Modifier.height(5.dp))
                NfdField(value = name, onValueChange = { if (it.length <= 24) name = it }, placeholder = "mis. Sinta")
                Spacer(modifier = Modifier.height(9.dp))
                Text("Peran", fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = p.inkSoft, letterSpacing = 0.5.sp)
                Spacer(modifier = Modifier.height(5.dp))
                NfdField(value = role, onValueChange = { if (it.length <= 32) role = it }, placeholder = "mis. Penulis rilis")
                Spacer(modifier = Modifier.height(9.dp))
                Text("Petakan ke akun", fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = p.inkSoft, letterSpacing = 0.5.sp)
                Spacer(modifier = Modifier.height(5.dp))
                AccountDropdown(
                    accounts = accounts,
                    selectedLabel = pickedAccount,
                    onSelected = { pickedAccount = it },
                )
                Spacer(modifier = Modifier.height(9.dp))
                Text("Warna avatar", fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = p.inkSoft, letterSpacing = 0.5.sp)
                Spacer(modifier = Modifier.height(5.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AGENT_COLORS.forEach { hex ->
                        val on = hex == pickedColor
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(hexColor(hex))
                                .border(
                                    width = if (on) 2.dp else 0.dp,
                                    color = if (on) p.ink else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable { pickedColor = hex },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NfdButton(
                        text = if (editTarget != null) "Simpan perubahan" else "Tambah agen",
                        solid = true,
                        onClick = {
                            if (name.isBlank() || role.isBlank()) return@NfdButton
                            val target = editTarget
                            val updated = if (target != null) {
                                agents.map {
                                    if (it.id == target.id) it.copy(
                                        name = name.trim(), role = role.trim(),
                                        accountLabel = pickedAccount, colorHex = pickedColor,
                                    ) else it
                                }
                            } else {
                                agents + NfdAgent(
                                    id = AgentStore.newId(),
                                    name = name.trim(), role = role.trim(),
                                    accountLabel = pickedAccount,
                                    colorHex = pickedColor, on = true,
                                )
                            }
                            onAgentsChanged(updated)
                            name = ""; role = ""; editTarget = null
                        },
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Agen baru langsung menyala dan muncul di Obrolan.",
                        fontFamily = NeueEinstellung, fontSize = 13.sp, color = p.inkSoft,
                    )
                }
            }
        }
        // Ruang di bawah dock kaca melayang (v0.1.3: 150dp — dock ~76dp + gesture bar + jarak aman, supaya item terakhir bisa di-scroll sampai terlihat utuh DI ATAS dock; dock sendiri tidak diubah).
        Spacer(modifier = Modifier.height(150.dp))
    }

    deleteTarget?.let { agent ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Hapus agen ${agent.name}?", fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold) },
            confirmButton = {
                NfdButton(text = "Hapus", solid = true, onClick = {
                    onAgentsChanged(agents.filterNot { it.id == agent.id })
                    deleteTarget = null
                })
            },
            dismissButton = {
                NfdButton(text = "Batal", onClick = { deleteTarget = null })
            },
        )
    }

    menuAgent?.let { agent ->
        AgentMenuDialog(
            agent = agent,
            onDismiss = { menuAgent = null },
            onEdit = {
                name = agent.name; role = agent.role
                pickedColor = agent.colorHex; pickedAccount = agent.accountLabel
                editTarget = agent; menuAgent = null
            },
            onDelete = { deleteTarget = agent; menuAgent = null },
            onAdd = {
                name = ""; role = ""; editTarget = null; menuAgent = null
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AgentCard(
    agent: NfdAgent,
    mappedAccount: MuseAccount?,
    onToggle: () -> Unit,
    onLongPress: () -> Unit,
    onAvatarClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val p = NfdColors
    val color = hexColor(agent.colorHex)
    GlassCard(
        modifier = modifier
            .combinedClickable(onClick = {}, onLongClick = onLongPress),
        shape = RoundedCornerShape(22.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Foto akun peta agen (ketuk = ganti foto akun itu);
                // tanpa foto: inisial di atas warna agen.
                if (mappedAccount != null) {
                    AccountAvatar(
                        account = mappedAccount,
                        label = agent.name,
                        size = 44.dp,
                        ringColor = color,
                        onClick = onAvatarClick,
                        showRing = false,
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = agent.name.take(2).uppercase(),
                            fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp, color = Color.White,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = agent.name,
                        fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp, color = p.ink, lineHeight = 19.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = agent.role,
                        fontFamily = NeueEinstellung, fontStyle = FontStyle.Italic,
                        fontSize = 13.sp, color = p.inkSoft,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.height(9.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Akun ", fontFamily = NeueEinstellung, fontSize = 13.sp, color = p.inkSoft)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(p.glassSoft)
                        .border(1.dp, p.edgeSoft, RoundedCornerShape(999.dp))
                        .padding(horizontal = 9.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = agent.accountLabel.ifBlank { "—" },
                        fontFamily = NeueEinstellung, fontSize = 12.sp, color = p.ink,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.height(9.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (agent.on) "Menyala" else "Mati",
                    fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp, color = if (agent.on) p.ok else p.warn,
                )
                Switch(
                    checked = agent.on,
                    onCheckedChange = { onToggle() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = p.sage,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = p.track,
                        uncheckedBorderColor = p.edgeSoft,
                    ),
                )
            }
        }
    }
}

@Composable
fun AccountDropdown(
    accounts: List<MuseAccount>,
    selectedLabel: String,
    onSelected: (String) -> Unit,
) {
    val p = NfdColors
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(999.dp))
                .background(p.field)
                .border(1.dp, p.edgeSoft, RoundedCornerShape(999.dp))
                .clickable { expanded = true }
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = selectedLabel.ifBlank { "Pilih akun" },
                fontFamily = NeueEinstellung, fontSize = 14.sp,
                color = if (selectedLabel.isBlank()) p.inkSoft else p.ink,
                modifier = Modifier.weight(1f),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text("▾", fontFamily = NeueEinstellung, fontSize = 14.sp, color = p.inkSoft)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = p.glassStrong,
        ) {
            accounts.forEach { account ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "${account.label} (${account.usageQuota?.planName?.ifBlank { "Muse" } ?: "Muse"})",
                            fontFamily = NeueEinstellung, color = p.ink,
                        )
                    },
                    onClick = { onSelected(account.label); expanded = false },
                )
            }
        }
    }
}

// ======================================================================
// HALAMAN AKUN
// ======================================================================

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AkunPage(
    accounts: List<MuseAccount>,
    onOpenAccount: (MuseAccount) -> Unit,
    onSyncQuotas: () -> Unit,
    syncing: Boolean,
    onAddAccount: (String, String) -> Unit,
    onRenameAccount: (MuseAccount, String) -> Unit,
    onDeleteAccount: (MuseAccount) -> Unit,
    onResetAccount: (MuseAccount) -> Unit,
    onChangeAccountPhoto: (MuseAccount) -> Unit = {},
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    onOpenGlassLab: () -> Unit = {},
    searchQuery: String = "",
) {
    val p = NfdColors
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(NfdAccountFilter.SEMUA) }
    var showAdd by remember { mutableStateOf(false) }
    var showProxy by remember { mutableStateOf(false) }
    var menuAccount by remember { mutableStateOf<MuseAccount?>(null) }
    var renameTarget by remember { mutableStateOf<MuseAccount?>(null) }

    val shown = accounts.filter { a ->
        (filter == NfdAccountFilter.SEMUA || accountStatusOf(a) == filter.name.lowercase()) &&
            (query.isBlank() || a.label.contains(query, ignoreCase = true)) &&
            // v0.1.8: pencarian top bar — filter akun by label.
            (searchQuery.isBlank() || a.label.contains(searchQuery, ignoreCase = true))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SectionHead(
            title = { SerifTitle("${accounts.size} ", "akun") },
            onOpenGlassLab = onOpenGlassLab,
        )
        // Toolbar (file: .toolbar).
        GlassCard(shape = RoundedCornerShape(26.dp)) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NfdField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = "Cari akun…",
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(9.dp))
                    NfdButton(
                        text = if (syncing) "Menyinkron…" else "Sinkron sekarang",
                        onClick = onSyncQuotas,
                        enabled = !syncing,
                    )
                }
                Spacer(modifier = Modifier.height(7.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    NfdAccountFilter.entries.forEach { f ->
                        NfdChip(text = f.label, on = f == filter, onClick = { filter = f })
                    }
                    Spacer(modifier = Modifier.width(9.dp))
                    NfdChip(text = "+ Tambah akun", on = false, onClick = { showAdd = true })
                }
                Spacer(modifier = Modifier.height(7.dp))
                // Backup & restore (format sama dengan Muse Multi) + proxy global.
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    NfdChip(text = "Backup", on = false, onClick = onExportBackup)
                    NfdChip(text = "Pulihkan", on = false, onClick = onImportBackup)
                    NfdChip(
                        text = if (ProxyManager.isEnabled(context)) "Proxy: aktif" else "Proxy",
                        on = ProxyManager.isEnabled(context),
                        onClick = { showProxy = true },
                    )
                }
            }
        }
        if (shown.isEmpty()) {
            Text(
                text = "Tidak ada akun yang cocok dengan filter ini.",
                fontFamily = NeueEinstellung, fontSize = 15.sp, color = p.inkSoft,
                modifier = Modifier.padding(4.dp),
            )
        }
        shown.forEach { account ->
            val status = accountStatusOf(account)
            val plan = account.usageQuota?.planName?.takeIf { it.isNotBlank() } ?: "Muse"
            GlassCard(
                modifier = Modifier.combinedClickable(
                    onClick = { onOpenAccount(account) },
                    onLongClick = { menuAccount = account },
                ),
                shape = RoundedCornerShape(22.dp),
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // PP akun (ketuk = ganti foto profil, seperti Muse Multi).
                        AccountAvatar(
                            account = account,
                            label = account.label,
                            size = 40.dp,
                            ringColor = account.accentColor,
                            onClick = { onChangeAccountPhoto(account) },
                            showRing = false,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        StatusDot(status)
                        Spacer(modifier = Modifier.width(9.dp))
                        Text(
                            text = account.label,
                            fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp, color = p.ink,
                            modifier = Modifier.weight(1f),
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Muse $plan",
                            fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp, color = p.gold, letterSpacing = 0.5.sp,
                        )
                        Spacer(modifier = Modifier.width(9.dp))
                        StatusPill(status)
                    }
                    Spacer(modifier = Modifier.height(9.dp))
                    QuotaRow(label = "Weekly", percent = account.usageQuota?.weeklyUsedPercent)
                    Spacer(modifier = Modifier.height(8.dp))
                    QuotaRow(label = "Additional", percent = account.usageQuota?.additionalUsedPercent)
                    if (!account.lastOpenedText.isNullOrBlank() && account.lastOpenedText != "Belum dibuka") {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = account.lastOpenedText,
                            fontFamily = NeueEinstellung, fontSize = 12.sp, color = p.inkSoft,
                        )
                    }
                }
            }
        }
        // Ruang di bawah dock kaca melayang (v0.1.3: 150dp — dock ~76dp + gesture bar + jarak aman, supaya item terakhir bisa di-scroll sampai terlihat utuh DI ATAS dock; dock sendiri tidak diubah).
        Spacer(modifier = Modifier.height(150.dp))
    }

    if (showAdd) {
        AddAccountDialog(
            suggestedLabel = "Muse ${accounts.size + 1}",
            onDismiss = { showAdd = false },
            onCreate = { label, accentId ->
                showAdd = false
                onAddAccount(label, accentId)
            },
        )
    }
    menuAccount?.let { account ->
        AccountMenuDialog(
            account = account,
            onDismiss = { menuAccount = null },
            onRename = { renameTarget = account; menuAccount = null },
            onReset = { onResetAccount(account); menuAccount = null },
            onDelete = { onDeleteAccount(account); menuAccount = null },
            onAdd = { showAdd = true; menuAccount = null },
        )
    }
    renameTarget?.let { account ->
        RenameAccountDialog(
            account = account,
            onDismiss = { renameTarget = null },
            onSave = { newLabel -> onRenameAccount(account, newLabel); renameTarget = null },
        )
    }
    if (showProxy) {
        ProxyDialog(onDismiss = { showProxy = false })
    }
}

/** Dialog proxy global (seperti Muse Multi): host + port, aktif/mati.
 *  Proxy per akun tetap diterapkan saat akun dibuka (ProxyManager),
 *  tapi belum ada UI per akun di v0.1.0. */
@Composable
private fun ProxyDialog(onDismiss: () -> Unit) {
    val p = NfdColors
    val context = LocalContext.current
    var host by remember { mutableStateOf(ProxyManager.savedHost(context)) }
    var port by remember { mutableStateOf(ProxyManager.savedPort(context)) }
    var enabled by remember { mutableStateOf(ProxyManager.isEnabled(context)) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.glassStrong,
        title = {
            Text("Proxy", fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, color = p.ink)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Proxy global untuk semua WebView akun.",
                    fontFamily = NeueEinstellung, fontSize = 14.sp, color = p.inkSoft,
                )
                NfdField(value = host, onValueChange = { host = it }, placeholder = "Host (mis. 127.0.0.1)")
                NfdField(value = port, onValueChange = { port = it.filter { c -> c.isDigit() } }, placeholder = "Port (mis. 8080)")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Aktifkan proxy", fontFamily = NeueEinstellung, fontSize = 15.sp, color = p.ink, modifier = Modifier.weight(1f))
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = p.sage,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = p.track,
                            uncheckedBorderColor = p.edgeSoft,
                        ),
                    )
                }
            }
        },
        confirmButton = {
            NfdButton(text = "Terapkan", solid = true, onClick = {
                if (enabled) {
                    val ok = ProxyManager.apply(context, host.trim(), port.trim())
                    Toast.makeText(
                        context,
                        if (ok) "Proxy diterapkan" else "Proxy gagal — cek host & port",
                        Toast.LENGTH_LONG,
                    ).show()
                    if (ok) onDismiss()
                } else {
                    ProxyManager.clear(context)
                    Toast.makeText(context, "Proxy dimatikan", Toast.LENGTH_SHORT).show()
                    onDismiss()
                }
            })
        },
        dismissButton = {
            NfdButton(text = "Batal", onClick = onDismiss)
        },
    )
}

@Composable
private fun QuotaRow(label: String, percent: Int?) {
    val p = NfdColors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            fontFamily = NeueEinstellung, fontSize = 13.sp, color = p.inkSoft,
            modifier = Modifier.width(70.dp),
        )
        QuotaBar(percent = percent ?: 0, modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = if (percent == null) "—" else "$percent%",
            fontFamily = NeueEinstellung, fontSize = 13.sp, color = p.ink,
            modifier = Modifier.width(38.dp),
            textAlign = TextAlign.End,
        )
    }
}

// ======================================================================
// HALAMAN GRUP
// ======================================================================

@Composable
private fun GrupPage(
    groups: List<LocalGroup>,
    groupMessages: List<LocalGroupMessage>,
    agents: List<NfdAgent>,
    accounts: List<MuseAccount>,
    relayRunningGroupId: String?,
    relayStatusText: String,
    onSendGroupMessage: (LocalGroup, String) -> Unit,
    onRunQa: (LocalGroup, String) -> Unit,
    onSetQaMode: (LocalGroup, Boolean) -> Unit,
    onCreateGroup: (String, List<String>) -> Unit,
    onUpdateGroup: (LocalGroup, String, List<String>) -> Unit,
    onDeleteGroup: (LocalGroup) -> Unit,
    onToggleGroupPin: (LocalGroup) -> Unit = {},
    onSetRelayRounds: (LocalGroup, Int) -> Unit = { _, _ -> },
    onSetTransportMode: (LocalGroup, String) -> Unit = { _, _ -> },
    onStartAutoMode: (LocalGroup) -> Unit = {},
    onStopAutoMode: () -> Unit = {},
    autoRunningGroupId: String? = null,
    onOpenGroupChat: (LocalGroup, String?) -> Unit,
    onChangeGroupPhoto: (LocalGroup) -> Unit = {},
    onStopRelay: () -> Unit,
    onOpenGlassLab: () -> Unit = {},
    searchQuery: String = "",
) {
    val p = NfdColors
    var showCreate by remember { mutableStateOf(false) }
    // Menu long-press kartu grup: Edit, Hapus, Tambah.
    var menuGroup by remember { mutableStateOf<LocalGroup?>(null) }
    var renameTarget by remember { mutableStateOf<LocalGroup?>(null) }
    var deleteTarget by remember { mutableStateOf<LocalGroup?>(null) }
    // v0.1.6: TAB GRUP DIRAPIHKAN ala Muse Multi (screenshot
    // 19472_87_jkda.jpg) — pil filter Chat pribadi/Grup/Semua +
    // jumlah di atas daftar. Default "Grup" = perilaku lama.
    // TIDAK ada tombol "+" (perintah Bos: jangan tiru tombol
    // "+ Bertiga"/"+ Buat Grup"/FAB — buat grup tetap lewat
    // long-press kartu -> Tambah).
    var filter by remember { mutableStateOf("grup") } // pribadi | grup | semua
    val pribadiCount = groups.count { it.privateAccountId != null }
    val grupCount = groups.count { it.privateAccountId == null }
    val visibleGroups = groups.filter {
        val byFilter = when (filter) {
            "pribadi" -> it.privateAccountId != null
            "semua" -> true
            else -> it.privateAccountId == null
        }
        // v0.1.8: pencarian top bar — filter grup by nama.
        byFilter && (searchQuery.isBlank() || it.name.contains(searchQuery, ignoreCase = true))
    }.sortedWith(compareByDescending<LocalGroup> { it.pinned }.thenBy { it.name })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SectionHead(
            title = { SerifTitle("Grup & ", "broadcast") },
            onOpenGlassLab = onOpenGlassLab,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GroupFilterPill(label = "Chat pribadi", count = pribadiCount, on = filter == "pribadi", onClick = { filter = "pribadi" })
            GroupFilterPill(label = "Grup", count = grupCount, on = filter == "grup", onClick = { filter = "grup" })
            GroupFilterPill(label = "Semua", count = groups.size, on = filter == "semua", onClick = { filter = "semua" })
        }
        if (visibleGroups.isEmpty()) {
            Text(
                text = when (filter) {
                    "pribadi" -> "Belum ada chat pribadi."
                    "semua" -> "Belum ada grup atau chat pribadi."
                    else -> "Belum ada grup."
                },
                fontFamily = NeueEinstellung, fontSize = 15.sp, color = p.inkSoft,
                modifier = Modifier.padding(4.dp),
            )
        }
        visibleGroups.forEach { group ->
            GroupCard(
                group = group,
                // v0.1.1: urut kronologis dulu (epochMs) baru ambil
                // pesan terakhir — pratinjau harus pesan terbaru.
                lastMessage = groupMessages.filter { it.groupId == group.id }
                    .maxByOrNull { it.epochMs },
                accounts = accounts,
                relayRunning = relayRunningGroupId == group.id,
                autoRunning = autoRunningGroupId == group.id,
                onOpenGroupChat = onOpenGroupChat,
                onLongPress = { menuGroup = group },
                onChangeGroupPhoto = onChangeGroupPhoto,
                onOpenMenu = { menuGroup = group },
            )
        }
        // Ruang di bawah dock kaca melayang (v0.1.3: 150dp — dock ~76dp + gesture bar + jarak aman, supaya item terakhir bisa di-scroll sampai terlihat utuh DI ATAS dock; dock sendiri tidak diubah).
        Spacer(modifier = Modifier.height(150.dp))
    }

    if (showCreate) {
        CreateGroupDialog(
            accounts = accounts,
            onDismiss = { showCreate = false },
            onCreate = { name, memberIds ->
                showCreate = false
                onCreateGroup(name, memberIds)
            },
        )
    }
    menuGroup?.let { group ->
        GroupMenuDialog(
            group = group,
            onDismiss = { menuGroup = null },
            onEdit = { renameTarget = group; menuGroup = null },
            onDelete = { deleteTarget = group; menuGroup = null },
            onAdd = { showCreate = true; menuGroup = null },
            onTogglePin = { onToggleGroupPin(group); menuGroup = null },
        )
    }
    renameTarget?.let { group ->
        RenameGroupDialog(
            group = group,
            onDismiss = { renameTarget = null },
            onSave = { newName ->
                onUpdateGroup(group, newName, group.memberIds)
                renameTarget = null
            },
        )
    }
    deleteTarget?.let { group ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = p.glassStrong,
            title = { Text("Hapus grup ${group.name}?", fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, color = p.ink) },
            text = { Text("Grup dan riwayat pesannya dihapus dari daftar.", fontFamily = NeueEinstellung, fontSize = 15.sp, color = p.inkSoft) },
            confirmButton = {
                NfdButton(text = "Hapus", solid = true, onClick = {
                    onDeleteGroup(group)
                    deleteTarget = null
                })
            },
            dismissButton = {
                NfdButton(text = "Batal", onClick = { deleteTarget = null })
            },
        )
    }
}

@Composable
private fun GroupCard(
    group: LocalGroup,
    lastMessage: LocalGroupMessage?,
    accounts: List<MuseAccount>,
    relayRunning: Boolean,
    autoRunning: Boolean = false,
    onOpenGroupChat: (LocalGroup, String?) -> Unit,
    onLongPress: () -> Unit = {},
    onChangeGroupPhoto: (LocalGroup) -> Unit = {},
    onOpenMenu: () -> Unit = {},
) {
    // v0.1.6: KARTU GRUP DIRAPIHKAN ala Muse Multi (screenshot
    // 19472_87_jkda.jpg + GroupsPage.kt GroupCard) — kartu ringkas:
    // avatar (foto grup / tumpukan avatar anggota) | nama + pin,
    // "N anggota • HH:mm", pratinjau 1 baris, chip status | pin.
    // Kontrol (Tanya Jawab, Jalur kirim, Putaran relay, Mode
    // Otomatis, broadcast, topik QA) PINDAH ke layar chat grup
    // (NfdGroupChat), seperti GroupChatView Muse Multi — kartu
    // daftar tidak lagi mengembang. Tampilan tetap Kaca Elegan
    // (GlassCard, warna NFD); yang disamakan kerapian + susunan.
    val p = NfdColors
    val context = LocalContext.current
    val memberCount = group.memberIds.size
    val members = remember(group.memberIds, accounts) {
        accounts.filter { it.id in group.memberIds }
    }
    val groupPhotoRevision = ProfilePhotoStore.revision
    val groupPhotoUri = remember(groupPhotoRevision, group.id) {
        ProfilePhotoStore.get(context, "grup-${group.id}")
    }
    // v0.1.1: pesan terakhir + jamnya (pratinjau ala daftar grup
    // Muse Multi: "N anggota • HH:mm" + "Nama: isi").
    val lastTime = remember(lastMessage?.epochMs) {
        if (lastMessage == null || lastMessage.epochMs <= 0L) "" else
            SimpleDateFormat("HH:mm", Locale("id", "ID")).format(Date(lastMessage.epochMs))
    }

    GlassCard(
        // Ketuk kartu = buka chat di posisi pesan terakhir.
        modifier = Modifier.combinedClickable(
            onClick = { onOpenGroupChat(group, lastMessage?.id) },
            onLongClick = onLongPress,
        ),
        shape = RoundedCornerShape(20.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Foto grup (ketuk = ganti foto grup, seperti Muse Multi);
            // belum ada foto = tumpukan avatar anggota.
            if (groupPhotoUri != null) {
                AccountAvatar(
                    account = null,
                    label = group.name,
                    size = 48.dp,
                    ringColor = p.gold2,
                    photoKey = "grup-${group.id}",
                    onClick = { onChangeGroupPhoto(group) },
                    showRing = false,
                )
            } else {
                Box(modifier = Modifier.clickable { onChangeGroupPhoto(group) }) {
                    MemberAvatarStack(members = members)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (group.pinned) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Disematkan",
                            tint = p.gold,
                            modifier = Modifier
                                .size(14.dp)
                                .padding(end = 2.dp),
                        )
                    }
                    Text(
                        text = group.name,
                        fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp, color = p.ink,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    text = if (lastTime.isNotEmpty()) "$memberCount anggota • $lastTime"
                    else "$memberCount anggota",
                    fontFamily = NeueEinstellung, fontSize = 13.sp, color = p.inkSoft,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = lastMessage?.let { "${it.senderLabel}: ${BridgeQuote.displayText(it.text)}" }
                        ?: "Belum ada pesan",
                    fontFamily = NeueEinstellung, fontSize = 13.sp, color = p.ink,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(p.glassSoft)
                        .border(1.dp, p.edgeSoft, RoundedCornerShape(999.dp))
                        .padding(horizontal = 11.dp, vertical = 4.dp),
                ) {
                    Text(
                        // Chip status ala daftar grup Muse Multi.
                        text = when {
                            relayRunning -> "Rotasi jalan"
                            autoRunning -> "Otomatis jalan"
                            group.transportMode == "bridge" -> "Bridge aktif"
                            group.transportMode == "realtime" -> "SKY aktif"
                            group.qaMode -> "Tanya Jawab"
                            group.relayEnabled -> "Rotasi siap"
                            else -> "Grup lokal"
                        },
                        fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp, color = p.ok,
                    )
                }
            }
            // Menu titik tiga ala Muse Multi — buka menu kartu yang
            // sama dengan long-press (Sematkan/Edit/Hapus/Tambah).
            // Ikon pin kecil di depan nama tetap penanda grup tersemat.
            IconButton(
                onClick = onOpenMenu,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Opsi grup",
                    tint = p.inkSoft,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/** Tumpukan avatar anggota ala Muse Multi: maks 5 avatar tumpang
 *  tindih + "+N" bila lebih. */
@Composable
private fun MemberAvatarStack(members: List<MuseAccount>) {
    val p = NfdColors
    val size = 32.dp
    val step = 22.dp // jarak antar pusat avatar (tumpang tindih 10dp)
    val shown = members.take(5)
    val extra = members.size - shown.size
    Box(
        modifier = Modifier
            .width(size + step * (shown.size - 1).coerceAtLeast(0) + if (extra > 0) step else 0.dp)
            .height(size),
    ) {
        shown.forEachIndexed { i, member ->
            AccountAvatar(
                account = member,
                label = member.label,
                size = size,
                ringColor = p.gold2,
                showRing = false,
                modifier = Modifier.offset(x = step * i),
            )
        }
        if (extra > 0) {
            Box(
                modifier = Modifier
                    .offset(x = step * shown.size)
                    .size(size)
                    .clip(CircleShape)
                    .background(p.glassStrong)
                    .border(1.dp, p.edge, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "+$extra",
                    fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp, color = p.ink,
                )
            }
        }
    }
}

/** Pil filter daftar grup ala Muse Multi (label + jumlah). */
@Composable
private fun GroupFilterPill(
    label: String,
    count: Int,
    on: Boolean,
    onClick: () -> Unit,
) {
    val p = NfdColors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .then(
                if (on) Modifier.background(p.btn)
                else Modifier
                    .background(p.glassSoft, RoundedCornerShape(999.dp))
                    .border(1.dp, p.edgeSoft, RoundedCornerShape(999.dp))
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = label,
                fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp, color = if (on) p.btnInk else p.ink,
                maxLines = 1, softWrap = false,
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (on) p.btnInk.copy(alpha = 0.25f) else p.glassStrong,
                        RoundedCornerShape(999.dp),
                    )
                    .padding(horizontal = 6.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "$count",
                    fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp, color = if (on) p.btnInk else p.inkSoft,
                )
            }
        }
    }
}
