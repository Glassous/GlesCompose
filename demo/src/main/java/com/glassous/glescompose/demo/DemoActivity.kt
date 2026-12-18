package com.glassous.glescompose.demo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

class DemoActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var themeMode by rememberSaveable { mutableStateOf(DemoThemeMode.System) }
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (themeMode) {
                DemoThemeMode.System -> systemDark
                DemoThemeMode.Light -> false
                DemoThemeMode.Dark -> true
            }
            DemoTheme(darkTheme = darkTheme) {
                DemoApp(
                    darkTheme = darkTheme,
                    themeMode = themeMode,
                    onThemeModeChange = { themeMode = it },
                )
            }
        }
    }
}
