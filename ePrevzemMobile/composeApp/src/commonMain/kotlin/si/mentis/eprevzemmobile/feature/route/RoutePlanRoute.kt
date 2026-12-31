package si.mentis.eprevzemmobile.feature.route

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import si.mentis.eprevzemmobile.AppContainer
import si.mentis.eprevzemmobile.data.route.LocationRepository

/** Selection of lockers and settings. The caller keeps [state], because this screen is left for the map. */
@Composable
fun RoutePlanRoute(
    state: RoutePlanState,
    onStateChange: ((RoutePlanState) -> RoutePlanState) -> Unit,
    onSearch: (RouteRequest) -> Unit,
    locationRepository: LocationRepository = AppContainer.locationRepository,
) {
    LaunchedEffect(Unit) {
        if (state.locations == null) {
            val locations = locationRepository.getLocations()
            onStateChange { it.withLocations(locations) }
        }
    }

    RoutePlanScreen(
        state = state,
        onEvent = { event ->
            when (event) {
                is RoutePlanEvent.GoalSelected -> onStateChange { it.copy(goal = event.goal) }
                RoutePlanEvent.SettingsToggled -> onStateChange { it.copy(settingsExpanded = !it.settingsExpanded) }
                is RoutePlanEvent.SettingsChanged -> onStateChange { it.copy(settings = event.settings) }
                is RoutePlanEvent.QueryChanged -> onStateChange { it.copy(query = event.query) }
                is RoutePlanEvent.LocationToggled -> onStateChange { it.withSelection(event.id, event.selected) }
                RoutePlanEvent.VisibleToggled -> onStateChange { it.withVisibleToggled() }
                RoutePlanEvent.SearchClicked -> onSearch(state.toRequest())
            }
        },
    )
}
