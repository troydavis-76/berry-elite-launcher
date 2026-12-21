package com.example.bb10launcher.ui.screens

import com.example.bb10launcher.tr
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bb10launcher.data.AppItem
import com.example.bb10launcher.ui.theme.BbBlack
import com.example.bb10launcher.ui.theme.BbBlue
import com.example.bb10launcher.ui.theme.BbBorder
import com.example.bb10launcher.ui.theme.BbHubRed
import com.example.bb10launcher.ui.theme.BbSurface
import com.example.bb10launcher.ui.theme.BbSurfaceElevated
import com.example.bb10launcher.ui.theme.BbTextPrimary
import com.example.bb10launcher.ui.theme.BbTextSecondary

private val QWERTY_ROWS = listOf(
    listOf('Q', 'W', 'E', 'R', 'T', 'Y', 'U', 'I', 'O', 'P'),
    listOf('A', 'S', 'D', 'F', 'G', 'H', 'J', 'K', 'L'),
    listOf('Z', 'X', 'C', 'V', 'B', 'N', 'M')
)

@Composable
fun KeyboardShortcutsDialog(
    apps: List<AppItem>,
    appsByPackage: Map<String, AppItem>,
    shortcuts: Map<Char, String>,
    directShortcutOnShortPress: Boolean,
    hiddenPackages: Set<String>,
    preselectedAppForBinding: AppItem?,
    onSetShortcut: (Char, String?) -> Unit,
    onToggleDirectShortcut: (Boolean) -> Unit,
    wakeScreenEnabled: Boolean = true,
    onToggleWakeScreen: (Boolean) -> Unit = {},
    onUnhidePackage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var activeKeyToBind by remember { mutableStateOf<Char?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BbSurfaceElevated,
        titleContentColor = BbTextPrimary,
        title = {
            Column {
                Text(
                    text = if (preselectedAppForBinding != null) {
                        tr("Assigner une touche à %s", preselectedAppForBinding.label)
                    } else {
                        tr("Clavier QWERTY — Titan 2 Elite")
                    },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (preselectedAppForBinding != null) {
                        tr("Touchez une lettre du clavier ci-dessous")
                    } else {
                        tr("Touchez une lettre pour lui associer une application")
                    },
                    color = BbTextSecondary,
                    fontSize = 11.sp
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Clavier visuel QWERTY
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    QWERTY_ROWS.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                        ) {
                            row.forEach { keyChar ->
                                val boundPkg = shortcuts[keyChar]
                                val boundApp = boundPkg?.let { appsByPackage[it] }
                                val isBound = boundApp != null
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (isBound) BbBlue.copy(alpha = 0.22f) else BbSurface)
                                        .border(
                                            1.dp,
                                            if (isBound) BbBlue else BbBorder,
                                            RoundedCornerShape(7.dp)
                                        )
                                        .clickable {
                                            if (preselectedAppForBinding != null) {
                                                onSetShortcut(keyChar, preselectedAppForBinding.packageName)
                                                onDismiss()
                                            } else {
                                                activeKeyToBind = keyChar
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = keyChar.toString(),
                                            color = if (isBound) BbBlue else BbTextPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (boundApp != null) {
                                            Image(
                                                bitmap = boundApp.iconBitmap,
                                                contentDescription = boundApp.label,
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Mode d'activation physique
                Surface(
                    color = BbSurface,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BbBorder, RoundedCornerShape(10.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Lancement direct (appui court)"),
                                color = BbTextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (directShortcutOnShortPress) {
                                    tr("Touche assignée = ouvre l'app · Autre = Just Type")
                                } else {
                                    tr("Appui court = Just Type · Appui long = raccourci")
                                },
                                color = BbTextSecondary,
                                fontSize = 10.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = directShortcutOnShortPress,
                            onCheckedChange = onToggleDirectShortcut,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = BbBlack,
                                checkedTrackColor = BbBlue,
                                uncheckedThumbColor = BbTextSecondary,
                                uncheckedTrackColor = BbBorder,
                                uncheckedBorderColor = BbTextSecondary
                            )
                        )
                    }
                }

                // Écran de verrouillage façon BB10
                Surface(
                    color = BbSurface,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BbBorder, RoundedCornerShape(10.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Écran de verrouillage BB10"),
                                color = BbTextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = tr("Heure et notifs au réveil, avant le verrouillage"),
                                color = BbTextSecondary,
                                fontSize = 10.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = wakeScreenEnabled,
                            onCheckedChange = onToggleWakeScreen,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = BbBlack,
                                checkedTrackColor = BbBlue,
                                uncheckedThumbColor = BbTextSecondary,
                                uncheckedTrackColor = BbBorder,
                                uncheckedBorderColor = BbTextSecondary
                            )
                        )
                    }
                }

                // Applications masquées s'il y en a
                if (hiddenPackages.isNotEmpty()) {
                    Text(
                        text = tr("Applications masquées (%s)", hiddenPackages.size),
                        color = BbTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 90.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(hiddenPackages.toList(), key = { it }) { pkg ->
                            val label = appsByPackage[pkg]?.label ?: pkg
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(BbSurface)
                                    .clickable { onUnhidePackage(pkg) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = label,
                                    color = BbTextPrimary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(tr("Réafficher"), color = BbBlue, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Fermer"), color = BbBlue)
            }
        }
    )

    activeKeyToBind?.let { keyChar ->
        val currentPkg = shortcuts[keyChar]
        AlertDialog(
            onDismissRequest = { activeKeyToBind = null },
            containerColor = BbSurfaceElevated,
            titleContentColor = BbTextPrimary,
            title = {
                Text(
                    text = tr("Touche [%s]", keyChar),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (currentPkg != null) {
                        item(key = "clear_shortcut") {
                            Surface(
                                color = BbSurface,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSetShortcut(keyChar, null)
                                        activeKeyToBind = null
                                    }
                            ) {
                                Text(
                                    text = tr("Supprimer le raccourci"),
                                    color = BbHubRed,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                    items(apps, key = { it.packageName }) { app ->
                        val selected = app.packageName == currentPkg
                        Surface(
                            color = if (selected) BbBlue.copy(alpha = 0.2f) else BbSurface,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSetShortcut(keyChar, app.packageName)
                                    activeKeyToBind = null
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    bitmap = app.iconBitmap,
                                    contentDescription = app.label,
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = app.label,
                                    color = BbTextPrimary,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeKeyToBind = null }) {
                    Text(tr("Annuler##dialogue"), color = BbBlue)
                }
            }
        )
    }
}
