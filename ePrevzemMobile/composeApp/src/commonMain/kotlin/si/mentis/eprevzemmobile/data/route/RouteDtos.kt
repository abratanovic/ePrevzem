package si.mentis.eprevzemmobile.data.route

import kotlinx.serialization.Serializable

@Serializable
data class LocationDto(
    val id: String,
    val name: String,
    val address: String,
    val postCode: String,
    val latitude: Double,
    val longitude: Double,
)

/** A pickup station of the organization; [name] is its serial number. */
@Serializable
data class StationDto(
    val name: String,
    val address: String,
    val city: String,
    val latitude: Double,
    val longitude: Double,
)

@Serializable
data class OsrmResponseDto(val routes: List<OsrmRouteDto>)

@Serializable
data class OsrmRouteDto(val legs: List<OsrmLegDto>)

@Serializable
data class OsrmLegDto(val steps: List<OsrmStepDto>)

@Serializable
data class OsrmStepDto(val geometry: OsrmGeometryDto)

@Serializable
data class OsrmGeometryDto(val coordinates: List<List<Double>>)
