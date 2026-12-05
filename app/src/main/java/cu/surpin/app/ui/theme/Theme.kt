package cu.surpin.app.ui.theme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
private val scheme = lightColorScheme(primary = SurpinBlue, onPrimary = White, secondary = SurpinRed, onSecondary = White, background = Breeze, onBackground = Ink, surface = White, onSurface = Ink, error = SurpinRed, onError = White)
@Composable fun SurpinTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = SurpinTypography, shapes = Shapes(medium = RoundedCornerShape(14.dp), large = RoundedCornerShape(20.dp)), content = content)
}
