package si.mentis.eprevzemmobile.feature.route

import androidx.compose.runtime.Immutable
import si.mentis.eprevzemmobile.core.designsystem.components.map.EMapPoint
import si.mentis.eprevzemmobile.data.route.OptimizedRoute
import si.mentis.eprevzemmobile.data.route.RouteGoal
import si.mentis.eprevzemmobile.data.route.RouteLocation
import si.mentis.eprevzemmobile.data.route.RouteUpdate

enum class RouteMapPhase { Searching, LoadingRoads, Done, RoadsFailed, SearchFailed }

@Immutable
data class RouteMapState(
    val locations: List<RouteLocation>,
    val goal: RouteGoal,
    val phase: RouteMapPhase = RouteMapPhase.Searching,
    val percent: Int = 0,
    /** The best route so far, or null before the first one. */
    val route: OptimizedRoute? = null,
    /** The round trip along the roads; filled in [RouteMapPhase.Done]. */
    val roads: List<EMapPoint> = emptyList(),
    val showList: Boolean = false,
) {
    fun after(update: RouteUpdate): RouteMapState = when (update) {
        is RouteUpdate.Improved -> copy(route = update.route)
        is RouteUpdate.Progress -> copy(percent = update.percent)
        is RouteUpdate.Finished -> copy(route = update.route, phase = RouteMapPhase.LoadingRoads)
        is RouteUpdate.Rejected -> copy(phase = RouteMapPhase.SearchFailed)
    }
}
