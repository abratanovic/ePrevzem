package si.mentis.eprevzemmobile.data.route

import si.mentis.eprevzemmobile.tsp.TSP

/**
 * Travel distances and times between all known locations, as TSPLIB text with a
 * full matrix. Row and column i of both belong to the location `locationIds[i]`.
 */
class RouteMatrices(
    val locationIds: List<String>,
    distanceMeters: String,
    durationSeconds: String,
) {
    internal val distances = TSP(distanceMeters, maxEvaluations = 0)
    internal val durations = TSP(durationSeconds, maxEvaluations = 0)

    init {
        require(distances.numberOfCities == locationIds.size && durations.numberOfCities == locationIds.size) {
            "Both matrices must have one row for each of the ${locationIds.size} locations"
        }
    }
}

/** Supplies the matrices, for example from the files bundled with the app. */
fun interface RouteMatrixSource {
    suspend fun load(): RouteMatrices
}
