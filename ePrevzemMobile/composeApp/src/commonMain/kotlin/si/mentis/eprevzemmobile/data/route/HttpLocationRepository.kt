package si.mentis.eprevzemmobile.data.route

import io.ktor.client.call.body
import kotlinx.coroutines.CancellationException
import si.mentis.eprevzemmobile.data.api.ApiClient

/**
 * Reads the pickup stations of the employee's organization.
 *
 * Only stations with a serial number from D4M-001 to D4M-126 are returned,
 * because the bundled matrices have distances and times only for those.
 * If the request fails or there is no such station, the locations of
 * [bundledLocations] are returned instead.
 */
class HttpLocationRepository(
    private val api: ApiClient,
    private val bundledLocations: LocationRepository,
) : LocationRepository {

    override suspend fun getLocations(): List<RouteLocation> {
        val stations = try {
            loadStations()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
        return stations.ifEmpty { bundledLocations.getLocations() }
    }

    private suspend fun loadStations(): List<RouteLocation> {
        val response = api.authorizedGet("/api/org/pickups/stations")
        check(response.status.value in 200..299) { "Station request failed with status ${response.status.value}" }
        return response.body<List<StationDto>>().mapNotNull { it.toLocation() }
    }

    private fun StationDto.toLocation(): RouteLocation? {
        val number = SERIAL_NUMBER.matchEntire(name)?.groupValues?.get(1)?.toInt() ?: return null
        if (number !in 1..LOCATION_COUNT) return null
        return RouteLocation(
            id = number.toString(),
            name = city,
            address = address,
            latitude = latitude,
            longitude = longitude,
        )
    }

    private companion object {
        val SERIAL_NUMBER = Regex("D4M-([0-9]{3})")
        const val LOCATION_COUNT = 126
    }
}
