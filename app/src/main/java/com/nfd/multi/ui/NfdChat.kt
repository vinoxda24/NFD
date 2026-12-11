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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.Toast
import java.util.Calendar

// ======================================================================
// HALAMAN OBROLAN — file desain Baru 6 (.chat-shell).
// Pesan dikirim lewat chat pribadi agen (relay satu anggota, nyata).
// ======================================================================

@Composable
fun ObrolanPage(
    agents: List<NfdAgent>,
    accounts: List<MuseAccount>,
    groups: List<LocalGroup>,
    groupMessages: List<LocalGroupMessage>,
    onSendAgentMessage: (NfdAgent, String) -> Unit,
    onRunDiscussion: (String) -> Unit,
    onClearAgentLog: (NfdAgent) -> Unit,
) {
    val p = NfdColors
    var activePeer by remember { mutableStateOf(0) }
    var input by remember { mutableStateOf("") }
    val notices = remember { mutableStateListOf<String>() }
    val activeAgent = agents.getOrNull(activePeer.coerceIn(0, (agents.size - 1).coerceAtLeast(0)))
    val activeAccount = activeAgent?.let { agent ->
        accounts.firstOrNull { it.label == agent.accountLabel }
    }
    val privateGroup = activeAccount?.let { acc ->
        groups.firstOrNull { it.privateAccountId == acc.id }
    }
    val logMessages = privateGroup?.let { g ->
        groupMessages.filter { it.groupId == g.id }
    } ?: emptyList()

    Column(
        // Ruang di bawah dock kaca melayang (setinggi dock + jarak
        // aman): composer di dasar kartu tidak boleh ketutup dock.
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionHead(
            title = { SerifTitle("Obrolan ", "agen") },
            subtitle = "Pilih agen, sebut dengan @, atau mulai diskusi antar agen soal topikmu.",
        )
        GlassCard(shape = RoundedCornerShape(26.dp)) {
            Column {
                // Daftar agen (horizontal di HP — file: .chat-side mobile).
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    agents.forEachIndexed { index, agent ->
                        val on = index == activePeer
                        val color = hexColor(agent.colorHex)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .then(
                                    if (on) Modifier.background(p.glassStrong)
                                    else Modifier
                                )
                                .clickable { activePeer = index }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = agent.name.take(2).uppercase(),
                                    fontFamily = NeueEinstellung, fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp, color = Color.White,
                                )
                            }
                            if (on) {
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = agent.name,
                                        fontFamily = NeueEinstellung, fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp, color = p.ink,
                                    )
                                    Text(
                                        text = agent.role,
                                        fontFamily = NeueEinstellung, fontSize = 12.sp, color = p.inkSoft,
                                    )
                                }
                            }
                        }
                    }
                }
                // Peralatan.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NfdButton(
                        text = "Diskusi antar agen",
                        solid = true,
                        onClick = {
                            val topic = input.ifBlank { "urutan rilis dan uji isolasi berikutnya" }
                            onRunDiscussion(topic)
                            notices.add("Diskusi dimulai — balasan agen muncul di halaman Grup.")
                            input = ""
                        },
                    )
                    NfdButton(
                        text = "Bersihkan log",
                        onClick = {
                            activeAgent?.let { onClearAgentLog(it) }
                            notices.clear()
                        },
                    )
                }
                // Sebutan @agen.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    agents.filter { it.on }.forEach { agent ->
                        NfdChip(
                            text = "@${agent.name}",
                            on = false,
                            onClick = {
                                activePeer = agents.indexOf(agent)
                                input = "@${agent.name} "
                            },
                        )
                    }
                }
                // Log obrolan — SATU scrollable vertikal layar ini
                // (perbaikan crash v0.1.1): LazyColumn berbatas
                // weight(1f), BUKAN Column verticalScroll bersarang
                // di dalam LazyColumn luar (itu yang meledak dengan
                // "infinity maximum height constraints").
                val logListState = rememberLazyListState()
                val logCount = if (activeAgent == null) 1 else
                    1 + notices.size + logMessages.size + if (!activeAgent.on) 1 else 0
                LaunchedEffect(logMessages.size, notices.size, activeAgent?.id, activeAgent?.on) {
                    if (logCount > 0) logListState.scrollToItem(logCount - 1)
                }
                LazyColumn(
                    state = logListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp),
                    contentPadding = PaddingValues(bottom = 8.dp),
                ) {
                    if (activeAgent == null) {
                        item {
                            MessageBubble(from = null, text = "Belum ada agen. Tambah agen dulu di halaman Agen.", me = false, sys = true)
                        }
                    } else {
                        item {
                            MessageBubble(
                                from = null,
                                text = "Ruang obrolan agen. Pesanmu dijawab ${activeAgent.name} lewat sesi akun ${activeAgent.accountLabel}.",
                                me = false, sys = true,
                            )
                        }
                        items(notices) { notice ->
                            MessageBubble(from = null, text = notice, me = false, sys = true)
                        }
                        items(logMessages, key = { it.id }) { msg ->
                            val me = msg.senderId == "user"
                            val sys = msg.senderId == "system"
                            Box(modifier = Modifier.fillMaxWidth()) {
                                MessageBubble(
                                    from = if (sys) null else msg.senderLabel,
                                    text = msg.text,
                                    me = me,
                                    sys = sys,
                                    fromColor = agents.firstOrNull {
                                        accounts.any { a -> a.label == msg.senderLabel && a.label == it.accountLabel }
                                    }?.let { hexColor(it.colorHex) },
                                    modifier = Modifier.align(if (me) Alignment.CenterEnd else Alignment.CenterStart),
                                )
                            }
                        }
                        if (!activeAgent.on) {
                            item {
                                MessageBubble(
                                    from = null,
                                    text = "${activeAgent.name} sedang mati — nyalakan dulu di halaman Agen.",
                                    me = false, sys = true,
                                )
                            }
                        }
                    }
                }
                // Composer.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    NfdField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = "Tulis pesan untuk ${activeAgent?.name ?: "agen"}…",
                        modifier = Modifier.weight(1f),
                    )
                    NfdButton(
                        text = "Kirim",
                        solid = true,
                        onClick = {
                            val text = input.trim()
                            if (text.isBlank() || activeAgent == null) return@NfdButton
                            val mention = Regex("^@(\\S+)\\s*").find(text)
                            val target = mention?.let { m ->
                                agents.firstOrNull { it.name.equals(m.groupValues[1], ignoreCase = true) }
                            } ?: activeAgent
                            val clean = mention?.let { text.removePrefix(it.value) }?.ifBlank { text } ?: text
                            onSendAgentMessage(target, clean)
                            input = ""
                        },
                    )
                }
            }
        }
    }
}

