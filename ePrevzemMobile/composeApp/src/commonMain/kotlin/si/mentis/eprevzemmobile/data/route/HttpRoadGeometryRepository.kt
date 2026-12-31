package si.mentis.eprevzemmobile.data.route

import io.ktor.client.call.body
import kotlinx.coroutines.CancellationException
import si.mentis.eprevzemmobile.data.api.ApiClient

class HttpRoadGeometryRepository(
    private val api: ApiClient,
) : RoadGeometryRepository {

    override suspend fun getLegs(stops: List<RouteLocation>): Result<List<RouteLeg>> {
        if (stops.size < 2) return Result.success(emptyList())

        val roundTrip = stops + stops.first()
        val legs = mutableListOf<RouteLeg>()
        return try {
            for (start in 0 until stops.size step LEGS_PER_REQUEST) {
                val end = minOf(start + LEGS_PER_REQUEST, stops.size)
                legs += loadLegs(roundTrip.subList(start, end + 1))
            }
            Result.success(legs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun loadLegs(stops: List<RouteLocation>): List<RouteLeg> {
        val coordinates = stops.joinToString(";") { "${it.longitude},${it.latitude}" }
        val response = api.authorizedGet(
            "/route/v1/driving/$coordinates?overview=false&steps=true&geometries=geojson",
        )
        check(response.status.value in 200..299) { "Road request failed with status ${response.status.value}" }

        val legs = response.body<OsrmResponseDto>().routes.first().legs
        check(legs.size == stops.size - 1) { "Expected ${stops.size - 1} legs, but got ${legs.size}" }

        return legs.mapIndexed { index, leg ->
            RouteLeg(from = stops[index], to = stops[index + 1], points = leg.toPoints())
        }
    }

    private fun OsrmLegDto.toPoints(): List<GeoPoint> =
        steps.flatMap { it.geometry.coordinates }
            .map { (longitude, latitude) -> GeoPoint(latitude, longitude) }

    private companion object {
        const val LEGS_PER_REQUEST = 20
    }
}
