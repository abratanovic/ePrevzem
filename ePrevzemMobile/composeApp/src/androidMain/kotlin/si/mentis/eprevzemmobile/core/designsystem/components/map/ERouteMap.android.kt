package si.mentis.eprevzemmobile.core.designsystem.components.map

import android.content.Context
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.TileSystem
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import si.mentis.eprevzemmobile.core.designsystem.theme.EPrevzemTheme
import kotlin.math.floor

@Composable
internal actual fun PlatformRouteMap(
    markers: List<PlatformMapMarker>,
    line: List<EMapPoint>,
    lineColor: Color,
    lineDashed: Boolean,
    modifier: Modifier,
) {
    var tappedStop by remember(markers) { mutableStateOf<EMapStop?>(null) }

    // osmdroid draws outside of its own bounds.
    Box(modifier = modifier.clipToBounds()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context -> RouteMapView(context) },
            update = { map ->
                map.onStopTapped = { tappedStop = it }
                map.showLine(line, lineColor.toArgb(), lineDashed)
                map.showMarkers(markers)
                map.invalidate()
            },
            onRelease = { map -> map.onDetach() },
        )
        tappedStop?.let { StopLabel(it, Modifier.align(Alignment.TopCenter)) }
    }
}

/** Replaces the bubble of osmdroid, which does not follow the design system. */
@Composable
private fun StopLabel(stop: EMapStop, modifier: Modifier) {
    val colors = EPrevzemTheme.colors
    val typo = EPrevzemTheme.typography
    val spacing = EPrevzemTheme.spacing
    val shape = EPrevzemTheme.shapes.medium
    Column(
        modifier = modifier
            .padding(spacing.sm)
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.border, shape)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
            .padding(horizontal = spacing.md, vertical = spacing.xs),
    ) {
        Text(text = stop.title, style = typo.cardTitle, color = colors.textPrimary)
        Text(text = stop.subtitle, style = typo.bodySmall, color = colors.textSecondary)
    }
}

private const val BORDER_DP = 32
private const val MAX_START_ZOOM = 16.0

private class RouteMapView(context: Context) : MapView(context) {
    private val density = resources.displayMetrics.density
    private var line: List<EMapPoint> = emptyList()
    private var lineZoom: Int? = null
    private var markers: List<PlatformMapMarker> = emptyList()

    /** Receives the tapped stop, or null after a tap next to the markers. */
    var onStopTapped: (EMapStop?) -> Unit = {}

    private val polyline = Polyline(this, true).apply {
        // Taps belong to the markers.
        infoWindow = null
        outlinePaint.strokeCap = Paint.Cap.ROUND
        outlinePaint.strokeJoin = Paint.Join.ROUND
    }

    init {
        setTileSource(TileSourceFactory.MAPNIK)
        setMultiTouchControls(true)
        isHorizontalMapRepetitionEnabled = false
        isVerticalMapRepetitionEnabled = false
        isTilesScaledToDpi = true
        zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
        overlays.add(
            MapEventsOverlay(object : MapEventsReceiver {
                override fun longPressHelper(p: GeoPoint?) = false
                override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                    onStopTapped(null)
                    return true
                }
            }),
        )
        overlays.add(CopyrightOverlay(context))
        overlays.add(polyline)
        addMapListener(object : MapListener {
            override fun onScroll(event: ScrollEvent?) = false
            override fun onZoom(event: ZoomEvent?): Boolean {
                drawLineForZoom()
                return false
            }
        })
        addOnFirstLayoutListener { _, _, _, _, _ ->
            if (markers.isNotEmpty()) {
                val area = BoundingBox.fromGeoPoints(markers.map { it.stop.point.toGeoPoint() })
                zoomToBoundingBox(area, false, (BORDER_DP * density).toInt(), MAX_START_ZOOM, null)
            }
        }
    }

    fun showLine(newLine: List<EMapPoint>, color: Int, dashed: Boolean) {
        polyline.outlinePaint.color = color
        polyline.outlinePaint.strokeWidth = (if (dashed) 2f else 4f) * density
        polyline.outlinePaint.pathEffect =
            if (dashed) DashPathEffect(floatArrayOf(6f * density, 5f * density), 0f) else null
        if (newLine !== line) {
            line = newLine
            lineZoom = null
            drawLineForZoom()
        }
    }

    /** Leaves out the details that are smaller than a pixel, otherwise a long route cannot be panned smoothly. */
    private fun drawLineForZoom() {
        val zoom = floor(zoomLevelDouble).toInt()
        if (zoom == lineZoom) return
        lineZoom = zoom
        val latitude = line.firstOrNull()?.latitude ?: 0.0
        // Half, because the map can be zoomed in almost to the next level.
        val tolerance = TileSystem.GroundResolution(latitude, zoom) / 2
        polyline.setPoints(line.simplified(tolerance).map { it.toGeoPoint() })
    }

    fun showMarkers(newMarkers: List<PlatformMapMarker>) {
        // The markers stay the same while the search only changes the line.
        if (newMarkers === markers) return
        markers = newMarkers
        overlays.removeAll { it is Marker }
        newMarkers.forEach { marker ->
            overlays.add(
                Marker(this).apply {
                    position = marker.stop.point.toGeoPoint()
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    icon = BitmapDrawable(resources, marker.icon.asAndroidBitmap())
                    setOnMarkerClickListener { _, _ ->
                        onStopTapped(marker.stop)
                        controller.animateTo(position)
                        true
                    }
                },
            )
        }
    }
}

private fun EMapPoint.toGeoPoint() = GeoPoint(latitude, longitude)
