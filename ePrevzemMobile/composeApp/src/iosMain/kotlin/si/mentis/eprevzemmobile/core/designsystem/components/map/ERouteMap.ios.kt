package si.mentis.eprevzemmobile.core.designsystem.components.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.interop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.get
import kotlinx.cinterop.memScoped
import platform.CoreLocation.CLLocationCoordinate2D
import platform.CoreLocation.CLLocationCoordinate2DMake
import platform.MapKit.MKAnnotationProtocol
import platform.MapKit.MKAnnotationView
import platform.MapKit.MKMapView
import platform.MapKit.MKMapViewDelegateProtocol
import platform.MapKit.MKOverlayProtocol
import platform.MapKit.MKOverlayRenderer
import platform.MapKit.MKPointAnnotation
import platform.MapKit.MKPolyline
import platform.MapKit.MKPolylineRenderer
import platform.MapKit.addOverlay
import platform.MapKit.overlays
import platform.MapKit.removeOverlays
import platform.UIKit.UIColor
import platform.UIKit.UIImage
import platform.darwin.NSObject

@OptIn(ExperimentalForeignApi::class)
@Composable
internal actual fun PlatformRouteMap(
    markers: List<PlatformMapMarker>,
    line: List<EMapPoint>,
    lineColor: Color,
    lineDashed: Boolean,
    modifier: Modifier,
) {
    // The map holds its delegate weakly, so it is remembered to outlive composition.
    val delegate = remember { RouteMapDelegate() }

    UIKitView(
        modifier = modifier,
        factory = { MKMapView().apply { setDelegate(delegate) } },
        update = { mapView ->
            delegate.lineColor = lineColor.toUIColor()
            delegate.lineDashed = lineDashed
            mapView.removeOverlays(mapView.overlays)
            if (line.size >= 2) mapView.addOverlay(line.toPolyline())

            // The markers stay the same while the search only changes the line.
            if (delegate.shownMarkers !== markers) {
                val first = delegate.shownMarkers == null
                delegate.shownMarkers = markers
                mapView.removeAnnotations(mapView.annotations)
                val annotations = markers.map { marker ->
                    StopAnnotation(delegate.imageOf(marker.icon)).apply {
                        val point = marker.stop.point
                        setCoordinate(CLLocationCoordinate2DMake(point.latitude, point.longitude))
                        setTitle(marker.stop.title)
                        setSubtitle(marker.stop.subtitle)
                    }
                }
                if (first) mapView.showAnnotations(annotations, animated = false) else mapView.addAnnotations(annotations)
            }
        },
    )
}

private class StopAnnotation(val image: UIImage) : MKPointAnnotation()

private class RouteMapDelegate : NSObject(), MKMapViewDelegateProtocol {
    var lineColor: UIColor = UIColor.blackColor
    var lineDashed = false
    var shownMarkers: List<PlatformMapMarker>? = null

    /** Most stops share one icon, and each conversion encodes a PNG. */
    private val images = mutableMapOf<ImageBitmap, UIImage>()

    fun imageOf(icon: ImageBitmap): UIImage = images.getOrPut(icon) { icon.toUIImage() }

    override fun mapView(mapView: MKMapView, viewForAnnotation: MKAnnotationProtocol): MKAnnotationView? {
        val stop = viewForAnnotation as? StopAnnotation ?: return null
        val reuseId = "route-stop"
        val view = mapView.dequeueReusableAnnotationViewWithIdentifier(reuseId)
            ?: MKAnnotationView(annotation = stop, reuseIdentifier = reuseId)
        view.annotation = stop
        view.image = stop.image
        view.canShowCallout = true
        return view
    }

    override fun mapView(mapView: MKMapView, rendererForOverlay: MKOverlayProtocol): MKOverlayRenderer =
        MKPolylineRenderer(polyline = rendererForOverlay as MKPolyline).apply {
            strokeColor = lineColor
            lineWidth = if (lineDashed) 2.0 else 4.0
            if (lineDashed) lineDashPattern = listOf(6, 5)
        }
}

@OptIn(ExperimentalForeignApi::class)
private fun List<EMapPoint>.toPolyline(): MKPolyline = memScoped {
    val coordinates = allocArray<CLLocationCoordinate2D>(size)
    forEachIndexed { index, point ->
        coordinates[index].latitude = point.latitude
        coordinates[index].longitude = point.longitude
    }
    MKPolyline.polylineWithCoordinates(coordinates, count = size.toULong())
}

private fun Color.toUIColor() =
    UIColor(red = red.toDouble(), green = green.toDouble(), blue = blue.toDouble(), alpha = alpha.toDouble())
