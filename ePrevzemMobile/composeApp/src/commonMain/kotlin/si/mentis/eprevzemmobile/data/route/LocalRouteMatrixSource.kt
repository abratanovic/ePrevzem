package si.mentis.eprevzemmobile.data.route

class LocalRouteMatrixSource(
    private val locationRepository: LocationRepository,
    private val readFile: suspend (String) -> String = ::readRouteFile,
) : RouteMatrixSource {

    override suspend fun load(): RouteMatrices = RouteMatrices(
        locationIds = locationRepository.getLocations().map { it.id },
        distanceMeters = readFile("distances.tsp"),
        durationSeconds = readFile("durations.tsp"),
    )
}
