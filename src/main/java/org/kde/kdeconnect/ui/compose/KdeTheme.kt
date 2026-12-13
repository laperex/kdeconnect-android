/*
 * SPDX-FileCopyrightText: 2024 Albert Vaca Cintora <albertvaka@gmail.com>
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.ui.compose

import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.kde.kdeconnect.ui.ThemeUtil

object CatppuccinBlackColors {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF090B10)
    val SurfaceHigh = Color(0xFF11131C)
    val SurfaceHighest = Color(0xFF181B28)
    val Primary = Color(0xFFD59298)
    val OnPrimary = Color(0xFF000000)
    val PrimaryContainer = Color(0xFF26181A)
    val OnPrimaryContainer = Color(0xFFF2EEF1)
    val Secondary = Color(0xFF8ABEB7)
    val OnSecondary = Color(0xFF000000)
    val SecondaryContainer = Color(0xFF142220)
    val OnSecondaryContainer = Color(0xFFF2EEF1)
    val Tertiary = Color(0xFFFAB387)
    val OnTertiary = Color(0xFF000000)
    val Foreground = Color(0xFFF2EEF1)
    val ForegroundVariant = Color(0xFFB8B3BA)
    val Muted = Color(0xFF585B70)
    val OutlineVariant = Color(0xFF313244)
    val Error = Color(0xFFF38BA8)
    val OnError = Color(0xFF000000)
    val ErrorContainer = Color(0xFF2B1219)
    val Success = Color(0xFFA6E3A1)
}

private val CatppuccinBlackColorScheme = darkColorScheme(
    primary = CatppuccinBlackColors.Primary,
    onPrimary = CatppuccinBlackColors.OnPrimary,
    primaryContainer = CatppuccinBlackColors.PrimaryContainer,
    onPrimaryContainer = CatppuccinBlackColors.OnPrimaryContainer,
    secondary = CatppuccinBlackColors.Secondary,
    onSecondary = CatppuccinBlackColors.OnSecondary,
    secondaryContainer = CatppuccinBlackColors.SecondaryContainer,
    onSecondaryContainer = CatppuccinBlackColors.OnSecondaryContainer,
    tertiary = CatppuccinBlackColors.Tertiary,
    onTertiary = CatppuccinBlackColors.OnTertiary,
    background = CatppuccinBlackColors.Background,
    onBackground = CatppuccinBlackColors.Foreground,
    surface = CatppuccinBlackColors.Background,
    onSurface = CatppuccinBlackColors.Foreground,
    surfaceVariant = CatppuccinBlackColors.Surface,
    onSurfaceVariant = CatppuccinBlackColors.ForegroundVariant,
    surfaceContainerLowest = CatppuccinBlackColors.Background,
    surfaceContainerLow = CatppuccinBlackColors.Surface,
    surfaceContainer = CatppuccinBlackColors.Surface,
    surfaceContainerHigh = CatppuccinBlackColors.SurfaceHigh,
    surfaceContainerHighest = CatppuccinBlackColors.SurfaceHighest,
    outline = CatppuccinBlackColors.Muted,
    outlineVariant = CatppuccinBlackColors.OutlineVariant,
    error = CatppuccinBlackColors.Error,
    onError = CatppuccinBlackColors.OnError,
    errorContainer = CatppuccinBlackColors.ErrorContainer,
    onErrorContainer = CatppuccinBlackColors.Error,
)

private val SquareShape = RoundedCornerShape(0.dp)

val KdeSquareShapes = Shapes(
    extraSmall = SquareShape,
    small = SquareShape,
    medium = SquareShape,
    large = SquareShape,
    extraLarge = SquareShape,
)

val LocalIsAmoled = staticCompositionLocalOf { true }

@Composable
fun KdeTheme(context: Context, content: @Composable () -> Unit) {
    val isAmoled = runCatching { ThemeUtil.isAmoledTheme(context) }.getOrDefault(true)
    val colorScheme = if (isAmoled) {
        CatppuccinBlackColorScheme
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        when (isSystemInDarkTheme()) {
            true -> dynamicDarkColorScheme(context)
            false -> dynamicLightColorScheme(context)
        }
    } else {
        when (isSystemInDarkTheme()) {
            true -> darkColorScheme()
            false -> lightColorScheme()
        }
    }
    CompositionLocalProvider(LocalIsAmoled provides isAmoled) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = if (isAmoled) KdeSquareShapes else MaterialTheme.shapes,
            content = content,
        )
    }
}
