package com.example.bb10launcher.ui.screens

import com.example.bb10launcher.tr
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.bb10launcher.data.AppItem
import com.example.bb10launcher.ui.theme.BbBlue
import com.example.bb10launcher.ui.theme.BbHubRed
import com.example.bb10launcher.ui.theme.BbSurface
import com.example.bb10launcher.ui.theme.BbSurfaceElevated
import com.example.bb10launcher.ui.theme.BbTextMuted
import com.example.bb10launcher.ui.theme.BbTextPrimary
import com.example.bb10launcher.ui.theme.BbTextSecondary

/** Hôte unique des widgets Android posés dans Favoris. */
object BbWidgetHost {
    const val HOST_ID = 0xBB10
    @Volatile
    private var host: AppWidgetHost? = null

    fun get(context: Context): AppWidgetHost =
        host ?: synchronized(this) {
            host ?: AppWidgetHost(context.applicationContext, HOST_ID).also { host = it }
        }
}

@Composable
fun AddFavoriteDialog(
    onPickApp: () -> Unit,
    onPickWidget: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BbSurfaceElevated,
        title = { Text(tr("Ajouter aux favoris"), color = BbTextPrimary, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PickerRow(tr("Une application"), onPickApp)
                PickerRow(tr("Un widget"), onPickWidget)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(tr("Fermer"), color = BbBlue) }
        }
    )
}

@Composable
private fun PickerRow(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        color = BbTextPrimary,
        fontSize = 14.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(2.dp))
            .background(BbSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    )
}

@Composable
fun AppPickerDialog(
    apps: List<AppItem>,
    alreadyPinned: List<String>,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BbSurfaceElevated,
        title = { Text(tr("Choisir une application"), color = BbTextPrimary, fontSize = 16.sp) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                items(apps.filterNot { it.packageName in alreadyPinned }, key = { it.packageName }) { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(app.packageName) }
                            .padding(vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(bitmap = app.iconBitmap, contentDescription = null, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(app.label, color = BbTextPrimary, fontSize = 13.sp, maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(tr("Annuler##dialogue"), color = BbBlue) }
        }
    )
}

@Composable
fun WidgetPickerDialog(
    appsByPackage: Map<String, AppItem>,
    onPick: (AppWidgetProviderInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val providers = remember {
        val pm = context.packageManager
        AppWidgetManager.getInstance(context).installedProviders
            .map { it to (it.loadLabel(pm) ?: it.provider.className) }
            .sortedWith(compareBy({ appsByPackage[it.first.provider.packageName]?.label ?: it.first.provider.packageName }, { it.second }))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BbSurfaceElevated,
        title = { Text(tr("Choisir un widget"), color = BbTextPrimary, fontSize = 16.sp) },
        text = {
            if (providers.isEmpty()) {
                Text(tr("Aucun widget disponible."), color = BbTextSecondary, fontSize = 13.sp)
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 440.dp)) {
                    items(providers, key = { it.first.provider.flattenToString() }) { (info, label) ->
                        val app = appsByPackage[info.provider.packageName]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPick(info) }
                                .padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (app != null) {
                                Image(bitmap = app.iconBitmap, contentDescription = null, modifier = Modifier.size(28.dp))
                            } else {
                                Box(modifier = Modifier.size(28.dp).background(BbSurface))
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(label, color = BbTextPrimary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = app?.label ?: info.provider.packageName,
                                    color = BbTextMuted,
                                    fontSize = 10.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(tr("Annuler##dialogue"), color = BbBlue) }
        }
    )
}

/** Un widget Android posé dans Favoris, avec une barre fine pour le retirer. */
@Composable
fun FavoriteWidgetCard(
    widgetId: Int,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val info = remember(widgetId) { AppWidgetManager.getInstance(context).getAppWidgetInfo(widgetId) }
    val label = remember(info) { info?.loadLabel(context.packageManager) ?: tr("Widget indisponible") }
    val heightDp = remember(info) {
        val minPx = info?.minHeight ?: 0
        with(density) { minPx.toDp() }.coerceIn(110.dp, 340.dp)
    }
    var confirmRemove by remember { mutableStateOf(false) }
    if (confirmRemove) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            containerColor = BbSurfaceElevated,
            title = { Text(tr("Retirer ce widget ?"), color = BbTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Light) },
            text = { Text(tr("« %s » sera enlevé de Favoris.", label), color = BbTextSecondary, fontSize = 13.sp) },
            confirmButton = {
                TextButton(onClick = {
                    confirmRemove = false
                    onRemove()
                }) { Text(tr("Retirer"), color = BbHubRed) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemove = false }) { Text(tr("Annuler##dialogue"), color = BbBlue) }
            }
        )
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .background(BbSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BbSurfaceElevated)
                .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label.uppercase(),
                color = BbTextSecondary,
                fontSize = 9.sp,
                letterSpacing = 1.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = tr("RETIRER"),
                color = BbTextMuted,
                fontSize = 9.sp,
                letterSpacing = 1.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(2.dp))
                    .clickable { confirmRemove = true }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
        if (info != null) {
            AndroidView(
                factory = { ctx ->
                    BbWidgetHost.get(ctx).createView(ctx, widgetId, info).apply {
                        setAppWidget(widgetId, info)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heightDp)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(tr("L'appli de ce widget n'est plus installée."), color = BbTextMuted, fontSize = 12.sp)
            }
        }
    }
}
