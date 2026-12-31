package si.mentis.eprevzemmobile.data.route

data class GeoPoint(val latitude: Double, val longitude: Double)

/** The road between two consecutive stops, as [points] to connect with a line. */
data class RouteLeg(
    val from: RouteLocation,
    val to: RouteLocation,
    val points: List<GeoPoint>,
)

/** Supplies the roads of a route, so that the map does not show straight lines. */
interface RoadGeometryRepository {
    /**
     * Legs of the round trip over [stops] in the given order, for example
     * [OptimizedRoute.locations]. The last leg leads back to the first stop.
     * Fewer than two stops have no legs.
     *
     * Fails with [Result.failure] if the roads of any leg are missing or cannot be
     * loaded; an implementation must not replace them with straight lines.
     */
    suspend fun getLegs(stops: List<RouteLocation>): Result<List<RouteLeg>>
}
