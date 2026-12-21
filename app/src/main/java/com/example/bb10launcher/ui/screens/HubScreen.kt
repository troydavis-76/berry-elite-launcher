package com.example.bb10launcher.ui.screens

import com.example.bb10launcher.tr
import com.example.bb10launcher.ui.components.cutoutSafe
import android.app.ActivityOptions
import android.app.Notification
import android.app.RemoteInput
import android.os.Bundle
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.text.format.DateUtils
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import com.example.bb10launcher.data.HubExtras
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bb10launcher.HubItem
import com.example.bb10launcher.HubNotificationListenerService
import com.example.bb10launcher.HubStore
import com.example.bb10launcher.data.AppItem
import com.example.bb10launcher.ui.theme.BbBlack
import com.example.bb10launcher.ui.theme.BbBlue
import com.example.bb10launcher.ui.theme.BbBorder
import com.example.bb10launcher.ui.theme.BbHubRed
import com.example.bb10launcher.ui.theme.BbSurface
import com.example.bb10launcher.ui.theme.BbSurfaceElevated
import com.example.bb10launcher.ui.theme.BbTextMuted
import com.example.bb10launcher.ui.theme.BbTextPrimary
import com.example.bb10launcher.ui.theme.BbTextSecondary

private enum class HubFilter(private val french: String) {
    ALL("Tous"),
    UNREAD("Non lus"),
    MESSAGES("Messages");

