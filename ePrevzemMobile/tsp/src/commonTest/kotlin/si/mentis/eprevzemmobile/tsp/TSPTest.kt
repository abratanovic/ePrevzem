package si.mentis.eprevzemmobile.tsp

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TSPTest {

    @Test
    fun evaluate_sums_the_closed_tour_and_counts_one_evaluation() {
        val problem = TSP(coordinateProblem("0 0", "3 0", "3 4"), maxEvaluations = 10)
        val tour = problem.generateTour()

        problem.evaluate(tour)

        assertEquals(12.0, tour.distance)
        assertEquals(1, problem.numberOfEvaluations)
    }

    @Test
    fun coordinate_distances_are_rounded_to_the_nearest_integer() {
        // 1.41 rounds down to 1, 2.83 rounds up to 3; both are travelled twice.
        assertEquals(2.0, evaluatedLength("0 0", "1 1"))
        assertEquals(6.0, evaluatedLength("0 0", "2 2"))
    }

    @Test
    fun generated_tour_starts_at_the_first_city_and_visits_each_city_once() {
        val problem = TSP(coordinateProblem(*Array(20) { "$it 0" }), maxEvaluations = 10)

        for (seed in 1L..50L) {
            RandomUtils.setSeed(seed)
            val visited = problem.generateTour().path.map { it.index }
            assertEquals(0, visited.first())
            assertEquals((0 until 20).toList(), visited.sorted())
        }
    }

    @Test
    fun generated_tours_are_random_but_repeatable_for_a_seed() {
        val problem = TSP(coordinateProblem(*Array(20) { "$it 0" }), maxEvaluations = 10)
        RandomUtils.setSeed(1)
        val first = problem.generateTour().path
        val second = problem.generateTour().path
        RandomUtils.setSeed(1)

        assertContentEquals(first, problem.generateTour().path)
        assertTrue(!first.contentEquals(second))
    }

    private fun evaluatedLength(vararg coordinates: String): Double {
        val problem = TSP(coordinateProblem(*coordinates), maxEvaluations = 10)
        return problem.generateTour().also(problem::evaluate).distance
    }

    private fun coordinateProblem(vararg coordinates: String): String = buildString {
        appendLine("NAME : test")
        appendLine("TYPE : TSP")
        appendLine("DIMENSION: ${coordinates.size}")
        appendLine("EDGE_WEIGHT_TYPE : EUC_2D")
        appendLine("NODE_COORD_SECTION")
        coordinates.forEachIndexed { index, coordinate -> appendLine("${index + 1} $coordinate") }
        appendLine("EOF")
    }
}