// ======================================================================
// HALAMAN AKTIVITAS — grafik 7 hari + umpan kejadian.
// ======================================================================

@Composable
fun AktivitasPage(
    accounts: List<MuseAccount>,
    agents: List<NfdAgent>,
    groupMessages: List<LocalGroupMessage>,
    dailyActivity: List<DailyActivityPoint>,
    feedItems: List<FeedItem>,
    telemetry: HomeTelemetry? = null,
) {
    val p = NfdColors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Kartu statistik TETAP ADA di halaman Aktivitas (koreksi Bos):
        // 4 kartu di atas, lalu grafik 7 hari, lalu umpan kejadian.
        StatsRow(accounts = accounts, agents = agents, groupMessages = groupMessages)
        SectionHead(
            title = { SerifTitle("Aktivitas ", "tujuh hari") },
            subtitle = "Arus pesan dan kejadian penting dari semua akun dan agen.",
        )
        // Grafik (file: .chart-card).
        GlassCard(shape = RoundedCornerShape(26.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
                    .height(150.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                val max = dailyActivity.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
                dailyActivity.forEach { point ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        Text(
                            text = "${point.count}",
                            fontFamily = NeueEinstellung, fontSize = 12.sp, color = p.ink,
                        )
                        Spacer(modifier = Modifier.height(7.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .height((point.count.toFloat() / max * 92).dp.coerceAtLeast(4.dp))
                                .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 5.dp, bottomEnd = 5.dp))
                                .background(
                                    Brush.verticalGradient(listOf(p.gold2, p.gold))
                                ),
                        )
                        Spacer(modifier = Modifier.height(7.dp))
                        Text(
                            text = point.dayLabel,
                            fontFamily = NeueEinstellung, fontWeight = FontWeight.Medium,
                            fontSize = 12.sp, color = p.inkSoft,
                        )
                    }
                }
            }
        }
        // Kartu Sesi (telemetri lokal — WebView hangat, cookie, RAM).
        telemetry?.let { t ->
            GlassCard(shape = RoundedCornerShape(26.dp)) {
                Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp)) {
                    Text(
                        text = "Sesi",
                        fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp, color = p.ink,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SessionRow(label = "WebView hangat", value = "${t.warmWebViewCount}")
                    SessionRow(label = "Profil ber-cookie", value = "${t.cookieProfileCount}")
                    SessionRow(label = "Versi WebView", value = t.webViewVersion)
                    SessionRow(label = "RAM app", value = "${t.appHeapUsedMb} / ${t.appHeapMaxMb} MB")
                    SessionRow(label = "RAM perangkat", value = "${t.deviceRamPercent}% terpakai")
                    SessionRow(
                        label = "muse.ai",
                        value = when (t.museOnline) { true -> "online"; false -> "offline"; null -> "—" },
                    )
                }
            }
        }
        // Umpan (file: .feed-card).
        GlassCard(shape = RoundedCornerShape(26.dp)) {
            Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)) {
                if (feedItems.isEmpty()) {
                    Text(
                        text = "Belum ada kejadian.",
                        fontFamily = NeueEinstellung, fontSize = 15.sp, color = p.inkSoft,
                        modifier = Modifier.padding(vertical = 13.dp),
                    )
                }
                feedItems.forEachIndexed { index, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 13.dp),
                    ) {
                        Text(
                            text = item.time,
                            fontFamily = NeueEinstellung, fontSize = 12.sp, color = p.gold,
                            modifier = Modifier.width(44.dp),
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
                            Row {
                                Text(
                                    text = item.who,
                                    fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp, color = p.ink,
                                )
                                Text(
                                    text = " ${item.text}",
                                    fontFamily = NeueEinstellung, fontSize = 15.sp, color = p.ink,
                                    lineHeight = 22.sp,
                                )
                            }
                        }
                    }
                    if (index < feedItems.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(p.edgeSoft),
                        )
                    }
                }
            }
        }
        // Ruang di bawah dock kaca melayang.
        Spacer(modifier = Modifier.height(110.dp))
    }
}

