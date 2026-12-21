package com.example.bb10launcher.ui.screens

import com.example.bb10launcher.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bb10launcher.data.UiSettings
import com.example.bb10launcher.ui.components.cutoutSafe
import com.example.bb10launcher.ui.theme.BbBackground
import com.example.bb10launcher.ui.theme.BbBlack
import com.example.bb10launcher.ui.theme.BbBlue
import com.example.bb10launcher.ui.theme.BbSurface
import com.example.bb10launcher.ui.theme.BbTextPrimary
import com.example.bb10launcher.ui.theme.BbTextSecondary

/** Petit guide des gestes : au premier lancement, puis depuis Options > Aide. N'affiche que les gestes activés. */
@Composable
fun GestureGuide(settings: UiSettings, onClose: () -> Unit) {
    val steps = buildList {
        if (settings.swipeDownHub) {
            add(tr("Ouvrir le Hub") to tr("Glissez vers le bas depuis Home, ou touchez la ligne rouge des non lus."))
        } else {
            add(tr("Ouvrir le Hub") to tr("Glissez vers la droite jusqu'au volet tout à gauche, ou touchez la ligne rouge des non lus."))
        }
        if (settings.peekFromBar) {
            add(tr("Jeter un œil aux non lus") to tr("Gardez le doigt appuyé sur HOME, en bas."))
        }
        add(tr("Toutes les applis") to tr("Glissez vers le haut depuis Home."))
        add(tr("Rechercher") to tr("Tapez directement au clavier, puis Entrée pour lancer le premier résultat."))
        add(
            tr("Gérer une appli") to if (settings.drawerFolders) {
                tr("Appui long sur l'appli dans Toutes les applis : favori, dossier, raccourci clavier, masquer.")
            } else {
                tr("Appui long sur l'appli dans Toutes les applis : favori, raccourci clavier, masquer.")
            }
        )
        if (settings.hubLongPress) {
            add(tr("Épingler ou couper une conversation") to tr("Appui long sur un message dans le Hub."))
        }
        add(tr("Réglages") to tr("Touchez l'icône tout à droite de la barre du bas."))
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BbBackground)
            // Bloque les touches vers l'écran derrière
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = tr("Les gestes à connaître"),
            color = BbTextPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.Light,
            modifier = Modifier
                .fillMaxWidth()
                .cutoutSafe()
                .padding(vertical = 10.dp)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            steps.forEach { (title, text) ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(2.dp))
                        .background(BbSurface)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(text = title, color = BbBlue, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text(text = text, color = BbTextPrimary, fontSize = 13.sp, lineHeight = 17.sp)
                }
            }
            Text(
                text = tr("À revoir quand vous voulez dans Options, rubrique Aide."),
                color = BbTextSecondary,
                fontSize = 11.sp,
                modifier = Modifier.padding(4.dp)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(BbBlue)
                .clickable(onClick = onClose)
                .padding(vertical = 11.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(text = tr("J'AI COMPRIS"), color = BbBlack, fontSize = 13.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.sp)
        }
    }
}