    val label: String get() = tr(french)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HubScreen(
    appsByPackage: Map<String, AppItem>,
    showOngoing: Boolean,
    onLaunchApp: (String) -> Unit,
    onReplyFocusChanged: (Boolean) -> Unit = {},
    defaultUnreadOnly: Boolean = false,
    showAgenda: Boolean = false,
    longPressEnabled: Boolean = true,
    nightActive: Boolean = false,
    nightEndHour: Int = 7
) {
    val context = LocalContext.current
    val allItems by HubStore.items.collectAsStateWithLifecycle()
    val readKeys by HubStore.readKeys.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasAccess by remember { mutableStateOf(isNotificationAccessEnabled(context)) }
    var selectedFilter by remember(defaultUnreadOnly) {
        mutableStateOf(if (defaultUnreadOnly) HubFilter.UNREAD else HubFilter.ALL)
    }
    var selectedAppPkg by remember { mutableStateOf<String?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasAccess = isNotificationAccessEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val pinnedIds = HubExtras.pinned.value
    val mutedIds = HubExtras.muted.value
    val nightOverride = HubExtras.nightOverride.value
    val nightFiltering = nightActive && !nightOverride
    var menuItem by remember { mutableStateOf<HubItem?>(null) }
    val hiddenAtNight = remember(allItems, showOngoing, mutedIds, nightFiltering, pinnedIds) {
        if (!nightFiltering) 0 else {
            val base = if (showOngoing) allItems else allItems.filterNot { it.isOngoing }
            HubExtras.filterForHub(base, false).size - HubExtras.filterForHub(base, true).size
        }
    }
    val visibleBaseItems = remember(allItems, showOngoing, pinnedIds, mutedIds, nightFiltering) {
        HubExtras.filterForHub(
            if (showOngoing) allItems else allItems.filterNot { it.isOngoing },
            nightFiltering
        )
    }

    val unreadCount = remember(visibleBaseItems, readKeys) {
        visibleBaseItems.count { it.key !in readKeys }
    }

    val activeAppSources = remember(visibleBaseItems) {
        visibleBaseItems
            .groupBy { it.packageName }
            .entries
            .sortedByDescending { it.value.size }
            .map { it.key to it.value.first().appLabel }
    }

    val filteredItems = remember(visibleBaseItems, readKeys, selectedFilter, selectedAppPkg) {
        visibleBaseItems.filter { item ->
            val matchesFilter = when (selectedFilter) {
                HubFilter.ALL -> true
                HubFilter.UNREAD -> item.key !in readKeys
                HubFilter.MESSAGES -> item.category == Notification.CATEGORY_MESSAGE ||
                    item.category == Notification.CATEGORY_EMAIL ||
                    item.category == Notification.CATEGORY_SOCIAL
            }
            val matchesApp = selectedAppPkg == null || item.packageName == selectedAppPkg
            matchesFilter && matchesApp
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
    ) {
        // En-tête du Hub
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .cutoutSafe()
                .padding(vertical = 6.dp)
                // Hauteur fixe même sans bouton : les filtres restent sous la caméra
                .heightIn(min = 38.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Titan Elite Hub",
                    color = BbTextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 0.5.sp
                )
                if (unreadCount > 0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(2.dp))
                            .background(BbHubRed)
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = unreadCount.toString(),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (allItems.any { !it.isOngoing }) {
                    HubActionPill(
                        label = tr("Tout effacer"),
                        accent = BbBlue,
                        onClick = { HubStore.clearAll() }
                    )
                }
                // L'accès ne s'affiche que s'il manque (sinon : Options > Titan Elite Hub)
                if (!hasAccess) {
                    HubActionPill(
                        label = tr("Activer"),
                        accent = BbHubRed,
                        onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    )
                }
            }
        }

        // Barre de filtres horizontale
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                // Descend sous la caméra selfie (le titre, lui, reste en haut)
                .padding(top = 26.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HubFilter.entries.forEach { filter ->
                val selected = selectedAppPkg == null && selectedFilter == filter
                HubFilterChip(
                    label = filter.label,
                    selected = selected,
                    onClick = {
                        selectedAppPkg = null
                        selectedFilter = filter
                    }
                )
            }
        }

        Row(modifier = Modifier.fillMaxSize()) {
        // Colonne des comptes : une icône par appli, avec son compteur de non lus
        HubAccountsColumn(
            sources = activeAppSources,
            appsByPackage = appsByPackage,
            unreadByPackage = remember(visibleBaseItems, readKeys) {
                visibleBaseItems.filter { it.key !in readKeys }
                    .groupingBy { it.packageName }.eachCount()
            },
            totalUnread = unreadCount,
            selectedPkg = selectedAppPkg,
            onSelect = { selectedAppPkg = it }
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
        val pendingClear by HubStore.pendingClear.collectAsStateWithLifecycle()
        if (pendingClear.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(BbSurfaceElevated)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (pendingClear.size > 1) tr("%s notifications effacées", pendingClear.size) else tr("1 notification effacée"),
                    color = BbTextPrimary,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )
                HubActionPill(label = tr("Annuler"), accent = BbBlue, onClick = { HubStore.undoClearAll() })
            }
        }
        if (showAgenda) HubAgendaStrip()
        if (nightActive) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(BbSurface)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (nightOverride) {
                        tr("Mode nuit (tout est affiché)")
                    } else {
                        tr("Mode nuit jusqu'à %sh : seules les conversations épinglées", nightEndHour) +
                            if (hiddenAtNight > 0) tr(" (%s masquées)", hiddenAtNight) else ""
                    },
                    color = BbTextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.weight(1f)
                )
                HubActionPill(
                    label = if (nightOverride) tr("Filtrer") else tr("Voir tout"),
                    accent = BbBlue,
                    onClick = { HubExtras.nightOverride.value = !nightOverride }
                )
            }
        }
        if (!hasAccess) {
            Surface(
                color = BbSurfaceElevated,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BbBlue.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .clickable {
                        context.startActivity(
                            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = tr("Accès aux notifications requis"),
                        color = BbBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = tr("Touchez ici puis activez Berry Elite Launcher pour alimenter le Hub en temps réel."),
                        color = BbTextPrimary,
                        fontSize = 13.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (filteredItems.isEmpty()) {
            Surface(
                color = BbSurface,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BbBorder, RoundedCornerShape(10.dp))
            ) {
                Text(
                    text = if (visibleBaseItems.isEmpty()) {
                        tr("Aucune notification récente dans le Hub.")
                    } else {
                        tr("Aucun élément pour ce filtre.")
                    },
                    color = BbTextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            val listState = rememberLazyListState()
            val topKey = filteredItems.firstOrNull()?.key
            LaunchedEffect(topKey) {
                if (topKey != null && listState.firstVisibleItemIndex <= 1) {
                    listState.scrollToItem(0)
                }
            }
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(1.dp),
                contentPadding = PaddingValues(top = 2.dp, bottom = 12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredItems, key = { it.key }) { item ->
                    val isUnread = item.key !in readKeys
                    val appItem = appsByPackage[item.packageName]
                    val dismissState = rememberSwipeToDismissBoxState()
                    LaunchedEffect(dismissState.currentValue) {
                        if (dismissState.currentValue == SwipeToDismissBoxValue.StartToEnd ||
                            dismissState.currentValue == SwipeToDismissBoxValue.EndToStart
                        ) {
                            HubStore.dismiss(item.key)
                        }
                    }

                    SwipeToDismissBox(
                        state = dismissState,
                        backgroundContent = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(BbHubRed.copy(alpha = 0.25f))
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Text(
                                    text = tr("Effacer"),
                                    color = BbHubRed,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    ) {
                        HubNotificationCard(
                            item = item,
                            appItem = appItem,
                            isUnread = isUnread,
                            onReply = if (item.replyAction != null) {
                                { message -> sendHubReply(context, item, message) }
                            } else {
                                null
                            },
                            onReplyFocusChanged = onReplyFocusChanged,
                            isPinned = HubExtras.conversationId(item) in pinnedIds,
                            onLongClick = if (longPressEnabled) {
                                { menuItem = item }
                            } else {
                                null
                            },
                            onClick = {
                                openHubItem(context, item, onLaunchApp)
                                if (item.isOngoing) {
                                    HubStore.markRead(item.key)
                                } else {
                                    // Comme dans le volet Android : une notification ouverte disparaît
                                    HubStore.dismiss(item.key)
                                }
                            }
                        )
                    }
                }
            }
        }
        }
        }
    }
    menuItem?.let { HubConversationMenu(it) { menuItem = null } }
}

@Composable
internal fun HubConversationMenu(item: HubItem, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val pinned = HubExtras.isPinned(item)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BbSurfaceElevated,
        title = {
            Text(
                text = item.title,
                color = BbTextPrimary,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = item.appLabel.uppercase(), color = BbBlue, fontSize = 10.sp, letterSpacing = 1.sp)
                HubMenuRow(if (pinned) tr("Désépingler") else tr("Épingler en haut du Hub")) {
                    HubExtras.togglePinned(context, item)
                    onDismiss()
                }
                HubMenuRow(tr("Mettre en sourdine (ne plus l'afficher)"), BbHubRed) {
                    HubExtras.mute(context, item)
                    onDismiss()
                }
                HubMenuRow(tr("Marquer comme lu")) {
                    HubStore.markRead(item.key)
                    onDismiss()
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(tr("Fermer"), color = BbBlue) }
        }
    )
}

