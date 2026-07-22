package cz.cvut.fel.zan.cookingnotebook.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion.White
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = FireOrange,
    onPrimary = OnFireOrange,
    primaryContainer = FireOrangeContainer,
    onPrimaryContainer = OnFireOrangeContainer,

    secondary = DarkSlate,
    onSecondary = OnDarkSlate,
    secondaryContainer = DarkSlateContainer,
    onSecondaryContainer = OnDarkSlateContainer,

    tertiary = FreshGreen,
    onTertiary = OnFreshGreen,
    tertiaryContainer = Color(0xFF1B4D20),
    onTertiaryContainer = Color(0xFFA8D5AB),

    background = AlmostBlack,
    onBackground = OnCharcoal,

    surface = DarkGray,
    onSurface = OnDarkSurface,

    surfaceVariant = Color(0xFF2C3136),
    onSurfaceVariant = Color(0xFFB8C8D8),

    outline = Color(0xFF4A5A6A),
    outlineVariant = Color(0xFF333D47),

    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),

    scrim = Color(0xFF000000)
)

private val LightColorScheme = lightColorScheme(
    primary = TomatoRed,
    onPrimary = OnTomatoRed,
    primaryContainer = TomatoRedContainer,
    onPrimaryContainer = OnTomatoRedContainer,

    secondary = SteelBlue,
    onSecondary = OnSteelBlue,
    secondaryContainer = SteelBlueContainer,
    onSecondaryContainer = OnSteelBlueContainer,

    tertiary = FreshGreen,
    onTertiary = OnFreshGreen,
    tertiaryContainer = FreshGreenLight,
    onTertiaryContainer = OnFreshGreen,

    background = SeafoamBackground,
    onBackground = OnSeafoam,

    surface = White,
    onSurface = OnWhiteSurface,

    surfaceVariant = Color(0xFFE8F0F7),
    onSurfaceVariant = Color(0xFF3D5A73),

    outline = Color(0xFFB0C4D4),
    outlineVariant = Color(0xFFD4E3EF),

    error = Color(0xFFA60707),
    onError = White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),

    scrim = Color(0xFF000000)
)

@Composable
fun CookingNotebookTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context)
            else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}