package si.mentis.eprevzemmobile.tsp

import kotlin.test.Test
import kotlin.test.assertEquals

class BenchmarkProblemsTest {

    @Test
    fun supplied_problems_load_with_all_cities() {
        val sizes = listOf("bays29", "eil101", "a280", "pr1002", "dca1389")
            .associateWith { loadProblem(it).numberOfCities }

        assertEquals(mapOf("bays29" to 29, "eil101" to 101, "a280" to 280, "pr1002" to 1002, "dca1389" to 1389), sizes)
    }

    @Test
    fun optimal_tour_of_bays29_has_the_published_length() {
        val order = listOf(
            1, 28, 6, 12, 9, 5, 26, 29, 3, 2, 20, 10, 4, 15, 18,
            17, 14, 22, 11, 19, 25, 7, 23, 27, 8, 24, 16, 13, 21,
        )
        val problem = loadProblem("bays29")
        val tour = TSP.Tour(order.map { problem.cities[it - 1] }.toTypedArray())

        problem.evaluate(tour)

        assertEquals(2020.0, tour.distance)
    }
}
