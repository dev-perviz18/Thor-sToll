package com.thorstoll.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.thorstoll.app.model.AppModel
import com.thorstoll.app.model.ThemeMode
import com.thorstoll.app.ui.ThorsApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val model = AppModel(applicationContext)
        val dark = model.theme != ThemeMode.Light
        window.decorView.setBackgroundColor(if (dark) 0xFF061018.toInt() else 0xFFE7F4FA.toInt())
        enableEdgeToEdge(
            statusBarStyle = if (dark) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            },
            navigationBarStyle = if (dark) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            },
        )
        setContent { ThorsApp(model) }
    }
}
