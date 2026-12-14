package com.hui.os.preview

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.hui.os.ui.TokenSpecimenScreen
import com.hui.tokens.dimen.UiConfiguration

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "HUI OS · Android 17 QPR2 (Pixel 10)",
        state = rememberWindowState(size = DpSize(440.dp, 940.dp)),
    ) {
        TokenSpecimenScreen(config = UiConfiguration.Pixel10Primary)
    }
}