// ======================================================================
// LAYAR CHAT GRUP (penuh) — dibuka dari kartu grup.
// ======================================================================

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NfdGroupChat(
    group: LocalGroup,
    messages: List<LocalGroupMessage>,
    accounts: List<MuseAccount>,
    agents: List<NfdAgent>,
    relayRunning: Boolean,
    relayStatusText: String,
    onBack: () -> Unit,
    onSend: (String) -> Unit,
    onToggleQa: (Boolean) -> Unit,
    onChangeGroupPhoto: (LocalGroup) -> Unit = {},
    onChangeSenderPhoto: (String) -> Unit = {},
    onEditMessage: (LocalGroupMessage, String) -> Unit = { _, _ -> },
    onStopRelay: () -> Unit,
) {
    val p = NfdColors
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()
    var input by remember { mutableStateOf("") }
    // Menu long-press gelembung: Salin (+ Edit untuk pesan sendiri).
    var msgMenu by remember { mutableStateOf<LocalGroupMessage?>(null) }
    var editMsg by remember { mutableStateOf<LocalGroupMessage?>(null) }
    var editText by remember { mutableStateOf("") }
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.scrollToItem(messages.lastIndex)
    }
    Box(modifier = Modifier.fillMaxSize()) {
        NfdBackground()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
        // Header kaca.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(p.glassStrong)
                    .border(1.dp, p.edge, CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    tint = p.ink,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            // PP grup (ketuk = ganti foto grup, seperti Muse Multi v1.9.186).
            AccountAvatar(
                account = null,
                label = group.name,
                size = 44.dp,
                ringColor = p.gold2,
                photoKey = "grup-${group.id}",
                onClick = { onChangeGroupPhoto(group) },
                showRing = false,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.name,
                    fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold,
                    fontSize = 22.sp, color = p.ink,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${group.memberIds.size} anggota · ${if (group.qaMode) "Mode Tanya Jawab aktif" else "Mode Tanya Jawab mati"}",
                    fontFamily = NeueEinstellung, fontSize = 13.sp, color = p.inkSoft,
                )
            }
            Text("Tanya Jawab", fontFamily = NeueEinstellung, fontSize = 13.sp, color = p.inkSoft)
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = group.qaMode,
                onCheckedChange = onToggleQa,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = p.sage,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = p.track,
                    uncheckedBorderColor = p.edgeSoft,
                ),
            )
        }
        if (relayRunning) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = relayStatusText.ifBlank { "Rotasi berjalan…" },
                    fontFamily = NeueEinstellung, fontSize = 13.sp, color = p.inkSoft,
                    modifier = Modifier.weight(1f),
                )
                NfdButton(text = "Berhenti", onClick = onStopRelay)
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            items(messages, key = { it.id }) { msg ->
                val me = msg.senderId == "user"
                val sys = msg.senderId == "system"
                val senderColor = agents.firstOrNull {
                    accounts.any { a -> a.label == msg.senderLabel && a.label == it.accountLabel }
                }?.let { hexColor(it.colorHex) }
                if (sys || me) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        MessageBubble(
                            from = if (sys) null else msg.senderLabel,
                            text = msg.text,
                            me = me,
                            sys = sys,
                            fromColor = senderColor,
                            modifier = Modifier
                                .align(if (me) Alignment.CenterEnd else Alignment.CenterStart)
                                .combinedClickable(onClick = {}, onLongClick = { msgMenu = msg }),
                        )
                    }
                } else {
                    // PP pengirim (ketuk = ganti foto anggota itu).
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                        AccountAvatar(
                            account = accounts.firstOrNull { it.label == msg.senderLabel },
                            label = msg.senderLabel,
                            size = 32.dp,
                            ringColor = senderColor ?: p.gold2,
                            onClick = { onChangeSenderPhoto(msg.senderLabel) },
                            showRing = false,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        MessageBubble(
                            from = msg.senderLabel,
                            text = msg.text,
                            me = false,
                            sys = false,
                            fromColor = senderColor,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .combinedClickable(onClick = {}, onLongClick = { msgMenu = msg }),
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            NfdField(
                value = input,
                onValueChange = { input = it },
                placeholder = "Tulis pesan ke ${group.name}…",
                modifier = Modifier.weight(1f),
            )
            NfdButton(text = "Kirim", solid = true, onClick = {
                if (input.isBlank()) return@NfdButton
                onSend(input)
                input = ""
            })
        }
        }
        // Menu long-press gelembung: Salin (+ Edit untuk pesan sendiri).
        msgMenu?.let { msg ->
            AlertDialog(
                onDismissRequest = { msgMenu = null },
                containerColor = p.glassStrong,
                title = {
                    Text("Pesan", fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, color = p.ink)
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Salin",
                            fontFamily = NeueEinstellung, fontSize = 16.sp, color = p.ink,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    clipboard.setText(AnnotatedString(msg.text))
                                    Toast.makeText(context, "Tersalin", Toast.LENGTH_SHORT).show()
                                    msgMenu = null
                                }
                                .padding(vertical = 10.dp),
                        )
                        if (msg.senderId == "user") {
                            Text(
                                text = "Edit pesan",
                                fontFamily = NeueEinstellung, fontSize = 16.sp, color = p.ink,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        editText = msg.text
                                        editMsg = msg
                                        msgMenu = null
                                    }
                                    .padding(vertical = 10.dp),
                            )
                        }
                    }
                },
                confirmButton = {
                    NfdButton(text = "Tutup", onClick = { msgMenu = null })
                },
            )
        }
        editMsg?.let { msg ->
            AlertDialog(
                onDismissRequest = { editMsg = null },
                containerColor = p.glassStrong,
                title = {
                    Text("Edit pesan", fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, color = p.ink)
                },
                text = {
                    NfdField(value = editText, onValueChange = { editText = it }, placeholder = "Isi pesan")
                },
                confirmButton = {
                    NfdButton(text = "Simpan", solid = true, onClick = {
                        if (editText.isBlank()) return@NfdButton
                        onEditMessage(msg, editText)
                        editMsg = null
                    })
                },
                dismissButton = {
                    NfdButton(text = "Batal", onClick = { editMsg = null })
                },
            )
        }
    }
}

