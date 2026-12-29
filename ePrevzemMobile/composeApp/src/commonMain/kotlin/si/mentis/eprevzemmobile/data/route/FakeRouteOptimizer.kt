package si.mentis.eprevzemmobile.data.route

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Stand-in until the genetic algorithm is connected. Reports the selected order
 * first and then a nearest-neighbour order if it is shorter. Distances are
 * straight lines and time assumes a constant speed.
 */
class FakeRouteOptimizer : RouteOptimizer {

    override fun optimize(
        locations: List<RouteLocation>,
        goal: RouteGoal,
        settings: RouteSettings,
    ): Flow<RouteUpdate> = flow {
        val rejection = rejectionFor(locations, settings)
        if (rejection != null) {
            emit(RouteUpdate.Rejected(rejection))
            return@flow
        }

        var best = routeOf(locations)
        delay(500)
        emit(RouteUpdate.Improved(best))

        val candidate = routeOf(nearestNeighbourOrder(locations))
        delay(500)
        if (candidate.totalDistanceMeters < best.totalDistanceMeters) {
            best = candidate
            emit(RouteUpdate.Improved(best))
        }
        emit(RouteUpdate.Finished(best))
    }

    private fun nearestNeighbourOrder(locations: List<RouteLocation>): List<RouteLocation> {
        val remaining = locations.drop(1).toMutableList()
        val ordered = mutableListOf(locations.first())
        while (remaining.isNotEmpty()) {
            val next = remaining.minBy { distanceMeters(ordered.last(), it) }
            remaining.remove(next)
            ordered.add(next)
        }
        return ordered
    }

    private fun routeOf(ordered: List<RouteLocation>): OptimizedRoute {
        val distance = ordered.indices.sumOf { distanceMeters(ordered[it], ordered[(it + 1) % ordered.size]) }
        return OptimizedRoute(ordered, distance, distance / METERS_PER_SECOND)
    }

    private fun distanceMeters(from: RouteLocation, to: RouteLocation): Double {
        val latitudeSin = sin(radians(to.latitude - from.latitude) / 2)
        val longitudeSin = sin(radians(to.longitude - from.longitude) / 2)
        val h = latitudeSin * latitudeSin +
            cos(radians(from.latitude)) * cos(radians(to.latitude)) * longitudeSin * longitudeSin
        return 2 * EARTH_RADIUS_METERS * asin(sqrt(h))
    }

    private fun radians(degrees: Double): Double = degrees * PI / 180

    companion object {
        private const val EARTH_RADIUS_METERS = 6_371_000.0
        private const val METERS_PER_SECOND = 60 / 3.6

        /** Real Direct4.me lockers with approximate (town-level) coordinates. */
        val sampleLocations: List<RouteLocation> = listOf(
            RouteLocation("sample-1", "Ajdovščina", "Goriška cesta 24", 45.886, 13.905),
            RouteLocation("sample-2", "Brežice", "Ulica stare pravde 34", 45.903, 15.591),
            RouteLocation("sample-3", "Bled", "Ljubljanska cesta 10", 46.369, 14.114),
            RouteLocation("sample-4", "Celje", "Krekov trg 9", 46.231, 15.260),
            RouteLocation("sample-5", "Idrija", "Vodnikova ulica 1", 46.003, 14.028),
            RouteLocation("sample-6", "Grosuplje", "Partizanska cesta 7", 45.955, 14.659),
            RouteLocation("sample-7", "Koper", "Kolodvorska cesta 9", 45.546, 13.730),
            RouteLocation("sample-8", "Murska Sobota", "Trg Zmage 6", 46.662, 16.166),
            RouteLocation("sample-9", "Novo mesto", "Novi trg 7", 45.802, 15.169),
            RouteLocation("sample-10", "Postojna", "Ulica 1. maja 2 A", 45.775, 14.214),
        )
    }
}
