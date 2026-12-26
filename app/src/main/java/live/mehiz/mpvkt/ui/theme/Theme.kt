package live.mehiz.mpvkt.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import live.mehiz.mpvkt.App
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.preferences.preference.collectAsState

enum class AppThemeColor(
  val label: String,
  val lightPrimary: Color,
  val darkPrimary: Color,
  val lightContainer: Color,
  val darkContainer: Color,
) {
  VlcOrange(
    label = "Orange",
    lightPrimary = Color(0xFFE65100),
    darkPrimary = Color(0xFFFF8800),
    lightContainer = Color(0xFFFFE0B2),
    darkContainer = Color(0xFF5D2D00),
  ),
  Blue(
    label = "Blue",
    lightPrimary = Color(0xFF1565C0),
    darkPrimary = Color(0xFF90CAF9),
    lightContainer = Color(0xFFBBDEFB),
    darkContainer = Color(0xFF0D3B66),
  ),
  Purple(
    label = "Purple",
    lightPrimary = Color(0xFF7A4F81),
    darkPrimary = Color(0xFFE9B5EE),
    lightContainer = Color(0xFFFDD6FF),
    darkContainer = Color(0xFF603768),
  ),
  Teal(
    label = "Teal",
    lightPrimary = Color(0xFF00796B),
    darkPrimary = Color(0xFF80CBC4),
    lightContainer = Color(0xFFB2DFDB),
    darkContainer = Color(0xFF004D40),
  ),
  Green(
    label = "Green",
    lightPrimary = Color(0xFF2E7D32),
    darkPrimary = Color(0xFFA5D6A7),
    lightContainer = Color(0xFFC8E6C9),
    darkContainer = Color(0xFF1B5E20),
  ),
  Red(
    label = "Red",
    lightPrimary = Color(0xFFC62828),
    darkPrimary = Color(0xFFEF9A9A),
    lightContainer = Color(0xFFFFCDD2),
    darkContainer = Color(0xFF6D1B1B),
  ),
  Custom(
    label = "Custom",
    lightPrimary = Color(0xFFE65100),
    darkPrimary = Color(0xFFFF8800),
    lightContainer = Color(0xFFFFE0B2),
    darkContainer = Color(0xFF5D2D00),
  ),
}

private fun ColorScheme.withAccent(accent: Color, dark: Boolean): ColorScheme {
  val on = if (accent.luminance() > 0.4f) Color.Black else Color.White
  val container = lerp(accent, if (dark) Color.Black else Color.White, 0.65f)
  val onContainer = if (dark) Color.White else Color.Black
  return copy(
    primary = accent, onPrimary = on, primaryContainer = container, onPrimaryContainer = onContainer,
    secondary = accent, onSecondary = on, secondaryContainer = container, onSecondaryContainer = onContainer,
    tertiary = accent, onTertiary = on, tertiaryContainer = container, onTertiaryContainer = onContainer,
    inversePrimary = accent,
  )
}

private fun buildLightScheme(accent: AppThemeColor) = lightColorScheme(
  primary = accent.lightPrimary,
  onPrimary = Color.White,
  primaryContainer = accent.lightContainer,
  onPrimaryContainer = Color(0xFF1C1B1F),
  secondary = accent.lightPrimary,
  onSecondary = Color.White,
  secondaryContainer = accent.lightContainer,
  onSecondaryContainer = Color(0xFF1C1B1F),
  tertiary = accent.lightPrimary,
  onTertiary = Color.White,
  tertiaryContainer = accent.lightContainer,
  onTertiaryContainer = Color(0xFF1C1B1F),
  error = errorLight,
  onError = onErrorLight,
  errorContainer = errorContainerLight,
  onErrorContainer = onErrorContainerLight,
  background = backgroundLight,
  onBackground = onBackgroundLight,
  surface = surfaceLight,
  onSurface = onSurfaceLight,
  surfaceVariant = surfaceVariantLight,
  onSurfaceVariant = onSurfaceVariantLight,
  outline = outlineLight,
  outlineVariant = outlineVariantLight,
  scrim = scrimLight,
  inverseSurface = inverseSurfaceLight,
  inverseOnSurface = inverseOnSurfaceLight,
  inversePrimary = accent.darkPrimary,
  surfaceDim = surfaceDimLight,
  surfaceBright = surfaceBrightLight,
  surfaceContainerLowest = surfaceContainerLowestLight,
  surfaceContainerLow = surfaceContainerLowLight,
  surfaceContainer = surfaceContainerLight,
  surfaceContainerHigh = surfaceContainerHighLight,
  surfaceContainerHighest = surfaceContainerHighestLight,
)

