package com.example.bb10launcher.ui.screens

import com.example.bb10launcher.tr
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.example.bb10launcher.HubItem
import com.example.bb10launcher.data.AppItem
import com.example.bb10launcher.groupByKind
import com.example.bb10launcher.ui.components.BbCloseIcon
import com.example.bb10launcher.ui.components.Bb10TopBar
import com.example.bb10launcher.ui.components.BbGlyph
import com.example.bb10launcher.ui.theme.BbBlue

/** Cadres actifs : le Hub puis les dernières applis utilisées, en 2x2, avec les compteurs de non lus à gauche. */
@Composable
fun Bb10FramesScreen(
    packages: List<String>,
    appsByPackage: Map<String, AppItem>,
    hubItems: List<HubItem>,
    readKeys: Set<String>,
    subtitleFor: (String) -> String?,
    hasUsageAccess: Boolean,
    onGrantAccess: () -> Unit,
    onLaunch: (String) -> Unit,
    onClose: (String) -> Unit,
    onOpenHub: () -> Unit
) {
    val groups = remember(hubItems, readKeys) {
        groupByKind(hubItems.filter { !it.isOngoing && it.key !in readKeys })
    }
    Column(modifier = Modifier.fillMaxSize()) {
        Bb10TopBar()
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
        // Écran allongé (20:9…) : colonne des compteurs et marge droite plus fines, et plus de rangées,
        // pour que les cadres ne soient pas de hautes bandes étroites. Écran presque carré (Titan) : inchangé.
        val tall = maxHeight > maxWidth * 1.5f
        val countersWidth = if (tall) 60.dp else 76.dp
        val endPadding = if (tall) 14.dp else 48.dp
        // Écran large (tablette, pliable, paysage) : 3 ou 4 colonnes au lieu de 2
        val gridWidth = maxWidth - countersWidth - endPadding
        val frameColumns = (gridWidth / 180.dp).toInt().coerceIn(2, 4)
        // Autant de rangées que la hauteur permet pour des cadres un peu plus hauts que larges (2 au minimum)
        val frameWidth = (gridWidth - 18.dp * (frameColumns - 1)) / frameColumns
        val frameRows = ((maxHeight - 24.dp + 18.dp) / (frameWidth * 1.3f + 18.dp)).roundToInt().coerceIn(2, 4)
        Row(modifier = Modifier.fillMaxSize()) {
            // Compteurs : commencent sous la caméra
            Column(
                modifier = Modifier
                    .width(countersWidth)
                    .fillMaxHeight()
                    .padding(top = 44.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                groups.forEach { g ->
                    Column(
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenHub),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        BbGlyph(g.kind.glyph, Color.White, 25.dp)
                        Text(text = "${g.count}", color = Color.White, fontSize = 13.sp)
                    }
                }
            }
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxHeight().padding(end = endPadding)) {
                val cell = (maxHeight - 14.dp - 18.dp * (frameRows - 1) - 10.dp) / frameRows
                LazyVerticalGrid(
                    columns = GridCells.Fixed(frameColumns),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    contentPadding = PaddingValues(top = 14.dp, bottom = 10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(key = "hub") {
                        Frame("Hub", Modifier.height(cell), onClick = onOpenHub) { HubPreview(hubItems, readKeys) }
                    }
                    if (!hasUsageAccess) {
                        item(key = "access") {
                            Frame(tr("Applis récentes"), Modifier.height(cell), onClick = onGrantAccess) {
                                Box(Modifier.fillMaxSize().background(Color(0xFF202020)), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = tr("Touchez pour autoriser l'accès aux données d'utilisation"),
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        }
                    }
                    items(packages, key = { it }) { pkg ->
                        val app = appsByPackage[pkg] ?: return@items
                        val last = hubItems.firstOrNull { it.packageName == pkg }
                        Frame(
                            app.label,
                            Modifier.height(cell),
                            onClick = { onLaunch(pkg) },
                            onClose = { onClose(pkg) }
                        ) { AppPreview(app, last, subtitleFor(pkg)) }
                    }
                }
            }
        }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Frame(
    label: String,
    modifier: Modifier,
    onClick: () -> Unit,
    onClose: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF1A1A1A))
            .combinedClickable(onClick = onClick, onLongClick = onClose)
    ) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) { content() }
        Row(
            modifier = Modifier.fillMaxWidth().height(32.dp).background(Color(0xFF1A1A1A)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = Color.White,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 9.dp)
            )
            if (onClose != null) {
                Box(
                    modifier = Modifier.width(42.dp).fillMaxHeight().clickable(onClickLabel = tr("Retirer"), onClick = onClose),
                    contentAlignment = Alignment.Center
                ) { BbCloseIcon(color = Color(0xFFB0B0B0), size = 14.dp) }
            }
        }
    }
}

@Composable
private fun HubPreview(items: List<HubItem>, readKeys: Set<String>) {
    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF3F1E6))) {
        Box(Modifier.fillMaxWidth().height(26.dp).background(Bb10HubHeader), contentAlignment = Alignment.CenterStart) {
            Text(text = "Hub", color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp))
        }
        if (items.isEmpty()) {
            Text(text = tr("Rien de nouveau"), color = Color(0xFF6A6A6A), fontSize = 12.sp, modifier = Modifier.padding(8.dp))
        }
        items.take(5).forEach { item ->
            Text(
                text = item.title,
                color = Color(0xFF1E1E1E),
                fontSize = 11.sp,
                fontWeight = if (item.key !in readKeys) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp)
            )
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(Color(0xFFD2CFC0)))
        }
    }
}

/** Android ne donne pas l'image des autres applis : couleur de l'icône, dernière notification ou dernière utilisation. */
@Composable
private fun AppPreview(app: AppItem, last: HubItem?, usedAgo: String?) {
    val tint = remember(app.packageName) { averageColor(app.iconBitmap) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(tint, tint.copy(red = tint.red * 0.4f, green = tint.green * 0.4f, blue = tint.blue * 0.4f))))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(bitmap = app.iconBitmap, contentDescription = null, modifier = Modifier.size(if (last != null) 46.dp else 62.dp))
        Spacer(Modifier.height(8.dp))
        if (last != null) {
            Text(last.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(last.text, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, lineHeight = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        } else if (usedAgo != null) {
            Text(text = usedAgo, color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
        }
    }
}

private fun averageColor(icon: ImageBitmap): Color = try {
    val b = icon.asAndroidBitmap()
    var r = 0L
    var g = 0L
    var bl = 0L
    var n = 0L
    for (x in 0 until b.width step 8) for (y in 0 until b.height step 8) {
        val p = b.getPixel(x, y)
        if ((p ushr 24) > 200) {
            r += (p shr 16) and 0xFF
            g += (p shr 8) and 0xFF
            bl += p and 0xFF
            n++
        }
    }
    // Un peu assombri pour que le texte blanc reste lisible sur les icônes claires
    if (n == 0L) BbBlue else Color((r / n * 0.6f / 255f), (g / n * 0.6f / 255f), (bl / n * 0.6f / 255f))
} catch (_: Exception) {
    Color(0xFF2A2A2A)
}
