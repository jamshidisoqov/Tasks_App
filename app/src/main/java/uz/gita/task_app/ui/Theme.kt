package uz.gita.task_app.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// "Tomato planner": warm paper, navy ink, tomato red as the one strong accent.
val Bg = Color(0xFFF6F5F2)
val Card = Color.White
val Navy = Color(0xFF14142B)
val Gray = Color(0xFF8A8AA0)
val Hair = Color(0xFFE9E7E1)
val Tomato = Color(0xFFF05A28)
val TomatoSoft = Color(0xFFFFE8DF)
val Leaf = Color(0xFF22A06B)

val PriorityColors = listOf(Gray, Color(0xFFE5484D), Color(0xFFF5A524), Color(0xFF3E7BFA))

val ListColors = listOf(0xFFF05A28, 0xFF3E7BFA, 0xFF22A06B, 0xFF9B5DE5, 0xFFF5A524, 0xFFE5484D, 0xFF00B8D9, 0xFF14142B).map { it.toInt() }

/** Keep-style pastel note colours; index 0 is plain white. */
val NoteColors = listOf(0xFFFFFFFF, 0xFFFFF1B8, 0xFFFFD8C2, 0xFFFFD6E0, 0xFFE4D9FF, 0xFFD3E8FF, 0xFFCFF5E7, 0xFFE8EDDF).map { Color(it) }

private val scheme = lightColorScheme(
    primary = Tomato, onPrimary = Color.White, secondary = Navy,
    background = Bg, onBackground = Navy, surface = Card, onSurface = Navy,
    surfaceVariant = TomatoSoft, onSurfaceVariant = Navy, outline = Navy,
    surfaceContainer = Card, secondaryContainer = TomatoSoft, onSecondaryContainer = Tomato,
)

private val type = Typography(
    displaySmall = TextStyle(fontWeight = FontWeight.Black, fontSize = 34.sp, letterSpacing = (-0.5).sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 28.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 22.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 19.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
)

@Composable
fun RejaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = type) {
        CompositionLocalProvider(LocalContentColor provides Navy, content = content)
    }
}