@Composable
private fun HubMenuRow(label: String, color: Color = BbTextPrimary, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(2.dp))
            .background(BbSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp)
    ) {
        Text(text = label, color = color, fontSize = 13.sp)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HubNotificationCard(
    item: HubItem,
    appItem: AppItem?,
    isUnread: Boolean,
    onReply: ((String) -> Boolean)?,
    onReplyFocusChanged: (Boolean) -> Unit,
    isPinned: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val timeText = com.example.bb10launcher.ui.components.rememberTimeAgo(item.timestamp)

    val interaction = remember { MutableInteractionSource() }
    Surface(
        color = if (isUnread) BbSurfaceElevated else BbSurface.copy(alpha = 0.6f),
        shape = RoundedCornerShape(2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Barre verticale signature BB10 pour les messages non lus
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(if (isUnread) BbBlue else Color.Transparent)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top
            ) {
                if (appItem != null) {
                    Image(
                        bitmap = appItem.iconBitmap,
                        contentDescription = item.appLabel,
                        modifier = Modifier.size(30.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(BbBlue.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = item.appLabel.take(1).uppercase(),
                            color = BbBlue,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isPinned) {
                            Text(
                                text = tr("ÉPINGLÉ · "),
                                color = BbBlue,
                                fontSize = 10.sp,
                                letterSpacing = 1.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = item.appLabel.uppercase(),
                            color = if (isUnread) BbBlue else BbTextMuted,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = timeText,
                            color = BbTextMuted,
                            fontSize = 10.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = item.title,
                        color = BbTextPrimary,
                        fontSize = 14.sp,
                        fontWeight = if (isUnread) FontWeight.Bold else FontWeight.Light,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (item.messages.size > 1) {
                        // Plusieurs messages reçus : on les montre tous (les 6 derniers)
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = tr("%s MESSAGES", item.messages.size),
                            color = BbTextMuted,
                            fontSize = 9.sp,
                            letterSpacing = 1.sp
                        )
                        item.messages.takeLast(6).forEach { line ->
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = line,
                                color = BbTextSecondary,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else if (item.text.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.text,
                            color = BbTextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    HubQuickActions(item, onReply, onReplyFocusChanged)
                }
            }
        }
    }
}

/** Répondre / Lu / Supprimer sous un message (ancien et nouveau Hub). */
@Composable
internal fun HubQuickActions(
    item: HubItem,
    onReply: ((String) -> Boolean)?,
    onReplyFocusChanged: (Boolean) -> Unit,
    accent: Color = BbBlue
) {
    val context = LocalContext.current
    var replyOpen by remember(item.key) { mutableStateOf(false) }
    var replyText by remember(item.key) { mutableStateOf("") }
    var replyStatus by remember(item.key) { mutableStateOf<String?>(null) }
    val replyFocus = remember { FocusRequester() }
    val sendReply: () -> Unit = {
        val msg = replyText.trim()
        if (msg.isNotEmpty() && onReply != null) {
            if (onReply(msg)) {
                replyText = ""
                replyOpen = false
                onReplyFocusChanged(false)
                replyStatus = tr("Envoyé ✓")
            } else {
                replyStatus = tr("Échec de l'envoi")
            }
        }
    }
    val hasQuick = item.readAction != null || item.deleteAction != null
    if (onReply != null || hasQuick) {
        Spacer(modifier = Modifier.height(6.dp))
        if (!replyOpen) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onReply != null) {
                    HubActionPill(
                        label = tr("↩ Répondre"),
                        accent = accent,
                        onClick = {
                            replyOpen = true
                            replyStatus = null
                        }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                item.readAction?.let { action ->
                    HubActionPill(
                        label = tr("✓ Lu"),
                        accent = BbTextPrimary,
                        onClick = {
                            if (fireHubAction(context, item, action)) {
                                // L'appli retire elle-même sa notif une fois l'action faite
                                HubStore.markRead(item.key)
                            } else {
                                replyStatus = tr("Échec")
                            }
                        }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                item.deleteAction?.let { action ->
                    val isArchive = action.semanticAction ==
                        android.app.Notification.Action.SEMANTIC_ACTION_ARCHIVE ||
                        action.title?.toString()?.lowercase()?.contains("archiv") == true
                    HubActionPill(
                        label = if (isArchive) tr("Archiver") else tr("🗑 Supprimer"),
                        accent = BbHubRed,
                        onClick = {
                            if (fireHubAction(context, item, action)) {
                                // L'appli retire elle-même sa notif une fois l'action faite
                                HubStore.markRead(item.key)
                            } else {
                                replyStatus = tr("Échec")
                            }
                        }
                    )
                }
                replyStatus?.let {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = it, color = BbTextSecondary, fontSize = 11.sp)
                }
            }
        } else {
            LaunchedEffect(Unit) {
                try {
                    replyFocus.requestFocus()
                } catch (_: Exception) {
                }
            }
            DisposableEffect(Unit) {
                onDispose { onReplyFocusChanged(false) }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = replyText,
                    onValueChange = { replyText = autoCapitalizeSentences(it) },
                    textStyle = TextStyle(color = BbTextPrimary, fontSize = 13.sp),
                    cursorBrush = SolidColor(accent),
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Send,
                        capitalization = KeyboardCapitalization.Sentences
                    ),
                    keyboardActions = KeyboardActions(onSend = { sendReply() }),
                    maxLines = 4,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(BbBlack)
                        .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 7.dp)
                        .focusRequester(replyFocus)
                        .onFocusChanged { onReplyFocusChanged(it.isFocused) }
                        .onPreviewKeyEvent { ev ->
                            val code = ev.nativeKeyEvent.keyCode
                            if (ev.type == KeyEventType.KeyDown &&
                                code == android.view.KeyEvent.KEYCODE_ENTER &&
                                !ev.nativeKeyEvent.isShiftPressed
                            ) {
                                sendReply()
                                true
                            } else if (ev.type == KeyEventType.KeyDown &&
                                code == android.view.KeyEvent.KEYCODE_ESCAPE
                            ) {
                                replyOpen = false
                                onReplyFocusChanged(false)
                                true
                            } else {
                                false
                            }
                        },
                    decorationBox = { inner ->
                        if (replyText.isEmpty()) {
                            Text(tr("Votre réponse…"), color = BbTextMuted, fontSize = 13.sp)
                        }
                        inner()
                    }
                )
                Spacer(modifier = Modifier.width(6.dp))
                HubActionPill(label = tr("Envoyer"), accent = accent, onClick = sendReply)
                Spacer(modifier = Modifier.width(4.dp))
                HubActionPill(
                    label = "✕",
                    accent = BbTextSecondary,
                    onClick = {
                        replyOpen = false
                        onReplyFocusChanged(false)
                    }
                )
            }
            replyStatus?.let {
                Spacer(modifier = Modifier.height(3.dp))
                Text(text = it, color = BbHubRed, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun HubActionPill(
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(2.dp))
            .background(BbSurfaceElevated)
            .border(0.5.dp, BbBorder, RoundedCornerShape(2.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun HubFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(2.dp))
            .background(if (selected) BbBlue else BbSurface)
            .border(0.5.dp, if (selected) BbBlue else BbBorder, RoundedCornerShape(2.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = label.uppercase(),
            color = if (selected) BbBlack else BbTextSecondary,
            fontSize = 10.sp,
            letterSpacing = 1.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun HubAccountsColumn(
    sources: List<Pair<String, String>>,
    appsByPackage: Map<String, AppItem>,
    unreadByPackage: Map<String, Int>,
    totalUnread: Int,
    selectedPkg: String?,
    onSelect: (String?) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .width(50.dp)
            .fillMaxHeight()
            .background(BbSurface.copy(alpha = 0.55f)),
        contentPadding = PaddingValues(vertical = 4.dp)
    ) {
        item(key = "all") {
            HubAccountEntry(
                selected = selectedPkg == null,
                unread = totalUnread,
                onClick = { onSelect(null) }
            ) {
                Text(
                    text = "≡",
                    color = if (selectedPkg == null) BbBlue else BbTextSecondary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Light
                )
            }
        }
        items(sources, key = { it.first }) { (pkg, label) ->
            val app = appsByPackage[pkg]
            HubAccountEntry(
                selected = selectedPkg == pkg,
                unread = unreadByPackage[pkg] ?: 0,
                onClick = { onSelect(if (selectedPkg == pkg) null else pkg) }
            ) {
                if (app != null) {
                    Image(
                        bitmap = app.iconBitmap,
                        contentDescription = label,
                        modifier = Modifier.size(28.dp)
                    )
                } else {
                    Text(
                        text = label.take(1).uppercase(),
                        color = BbTextSecondary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun HubAccountEntry(
    selected: Boolean,
    unread: Int,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .background(if (selected) BbSurfaceElevated else Color.Transparent)
            .clickable(onClick = onClick)
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(BbBlue)
            )
        }
        Box(modifier = Modifier.align(Alignment.Center)) { icon() }
        if (unread > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(BbHubRed)
                    .padding(horizontal = 3.dp)
            ) {
                Text(
                    text = if (unread > 99) "99+" else unread.toString(),
                    color = Color.White,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/** Majuscule en début de message et après . ! ? (marche aussi avec le clavier physique). */
fun autoCapitalizeSentences(text: String): String {
    if (text.isEmpty()) return text
    val sb = StringBuilder(text)
    var startOfSentence = true
    for (i in sb.indices) {
        val c = sb[i]
        when {
            c.isLetter() -> {
                if (startOfSentence && c.isLowerCase()) sb.setCharAt(i, c.uppercaseChar())
                startOfSentence = false
            }
            c == '.' || c == '!' || c == '?' || c == '\n' -> startOfSentence = true
            c.isWhitespace() -> Unit
            else -> startOfSentence = false
        }
    }
    return sb.toString()
}

fun openHubItem(
    context: Context,
    item: HubItem,
    fallbackLaunch: (String) -> Unit
) {
    val intent = item.contentIntent
    if (intent != null) {
        try {
            val options = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ActivityOptions.makeBasic().apply {
                    val mode = if (Build.VERSION.SDK_INT >= 36) {
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS
                    } else {
                        @Suppress("DEPRECATION")
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                    }
                    setPendingIntentBackgroundActivityStartMode(mode)
                }.toBundle()
            } else {
                null
            }
            if (options != null) {
                intent.send(context, 0, null, null, null, null, options)
            } else {
                intent.send()
            }
            return
        } catch (e: Exception) {
            Log.w("BB10Hub", "contentIntent send failed for ${item.packageName}: ${e.message}", e)
        }
    } else {
        Log.w("BB10Hub", "contentIntent is null for ${item.packageName} (${item.key})")
    }
    fallbackLaunch(item.packageName)
}

/** Déclenche une action simple de la notification (Marquer comme lu, Supprimer…). */
fun fireHubAction(context: Context, item: HubItem, action: android.app.Notification.Action): Boolean {
    return try {
        // Autorise l'appli à ouvrir une fenêtre (ex. confirmation de suppression de Thunderbird)
        val options = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ActivityOptions.makeBasic().apply {
                val mode = if (Build.VERSION.SDK_INT >= 36) {
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS
                } else {
                    @Suppress("DEPRECATION")
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                }
                setPendingIntentBackgroundActivityStartMode(mode)
            }.toBundle()
        } else {
            null
        }
        action.actionIntent.send(context, 0, Intent(), null, null, null, options)
        true
    } catch (e: Exception) {
        Log.w("BB10Hub", "action '${action.title}' failed for ${item.packageName}: ${e.message}", e)
        false
    }
}

/** Envoie une réponse via l'action « Répondre » de la notification (WhatsApp, SMS, Telegram…). */
fun sendHubReply(context: Context, item: HubItem, message: String): Boolean {
    val action = item.replyAction ?: return false
    val inputs = action.remoteInputs ?: return false
    return try {
        val fillIn = Intent()
        val results = Bundle()
        inputs.forEach { input ->
            if (input.allowFreeFormInput) results.putCharSequence(input.resultKey, message)
        }
        RemoteInput.addResultsToIntent(inputs, fillIn, results)
        RemoteInput.setResultsSource(fillIn, RemoteInput.SOURCE_FREE_FORM_INPUT)
        action.actionIntent.send(context, 0, fillIn)
        true
    } catch (e: Exception) {
        Log.w("BB10Hub", "reply failed for ${item.packageName}: ${e.message}", e)
        false
    }
}

fun isNotificationAccessEnabled(context: Context): Boolean {
    val flat = Settings.Secure.getString(
        context.contentResolver,
        "enabled_notification_listeners"
    ) ?: return false
    val cn = ComponentName(context, HubNotificationListenerService::class.java)
    return flat.split(":").any {
        ComponentName.unflattenFromString(it) == cn
    }
}
