package com.example.bb10launcher.ui.components

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

/**
 * Vrai si le téléphone a un clavier physique (Titan 2 Elite).
 * Faux sur un téléphone tout tactile : les textes parlent alors de toucher, pas de taper au clavier.
 */
@Composable
fun hasHardwareKeyboard(): Boolean =
    LocalConfiguration.current.keyboard == Configuration.KEYBOARD_QWERTY
