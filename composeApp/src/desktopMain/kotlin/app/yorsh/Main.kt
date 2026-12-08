package app.yorsh

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import app.yorsh.ui.YorshApp
import java.awt.Dimension

fun main() = application {
    val state = rememberWindowState(width = 460.dp, height = 900.dp)
    Window(
        onCloseRequest = ::exitApplication,
        title = "Yorsh",
        state = state,
        icon = painterResource("yorsh.png")
    ) {
        LaunchedEffect(Unit) {
            window.minimumSize = Dimension(400, 680)
        }
        YorshApp()
    }
}