// ======================================================================
// DIALOG
// ======================================================================

@Composable
fun AddAccountDialog(
    suggestedLabel: String,
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit,
) {
    val p = NfdColors
    var label by remember { mutableStateOf(suggestedLabel) }
    var accentId by remember { mutableStateOf(AccentPreset.GOLD.id) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.glassStrong,
        title = {
            Text("Tambah akun", fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, color = p.ink)
        },
        text = {
            Column {
                NfdField(value = label, onValueChange = { if (it.length <= 24) label = it }, placeholder = "Nama akun")
                Spacer(modifier = Modifier.height(12.dp))
                Text("Warna aksen", fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = p.inkSoft)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccentPreset.entries.forEach { preset ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(preset.color)
                                .border(
                                    width = if (preset.id == accentId) 2.dp else 0.dp,
                                    color = if (preset.id == accentId) p.ink else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable { accentId = preset.id },
                        )
                    }
                }
            }
        },
        confirmButton = {
            NfdButton(text = "Buat & buka", solid = true, onClick = {
                if (label.isBlank()) return@NfdButton
                onCreate(label.trim(), accentId)
            })
        },
        dismissButton = {
            NfdButton(text = "Batal", onClick = onDismiss)
        },
    )
}

@Composable
fun GroupMenuDialog(
    group: LocalGroup,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAdd: () -> Unit,
) {
    val p = NfdColors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.glassStrong,
        title = {
            Text(group.name, fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, color = p.ink)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // Menu long-press kartu grup: Edit, Hapus, Tambah.
                listOf("Edit grup" to onEdit, "Hapus grup" to onDelete, "Tambah grup" to onAdd).forEach { (label, action) ->
                    Text(
                        text = label,
                        fontFamily = NeueEinstellung, fontSize = 16.sp,
                        color = if (label == "Hapus grup") p.bad else p.ink,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = action)
                            .padding(vertical = 10.dp),
                    )
                }
            }
        },
        confirmButton = {
            NfdButton(text = "Tutup", onClick = onDismiss)
        },
    )
}

