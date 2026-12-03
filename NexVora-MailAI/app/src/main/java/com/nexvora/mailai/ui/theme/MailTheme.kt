package com.nexvora.mailai.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** NexVora MailAI palette (dark is the primary, default look). */
object Nx {
  val Background = Color(0xFF080914)
  val Surface = Color(0xFF101329)
  val Purple = Color(0xFF782BFF)
  val Cyan = Color(0xFF00D5FF)
  val TextPrimary = Color(0xFFFFFFFF)
  val TextSecondary = Color(0xFFA8ADC5)
  val Success = Color(0xFF16C784)
  val Error = Color(0xFFFF526B)

  val Accent = Brush.horizontalGradient(listOf(Purple, Cyan))
  val AccentVertical = Brush.verticalGradient(listOf(Purple, Cyan))
  val PurpleCard = Brush.linearGradient(listOf(Color(0xFF8A3DFF), Color(0xFF4A1FB8)))
  val CyanCard = Brush.linearGradient(listOf(Color(0xFF00BFD8), Color(0xFF0B7C9E)))
  val BlueCard = Brush.linearGradient(listOf(Color(0xFF3A5BFF), Color(0xFF1B2D9E)))
  val MagentaCard = Brush.linearGradient(listOf(Color(0xFFB03CFF), Color(0xFF6B22C9)))
}

/** Colors that differ between dark and light mode. */
data class NxColors(
  val background: Color,
  val surface: Color,
  val card: Color,
  val cardBorder: Color,
  val text: Color,
  val textDim: Color,
  val isDark: Boolean,
)

val LocalNx = staticCompositionLocalOf {
  NxColors(Nx.Background, Nx.Surface, Color(0x1AFFFFFF), Color(0x33782BFF), Nx.TextPrimary, Nx.TextSecondary, true)
}

private val DarkScheme =
  darkColorScheme(
    primary = Nx.Purple, secondary = Nx.Cyan, background = Nx.Background, surface = Nx.Surface,
    onPrimary = Color.White, onSecondary = Color.Black, onBackground = Nx.TextPrimary, onSurface = Nx.TextPrimary,
    error = Nx.Error, surfaceVariant = Nx.Surface, onSurfaceVariant = Nx.TextSecondary,
    outline = Color(0x55782BFF),
  )

private val LightScheme =
  lightColorScheme(
    primary = Nx.Purple, secondary = Color(0xFF008CA8), background = Color(0xFFF5F6FF), surface = Color.White,
    onPrimary = Color.White, onBackground = Color(0xFF14172B), onSurface = Color(0xFF14172B),
    error = Nx.Error, surfaceVariant = Color(0xFFEDEEFB), onSurfaceVariant = Color(0xFF50556E),
  )

/** [mode] is DARK (default), LIGHT or SYSTEM. */
@Composable
fun MailAiTheme(mode: String, content: @Composable () -> Unit) {
  val dark = when (mode) { "LIGHT" -> false; "SYSTEM" -> isSystemInDarkTheme(); else -> true }
  val colors =
    if (dark) NxColors(Nx.Background, Nx.Surface, Color(0x1AFFFFFF), Color(0x40782BFF), Nx.TextPrimary, Nx.TextSecondary, true)
    else NxColors(Color(0xFFF5F6FF), Color.White, Color.White, Color(0x33782BFF), Color(0xFF14172B), Color(0xFF50556E), false)
  CompositionLocalProvider(LocalNx provides colors) {
    MaterialTheme(
      colorScheme = if (dark) DarkScheme else LightScheme,
      shapes = Shapes(
        small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(24.dp),
      ),
      content = content,
    )
  }
}
