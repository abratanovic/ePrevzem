package si.mentis.eprevzemmobile.feature.route

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.withContext
import si.mentis.eprevzemmobile.AppContainer
import si.mentis.eprevzemmobile.core.designsystem.components.map.EMapPoint
import si.mentis.eprevzemmobile.core.designsystem.components.map.simplified
import si.mentis.eprevzemmobile.data.route.RoadGeometryRepository
import si.mentis.eprevzemmobile.data.route.RouteLeg
import si.mentis.eprevzemmobile.data.route.RouteOptimizer

/** Pause between two redraws of the search, which can improve the route thousands of times per second. */
private const val REDRAW_MILLIS = 50L

/** Not visible even when the map shows single streets. */
private const val ROAD_TOLERANCE_METERS = 3.0

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun RouteMapRoute(
    request: RouteRequest,
    onBack: () -> Unit,
    routeOptimizer: RouteOptimizer = AppContainer.routeOptimizer,
    roadGeometryRepository: RoadGeometryRepository = AppContainer.roadGeometryRepository,
) {
    var state by remember(request) { mutableStateOf(RouteMapState(request.locations, request.goal)) }

    BackHandler(onBack = onBack)

    // Each effect belongs to one phase, so leaving the phase also cancels its work.
    when (state.phase) {
        RouteMapPhase.Searching -> LaunchedEffect(request) {
            routeOptimizer.optimize(request.locations, request.goal, request.settings)
                .runningFold(state) { current, update -> current.after(update) }
                .conflate()
                .collect { latest ->
                    // The user may have just stopped the search or switched to the list.
                    if (state.phase == RouteMapPhase.Searching) state = latest.copy(showList = state.showList)
                    delay(REDRAW_MILLIS)
                }
        }

        RouteMapPhase.LoadingRoads -> LaunchedEffect(request) {
            val legs = roadGeometryRepository.getLegs(state.route?.locations.orEmpty())
            state = legs.fold(
                onSuccess = {
                    val roads = withContext(Dispatchers.Default) { it.toLine() }
                    state.copy(phase = RouteMapPhase.Done, roads = roads)
                },
                onFailure = { state.copy(phase = RouteMapPhase.RoadsFailed) },
            )
        }

        RouteMapPhase.Done, RouteMapPhase.RoadsFailed, RouteMapPhase.SearchFailed -> Unit
    }

    RouteMapScreen(
        state = state,
        onEvent = { event ->
            when (event) {
                RouteMapEvent.BackClicked -> onBack()
                is RouteMapEvent.ViewSelected -> state = state.copy(showList = event.showList)
                RouteMapEvent.StopClicked,
                RouteMapEvent.RetryRoadsClicked,
                -> state = state.copy(phase = RouteMapPhase.LoadingRoads)
                RouteMapEvent.SearchAgainClicked ->
                    state = RouteMapState(request.locations, request.goal, showList = state.showList)
            }
        },
    )
}

private fun List<RouteLeg>.toLine(): List<EMapPoint> =
    flatMap { it.points }.map { EMapPoint(it.latitude, it.longitude) }.simplified(ROAD_TOLERANCE_METERS)
