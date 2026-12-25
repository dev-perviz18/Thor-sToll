package com.thorstoll.app.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.thorstoll.app.i18n.copyFor
import com.thorstoll.app.model.AppModel
import com.thorstoll.app.model.Dest
import com.thorstoll.app.model.TOOLS
import com.thorstoll.app.ui.components.AppBar
import com.thorstoll.app.ui.components.SideMenu
import com.thorstoll.app.ui.components.WaterBackdrop
import com.thorstoll.app.ui.screens.DeviceScreen
import com.thorstoll.app.ui.screens.HomeScreen
import com.thorstoll.app.ui.screens.ImageScreen
import com.thorstoll.app.ui.screens.NetworkScreen
import com.thorstoll.app.ui.screens.QrScreen
import com.thorstoll.app.ui.screens.SettingsScreen
import com.thorstoll.app.ui.screens.VideoScreen
import com.thorstoll.app.ui.theme.LocalCopy
import com.thorstoll.app.ui.theme.LocalLite
import com.thorstoll.app.ui.theme.LocalPalette
import com.thorstoll.app.ui.theme.paletteOf

@Composable
fun ThorsApp(model: AppModel) {
    val palette = paletteOf(model.theme, model.accent)
    val copy = copyFor(model.lang)
    val view = LocalView.current
    SideEffect { paintBars(view, palette.dark) }
    CompositionLocalProvider(
        LocalPalette provides palette,
        LocalCopy provides copy,
        LocalLite provides model.lite,
    ) {
        val lifecycle = LocalLifecycleOwner.current.lifecycle
        var destName by rememberSaveable { mutableStateOf(Dest.Home.name) }
        val dest = Dest.entries.firstOrNull { it.name == destName } ?: Dest.Home
        var menu by rememberSaveable { mutableStateOf(false) }
        var spotName by rememberSaveable { mutableStateOf(TOOLS.random().name) }
        DisposableEffect(lifecycle) {
            var stopped = false
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_STOP) stopped = true
                if (event == Lifecycle.Event.ON_START && stopped) {
                    spotName = TOOLS.random().name
                    stopped = false
                }
            }
            lifecycle.addObserver(observer)
            onDispose { lifecycle.removeObserver(observer) }
        }
        BackHandler(enabled = menu || dest != Dest.Home) {
            if (menu) menu = false else destName = Dest.Home.name
        }
        Box(Modifier.fillMaxSize()) {
            WaterBackdrop()
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
            ) {
                AppBar(
                    dest = dest,
                    menuOpen = menu,
                    onMenu = { menu = !menu },
                    onBack = { destName = Dest.Home.name },
                )
                val lite = model.lite
                AnimatedContent(
                    targetState = dest,
                    modifier = Modifier.weight(1f),
                    transitionSpec = {
                        if (lite) {
                            fadeIn(tween(90)) togetherWith fadeOut(tween(70))
                        } else {
                            (fadeIn(tween(280)) + slideInHorizontally { it / 12 }) togetherWith fadeOut(tween(160))
                        }
                    },
                    label = "dest",
                ) { screen ->
                    when (screen) {
                        Dest.Home -> HomeScreen(Dest.entries.firstOrNull { it.name == spotName } ?: Dest.Qr) {
                            destName = it.name
                        }
                        Dest.Qr -> QrScreen()
                        Dest.Video -> VideoScreen()
                        Dest.Image -> ImageScreen()
                        Dest.Net -> NetworkScreen()
                        Dest.Device -> DeviceScreen()
                        Dest.Settings -> SettingsScreen(model)
                    }
                }
            }
            SideMenu(
                open = menu,
                current = dest,
                onClose = { menu = false },
                onPick = { destName = it.name },
            )
        }
    }
}

private fun paintBars(view: View, dark: Boolean) {
    val activity = view.context.findActivity() ?: return
    val window = activity.window
    WindowCompat.getInsetsController(window, view).apply {
        isAppearanceLightStatusBars = !dark
        isAppearanceLightNavigationBars = !dark
    }
    window.decorView.setBackgroundColor(if (dark) 0xFF061018.toInt() else 0xFFE7F4FA.toInt())
}

private fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
