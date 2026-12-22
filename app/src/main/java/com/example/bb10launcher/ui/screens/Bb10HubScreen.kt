package com.example.bb10launcher.ui.screens

import com.example.bb10launcher.Lang
import com.example.bb10launcher.tr
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bb10launcher.HubItem
import com.example.bb10launcher.HubKind
import com.example.bb10launcher.HubKinds
import com.example.bb10launcher.HubStore
import com.example.bb10launcher.data.AppItem
import com.example.bb10launcher.data.HubExtras
import com.example.bb10launcher.ui.components.Bb10DockHeight
import com.example.bb10launcher.PackageIcon
import com.example.bb10launcher.ui.components.BbGlyph
import com.example.bb10launcher.ui.components.Glyph
import com.example.bb10launcher.ui.components.cutoutSafe
import com.example.bb10launcher.ui.components.newMark
import com.example.bb10launcher.ui.components.rememberClock
import com.example.bb10launcher.unreadCount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Date

internal val Bb10HubHeader = Brush.verticalGradient(listOf(Color(0xFFA63BD0), Color(0xFF5E1F86)))
private val Paper = Color(0xFFF3F1E6)
private val PaperLine = Color(0xFFD2CFC0)
private val DateBand = Color(0xFFE2DDC8)
private val Ink = Color(0xFF1E1E1E)
private val InkSoft = Color(0xFF626262)
private val Selected = Color(0xFF7B2AA8)
private val LightViolet = Color(0xFFD08CF0)
private val Bar = Color(0xFF141414)

/** En-tête aussi haut que la caméra selfie : tout ce qui suit passe dessous. */
private val HeaderHeight = 68.dp

/** Une ligne du volet des comptes. [packageName] null = toute la famille. */
private data class Account(
    val kind: HubKind,
    val packageName: String?,
    val title: String,
    val subtitle: String?,
    val unread: Int,
    /** Appli dont on montre l'icône ; null = plusieurs applis, dessin de la famille. */
    val iconPackage: String?
) {
    val id = "${kind.name}/${packageName.orEmpty()}"
    fun matches(item: HubItem) =
        HubKinds.of(item) == kind && (packageName == null || item.packageName == packageName)
}

private fun buildAccounts(items: List<HubItem>, readKeys: Set<String>, smsLabel: String?): List<Account> {
    val byKind = items.groupBy { HubKinds.of(it) }
    fun unread(list: List<HubItem>) = list.filter { it.key !in readKeys }.sumOf { it.unreadCount() }
    return listOf(HubKind.OTHER, HubKind.CHAT, HubKind.SMS, HubKind.MAIL, HubKind.CALL).flatMap { kind ->
        val list = byKind[kind]
        if (list == null) {
            // Les SMS gardent leur ligne, même sans rien de nouveau, comme sur BB10
            val sms = HubKinds.sms
            return@flatMap if (kind == HubKind.SMS && sms != null) {
                listOf(Account(kind, null, kind.label, smsLabel, 0, sms))
            } else {
                emptyList()
            }
        }
        val apps = list.groupBy { it.packageName }
        // Plusieurs applis de mail ou de discussion : une ligne chacune
        if (apps.size > 1 && (kind == HubKind.MAIL || kind == HubKind.CHAT)) {
            apps.map { (pkg, l) -> Account(kind, pkg, l.first().appLabel, kind.label, unread(l), pkg) }
        } else {
            val names = list.map { it.appLabel }.distinct().joinToString(", ")
            listOf(Account(kind, null, kind.label, names, unread(list), apps.keys.singleOrNull()))
        }
    }
}

private sealed interface HubLine {
    val key: String

    data class Band(override val key: String, val label: String) : HubLine
    data class Message(val item: HubItem) : HubLine {
        override val key get() = item.key
    }
}

