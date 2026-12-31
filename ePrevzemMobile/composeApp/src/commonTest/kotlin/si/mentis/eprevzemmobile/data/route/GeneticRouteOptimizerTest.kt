package si.mentis.eprevzemmobile.data.route

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.coroutines.ContinuationInterceptor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue

class GeneticRouteOptimizerTest {

    private val a = location("a")
    private val b = location("b")
    private val c = location("c")
    private val d = location("d")

    // Clockwise (a b c d) is short but slow, counterclockwise is long but fast.
    private val smallMatrices = RouteMatrices(
        locationIds = listOf("a", "b", "c", "d"),
        distanceMeters = matrix("0 10 50 90", "90 0 10 50", "50 90 0 10", "10 50 90 0"),
        durationSeconds = matrix("0 9 5 1", "1 0 9 5", "5 1 0 9", "9 5 1 0"),
    )

    @Test
    fun distance_goal_finds_the_shortest_route_and_reports_both_totals() = runTest {
        val route = finalRoute(listOf(a, b, c, d), RouteGoal.Distance)

        assertEquals(OptimizedRoute(listOf(a, b, c, d), 40.0, 36.0), route)
    }

    @Test
    fun time_goal_finds_the_fastest_route_and_reports_both_totals() = runTest {
        val route = finalRoute(listOf(a, b, c, d), RouteGoal.Time)

        assertEquals(OptimizedRoute(listOf(a, d, c, b), 360.0, 4.0), route)
    }

    @Test
    fun subset_maps_back_to_the_selected_locations_and_starts_at_the_first() = runTest {
        // d -> b -> c -> d is 50 + 10 + 10; d -> c -> b -> d is 90 + 90 + 50.
        val route = finalRoute(listOf(d, c, b), RouteGoal.Distance)

        assertEquals(OptimizedRoute(listOf(d, b, c), 70.0, 23.0), route)
    }

    @Test
    fun one_location_gives_a_route_of_length_zero() = runTest {
        assertEquals(OptimizedRoute(listOf(c), 0.0, 0.0), finalRoute(listOf(c), RouteGoal.Time))
    }

    @Test
    fun improvements_only_get_shorter_and_the_last_one_is_the_final_route() = runTest {
        val updates = largeOptimizer().optimize(largeLocations, RouteGoal.Distance).toList()

        val improvements = updates.filterIsInstance<RouteUpdate.Improved>().map { it.route }
        assertTrue(improvements.size > 1)
        improvements.zipWithNext { previous, next ->
            assertTrue(next.totalDistanceMeters < previous.totalDistanceMeters)
        }
        assertEquals(improvements.last(), assertIs<RouteUpdate.Finished>(updates.last()).route)
    }

    @Test
    fun progress_only_grows_and_ends_near_the_full_budget() = runTest {
        val percents = largeOptimizer().optimize(largeLocations, RouteGoal.Distance).toList()
            .filterIsInstance<RouteUpdate.Progress>().map { it.percent }

        percents.zipWithNext { previous, next -> assertTrue(next > previous) }
        assertTrue(percents.last() in 95..100)
    }

    @Test
    fun invalid_input_is_rejected_with_a_reason() = runTest {
        val all = listOf(a, b, c, d)
        val expected = listOf(
            RouteRejection.NoLocations to rejection(emptyList(), RouteSettings()),
            RouteRejection.RepeatedLocation to rejection(listOf(a, b, a), RouteSettings()),
            RouteRejection.UnknownLocation to rejection(listOf(a, location("unknown")), RouteSettings()),
            RouteRejection.PopulationTooSmall to rejection(all, RouteSettings(populationSize = 2)),
            RouteRejection.ProbabilityOutOfRange to rejection(all, RouteSettings(crossoverProbability = -0.1)),
            RouteRejection.NoVariation to
                rejection(all, RouteSettings(crossoverProbability = 0.0, mutationProbability = 0.0)),
            RouteRejection.NoEvaluations to rejection(all, RouteSettings(maxEvaluations = 0)),
        )

        expected.forEach { (reason, actual) -> assertEquals(reason, actual) }
    }

    @Test
    fun search_runs_on_the_background_dispatcher() = runTest {
        var used: CoroutineDispatcher? = null
        val optimizer = GeneticRouteOptimizer(
            matrixSource = {
                used = currentCoroutineContext()[ContinuationInterceptor] as CoroutineDispatcher
                smallMatrices
            },
        )

        optimizer.optimize(listOf(a, b, c), RouteGoal.Distance).toList()

        assertSame(Dispatchers.Default, used)
    }

    @Test
    fun cancelling_stops_the_search_so_the_next_one_can_start() = runTest {
        val endless = RouteSettings(maxEvaluations = Int.MAX_VALUE)

        // first() cancels the flow after one update; the search would otherwise run for minutes.
        assertIs<RouteUpdate.Improved>(largeOptimizer().optimize(largeLocations, RouteGoal.Distance, endless).first())

        finalRoute(listOf(a, b, c, d), RouteGoal.Distance)
    }

    @Test
    fun parallel_searches_do_not_disturb_each_other() = runTest {
        val alone = largeOptimizer().optimize(largeLocations, RouteGoal.Distance).toList()

        val parallel = List(4) {
            async(Dispatchers.Default) { largeOptimizer().optimize(largeLocations, RouteGoal.Distance).toList() }
        }.awaitAll()

        parallel.forEach { assertEquals(alone, it) }
    }

    private val largeLocations = List(25) { location("$it") }

    private fun largeOptimizer(): RouteOptimizer {
        // Weights without a pattern; the two directions differ.
        val rows = Array(25) { from -> (0 until 25).joinToString(" ") { to -> "${(from * 37 + to * to * 53) % 101 + 1}" } }
        val matrices = RouteMatrices(largeLocations.map { it.id }, matrix(*rows), matrix(*rows))
        return GeneticRouteOptimizer(matrixSource = { matrices }, seed = 1)
    }

    private suspend fun finalRoute(selected: List<RouteLocation>, goal: RouteGoal): OptimizedRoute {
        val optimizer = GeneticRouteOptimizer(matrixSource = { smallMatrices }, seed = 1)
        return assertIs<RouteUpdate.Finished>(optimizer.optimize(selected, goal).toList().last()).route
    }

    private suspend fun rejection(selected: List<RouteLocation>, settings: RouteSettings): RouteRejection {
        val optimizer = GeneticRouteOptimizer(matrixSource = { smallMatrices })
        val updates = optimizer.optimize(selected, RouteGoal.Distance, settings).toList()
        return assertIs<RouteUpdate.Rejected>(updates.single()).reason
    }

    private fun location(id: String) = RouteLocation(id, "Locker $id", "Street $id", 46.0, 15.0)

    private fun matrix(vararg rows: String): String = buildString {
        appendLine("TYPE: ATSP")
        appendLine("DIMENSION: ${rows.size}")
        appendLine("EDGE_WEIGHT_TYPE: EXPLICIT")
        appendLine("EDGE_WEIGHT_FORMAT: FULL_MATRIX")
        appendLine("EDGE_WEIGHT_SECTION")
        rows.forEach { appendLine(it) }
        appendLine("EOF")
    }
}
