package si.mentis.eprevzemmobile.core.designsystem.components.inputs

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import si.mentis.eprevzemmobile.core.designsystem.theme.EPrevzemTheme
import kotlin.math.roundToInt

/** Labelled slider over the whole numbers of [range]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ESlider(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntProgression,
    modifier: Modifier = Modifier,
    valueLabel: String = value.toString(),
    helper: String? = null,
) {
    val colors = EPrevzemTheme.colors
    val typo = EPrevzemTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val sliderColors = SliderDefaults.colors(
        thumbColor = colors.primary,
        activeTrackColor = colors.primary,
        inactiveTrackColor = colors.primary100,
        activeTickColor = Color.Transparent,
        inactiveTickColor = Color.Transparent,
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = label, style = typo.label, color = colors.textPrimary, modifier = Modifier.weight(1f))
            Text(text = valueLabel, style = typo.label.copy(fontFeatureSettings = "tnum"), color = colors.primary)
        }
        if (helper != null) {
            Text(text = helper, style = typo.bodySmall, color = colors.textSecondary)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { raw ->
                val snapped = range.first + ((raw - range.first) / range.step).roundToInt() * range.step
                if (snapped != value) onValueChange(snapped)
            },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = (range.last - range.first) / range.step - 1,
            interactionSource = interactionSource,
            thumb = {
                SliderDefaults.Thumb(interactionSource, colors = sliderColors, thumbSize = DpSize(20.dp, 20.dp))
            },
            track = { sliderState ->
                SliderDefaults.Track(
                    sliderState = sliderState,
                    colors = sliderColors,
                    drawStopIndicator = null,
                    thumbTrackGapSize = 0.dp,
                    modifier = Modifier.height(4.dp),
                )
            },
            modifier = Modifier.semantics {
                contentDescription = label
                stateDescription = valueLabel
            },
        )
    }
}
