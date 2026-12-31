package si.mentis.eprevzemmobile.data.route

import kotlinx.coroutines.flow.Flow

/** A locker location that can be included in a route. */
data class RouteLocation(
    val id: String,
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
)

/** What the search minimises. */
enum class RouteGoal { Distance, Time }

/** Genetic algorithm settings. Defaults gave the best results for the bundled lockers overall; see results/tuning in the repository root. */
data class RouteSettings(
    val populationSize: Int = 50,
    val crossoverProbability: Double = 0.8,
    val mutationProbability: Double = 0.5,
    /** Evaluation budget (maxFes); null means [EVALUATIONS_PER_LOCATION] per location. */
    val maxEvaluations: Int? = null,
) {
    fun evaluationsFor(locationCount: Int): Int =
        maxEvaluations ?: (EVALUATIONS_PER_LOCATION * locationCount)

    companion object {
        const val EVALUATIONS_PER_LOCATION = 5000
    }
}

/**
 * A round trip: [locations] in visiting order, starting at the first selected
 * location. Totals include the way back to the start, which is not repeated in
 * the list.
 */
data class OptimizedRoute(
    val locations: List<RouteLocation>,
    val totalDistanceMeters: Double,
    val totalDurationSeconds: Double,
)

enum class RouteRejection {
    NoLocations,

    /** The same location is selected more than once. */
    RepeatedLocation,

    /** There are no distances and times for a selected location. */
    UnknownLocation,

    /** Fewer than 3 individuals: two different parents cannot always be selected. */
    PopulationTooSmall,

    /** A probability is outside 0..1. */
    ProbabilityOutOfRange,

    /** Both probabilities are 0, so the search could never change a route. */
    NoVariation,

    /** The evaluation budget is below 1. */
    NoEvaluations,
}

sealed interface RouteUpdate {
    /** A new best route was found; the search continues. */
    data class Improved(val route: OptimizedRoute) : RouteUpdate

    /** The search has used [percent] (1..100) of its evaluation budget. */
    data class Progress(val percent: Int) : RouteUpdate

    /** The search ended; always the last update of a successful search. */
    data class Finished(val route: OptimizedRoute) : RouteUpdate

    /** The input is invalid and no search was made; the only update. */
    data class Rejected(val reason: RouteRejection) : RouteUpdate
}

/** Finds a short or fast round trip over the selected locations. */
interface RouteOptimizer {
    /** The search starts on collection and stops when the collector is cancelled. */
    fun optimize(
        locations: List<RouteLocation>,
        goal: RouteGoal,
        settings: RouteSettings = RouteSettings(),
    ): Flow<RouteUpdate>
}

/** Returns why the input cannot be searched, or null if it is valid. */
internal fun rejectionFor(locations: List<RouteLocation>, settings: RouteSettings): RouteRejection? = when {
    locations.isEmpty() -> RouteRejection.NoLocations
    locations.distinctBy { it.id }.size < locations.size -> RouteRejection.RepeatedLocation
    settings.populationSize < 3 -> RouteRejection.PopulationTooSmall
    settings.crossoverProbability !in 0.0..1.0 -> RouteRejection.ProbabilityOutOfRange
    settings.mutationProbability !in 0.0..1.0 -> RouteRejection.ProbabilityOutOfRange
    settings.crossoverProbability == 0.0 && settings.mutationProbability == 0.0 -> RouteRejection.NoVariation
    settings.evaluationsFor(locations.size) < 1 -> RouteRejection.NoEvaluations
    else -> null
}
