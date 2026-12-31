package si.mentis.eprevzemmobile.data.route

import kotlinx.serialization.json.Json

class LocalLocationRepository(
    private val readFile: suspend (String) -> String = ::readRouteFile,
) : LocationRepository {

    override suspend fun getLocations(): List<RouteLocation> =
        Json.decodeFromString<List<LocationDto>>(readFile("locations.json")).map { it.toLocation() }

    private fun LocationDto.toLocation() = RouteLocation(
        id = id,
        name = name,
        address = address,
        latitude = latitude,
        longitude = longitude,
    )
}
