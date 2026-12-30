package com.aerouslabs.opentone.desktop

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.res.loadImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.aerouslabs.opentone.desktop.state.DesktopPlayerController
import com.aerouslabs.opentone.desktop.ui.DesktopAppRoot
import java.awt.Dimension

fun main() = application {
    val windowState = rememberWindowState(width = 1220.dp, height = 780.dp)
    val controller = remember { DesktopPlayerController() }
    val appIcon = remember {
        Thread.currentThread().contextClassLoader
            ?.getResourceAsStream("app-icon.png")
            ?.use { BitmapPainter(loadImageBitmap(it)) }
    }

    DisposableEffect(Unit) {
        onDispose { controller.close() }
    }

    Window(
        onCloseRequest = ::exitApplication,
        state = windowState,
        icon = appIcon,
        title = "${DesktopBuildInfo.APP_NAME} (${DesktopBuildInfo.SHORT_VERSION})",
    ) {
        window.minimumSize = Dimension(1000, 650)
        DesktopAppRoot(controller)
    }
}
