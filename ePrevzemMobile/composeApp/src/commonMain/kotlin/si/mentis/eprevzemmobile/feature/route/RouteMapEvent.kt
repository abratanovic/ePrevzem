package si.mentis.eprevzemmobile.feature.route

sealed interface RouteMapEvent {
    data object BackClicked : RouteMapEvent
    data class ViewSelected(val showList: Boolean) : RouteMapEvent
    data object StopClicked : RouteMapEvent
    data object RetryRoadsClicked : RouteMapEvent
    data object SearchAgainClicked : RouteMapEvent
}