@Composable
fun RenameGroupDialog(
    group: LocalGroup,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val p = NfdColors
    var name by remember { mutableStateOf(group.name) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.glassStrong,
        title = {
            Text("Edit grup", fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, color = p.ink)
        },
        text = {
            NfdField(value = name, onValueChange = { if (it.length <= 32) name = it }, placeholder = "Nama grup")
        },
        confirmButton = {
            NfdButton(text = "Simpan", solid = true, onClick = {
                if (name.isBlank()) return@NfdButton
                onSave(name.trim())
            })
        },
        dismissButton = {
            NfdButton(text = "Batal", onClick = onDismiss)
        },
    )
}

@Composable
fun AgentMenuDialog(
    agent: NfdAgent,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAdd: () -> Unit,
) {
    val p = NfdColors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.glassStrong,
        title = {
            Text(agent.name, fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, color = p.ink)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // Menu long-press kartu agen: Edit, Hapus, Tambah.
                listOf("Edit agen" to onEdit, "Hapus agen" to onDelete, "Tambah agen" to onAdd).forEach { (label, action) ->
                    Text(
                        text = label,
                        fontFamily = NeueEinstellung, fontSize = 16.sp,
                        color = if (label == "Hapus agen") p.bad else p.ink,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = action)
                            .padding(vertical = 10.dp),
                    )
                }
            }
        },
        confirmButton = {
            NfdButton(text = "Tutup", onClick = onDismiss)
        },
    )
}

