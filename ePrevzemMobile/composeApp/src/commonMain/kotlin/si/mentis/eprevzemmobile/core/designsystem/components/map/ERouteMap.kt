package si.mentis.eprevzemmobile.core.designsystem.components.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import si.mentis.eprevzemmobile.core.designsystem.theme.EPrevzemTheme

@Immutable
data class EMapPoint(val latitude: Double, val longitude: Double)

/** A stop on the map; [title] and [subtitle] appear when the user taps its marker. */
@Immutable
data class EMapStop(val point: EMapPoint, val title: String, val subtitle: String)

/** With more stops than this, numbered markers would cover each other and the map. */
private const val MAX_NUMBERED_STOPS = 30

@Immutable
internal data class PlatformMapMarker(val stop: EMapStop, val icon: ImageBitmap)

/**
 * Native map with [markers] and one line through [line]. The camera shows all
 * markers when the map first appears and is left to the user after that.
 */
@Composable
internal expect fun PlatformRouteMap(
    markers: List<PlatformMapMarker>,
    line: List<EMapPoint>,
    lineColor: Color,
    lineDashed: Boolean,
    modifier: Modifier = Modifier,
)

/**
 * Map of a route. [stops] are in visiting order and the first one is the start.
 * [numbered] writes the order into the markers of a short route; in a long one
 * only the start stands out. [lineDashed] marks a line that does not follow roads.
 */
@Composable
fun ERouteMap(
    stops: List<EMapStop>,
    line: List<EMapPoint>,
    numbered: Boolean,
    lineDashed: Boolean,
    modifier: Modifier = Modifier,
) {
    val showNumbers = numbered && stops.size <= MAX_NUMBERED_STOPS
    val icons = rememberStopIcons(numberCount = if (showNumbers) stops.size else 0)
    val markers = remember(stops, icons) {
        // Later markers are drawn on top, so the start comes last.
        stops.mapIndexed { index, stop ->
            val icon = icons.numbered.getOrNull(index) ?: if (index == 0 && numbered) icons.start else icons.plain
            PlatformMapMarker(stop, icon)
        }.reversed()
    }
    PlatformRouteMap(
        markers = markers,
        line = line,
        lineColor = EPrevzemTheme.colors.primary,
        lineDashed = lineDashed,
        modifier = modifier,
    )
}

private class StopIcons(val plain: ImageBitmap, val start: ImageBitmap, val numbered: List<ImageBitmap>)

@Composable
private fun rememberStopIcons(numberCount: Int): StopIcons {
    val colors = EPrevzemTheme.colors
    val numberStyle = EPrevzemTheme.typography.caption.copy(
        fontWeight = FontWeight.Bold,
        letterSpacing = EPrevzemTheme.typography.body.letterSpacing,
    )
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val textMeasurer = rememberTextMeasurer()

    return remember(colors, numberStyle, density, layoutDirection, textMeasurer, numberCount) {
        fun icon(sizeDp: Int, fill: Color, ring: Color, text: String? = null, textColor: Color = ring): ImageBitmap {
            val sizePx = with(density) { sizeDp.dp.roundToPx() }
            val ringPx = with(density) { 2.dp.toPx() }
            val bitmap = ImageBitmap(sizePx, sizePx)
            CanvasDrawScope().draw(density, layoutDirection, Canvas(bitmap), Size(sizePx.toFloat(), sizePx.toFloat())) {
                drawCircle(color = ring)
                drawCircle(color = fill, radius = size.minDimension / 2 - ringPx)
                if (text != null) {
                    val measured = textMeasurer.measure(text, numberStyle)
                    drawText(
                        textLayoutResult = measured,
                        color = textColor,
                        topLeft = Offset(
                            (size.width - measured.size.width) / 2,
                            (size.height - measured.size.height) / 2,
                        ),
                    )
                }
            }
            return bitmap
        }

        StopIcons(
            plain = icon(12, fill = colors.primary, ring = colors.surface),
            start = icon(26, fill = colors.primary, ring = colors.surface, text = "1"),
            // The start is filled and the other stops are outlined, so the start is easy to find.
            numbered = List(numberCount) { index ->
                val start = index == 0
                icon(
                    sizeDp = 26,
                    fill = if (start) colors.primary else colors.surface,
                    ring = if (start) colors.surface else colors.primary,
                    text = "${index + 1}",
                )
            },
        )
    }
}
