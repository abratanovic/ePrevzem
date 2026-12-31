package si.mentis.eprevzemmobile.feature.route

import si.mentis.eprevzemmobile.data.route.RouteGoal

sealed interface RoutePlanEvent {
    data class GoalSelected(val goal: RouteGoal) : RoutePlanEvent
    data object SettingsToggled : RoutePlanEvent
    data class SettingsChanged(val settings: SearchSettings) : RoutePlanEvent
    data class QueryChanged(val query: String) : RoutePlanEvent
    data class LocationToggled(val id: String, val selected: Boolean) : RoutePlanEvent
    data object VisibleToggled : RoutePlanEvent
    data object SearchClicked : RoutePlanEvent
}
