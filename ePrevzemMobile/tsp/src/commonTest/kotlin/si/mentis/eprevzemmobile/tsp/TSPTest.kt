package si.mentis.eprevzemmobile.tsp

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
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

    @Test
    fun matrix_weights_depend_on_the_direction() {
        val problem = TSP(matrixProblem("0 1 10", "10 0 1", "1 10 0"), maxEvaluations = 10)

        assertEquals(3.0, lengthOf(problem, 0, 1, 2))
        assertEquals(30.0, lengthOf(problem, 0, 2, 1))
    }

    @Test
    fun problem_loads_with_windows_line_endings_and_without_eof() {
        val text = coordinateProblem("0 0", "3 0", "3 4").replace("EOF\n", "").replace("\n", "\r\n")

        assertEquals(12.0, lengthOf(TSP(text, maxEvaluations = 10), 0, 1, 2))
    }

    @Test
    fun unsupported_or_malformed_problems_are_rejected_with_the_cause() {
        val coordinates = coordinateProblem("0 0", "3 0")
        val matrix = matrixProblem("0 1", "1 0")

        assertRejected("EDGE_WEIGHT_TYPE", coordinates.replace("EUC_2D", "GEO"))
        assertRejected("EDGE_WEIGHT_FORMAT", matrix.replace("FULL_MATRIX", "UPPER_ROW"))
        assertRejected("TYPE", coordinates.replace(": TSP", ": CVRP"))
        assertRejected("DIMENSION", coordinates.replace("DIMENSION: 2", ""))
        assertRejected("NODE_COORD_SECTION", coordinates.replace("DIMENSION: 2", "DIMENSION: 3"))
        assertRejected("EDGE_WEIGHT_SECTION", matrix.replace("DIMENSION: 2", "DIMENSION: 3"))
        assertRejected("NODE_COORD_SECTION", coordinates.replace("3 0", "x 0"))
        assertRejected("NODE_COORD_SECTION", coordinates.replace("2 3 0", "1 3 0"))
        assertRejected("DIMENSION", "")
    }

    @Test
    fun length_is_the_evaluated_distance_but_costs_no_evaluation() {
        val problem = TSP(matrixProblem("0 1 10", "10 0 1", "1 10 0"), maxEvaluations = 10)
        val tour = TSP.Tour(problem.cities.toTypedArray())

        assertEquals(3.0, problem.length(tour))
        assertEquals(0, problem.numberOfEvaluations)
    }

    @Test
    fun subset_keeps_the_chosen_order_directed_weights_and_original_cities() {
        val problem = TSP(matrixProblem("0 1 2 3", "4 0 5 6", "7 8 0 9", "10 11 12 0"), maxEvaluations = 0)

        val subset = problem.subset(listOf(3, 0, 2), maxEvaluations = 5)
        val tour = TSP.Tour(subset.cities.toTypedArray())

        assertEquals(listOf(0, 1, 2), subset.cities.map { it.index })
        assertEquals(listOf(3, 0, 2), subset.cities.map { it.originalIndex })
        assertEquals(10.0 + 2.0 + 9.0, subset.length(tour))
        assertEquals(5, subset.maxEvaluations)
        assertEquals(listOf(2, 3), subset.subset(listOf(2, 0), maxEvaluations = 5).cities.map { it.originalIndex })
        assertEquals(3, subset.generateTour().path.first().originalIndex)
    }

    @Test
    fun subset_of_a_coordinate_problem_keeps_the_distances() {
        val problem = TSP(coordinateProblem("9 9", "0 0", "3 0", "3 4"), maxEvaluations = 0)

        val subset = problem.subset(listOf(1, 3, 2), maxEvaluations = 5)

        assertEquals(12.0, subset.length(TSP.Tour(subset.cities.toTypedArray())))
    }

    @Test
    fun subset_rejects_empty_repeated_and_unknown_cities() {
        val problem = TSP(coordinateProblem("0 0", "3 0"), maxEvaluations = 10)

        for (indices in listOf(emptyList(), listOf(1, 1), listOf(0, 2), listOf(-1))) {
            assertFailsWith<IllegalArgumentException> { problem.subset(indices, maxEvaluations = 10) }
        }
    }

    private fun assertRejected(cause: String, text: String) {
        val error = assertFailsWith<IllegalArgumentException> { TSP(text, maxEvaluations = 10) }
        assertTrue(cause in error.message.orEmpty(), "expected $cause in: ${error.message}")
    }

    private fun lengthOf(problem: TSP, vararg order: Int): Double =
        TSP.Tour(order.map { problem.cities[it] }.toTypedArray()).also(problem::evaluate).distance

    private fun evaluatedLength(vararg coordinates: String): Double {
        val problem = TSP(coordinateProblem(*coordinates), maxEvaluations = 10)
        return problem.generateTour().also(problem::evaluate).distance
    }
}