private fun withDateBands(items: List<HubItem>, pinned: Set<String>): List<HubLine> {
    val dayLabel = Lang.dateFormat("EEEE d MMMM yyyy")
    val out = mutableListOf<HubLine>()
    var last = ""
    items.forEach { item ->
        val label = if (HubExtras.conversationId(item) in pinned) {
            tr("Épinglées")
        } else {
            dayLabel.format(Date(item.timestamp)).replaceFirstChar { it.uppercase(Lang.locale) }
        }
        if (label != last) {
            out += HubLine.Band("band_$label", label)
            last = label
        }
        out += HubLine.Message(item)
    }
    return out
}

@Composable
fun Bb10HubScreen(
    appsByPackage: Map<String, AppItem>,
    showOngoing: Boolean,
    defaultUnreadOnly: Boolean,
    showAgenda: Boolean,
    longPressEnabled: Boolean,
    nightActive: Boolean,
    nightEndHour: Int,
    newMark: Boolean,
    drawerPeek: Boolean,
    onLaunchApp: (String) -> Unit,
    onReplyFocusChanged: (Boolean) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenOptions: () -> Unit
) {
    val context = LocalContext.current
    val allItems by HubStore.items.collectAsStateWithLifecycle()
    val readKeys by HubStore.readKeys.collectAsStateWithLifecycle()
    val pendingClear by HubStore.pendingClear.collectAsStateWithLifecycle()
    val pinnedIds = HubExtras.pinned.value
    val mutedIds = HubExtras.muted.value
    val nightOverride = HubExtras.nightOverride.value
    val nightFiltering = nightActive && !nightOverride

    var hasAccess by remember { mutableStateOf(isNotificationAccessEnabled(context)) }
    LifecycleResumeEffect(Unit) {
        hasAccess = isNotificationAccessEnabled(context)
        onPauseOrDispose { }
    }
    var unreadOnly by remember(defaultUnreadOnly) { mutableStateOf(defaultUnreadOnly) }
    var accountId by remember { mutableStateOf<String?>(null) }
    var accountsOpen by remember { mutableStateOf(false) }
    var menuItem by remember { mutableStateOf<HubItem?>(null) }
    BackHandler(enabled = accountsOpen) { accountsOpen = false }

    val items = remember(allItems, showOngoing, pinnedIds, mutedIds, nightFiltering) {
        HubExtras.filterForHub(if (showOngoing) allItems else allItems.filterNot { it.isOngoing }, nightFiltering)
    }
    val smsLabel = HubKinds.sms?.let { appsByPackage[it]?.label }
    val accounts = remember(items, readKeys, smsLabel, Lang.code) { buildAccounts(items, readKeys, smsLabel) }
    var peekKey by remember { mutableStateOf<String?>(null) }
    var peekLow by remember { mutableStateOf(false) }
    // Un compte qui n'a plus rien disparaît : on revient à tout le Hub
    val account = accounts.firstOrNull { it.id == accountId }
    val lines = remember(items, readKeys, unreadOnly, account?.id, pinnedIds, Lang.code) {
        withDateBands(
            items.filter { (account == null || account.matches(it)) && (!unreadOnly || it.key !in readKeys) },
            pinnedIds
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(Color.Black).clipToBounds()) {
        val fullWidth = maxWidth
        val drawerWidth = fullWidth * 0.7f
        val open by animateFloatAsState(if (accountsOpen) 1f else 0f, tween(220), label = "accounts")

        if (open > 0f) {
            AccountsDrawer(
                accounts = accounts,
                selectedId = account?.id,
                totalUnread = accounts.sumOf { it.unread },
                newMark = newMark,
                modifier = Modifier.width(drawerWidth).fillMaxHeight(),
                peekEnabled = drawerPeek,
                onPeek = { key, low ->
                    peekKey = key
                    peekLow = low
                },
                onSelect = {
                    accountId = it
                    accountsOpen = false
                }
            )
        }

        Column(modifier = Modifier.fillMaxSize().graphicsLayer { translationX = drawerWidth.toPx() * open }) {
            HubHeader(
                title = account?.title ?: "Hub",
                unreadOnly = unreadOnly,
                onUnreadOnly = { unreadOnly = it }
            )
            Box(modifier = Modifier.weight(1f).fillMaxWidth().background(Paper)) {
                val listState = rememberLazyListState()
                val topKey = lines.firstOrNull { it is HubLine.Message }?.key
                LaunchedEffect(topKey) {
                    if (listState.firstVisibleItemIndex <= 2) listState.scrollToItem(0)
                }
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                    item(key = "notices") {
                        Column {
                            if (pendingClear.isNotEmpty()) {
                                Notice(
                                    if (pendingClear.size > 1) tr("%s notifications effacées", pendingClear.size) else tr("1 notification effacée"),
                                    tr("Annuler")
                                ) { HubStore.undoClearAll() }
                            }
                            if (!hasAccess) {
                                Notice(tr("Le Hub a besoin de l'accès aux notifications"), tr("Activer")) {
                                    context.safeStart(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                                }
                            }
                            if (nightActive) {
                                Notice(
                                    if (nightOverride) tr("Mode nuit : tout est affiché")
                                    else tr("Mode nuit jusqu'à %sh : conversations épinglées", nightEndHour),
                                    if (nightOverride) tr("Filtrer") else tr("Voir tout")
                                ) { HubExtras.nightOverride.value = !nightOverride }
                            }
                            if (showAgenda && account == null) HubAgendaStrip(LightViolet)
                        }
                    }
                    if (lines.isEmpty()) {
                        item(key = "empty") {
                            Text(
                                text = if (unreadOnly) tr("Aucun message non lu.") else tr("Rien de nouveau dans le Hub."),
                                color = InkSoft,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                    items(lines, key = { it.key }) { line ->
                        when (line) {
                            is HubLine.Band -> Text(
                                text = line.label,
                                color = InkSoft,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(DateBand)
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                            is HubLine.Message -> {
                                val item = line.item
                                DismissibleRow(item.key) {
                                    MessageRow(
                                        item = item,
                                        app = appsByPackage[item.packageName],
                                        isUnread = item.key !in readKeys,
                                        newMark = newMark,
                                        onReplyFocusChanged = onReplyFocusChanged,
                                        onLongClick = if (longPressEnabled) ({ menuItem = item }) else null,
                                        onClick = {
                                            openHubItem(context, item, onLaunchApp)
                                            if (item.isOngoing) HubStore.markRead(item.key) else HubStore.dismiss(item.key)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            HubBar(
                accountsOpen = accountsOpen,
                canClear = allItems.any { !it.isOngoing },
                onAccounts = { accountsOpen = !accountsOpen },
                onSearch = onOpenSearch,
                onOptions = onOpenOptions
            )
        }
        if (accountsOpen) {
            // La partie de la liste encore visible referme le volet
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(fullWidth - drawerWidth)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = tr("Fermer les comptes")
                    ) { accountsOpen = false }
            )
        }
        val peeked = peekKey?.let { key ->
            if (key == "hub") "Hub" to items
            else accounts.firstOrNull { it.id == key }?.let { a -> a.title to items.filter { a.matches(it) } }
        }
        if (open > 0.99f && peeked != null) {
            PeekCard(
                title = peeked.first,
                items = peeked.second,
                readKeys = readKeys,
                modifier = Modifier
                    .align(if (peekLow) Alignment.TopCenter else Alignment.BottomCenter)
                    .padding(horizontal = 10.dp, vertical = 76.dp)
            )
        }
    }
    menuItem?.let { HubConversationMenu(it) { menuItem = null } }
}

@Composable
private fun HubHeader(title: String, unreadOnly: Boolean, onUnreadOnly: (Boolean) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(HeaderHeight)
            .background(Bb10HubHeader)
            .cutoutSafe()
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 24.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Box {
            Text(
                text = if (unreadOnly) tr("Non lus ▾") else tr("Tout ▾"),
                color = Color.White,
                fontSize = 16.sp,
                modifier = Modifier.clickable { menu = true }.padding(horizontal = 10.dp, vertical = 12.dp)
            )
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = Bar) {
                MenuLine(tr("Tout")) { menu = false; onUnreadOnly(false) }
                MenuLine(tr("Non lus")) { menu = false; onUnreadOnly(true) }
            }
        }
    }
}

@Composable
private fun MenuLine(label: String, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(label, color = Color.White, fontSize = 15.sp) }, onClick = onClick)
}

@Composable
private fun Notice(text: String, action: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().background(Color(0xFF2A2A2A)).padding(start = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = text, color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(
            text = action,
            color = LightViolet,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}

/** Glisser une ligne sur le côté l'efface, comme avant. */
@Composable
private fun DismissibleRow(key: String, content: @Composable () -> Unit) {
    val state = rememberSwipeToDismissBoxState()
    LaunchedEffect(state.currentValue) {
        if (state.currentValue != SwipeToDismissBoxValue.Settled) HubStore.dismiss(key)
    }
    SwipeToDismissBox(
        state = state,
        backgroundContent = {
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xFFC62828)).padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterEnd
            ) { Text(text = tr("Effacer"), color = Color.White, fontSize = 14.sp) }
        }
    ) { content() }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageRow(
    item: HubItem,
    app: AppItem?,
    isUnread: Boolean,
    newMark: Boolean,
    onReplyFocusChanged: (Boolean) -> Unit,
    onLongClick: (() -> Unit)?,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var expanded by remember(item.key) { mutableStateOf(false) }
    val expandable = item.messages.size > 1 || item.replyAction != null ||
        item.readAction != null || item.deleteAction != null
    val time = remember(item.timestamp) { Lang.dateFormat("HH:mm").format(Date(item.timestamp)) }
    Column(modifier = Modifier.fillMaxWidth().background(Paper)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(start = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val mark = Modifier.newMark(newMark && isUnread && item.unreadCount() > 0)
            // Toujours la vraie icône de l'appli installée
            if (app != null) {
                Image(bitmap = app.iconBitmap, contentDescription = item.appLabel, modifier = mark.size(30.dp))
            } else {
                PackageIcon(item.packageName, mark.size(30.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f).padding(vertical = 7.dp)) {
                Text(
                    text = item.title,
                    color = Ink,
                    fontSize = 16.sp,
                    fontWeight = if (isUnread) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.messages.lastOrNull() ?: item.text.ifEmpty { item.appLabel },
                    color = InkSoft,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = time,
                color = if (isUnread) Color(0xFF7B2AA8) else InkSoft,
                fontSize = 13.sp,
                modifier = Modifier.padding(start = 8.dp, end = if (expandable) 0.dp else 14.dp)
            )
            if (expandable) {
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(60.dp)
                        .clickable(onClickLabel = tr("Répondre et actions")) { expanded = !expanded },
                    contentAlignment = Alignment.Center
                ) { Text(text = if (expanded) "▴" else "▾", color = InkSoft, fontSize = 18.sp) }
            }
        }
        if (expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF2A2A2A))
                    .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 10.dp)
            ) {
                item.messages.takeLast(6).ifEmpty { listOf(item.text) }.filter { it.isNotEmpty() }.forEach {
                    Text(
                        text = it,
                        color = Color(0xFFE8E8E8),
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                }
                HubQuickActions(
                    item = item,
                    onReply = if (item.replyAction != null) ({ sendHubReply(context, item, it) }) else null,
                    onReplyFocusChanged = onReplyFocusChanged,
                    accent = LightViolet
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(PaperLine))
    }
}

// ---------- Volet des comptes ----------



/** Aperçu du compte sous le doigt : les derniers messages, sans rien ouvrir ni marquer comme lu. */
@Composable
private fun PeekCard(title: String, items: List<HubItem>, readKeys: Set<String>, modifier: Modifier) {
    val latest = items.sortedByDescending { it.timestamp }.take(4)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xF2202020))
            .border(1.dp, Selected, RoundedCornerShape(6.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(text = title, color = LightViolet, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (latest.isEmpty()) {
            Text(
                text = tr("Rien de nouveau dans le Hub."),
                color = Color(0xFFA8A8A8),
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        latest.forEach { item ->
            Box(Modifier.padding(vertical = 6.dp).fillMaxWidth().height(0.5.dp).background(Color(0xFF3A3A3A)))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.title.ifEmpty { item.appLabel },
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = if (item.key !in readKeys) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = com.example.bb10launcher.ui.components.rememberTimeAgo(item.timestamp),
                    color = Color(0xFFA8A8A8),
                    fontSize = 11.sp,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            if (item.text.isNotEmpty()) {
                Text(
                    text = item.text,
                    color = Color(0xFFD0D0D0),
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AccountsDrawer(
    accounts: List<Account>,
    selectedId: String?,
    totalUnread: Int,
    newMark: Boolean,
    modifier: Modifier,
    peekEnabled: Boolean,
    onPeek: (key: String?, low: Boolean) -> Unit,
    onSelect: (String?) -> Unit
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    var peekKey by remember { mutableStateOf<String?>(null) }
    val currentOnPeek by rememberUpdatedState(onPeek)
    val time = rememberClock("HH:mm")
    val eventsToday by produceState<Int?>(null) {
        value = if (!hasCalendarPermission(context)) null else withContext(Dispatchers.IO) { loadToday(context).size }
    }
    Column(modifier = modifier.background(Color.Black)) {
        Box(Modifier.fillMaxWidth().height(HeaderHeight).cutoutSafe(), contentAlignment = Alignment.CenterStart) {
            Text(text = time, color = Color.White, fontSize = 18.sp, modifier = Modifier.padding(start = 10.dp))
        }
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .then(if (peekEnabled) Modifier.peekGesture(listState, scope) { key, low ->
                    if (key != peekKey) {
                        peekKey = key
                        if (key != null) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    currentOnPeek(key, low)
                } else Modifier)
        ) {
            item(key = "hub") {
                AccountRow(Glyph.MENU, "Hub", null, totalUnread, selectedId == null, newMark, peeked = peekKey == "hub") { onSelect(null) }
            }
            items(accounts, key = { it.id }) { a ->
                AccountRow(
                    a.kind.glyph, a.title, a.subtitle, a.unread, selectedId == a.id, newMark, a.iconPackage,
                    peeked = peekKey == a.id
                ) { onSelect(a.id) }
            }
            item(key = "agenda") {
                AccountRow(
                    Glyph.CALENDAR,
                    tr("Agenda"),
                    eventsToday?.let {
                        when (it) {
                            0 -> tr("Aujourd'hui : rien de prévu")
                            1 -> tr("Aujourd'hui : 1 événement")
                            else -> tr("Aujourd'hui : %s événements", it)
                        }
                    },
                    0,
                    false
                ) {
                    context.safeStart(
                        Intent(
                            Intent.ACTION_VIEW,
                            CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
                                .appendPath(Calendar.getInstance().timeInMillis.toString()).build()
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountRow(
    glyph: Glyph,
    title: String,
    subtitle: String?,
    unread: Int,
    selected: Boolean,
    newMark: Boolean = false,
    iconPackage: String? = null,
    peeked: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .background(
                when {
                    peeked -> Color(0xFF4A2A60)
                    selected -> Selected
                    else -> Color.Transparent
                }
            )
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.width(76.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val mark = Modifier.newMark(newMark && unread > 0)
            if (iconPackage != null) PackageIcon(iconPackage, mark.size(30.dp)) else BbGlyph(glyph, Color.White, 26.dp, mark)
            if (unread > 0) {
                Text(
                    text = "$unread",
                    color = Color.White,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    modifier = Modifier
                        .padding(top = 3.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF2E2E2E))
                        .padding(horizontal = 7.dp, vertical = 1.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(text = title, color = Color.White, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrEmpty() && subtitle != title) {
                Text(
                    text = subtitle,
                    color = if (selected) Color.White else Color(0xFFA8A8A8),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Glisser le doigt de haut en bas sur les comptes montre l'aperçu de celui qui est dessous.
 * Le geste est pris avant la liste : il ne fait ni défiler à la main ni ouvrir de compte.
 * Près du haut ou du bas, la liste défile toute seule pour atteindre les autres comptes.
 */
private fun Modifier.peekGesture(
    listState: androidx.compose.foundation.lazy.LazyListState,
    scope: kotlinx.coroutines.CoroutineScope,
    onPeek: (key: String?, low: Boolean) -> Unit
): Modifier = pointerInput(listState) {
    val slop = viewConfiguration.touchSlop
    val edge = 56.dp.toPx()
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var claimed = false
        var y = down.position.y
        var autoScroll: kotlinx.coroutines.Job? = null
        fun keyAt(pos: Float): String? = listState.layoutInfo.visibleItemsInfo
            .firstOrNull { pos >= it.offset && pos < it.offset + it.size }?.key as? String
        fun report() {
            val key = keyAt(y)?.takeIf { it != "agenda" }
            onPeek(key, y > size.height / 2f)
        }
        try {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                val total = change.position - down.position
                if (!claimed) {
                    if (kotlin.math.abs(total.x) > slop && kotlin.math.abs(total.x) > kotlin.math.abs(total.y)) break
                    if (kotlin.math.abs(total.y) > slop) claimed = true
                }
                if (!claimed) continue
                change.consume()
                y = change.position.y
                report()
                val speed = when {
                    y < edge -> -(edge - y) / 4f
                    y > size.height - edge -> (y - (size.height - edge)) / 4f
                    else -> 0f
                }
                autoScroll?.cancel()
                autoScroll = if (speed == 0f) null else scope.launch {
                    while (true) {
                        listState.scrollBy(speed)
                        report()
                        kotlinx.coroutines.delay(16)
                    }
                }
            }
        } finally {
            autoScroll?.cancel()
            if (claimed) onPeek(null, false)
        }
    }
}

// ---------- Barre du bas ----------

@Composable
private fun HubBar(
    accountsOpen: Boolean,
    canClear: Boolean,
    onAccounts: () -> Unit,
    onSearch: () -> Unit,
    onOptions: () -> Unit
) {
    val context = LocalContext.current
    var compose by remember { mutableStateOf(false) }
    var more by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().height(Bb10DockHeight).background(Bar),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BarButton(Glyph.MENU, "Hub", accountsOpen, Modifier.weight(1f), onAccounts)
        BarButton(Glyph.SEARCH, tr("Rechercher"), false, Modifier.weight(1f), onSearch)
        Box(modifier = Modifier.weight(1f)) {
            BarButton(Glyph.COMPOSE, tr("Écrire"), false, Modifier.fillMaxWidth()) { compose = true }
            DropdownMenu(expanded = compose, onDismissRequest = { compose = false }, containerColor = Bar) {
                MenuLine(tr("Nouveau mail")) {
                    compose = false
                    context.safeStart(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")))
                }
                MenuLine(tr("Nouveau message texte")) {
                    compose = false
                    context.safeStart(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")))
                }
            }
        }
        Box(modifier = Modifier.width(64.dp)) {
            BarButton(Glyph.MORE, null, false, Modifier.fillMaxWidth()) { more = true }
            DropdownMenu(expanded = more, onDismissRequest = { more = false }, containerColor = Bar) {
                if (canClear) MenuLine(tr("Tout effacer")) { more = false; HubStore.clearAll() }
                MenuLine(tr("Tout marquer comme lu")) { more = false; HubStore.markAllRead() }
                MenuLine(tr("Options")) { more = false; onOptions() }
            }
        }
    }
}

@Composable
private fun BarButton(glyph: Glyph, label: String?, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val tint = if (selected) LightViolet else Color.White
    Column(
        modifier = modifier
            .height(Bb10DockHeight)
            .clickable(onClickLabel = label ?: tr("Plus d'actions"), onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        BbGlyph(glyph, tint, 22.dp)
        if (label != null) {
            Text(text = label, color = tint, fontSize = 11.sp, lineHeight = 14.sp, modifier = Modifier.padding(top = 3.dp))
        }
    }
}

private fun Context.safeStart(intent: Intent) {
    try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
        Toast.makeText(this, tr("Aucune application pour ça"), Toast.LENGTH_SHORT).show()
    }
}
