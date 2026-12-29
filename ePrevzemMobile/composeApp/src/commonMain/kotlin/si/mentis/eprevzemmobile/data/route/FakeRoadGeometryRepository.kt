package si.mentis.eprevzemmobile.data.route

/**
 * Placeholder until real road data is available: every leg is a straight line.
 * Must not stay in the final app, because the assignment requires real roads.
 */
class FakeRoadGeometryRepository : RoadGeometryRepository {
    override suspend fun getLegs(stops: List<RouteLocation>): Result<List<RouteLeg>> {
        if (stops.size < 2) return Result.success(emptyList())
        val legs = stops.indices.map { index ->
            val from = stops[index]
            val to = stops[(index + 1) % stops.size]
            RouteLeg(from, to, listOf(pointOf(from), pointOf(to)))
        }
        return Result.success(legs)
    }

    private fun pointOf(location: RouteLocation) = GeoPoint(location.latitude, location.longitude)
}
