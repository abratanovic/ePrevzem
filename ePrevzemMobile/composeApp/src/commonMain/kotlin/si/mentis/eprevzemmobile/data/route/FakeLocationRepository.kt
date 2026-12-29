package si.mentis.eprevzemmobile.data.route

/** Stand-in until the full Direct4.me list is available. */
class FakeLocationRepository : LocationRepository {
    override suspend fun getLocations(): List<RouteLocation> = FakeRouteOptimizer.sampleLocations
}