@Composable
fun AccountMenuDialog(
    account: MuseAccount,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onReset: () -> Unit,
    onDelete: () -> Unit,
    onAdd: () -> Unit = {},
) {
    val p = NfdColors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.glassStrong,
        title = {
            Text(account.label, fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, color = p.ink)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // Menu long-press akun: Edit, Hapus, Tambah (standar Muse Multi).
                listOf("Ganti nama" to onRename, "Hapus akun" to onDelete, "Tambah akun" to onAdd, "Reset sesi" to onReset).forEach { (label, action) ->
                    Text(
                        text = label,
                        fontFamily = NeueEinstellung, fontSize = 16.sp,
                        color = if (label == "Hapus akun") p.bad else p.ink,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = action)
                            .padding(vertical = 10.dp),
                    )
                }
            }
        },
        confirmButton = {
            NfdButton(text = "Tutup", onClick = onDismiss)
        },
    )
}

@Composable
fun RenameAccountDialog(
    account: MuseAccount,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val p = NfdColors
    var label by remember { mutableStateOf(account.label) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.glassStrong,
        title = {
            Text("Ganti nama", fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, color = p.ink)
        },
        text = {
            NfdField(value = label, onValueChange = { if (it.length <= 24) label = it }, placeholder = "Nama akun")
        },
        confirmButton = {
            NfdButton(text = "Simpan", solid = true, onClick = {
                if (label.isBlank()) return@NfdButton
                onSave(label.trim())
            })
        },
        dismissButton = {
            NfdButton(text = "Batal", onClick = onDismiss)
        },
    )
}

@Composable
fun CreateGroupDialog(
    accounts: List<MuseAccount>,
    onDismiss: () -> Unit,
    onCreate: (String, List<String>) -> Unit,
) {
    val p = NfdColors
    var name by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<String>() }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.glassStrong,
        title = {
            Text("Buat grup", fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, color = p.ink)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                NfdField(value = name, onValueChange = { if (it.length <= 32) name = it }, placeholder = "Nama grup")
                Spacer(modifier = Modifier.height(12.dp))
                Text("Anggota", fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = p.inkSoft)
                accounts.forEach { account ->
                    val checked = account.id in selected
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (checked) selected.remove(account.id) else selected.add(account.id)
                            }
                            .padding(vertical = 4.dp),
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                if (it) selected.add(account.id) else selected.remove(account.id)
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = p.gold,
                                uncheckedColor = p.inkSoft,
                                checkmarkColor = Color.White,
                            ),
                        )
                        Text(
                            text = account.label,
                            fontFamily = NeueEinstellung, fontSize = 15.sp, color = p.ink,
                        )
                    }
                }
            }
        },
        confirmButton = {
            NfdButton(text = "Buat grup", solid = true, onClick = {
                if (name.isBlank() || selected.isEmpty()) return@NfdButton
                onCreate(name.trim(), selected.toList())
            })
        },
        dismissButton = {
            NfdButton(text = "Batal", onClick = onDismiss)
        },
    )
}

@Composable
private fun StatsRow(
    accounts: List<MuseAccount>,
    agents: List<NfdAgent>,
    groupMessages: List<LocalGroupMessage>,
) {
    val p = NfdColors
    val active = accounts.count { accountStatusOf(it) == "aktif" }
    val avgWeekly = accounts.mapNotNull { it.usageQuota?.weeklyUsedPercent }.let {
        if (it.isEmpty()) null else it.average().toInt()
    }
    val todayStart = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val todayCount = groupMessages.count { it.epochMs >= todayStart }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            StatCard(num = "$active", numSmall = "/${accounts.size}", label = "Akun aktif", modifier = Modifier.weight(1f))
            StatCard(num = if (avgWeekly == null) "—" else "$avgWeekly%", numSmall = "", label = "Rata-rata kuota Weekly terpakai", modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            StatCard(num = "${agents.count { it.on }}", numSmall = "", label = "Agen menyala", modifier = Modifier.weight(1f))
            StatCard(num = "$todayCount", numSmall = "", label = "Pesan hari ini", modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun StatCard(num: String, numSmall: String, label: String, modifier: Modifier = Modifier) {
    val p = NfdColors
    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = num,
                    fontFamily = NeueEinstellung, fontWeight = FontWeight.Bold,
                    fontSize = 30.sp, color = p.ink, lineHeight = 30.sp,
                )
                if (numSmall.isNotEmpty()) {
                    Text(
                        text = numSmall,
                        fontFamily = NeueEinstellung, fontWeight = FontWeight.Medium,
                        fontSize = 16.sp, color = p.inkSoft,
                    )
                }
            }
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = label,
                fontFamily = NeueEinstellung, fontSize = 13.sp, color = p.inkSoft,
                letterSpacing = 0.5.sp,
            )
        }
    }
}

