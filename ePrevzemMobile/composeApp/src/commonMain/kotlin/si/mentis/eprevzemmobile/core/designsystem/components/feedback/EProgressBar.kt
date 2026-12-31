package si.mentis.eprevzemmobile.core.designsystem.components.feedback

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import si.mentis.eprevzemmobile.core.designsystem.theme.EPrevzemTheme

/** Progress of a running task: [progress] is 0..1, or null while its length is unknown. */
@Composable
fun EProgressBar(progress: Float?, modifier: Modifier = Modifier) {
    val colors = EPrevzemTheme.colors
    val barModifier = modifier.fillMaxWidth().height(4.dp)
    if (progress == null) {
        LinearProgressIndicator(modifier = barModifier, color = colors.primary, trackColor = colors.primary100)
    } else {
        LinearProgressIndicator(
            progress = { progress },
            modifier = barModifier,
            color = colors.primary,
            trackColor = colors.primary100,
            drawStopIndicator = {},
        )
    }
}
