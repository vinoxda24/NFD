package com.nfd.multi.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass
import java.util.Calendar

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
    val onOpenGroupChat: (LocalGroup) -> Unit,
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
    relayStatusText: String,
    actions: NfdActions,
) {
    val p = NfdColors
    val hazeState = LocalHazeState.current
    Box(modifier = Modifier.fillMaxSize()) {
        // Lapisan sumber blur: latar + konten scroll.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (hazeState != null) Modifier.hazeSource(hazeState) else Modifier)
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
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(
                        start = 18.dp, end = 18.dp, top = 8.dp, bottom = 118.dp
                    ),
                ) {
                    item { StatsRow(accounts = accounts, agents = agents, groupMessages = groupMessages) }
                    item { Spacer(modifier = Modifier.height(26.dp)) }
                    item {
                        when (selectedTab) {
                            NfdTab.AGEN -> AgenPage(agents = agents, accounts = accounts, onAgentsChanged = actions.onAgentsChanged)
                            NfdTab.AKUN -> AkunPage(
                                accounts = accounts,
                                onOpenAccount = actions.onOpenAccount,
                                onSyncQuotas = actions.onSyncQuotas,
                                syncing = syncing,
                                onAddAccount = actions.onAddAccount,
                                onRenameAccount = actions.onRenameAccount,
                                onDeleteAccount = actions.onDeleteAccount,
                                onResetAccount = actions.onResetAccount,
                            )
                            NfdTab.GRUP -> GrupPage(
                                groups = groups,
                                groupMessages = groupMessages,
                                agents = agents,
                                accounts = accounts,
                                relayRunningGroupId = relayRunningGroupId,
                                relayStatusText = relayStatusText,
                                onSendGroupMessage = actions.onSendGroupMessage,
                                onRunQa = actions.onRunQa,
                                onSetQaMode = actions.onSetQaMode,
                                onCreateGroup = actions.onCreateGroup,
                                onOpenGroupChat = actions.onOpenGroupChat,
                                onStopRelay = actions.onStopRelay,
                            )
                            NfdTab.OBROLAN -> ObrolanPage(
                                agents = agents,
                                accounts = accounts,
                                groups = groups,
                                groupMessages = groupMessages,
                                onSendAgentMessage = actions.onSendAgentMessage,
                                onRunDiscussion = actions.onRunDiscussion,
                                onClearAgentLog = actions.onClearAgentLog,
                            )
                            NfdTab.AKTIVITAS -> AktivitasPage(
                                dailyActivity = dailyActivity,
                                feedItems = feedItems,
                            )
                        }
                    }
                }
            }
        }
        // Dock kaca bawah (file: .dock) — melayang di atas konten.
        Dock(
            selectedTab = selectedTab,
            onTabSelected = onTabSelected,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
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
    val wide = LocalConfiguration.current.screenWidthDp > 860
    val hazeState = LocalHazeState.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, top = 14.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (hazeState != null) {
                        Modifier.hazeGlass(
                            input = HazeInput.Sources(hazeState),
                            style = GlassStyle.regular.then {
                                tint(p.glass)
                                shape(CircleShape)
                            },
                        )
                    } else Modifier.background(p.glass, CircleShape)
                )
                .border(1.dp, p.edge, CircleShape)
                .padding(start = 20.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "N",
                    fontFamily = Playfair, fontWeight = FontWeight.Bold,
                    fontSize = 19.sp, color = p.ink,
                )
                Text(
                    text = "FD",
                    fontFamily = Playfair, fontWeight = FontWeight.SemiBold,
                    fontStyle = FontStyle.Italic,
                    fontSize = 19.sp, color = p.gold,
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
                                .padding(horizontal = 15.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = tab.label,
                                fontFamily = Jost, fontWeight = FontWeight.Medium,
                                fontSize = 15.sp,
                                color = if (on) p.btnInk else p.inkSoft,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
                NfdButton(
                    text = if (syncing) "Menyinkron…" else "Sinkron kuota",
                    onClick = onSyncQuotas,
                    solid = true,
                    enabled = !syncing,
                )
            }
        }
    }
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
                    fontFamily = Playfair, fontWeight = FontWeight.Bold,
                    fontSize = 30.sp, color = p.ink, lineHeight = 30.sp,
                )
                if (numSmall.isNotEmpty()) {
                    Text(
                        text = numSmall,
                        fontFamily = Playfair, fontWeight = FontWeight.Medium,
                        fontSize = 16.sp, color = p.inkSoft,
                    )
                }
            }
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = label,
                fontFamily = Jost, fontSize = 13.sp, color = p.inkSoft,
                letterSpacing = 0.5.sp,
            )
        }
    }
}