@Composable
private fun SessionRow(label: String, value: String) {
    val p = NfdColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, fontFamily = NeueEinstellung, fontSize = 14.sp, color = p.inkSoft)
        Text(text = value, fontFamily = NeueEinstellung, fontSize = 13.sp, color = p.ink)
    }
}

// ======================================================================
// LAB KACA (seperti Velix): atur blur, opasitas kaca, glow, scrim.
// Perubahan langsung tersimpan + diterapkan ke seluruh UI.
// ======================================================================

@Composable
fun GlassLabDialog(onDismiss: () -> Unit) {
    val p = NfdColors
    val context = LocalContext.current
    val lab = GlassLabState.current
    // Panel INLINE (bukan AlertDialog): dialog memakai window terpisah
    // sehingga Haze tidak bisa blur latar di baliknya. Panel ini
    // dirender di window yang sama dengan sumber Haze (NfdHome),
    // jadi blur backdrop di balik kartu kacanya NYATA.
    Box(modifier = Modifier.fillMaxSize()) {
        // Scrim redup — ketuk untuk tutup.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(onClick = onDismiss),
        )
        GlassCard(
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("Lab Kaca", fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, color = p.ink)
                GlassLabSlider(
                    label = "Besar blur",
                    valueText = "${lab.blurDp.toInt()} dp",
                    value = lab.blurDp,
                    range = 0f..40f,
                    onChange = { GlassLabState.update(context, lab.copy(blurDp = it)) },
                )
                GlassLabSlider(
                    label = "Opasitas kaca",
                    valueText = "${(lab.glassAlpha * 100).toInt()}%",
                    value = lab.glassAlpha,
                    range = 0.30f..0.90f,
                    onChange = { GlassLabState.update(context, lab.copy(glassAlpha = it)) },
                )
                GlassLabSlider(
                    label = "Intensitas glow",
                    valueText = "${(lab.glowAlpha * 100).toInt()}%",
                    value = lab.glowAlpha,
                    range = 0f..1f,
                    onChange = { GlassLabState.update(context, lab.copy(glowAlpha = it)) },
                )
                GlassLabSlider(
                    label = "Scrim gelap",
                    valueText = "${(lab.scrimAlpha * 100).toInt()}%",
                    value = lab.scrimAlpha,
                    range = 0.30f..0.85f,
                    onChange = { GlassLabState.update(context, lab.copy(scrimAlpha = it)) },
                )
                Text(
                    text = "Scrim tebal + kaca pekat = teks tetap terbaca walau wallpaper tembus samar.",
                    fontFamily = NeueEinstellung, fontSize = 13.sp, color = p.inkSoft,
                    modifier = Modifier.padding(top = 6.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    NfdButton(
                        text = "Reset",
                        onClick = { GlassLabState.update(context, GlassLab.Default) },
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    NfdButton(text = "Tutup", solid = true, onClick = onDismiss)
                }
            }
        }
    }
}

@Composable
private fun GlassLabSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    val p = NfdColors
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, fontFamily = NeueEinstellung, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = p.ink)
            Text(text = valueText, fontFamily = NeueEinstellung, fontSize = 13.sp, color = p.gold)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = androidx.compose.material3.SliderDefaults.colors(
                thumbColor = p.gold2,
                activeTrackColor = p.gold2,
                inactiveTrackColor = p.track,
            ),
        )
    }
}
