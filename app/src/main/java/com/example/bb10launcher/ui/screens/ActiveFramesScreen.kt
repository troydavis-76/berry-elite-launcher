package com.example.bb10launcher.ui.screens

import com.example.bb10launcher.Lang
import com.example.bb10launcher.tr
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bb10launcher.HubItem
import com.example.bb10launcher.data.AppItem
import com.example.bb10launcher.data.LauncherPrefs
import com.example.bb10launcher.ui.components.BbCloseIcon
import com.example.bb10launcher.ui.theme.BbBlack
import com.example.bb10launcher.ui.theme.BbBlue
import com.example.bb10launcher.ui.theme.BbBorder
import com.example.bb10launcher.ui.theme.BbHubRed
import com.example.bb10launcher.ui.theme.BbSurface
import com.example.bb10launcher.ui.theme.BbSurfaceElevated
import com.example.bb10launcher.ui.theme.BbTextMuted
import com.example.bb10launcher.ui.theme.BbTextPrimary
import com.example.bb10launcher.ui.theme.BbTextSecondary
import kotlinx.coroutines.delay
import java.util.Date

@Composable
fun ActiveFramesScreen(
    apps: List<AppItem>,
    appsByPackage: Map<String, AppItem>,
    pinnedPackages: List<String>,
    recentPackages: List<String>,
    hubItems: List<HubItem>,
    readKeys: Set<String>,
    onLaunchApp: (String) -> Unit,
    onCloseFrame: (String) -> Unit,
    onTogglePinFrame: (String) -> Unit,
    onOpenAppGrid: () -> Unit,
    onPeekHub: () -> Unit,
    onOpenHub: () -> Unit
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    val timeStr = remember(nowMillis / 60_000L, com.example.bb10launcher.Lang.code) {
        Lang.dateFormat("HH:mm").format(Date(nowMillis))
    }
    val dateStr = remember(nowMillis / 60_000L, com.example.bb10launcher.Lang.code) {
        Lang.dateFormat("EEE d MMM").format(Date(nowMillis))
    }

    // Construire la liste des cadres actifs : épinglés d'abord, puis récents, sinon apps actives du Hub
    val framePackages = remember(pinnedPackages, recentPackages, apps, hubItems) {
        val combined = LinkedHashSet<String>()
        pinnedPackages.forEach { if (appsByPackage.containsKey(it)) combined.add(it) }
        recentPackages.forEach { if (appsByPackage.containsKey(it)) combined.add(it) }
        if (combined.size < 4 && apps.isNotEmpty()) {
            hubItems.forEach { item ->
                if (combined.size < 4 && appsByPackage.containsKey(item.packageName)) {
                    combined.add(item.packageName)
                }
            }
            apps.forEach { app ->
                if (combined.size < 4) {
                    combined.add(app.packageName)
                }
            }
        }
        combined.take(LauncherPrefs.MAX_FRAMES)
    }

    val gridState = rememberLazyGridState()
    LaunchedEffect(framePackages.firstOrNull()) {
        if (framePackages.isNotEmpty()) {
            gridState.scrollToItem(0)
        }
    }

    val unreadItems = remember(hubItems, readKeys) {
        hubItems.filter { it.key !in readKeys }
    }
    val latestUnread = unreadItems.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
    ) {
        // Bloc Horloge + Aperçu rapide du Hub (BB10 Peek)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = timeStr,
                    color = BbTextPrimary,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = dateStr,
                    color = BbTextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // Pilule Peek Hub
            Surface(
                color = BbSurfaceElevated,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .width(200.dp)
                    .border(
                        width = 1.dp,
                        color = if (unreadItems.isNotEmpty()) BbBlue.copy(alpha = 0.55f) else BbBorder,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable {
                        if (unreadItems.isNotEmpty()) onPeekHub() else onOpenHub()
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (unreadItems.isNotEmpty()) BbHubRed else BbTextMuted)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (unreadItems.isNotEmpty()) {
                                tr("%s non lu(s) · Peek", unreadItems.size)
                            } else {
                                tr("Hub à jour")
                            },
                            color = if (unreadItems.isNotEmpty()) BbBlue else BbTextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        if (latestUnread != null) {
                            Text(
                                text = "${latestUnread.appLabel}: ${latestUnread.title}",
                                color = BbTextPrimary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Grille 2 colonnes d'Active Frames (optimisée format 1080x1200)
        if (apps.isNotEmpty()) {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(2),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(top = 2.dp, bottom = 10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(framePackages, key = { it }) { pkg ->
                    val app = appsByPackage[pkg] ?: return@items
                    val isPinned = pinnedPackages.contains(pkg)
                    val appHubItems = remember(hubItems, pkg) {
                        hubItems.filter { it.packageName == pkg }
                    }
                    val appUnreadCount = remember(appHubItems, readKeys) {
                        appHubItems.count { it.key !in readKeys }
                    }
                    ActiveFrameCard(
                        app = app,
                        isPinned = isPinned,
                        latestNotification = appHubItems.firstOrNull(),
                        unreadCount = appUnreadCount,
                        onClick = { onLaunchApp(pkg) },
                        onLongClick = { onTogglePinFrame(pkg) },
                        onClose = { onCloseFrame(pkg) }
                    )
                }

                if (framePackages.size < LauncherPrefs.MAX_FRAMES) {
                    item(key = "add_frame_slot") {
                        Surface(
                            color = BbSurface.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1.32f)
                                .border(1.dp, BbBorder, RoundedCornerShape(14.dp))
                                .clickable(onClick = onOpenAppGrid)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "+",
                                    color = BbBlue,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Light
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = tr("Épingler une app"),
                                    color = BbTextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ActiveFrameCard(
    app: AppItem,
    isPinned: Boolean,
    latestNotification: HubItem?,
    unreadCount: Int,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        color = BbSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.32f)
            .border(
                width = 1.dp,
                color = if (unreadCount > 0) BbBlue.copy(alpha = 0.5f) else BbBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(BbSurfaceElevated, BbBlack)
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // En-tête du cadre actif
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Image(
                            bitmap = app.iconBitmap,
                            contentDescription = app.label,
                            modifier = Modifier
                                .size(20.dp)
                                .clip(RoundedCornerShape(5.dp))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = app.label,
                            color = BbTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (unreadCount > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(BbHubRed)
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = unreadCount.toString(),
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(BbSurface)
                                .clickable(onClick = onClose),
                            contentAlignment = Alignment.Center
                        ) {
                            BbCloseIcon(color = BbTextSecondary, size = 10.dp)
                        }
                    }
                }

                // Contenu en direct du cadre (notification récente ou icône centrée BB10)
                if (latestNotification != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(BbSurface.copy(alpha = 0.85f))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = latestNotification.title,
                            color = BbBlue,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (latestNotification.text.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = latestNotification.text,
                                color = BbTextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = app.iconBitmap,
                            contentDescription = null,
                            modifier = Modifier
                                .size(44.dp)
                                .alpha(0.75f)
                        )
                    }
                }

                // Pied discret du cadre
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isPinned) tr("ÉPINGLÉ") else tr("ACTIF"),
                        color = if (isPinned) BbBlue else BbTextMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                }
            }
        }
    }
}
