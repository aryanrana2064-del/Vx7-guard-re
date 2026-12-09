package com.vx7.callguard.core.common

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import android.app.Activity
import com.vx7.callguard.domain.model.ThemeMode

private val Light = lightColorScheme(
    primary = Color(0xFF1F5FBF), onPrimary = Color.White,
    primaryContainer = Color(0xFFDDE8FB), onPrimaryContainer = Color(0xFF0B2A5B),
    secondaryContainer = Color(0xFFE6ECF6), onSecondaryContainer = Color(0xFF1B2A44),
    background = Color(0xFFFFFFFF), onBackground = Color(0xFF15181D),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF15181D),
    surfaceVariant = Color(0xFFF3F5F9), onSurfaceVariant = Color(0xFF555E6D),
    surfaceContainer = Color(0xFFF7F8FB), outlineVariant = Color(0xFFE2E6ED)
)

private val Dark = darkColorScheme(
    primary = Color(0xFF8DB4F7), onPrimary = Color(0xFF06275C),
    primaryContainer = Color(0xFF173A72), onPrimaryContainer = Color(0xFFDDE8FB),
    secondaryContainer = Color(0xFF263145), onSecondaryContainer = Color(0xFFDCE4F4),
    background = Color(0xFF0F1115), onBackground = Color(0xFFE6E8EC),
    surface = Color(0xFF0F1115), onSurface = Color(0xFFE6E8EC),
    surfaceVariant = Color(0xFF1A1E25), onSurfaceVariant = Color(0xFFA7AFBD),
    surfaceContainer = Color(0xFF161A20), outlineVariant = Color(0xFF2A303A)
)

@Composable
fun CallGuardTheme(mode: ThemeMode?, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        else -> isSystemInDarkTheme()
    }
    val view = LocalView.current
    SideEffect {
        (view.context as? Activity)?.window?.let {
            val controller = WindowCompat.getInsetsController(it, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}
