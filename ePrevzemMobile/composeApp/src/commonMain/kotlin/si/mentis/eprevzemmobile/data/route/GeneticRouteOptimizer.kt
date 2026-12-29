package si.mentis.eprevzemmobile.data.route

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import si.mentis.eprevzemmobile.tsp.GA
import si.mentis.eprevzemmobile.tsp.RandomUtils
import si.mentis.eprevzemmobile.tsp.TSP

/**
 * Finds the route with the genetic algorithm from the tsp module.
 *
 * Every selected location must be in the matrices of [matrixSource]; otherwise
 * the flow fails with an [IllegalArgumentException]. A fixed [seed] makes a
 * search repeatable; without it every search takes a new seed from the time.
 */
class GeneticRouteOptimizer(
    private val matrixSource: RouteMatrixSource,
    private val seed: Long? = null,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : RouteOptimizer {

    override fun optimize(
        locations: List<RouteLocation>,
        goal: RouteGoal,
        settings: RouteSettings,
    ): Flow<RouteUpdate> = channelFlow {
        val rejection = rejectionFor(locations, settings)
        if (rejection != null) {
            send(RouteUpdate.Rejected(rejection))
            return@channelFlow
        }

        val matrices = matrixSource.load()
        val indices = locations.map { matrices.indexOf(it) }
        val maxEvaluations = settings.evaluationsFor(locations.size)
        // Both problems hold the same cities in the same order, so a tour of one is a tour of the other.
        val distances = matrices.distances.subset(indices, maxEvaluations)
        val durations = matrices.durations.subset(indices, maxEvaluations)

        fun routeOf(tour: TSP.Tour) = OptimizedRoute(
            locations = tour.path.map { locations[it.index] },
            totalDistanceMeters = distances.length(tour),
            totalDurationSeconds = durations.length(tour),
        )

        val algorithm = GA(settings.populationSize, settings.crossoverProbability, settings.mutationProbability)
        val best = searchLock.withLock {
            if (seed != null) RandomUtils.setSeed(seed) else RandomUtils.setSeedFromTime()
            algorithm.execute(
                problem = if (goal == RouteGoal.Distance) distances else durations,
                ensureActive = { ensureActive() },
                // Never fails to send, because the buffer is unlimited.
                onImprovement = { tour, _ -> trySend(RouteUpdate.Improved(routeOf(tour))) },
            )
        }
        send(RouteUpdate.Finished(routeOf(best)))
    }.buffer(Channel.UNLIMITED).flowOn(dispatcher)

    private fun RouteMatrices.indexOf(location: RouteLocation): Int {
        val index = locationIds.indexOf(location.id)
        require(index >= 0) { "No distances and times for location ${location.id}" }
        return index
    }

    private companion object {
        /** RandomUtils is shared by the whole app, so only one search may use it at a time. */
        val searchLock = Mutex()
    }
}