private fun buildDarkScheme(accent: AppThemeColor) = darkColorScheme(
  primary = accent.darkPrimary,
  onPrimary = Color(0xFF1A1A1A),
  primaryContainer = accent.darkContainer,
  onPrimaryContainer = Color.White,
  secondary = accent.darkPrimary,
  onSecondary = Color(0xFF1A1A1A),
  secondaryContainer = accent.darkContainer,
  onSecondaryContainer = Color.White,
  tertiary = accent.darkPrimary,
  onTertiary = Color(0xFF1A1A1A),
  tertiaryContainer = accent.darkContainer,
  onTertiaryContainer = Color.White,
  error = errorDark,
  onError = onErrorDark,
  errorContainer = errorContainerDark,
  onErrorContainer = onErrorContainerDark,
  background = Color(0xFF121212),
  onBackground = Color(0xFFEEEEEE),
  surface = Color(0xFF121212),
  onSurface = Color(0xFFEEEEEE),
  surfaceVariant = Color(0xFF2B2B2B),
  onSurfaceVariant = Color(0xFFBDBDBD),
  outline = Color(0xFF757575),
  outlineVariant = Color(0xFF424242),
  scrim = scrimDark,
  inverseSurface = Color(0xFFEEEEEE),
  inverseOnSurface = Color(0xFF1E1E1E),
  inversePrimary = accent.lightPrimary,
  surfaceDim = Color(0xFF121212),
  surfaceBright = Color(0xFF333333),
  surfaceContainerLowest = Color(0xFF0D0D0D),
  surfaceContainerLow = Color(0xFF1A1A1A),
  surfaceContainer = Color(0xFF1E1E1E),
  surfaceContainerHigh = Color(0xFF262626),
  surfaceContainerHighest = Color(0xFF303030),
)

@Composable
fun MpvKtTheme(content: @Composable () -> Unit) {
  val preferences = App.graph.appearancePreferences
  val darkMode by preferences.darkMode.collectAsState()
  val darkTheme = isSystemInDarkTheme()
  val dynamicColor by preferences.materialYou.collectAsState()
  val themeColor by preferences.themeColor.collectAsState()
  val customColor by preferences.customColor.collectAsState()
  val context = LocalContext.current

  val baseScheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
      when (darkMode) {
        DarkMode.Dark -> dynamicDarkColorScheme(context)
        DarkMode.Light -> dynamicLightColorScheme(context)
        else -> if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
    }

    darkMode == DarkMode.Dark -> buildDarkScheme(themeColor)

    darkMode == DarkMode.Light -> buildLightScheme(themeColor)

    else -> if (darkTheme) buildDarkScheme(themeColor) else buildLightScheme(themeColor)
  }

  val isDark = darkMode == DarkMode.Dark || (darkMode == DarkMode.System && darkTheme)
  val usesDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
  val colorScheme = if (themeColor == AppThemeColor.Custom && !usesDynamic) {
    baseScheme.withAccent(Color(customColor), isDark)
  } else {
    baseScheme
  }

  CompositionLocalProvider(
    LocalSpacing provides Spacing(),
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      content = content,
    )
  }
}

enum class DarkMode(@StringRes val titleRes: Int) {
  Dark(R.string.pref_appearance_darkmode_dark),
  Light(R.string.pref_appearance_darkmode_light),
  System(R.string.pref_appearance_darkmode_system),
}

private const val RIPPLE_DRAGGED_ALPHA = .5f
private const val RIPPLE_FOCUSED_ALPHA = .6f
private const val RIPPLE_HOVERED_ALPHA = .4f
private const val RIPPLE_PRESSED_ALPHA = .6f

@OptIn(ExperimentalMaterial3Api::class)
val playerRippleConfiguration
  @Composable get() = RippleConfiguration(
    color = MaterialTheme.colorScheme.primaryContainer,
    rippleAlpha = RippleAlpha(
      draggedAlpha = RIPPLE_DRAGGED_ALPHA,
      focusedAlpha = RIPPLE_FOCUSED_ALPHA,
      hoveredAlpha = RIPPLE_HOVERED_ALPHA,
      pressedAlpha = RIPPLE_PRESSED_ALPHA,
    ),
  )