@Composable
private fun Dock(
    selectedTab: NfdTab,
    onTabSelected: (NfdTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = NfdColors
    val hazeState = LocalHazeState.current
    Box(
        modifier = modifier
            .padding(bottom = 12.dp)
            .padding(horizontal = 10.dp),
    ) {
        Row(
            modifier = Modifier
                .then(
                    if (hazeState != null) {
                        Modifier.hazeGlass(
                            input = HazeInput.Sources(hazeState),
                            style = GlassStyle.regular.then {
                                tint(p.glassStrong)
                                shape(CircleShape)
                            },
                        )
                    } else Modifier.background(p.glassStrong, CircleShape)
                )
                .border(1.dp, p.edge, CircleShape)
                .padding(7.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            NfdTab.entries.forEach { tab ->
                val on = tab == selectedTab
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .then(if (on) Modifier.background(p.btn) else Modifier)
                        .clickable { onTabSelected(tab) }
                        .padding(horizontal = 13.dp, vertical = 7.dp)
                        .width(58.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (on) p.btnInk else p.inkSoft,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        fontFamily = Jost, fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = if (on) p.btnInk else p.inkSoft,
                    )
                }
            }
        }
    }
}

// ======================================================================
// HALAMAN AGEN
// ======================================================================

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AgenPage(
    agents: List<NfdAgent>,
    accounts: List<MuseAccount>,
    onAgentsChanged: (List<NfdAgent>) -> Unit,
) {
    val p = NfdColors
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("") }
    var pickedColor by remember { mutableStateOf(AGENT_COLORS[0]) }
    var pickedAccount by remember { mutableStateOf(accounts.firstOrNull()?.label ?: "") }
    var deleteTarget by remember { mutableStateOf<NfdAgent?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionHead(
            title = { SerifTitle("Agen ", "pilihanmu") },
            subtitle = "Tambah tanpa batas — nama, peran, warna, dan akun petanya bebas kamu tentukan.",
        )
        // Kartu agen, 2 kolom.
        agents.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { agent ->
                    AgentCard(
                        agent = agent,
                        onToggle = {
                            onAgentsChanged(agents.map { if (it.id == agent.id) it.copy(on = !it.on) else it })
                        },
                        onLongPress = { deleteTarget = agent },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (row.size < 2) Spacer(modifier = Modifier.weight(1f))
            }
        }
        // Form tambah agen (file: .addpanel).
        GlassCard(shape = RoundedCornerShape(26.dp)) {
            Column(modifier = Modifier.padding(22.dp)) {
                SerifTitle("Agen ", "baru")
                Spacer(modifier = Modifier.height(14.dp))
                Text("Nama agen", fontFamily = Jost, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = p.inkSoft, letterSpacing = 0.5.sp)
                Spacer(modifier = Modifier.height(6.dp))
                NfdField(value = name, onValueChange = { if (it.length <= 24) name = it }, placeholder = "mis. Sinta")
                Spacer(modifier = Modifier.height(12.dp))
                Text("Peran", fontFamily = Jost, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = p.inkSoft, letterSpacing = 0.5.sp)
                Spacer(modifier = Modifier.height(6.dp))
                NfdField(value = role, onValueChange = { if (it.length <= 32) role = it }, placeholder = "mis. Penulis rilis")
                Spacer(modifier = Modifier.height(12.dp))
                Text("Petakan ke akun", fontFamily = Jost, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = p.inkSoft, letterSpacing = 0.5.sp)
                Spacer(modifier = Modifier.height(6.dp))
                AccountDropdown(
                    accounts = accounts,
                    selectedLabel = pickedAccount,
                    onSelected = { pickedAccount = it },
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text("Warna avatar", fontFamily = Jost, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = p.inkSoft, letterSpacing = 0.5.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AGENT_COLORS.forEach { hex ->
                        val on = hex == pickedColor
                        Box(
                            modifier = Modifier
                                .size(34.dp)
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
                Spacer(modifier = Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NfdButton(
                        text = "Tambah agen",
                        solid = true,
                        onClick = {
                            if (name.isBlank() || role.isBlank()) return@NfdButton
                            val updated = agents + NfdAgent(
                                id = AgentStore.newId(),
                                name = name.trim(), role = role.trim(),
                                accountLabel = pickedAccount,
                                colorHex = pickedColor, on = true,
                            )
                            onAgentsChanged(updated)
                            name = ""; role = ""
                        },
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Agen baru langsung menyala dan muncul di Obrolan.",
                        fontFamily = Jost, fontSize = 13.sp, color = p.inkSoft,
                    )
                }
            }
        }
    }

    deleteTarget?.let { agent ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Hapus agen ${agent.name}?", fontFamily = Playfair, fontWeight = FontWeight.SemiBold) },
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
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AgentCard(
    agent: NfdAgent,
    onToggle: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = NfdColors
    val color = hexColor(agent.colorHex)
    GlassCard(
        modifier = modifier
            .combinedClickable(onClick = {}, onLongClick = onLongPress),
        shape = RoundedCornerShape(22.dp),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = agent.name.take(2).uppercase(),
                        fontFamily = Playfair, fontWeight = FontWeight.Bold,
                        fontSize = 17.sp, color = Color.White,
                    )
                }
                Spacer(modifier = Modifier.width(13.dp))
                Column {
                    Text(
                        text = agent.name,
                        fontFamily = Jost, fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp, color = p.ink, lineHeight = 20.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = agent.role,
                        fontFamily = Playfair, fontStyle = FontStyle.Italic,
                        fontSize = 13.sp, color = p.inkSoft,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Akun ", fontFamily = Jost, fontSize = 13.sp, color = p.inkSoft)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(p.glassSoft)
                        .border(1.dp, p.edgeSoft, RoundedCornerShape(999.dp))
                        .padding(horizontal = 9.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = agent.accountLabel.ifBlank { "—" },
                        fontFamily = DmMono, fontSize = 12.sp, color = p.ink,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (agent.on) "Menyala" else "Mati",
                    fontFamily = Jost, fontWeight = FontWeight.SemiBold,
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
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = selectedLabel.ifBlank { "Pilih akun" },
                fontFamily = Jost, fontSize = 15.sp,
                color = if (selectedLabel.isBlank()) p.inkSoft else p.ink,
                modifier = Modifier.weight(1f),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text("▾", fontFamily = Jost, fontSize = 15.sp, color = p.inkSoft)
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
                            fontFamily = Jost, color = p.ink,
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
) {
    val p = NfdColors
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(NfdAccountFilter.SEMUA) }
    var showAdd by remember { mutableStateOf(false) }
    var menuAccount by remember { mutableStateOf<MuseAccount?>(null) }
    var renameTarget by remember { mutableStateOf<MuseAccount?>(null) }

    val shown = accounts.filter { a ->
        (filter == NfdAccountFilter.SEMUA || accountStatusOf(a) == filter.name.lowercase()) &&
            (query.isBlank() || a.label.contains(query, ignoreCase = true))
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionHead(
            title = { SerifTitle("${accounts.size} ", "akun") },
            subtitle = "Kuota Weekly & Additional per akun, disinkron dari sesi masing-masing.",
        )
        // Toolbar (file: .toolbar).
        GlassCard(shape = RoundedCornerShape(26.dp)) {
            Column(modifier = Modifier.padding(14.dp)) {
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
                Spacer(modifier = Modifier.height(9.dp))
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
            }
        }
        if (shown.isEmpty()) {
            Text(
                text = "Tidak ada akun yang cocok dengan filter ini.",
                fontFamily = Jost, fontSize = 15.sp, color = p.inkSoft,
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
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusDot(status)
                        Spacer(modifier = Modifier.width(9.dp))
                        Text(
                            text = account.label,
                            fontFamily = Jost, fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp, color = p.ink,
                            modifier = Modifier.weight(1f),
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Muse $plan",
                            fontFamily = Jost, fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp, color = p.gold, letterSpacing = 0.5.sp,
                        )
                        Spacer(modifier = Modifier.width(9.dp))
                        StatusPill(status)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    QuotaRow(label = "Weekly", percent = account.usageQuota?.weeklyUsedPercent)
                    Spacer(modifier = Modifier.height(10.dp))
                    QuotaRow(label = "Additional", percent = account.usageQuota?.additionalUsedPercent)
                    if (!account.lastOpenedText.isNullOrBlank() && account.lastOpenedText != "Belum dibuka") {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = account.lastOpenedText,
                            fontFamily = DmMono, fontSize = 12.sp, color = p.inkSoft,
                        )
                    }
                }
            }
        }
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
}

@Composable
private fun QuotaRow(label: String, percent: Int?) {
    val p = NfdColors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            fontFamily = Jost, fontSize = 13.sp, color = p.inkSoft,
            modifier = Modifier.width(78.dp),
        )
        QuotaBar(percent = percent ?: 0, modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = if (percent == null) "—" else "$percent%",
            fontFamily = DmMono, fontSize = 13.sp, color = p.ink,
            modifier = Modifier.width(42.dp),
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
    onOpenGroupChat: (LocalGroup) -> Unit,
    onStopRelay: () -> Unit,
) {
    val p = NfdColors
    var showCreate by remember { mutableStateOf(false) }
    val visibleGroups = groups.filter { it.privateAccountId == null }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHead(
            title = { SerifTitle("Grup & ", "broadcast") },
            subtitle = "Satu pesan ke semua akun, atau biarkan agen saling bertanya dalam Mode Tanya Jawab.",
        )
        Row {
            NfdButton(text = "+ Buat grup", onClick = { showCreate = true })
        }
        if (visibleGroups.isEmpty()) {
            Text(
                text = "Belum ada grup. Buat grup baru dari akun-akunmu.",
                fontFamily = Jost, fontSize = 15.sp, color = p.inkSoft,
                modifier = Modifier.padding(4.dp),
            )
        }
        visibleGroups.forEach { group ->
            GroupCard(
                group = group,
                messages = groupMessages.filter { it.groupId == group.id }.takeLast(8),
                agents = agents,
                accounts = accounts,
                relayRunning = relayRunningGroupId == group.id,
                relayStatusText = relayStatusText,
                onSendGroupMessage = onSendGroupMessage,
                onRunQa = onRunQa,
                onSetQaMode = onSetQaMode,
                onOpenGroupChat = onOpenGroupChat,
                onStopRelay = onStopRelay,
            )
        }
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
}

@Composable
private fun GroupCard(
    group: LocalGroup,
    messages: List<LocalGroupMessage>,
    agents: List<NfdAgent>,
    accounts: List<MuseAccount>,
    relayRunning: Boolean,
    relayStatusText: String,
    onSendGroupMessage: (LocalGroup, String) -> Unit,
    onRunQa: (LocalGroup, String) -> Unit,
    onSetQaMode: (LocalGroup, Boolean) -> Unit,
    onOpenGroupChat: (LocalGroup) -> Unit,
    onStopRelay: () -> Unit,
) {
    val p = NfdColors
    var bcText by remember(group.id) { mutableStateOf("") }
    var qaText by remember(group.id) { mutableStateOf("") }
    val memberCount = group.memberIds.size
    val mappedAgents = agents.count { agent ->
        accounts.any { it.id in group.memberIds && it.label == agent.accountLabel }
    }

    GlassCard(shape = RoundedCornerShape(26.dp)) {
        Column(modifier = Modifier.padding(24.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.name,
                        fontFamily = Playfair, fontWeight = FontWeight.SemiBold,
                        fontSize = 22.sp, color = p.ink,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$memberCount anggota · $mappedAgents agen terpetakan · " +
                            if (group.qaMode) "Mode Tanya Jawab aktif" else "Mode Tanya Jawab tersedia",
                        fontFamily = Jost, fontSize = 14.sp, color = p.inkSoft,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(p.glassSoft)
                        .border(1.dp, p.edgeSoft, RoundedCornerShape(999.dp))
                        .padding(horizontal = 11.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = if (relayRunning) "Rotasi jalan" else "Aktif",
                        fontFamily = Jost, fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp, color = p.ok,
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Mode Tanya Jawab", fontFamily = Jost, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = p.ink)
                Switch(
                    checked = group.qaMode,
                    onCheckedChange = { onSetQaMode(group, it) },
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
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = relayStatusText.ifBlank { "Rotasi berjalan…" },
                        fontFamily = Jost, fontSize = 13.sp, color = p.inkSoft,
                        modifier = Modifier.weight(1f),
                    )
                    NfdButton(text = "Berhenti", onClick = onStopRelay)
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                messages.forEach { msg ->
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
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                NfdField(
                    value = bcText,
                    onValueChange = { bcText = it },
                    placeholder = "Broadcast ke ${group.name}…",
                    modifier = Modifier.weight(1f),
                )
                NfdButton(text = "Kirim", solid = true, onClick = {
                    if (bcText.isBlank()) return@NfdButton
                    onSendGroupMessage(group, bcText)
                    bcText = ""
                })
            }
            Spacer(modifier = Modifier.height(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                NfdField(
                    value = qaText,
                    onValueChange = { qaText = it },
                    placeholder = "Topik Mode Tanya Jawab…",
                    modifier = Modifier.weight(1f),
                )
                NfdButton(text = "Jalankan Tanya Jawab", onClick = {
                    onRunQa(group, qaText.ifBlank { "topik grup" })
                    qaText = ""
                })
            }
            Spacer(modifier = Modifier.height(12.dp))
            NfdButton(text = "Buka chat", onClick = { onOpenGroupChat(group) })
        }
    }
}
