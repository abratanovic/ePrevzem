package si.mentis.eprevzemmobile.data.route

/** The locations a user can choose from when planning a route. */
interface LocationRepository {
    /** All known locations; their ids are the ones used in [RouteMatrices.locationIds]. */
    suspend fun getLocations(): List<RouteLocation>
}
