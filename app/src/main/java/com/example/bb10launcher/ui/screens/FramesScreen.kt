package com.example.bb10launcher.ui.screens

import com.example.bb10launcher.tr
import com.example.bb10launcher.ui.components.cutoutSafe
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bb10launcher.HubItem
import com.example.bb10launcher.data.AppItem
import com.example.bb10launcher.ui.components.bbPressEffect
import com.example.bb10launcher.ui.theme.BbBlack
import com.example.bb10launcher.ui.theme.BbBlue
import com.example.bb10launcher.ui.theme.BbBorder
import com.example.bb10launcher.ui.theme.BbHubRed
import com.example.bb10launcher.ui.theme.BbSurface
import com.example.bb10launcher.ui.theme.BbSurfaceElevated
import com.example.bb10launcher.ui.theme.BbTextMuted
import com.example.bb10launcher.ui.theme.BbTextPrimary
import com.example.bb10launcher.ui.theme.BbTextSecondary

/** Volet de cadres 2 colonnes (Récentes ou Favoris), style cadres actifs. */
@Composable
fun FramesScreen(
    title: String,
    packages: List<String>,
    appsByPackage: Map<String, AppItem>,
    hubItems: List<HubItem>,
    readKeys: Set<String>,
    subtitleFor: (String) -> String?,
    emptyText: String,
    emptyActionLabel: String? = null,
    onEmptyAction: (() -> Unit)? = null,
    onLaunch: (String) -> Unit,
    onLongPress: (String) -> Unit,
    compact: Boolean = false,
    columns: Int = if (compact) 4 else 2,
    widgetIds: List<Int> = emptyList(),
    onRemoveWidget: (Int) -> Unit = {},
    onAdd: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .cutoutSafe()
                .padding(start = 2.dp, top = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = BbTextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = 2.5.sp,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 6.dp)
            )
            if (onAdd != null) {
                Text(
                    text = tr("+ AJOUTER"),
                    color = BbBlue,
                    fontSize = 11.sp,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(2.dp))
                        .clickable(onClick = onAdd)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
        val visible = packages.filter { appsByPackage.containsKey(it) }
        if (visible.isEmpty() && widgetIds.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = emptyText,
                    color = BbTextMuted,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )
                if (emptyActionLabel != null && onEmptyAction != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = emptyActionLabel,
                        color = BbBlue,
                        fontSize = 12.sp,
                        letterSpacing = 1.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(2.dp))
                            .border(0.5.dp, BbBlue.copy(alpha = 0.6f), RoundedCornerShape(2.dp))
                            .clickable(onClick = onEmptyAction)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(visible, key = { it }) { pkg ->
                    val app = appsByPackage.getValue(pkg)
                    val appItems = remember(hubItems, pkg) { hubItems.filter { it.packageName == pkg } }
                    if (compact) {
                        CompactFrameCard(
                            app = app,
                            unreadCount = appItems.count { it.key !in readKeys },
                            subtitle = subtitleFor(pkg),
                            onClick = { onLaunch(pkg) },
                            onLongClick = { onLongPress(pkg) }
                        )
                        return@items
                    }
                    FrameCard(
                        app = app,
                        latest = appItems.firstOrNull(),
                        unreadCount = appItems.count { it.key !in readKeys },
                        subtitle = subtitleFor(pkg),
                        onClick = { onLaunch(pkg) },
                        onLongClick = { onLongPress(pkg) }
                    )
                }
                items(widgetIds, key = { "widget_$it" }, span = { GridItemSpan(maxLineSpan) }) { id ->
                    FavoriteWidgetCard(widgetId = id, onRemove = { onRemoveWidget(id) })
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FrameCard(
    app: AppItem,
    latest: HubItem?,
    unreadCount: Int,
    subtitle: String?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(3.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.25f)
            .bbPressEffect(interaction)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(BbSurfaceElevated, BbSurface)))
            .border(1.dp, if (unreadCount > 0) BbBlue.copy(alpha = 0.45f) else BbBorder, shape)
            .combinedClickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        if (latest != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 34.dp)
            ) {
                Text(
                    text = latest.title,
                    color = BbTextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (latest.text.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = latest.text,
                        color = BbTextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            Image(
                bitmap = app.iconBitmap,
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 22.dp)
                    .size(56.dp)
                    .alpha(0.9f)
            )
        }

        if (unreadCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(BbHubRed)
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            ) {
                Text(
                    text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(BbBlack.copy(alpha = 0.72f))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(bitmap = app.iconBitmap, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = app.label,
                color = BbTextPrimary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = subtitle, color = BbTextMuted, fontSize = 10.sp, maxLines = 1)
            }
        }
    }
}

/** Petit cadre (grille 4 colonnes) : icône, nom, temps écoulé, compteur. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CompactFrameCard(
    app: AppItem,
    unreadCount: Int,
    subtitle: String?,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(3.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.15f)
            .bbPressEffect(interaction)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(BbSurfaceElevated, BbSurface)))
            .border(0.5.dp, if (unreadCount > 0) BbBlue.copy(alpha = 0.5f) else BbBorder, shape)
            .combinedClickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(bitmap = app.iconBitmap, contentDescription = app.label, modifier = Modifier.size(40.dp))
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = app.label,
                color = BbTextPrimary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            if (subtitle != null) {
                Text(text = subtitle, color = BbTextMuted, fontSize = 9.sp, maxLines = 1)
            }
        }
        if (unreadCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(BbHubRed)
                    .padding(horizontal = 4.dp)
            ) {
                Text(
                    text = if (unreadCount > 9) "9+" else unreadCount.toString(),
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
