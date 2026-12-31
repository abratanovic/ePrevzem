package si.mentis.eprevzemmobile.data.route

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class FakeRouteOptimizerTest {

    private val optimizer: RouteOptimizer = FakeRouteOptimizer()
    private val locations = FakeRouteOptimizer.sampleLocations

    @Test
    fun final_route_visits_each_selected_location_once() = runTest {
        val selected = locations.drop(2)

        val route = finalRoute(selected)

        assertEquals(selected.size, route.locations.size)
        assertEquals(selected.toSet(), route.locations.toSet())
    }

    @Test
    fun final_route_keeps_first_selected_location_first() = runTest {
        val selected = locations.reversed()

        assertEquals(selected.first(), finalRoute(selected).locations.first())
    }

    @Test
    fun improvements_only_get_shorter_and_last_one_is_the_final_route() = runTest {
        val updates = optimizer.optimize(locations, RouteGoal.Distance).toList()

        val improvements = updates.filterIsInstance<RouteUpdate.Improved>().map { it.route }
        val finished = assertIs<RouteUpdate.Finished>(updates.last())
        assertTrue(improvements.size > 1)
        improvements.zipWithNext { previous, next ->
            assertTrue(next.totalDistanceMeters < previous.totalDistanceMeters)
        }
        assertEquals(improvements.last(), finished.route)
    }

    @Test
    fun invalid_input_is_rejected_with_a_reason() = runTest {
        assertEquals(RouteRejection.NoLocations, rejection(emptyList(), RouteSettings()))
        assertEquals(RouteRejection.RepeatedLocation, rejection(locations + locations.first(), RouteSettings()))
        assertEquals(RouteRejection.PopulationTooSmall, rejection(locations, RouteSettings(populationSize = 2)))
        assertEquals(
            RouteRejection.ProbabilityOutOfRange,
            rejection(locations, RouteSettings(crossoverProbability = 1.1)),
        )
        assertEquals(
            RouteRejection.ProbabilityOutOfRange,
            rejection(locations, RouteSettings(mutationProbability = Double.NaN)),
        )
        assertEquals(
            RouteRejection.NoVariation,
            rejection(locations, RouteSettings(crossoverProbability = 0.0, mutationProbability = 0.0)),
        )
        assertEquals(RouteRejection.NoEvaluations, rejection(locations, RouteSettings(maxEvaluations = 0)))
    }

    @Test
    fun default_budget_is_5000_evaluations_per_location() {
        assertEquals(145_000, RouteSettings().evaluationsFor(29))
        assertEquals(500, RouteSettings(maxEvaluations = 500).evaluationsFor(29))
    }

    private suspend fun finalRoute(selected: List<RouteLocation>): OptimizedRoute =
        assertIs<RouteUpdate.Finished>(optimizer.optimize(selected, RouteGoal.Time).toList().last()).route

    private suspend fun rejection(selected: List<RouteLocation>, settings: RouteSettings): RouteRejection =
        assertIs<RouteUpdate.Rejected>(
            optimizer.optimize(selected, RouteGoal.Distance, settings).toList().single(),
        ).reason
}
