package com.snf.droidhid.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.snf.droidhid.data.ThemeMode

fun parseHexColor(hex: String, default: Color): Color {
    return try {
        val clean = hex.removePrefix("#")
        val colorInt = clean.toLong(16)
        if (clean.length <= 6) {
            Color(colorInt or 0x00000000FF000000)
        } else {
            Color(colorInt)
        }
    } catch (_: Exception) {
        default
    }
}

@Composable
fun DroidHIDTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    customColorHex: String? = null,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current

    val baseScheme = when {

        customColorHex != null -> {
            val customCol = parseHexColor(customColorHex, if (darkTheme) PrimaryDark else PrimaryLight)
            if (darkTheme) {
                darkColorScheme(
                    primary = customCol,
                    surface = SurfaceDark,
                    onSurface = OnSurfaceDark
                )
            } else {
                lightColorScheme(
                    primary = customCol,
                    surface = SurfaceLight,
                    onSurface = OnSurfaceLight
                )
            }
        }

        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> darkColorScheme(
            primary = PrimaryDark,
            onPrimary = OnPrimaryDark,
            primaryContainer = PrimaryContainerDark,
            onPrimaryContainer = OnPrimaryContainerDark,
            surface = SurfaceDark,
            onSurface = OnSurfaceDark
        )
        else -> lightColorScheme(
            primary = PrimaryLight,
            onPrimary = OnPrimaryLight,
            primaryContainer = PrimaryContainerLight,
            onPrimaryContainer = OnPrimaryContainerLight,
            surface = SurfaceLight,
            onSurface = OnSurfaceLight
        )
    }

    MaterialTheme(
        colorScheme = baseScheme,
        content = content
    )
}
