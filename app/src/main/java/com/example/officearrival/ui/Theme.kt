package com.example.officearrival.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val Indigo = Color(0xFF4F46E5)
val Teal = Color(0xFF2DD4BF)
val Slate = Color(0xFF64748B)
val Coral = Color(0xFFFB7185)

private val Light = lightColorScheme(
    primary = Indigo, onPrimary = Color.White,
    secondary = Teal, tertiary = Coral,
    background = Color(0xFFF4F5FF), surface = Color.White,
    surfaceVariant = Color(0xFFE9EAFB), onSurface = Color(0xFF1E1B4B),
    onSurfaceVariant = Color(0xFF55557A)
)

private val Dark = darkColorScheme(
    primary = Color(0xFF8B87FF), onPrimary = Color(0xFF1B1747),
    secondary = Teal, tertiary = Coral,
    background = Color(0xFF0F1020), surface = Color(0xFF1A1B33),
    surfaceVariant = Color(0xFF26284A), onSurface = Color(0xFFE8E8FF),
    onSurfaceVariant = Color(0xFFA9AACF)
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        shapes = Shapes(
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(18.dp),
            large = RoundedCornerShape(24.dp)
        ),
        content = content
    )
}

@Composable
fun GradientBackground(content: @Composable BoxScope.() -> Unit) {
    val bg = MaterialTheme.colorScheme.background
    val tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(tint, bg, bg))),
        content = content
    )
}
