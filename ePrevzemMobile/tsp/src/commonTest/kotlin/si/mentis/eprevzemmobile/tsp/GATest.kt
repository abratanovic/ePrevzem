package si.mentis.eprevzemmobile.tsp

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class GATest {

    private val tinyMatrix = arrayOf(
        "0 12 29 22 13 24 9",
        "19 0 19 3 25 6 17",
        "14 23 0 21 23 8 30",
        "22 9 21 0 4 28 11",
        "7 25 16 18 0 16 26",
        "24 10 5 28 27 0 15",
        "31 13 20 6 14 11 0",
    )

    @Test
    fun result_is_a_valid_tour_with_its_true_length_for_all_seeds_and_settings() {
        val text = scatteredCities(25)
        val algorithms = listOf(GA(100, 0.8, 0.1), GA(3, 1.0, 1.0), GA(4, 0.0, 0.5), GA(7, 1.0, 0.0))

        for (algorithm in algorithms) {
            for (seed in 1L..20L) {
                RandomUtils.setSeed(seed)
                val best = algorithm.execute(TSP(text, maxEvaluations = 2_000))

                val visited = best.path.map { it.index }
                assertEquals(0, visited.first())
                assertEquals((0 until 25).toList(), visited.sorted())
                assertEquals(trueLength(text, best), best.distance)
            }
        }
    }

    @Test
    fun tiny_problem_reaches_the_optimum_found_by_checking_all_tours() {
        val text = matrixProblem(*tinyMatrix)
        val problem = TSP(text, maxEvaluations = 1_000)
        val optimum = permutations((1..6).toList()).minOf { order ->
            val path = (listOf(0) + order).map { problem.cities[it] }.toTypedArray()
            TSP.Tour(path).also(problem::evaluate).distance
        }

        // Strong mutation: with less, a problem this small can settle in a local optimum.
        for (seed in 1L..10L) {
            RandomUtils.setSeed(seed)
            assertEquals(optimum, GA(100, 0.8, 0.5).execute(TSP(text, maxEvaluations = 5_000)).distance)
        }
    }

    @Test
    fun search_finds_a_much_shorter_tour_than_the_same_number_of_random_tours() {
        val text = scatteredCities(40)
        RandomUtils.setSeed(1)
        val random = TSP(text, maxEvaluations = 20_000)
        val bestRandom = (1..20_000).minOf { random.generateTour().also(random::evaluate).distance }

        val best = GA(100, 0.8, 0.1).execute(TSP(text, maxEvaluations = 20_000))

        assertTrue(best.distance < 0.75 * bestRandom, "${best.distance} compared to $bestRandom")
    }

    @Test
    fun same_seed_gives_the_same_tour() {
        fun search(seed: Long): List<Int> {
            RandomUtils.setSeed(seed)
            return GA(20, 0.8, 0.1).execute(TSP(scatteredCities(25), maxEvaluations = 1_000)).path.map { it.index }
        }

        assertEquals(search(5), search(5))
        assertTrue(search(5) != search(6))
    }

    @Test
    fun improvements_only_get_shorter_and_the_last_one_is_the_result() {
        val problem = TSP(scatteredCities(25), maxEvaluations = 3_000)
        val lengths = mutableListOf<Double>()
        val evaluations = mutableListOf<Int>()
        var lastPath = emptyArray<TSP.City>()
        RandomUtils.setSeed(1)

        val best = GA(50, 0.8, 0.1).execute(problem, onImprovement = { tour, evaluationCount ->
            lengths += tour.distance
            evaluations += evaluationCount
            lastPath = tour.path.copyOf()
            // The listener owns its copy; changing it must not disturb the search.
            tour.path.reverse()
            tour.distance = 0.0
        })

        assertTrue(lengths.size > 1)
        assertTrue(lengths.zipWithNext().all { (previous, next) -> next < previous })
        assertTrue(evaluations.zipWithNext().all { (previous, next) -> next > previous })
        assertTrue(evaluations.last() <= 3_000)
        assertEquals(best.distance, lengths.last())
        assertContentEquals(best.path, lastPath)
    }

    @Test
    fun evaluation_budget_is_used_up_exactly_and_never_exceeded() {
        // 1 and 60 end inside the initial population, the others inside a generation.
        for (budget in listOf(1, 60, 100, 101, 777)) {
            val problem = TSP(scatteredCities(10), maxEvaluations = budget)
            GA(100, 0.8, 0.1).execute(problem)
            assertEquals(budget, problem.numberOfEvaluations)
        }
    }

    @Test
    fun problems_with_one_or_two_cities_return_their_only_tour() {
        assertEquals(listOf(0), solve("5 5").path.map { it.index })
        assertEquals(0.0, solve("5 5").distance)
        assertEquals(listOf(0, 1), solve("0 0", "3 4").path.map { it.index })
        assertEquals(10.0, solve("0 0", "3 4").distance)
    }

    @Test
    fun invalid_settings_are_rejected() {
        val invalid = listOf<() -> GA>(
            { GA(2, 0.8, 0.1) },
            { GA(100, -0.1, 0.1) },
            { GA(100, 1.1, 0.1) },
            { GA(100, Double.NaN, 0.1) },
            { GA(100, 0.8, -0.1) },
            { GA(100, 0.8, 1.1) },
            { GA(100, 0.0, 0.0) },
        )
        invalid.forEach { create -> assertFailsWith<IllegalArgumentException> { create() } }
        assertFailsWith<IllegalArgumentException> {
            GA(100, 0.8, 0.1).execute(TSP(scatteredCities(5), maxEvaluations = 0))
        }
    }

    @Test
    fun search_can_be_cancelled_between_evaluations() {
        class Cancelled : Exception()
        val problem = TSP(scatteredCities(10), maxEvaluations = 1_000)

        assertFailsWith<Cancelled> {
            GA(20, 0.8, 0.1).execute(problem, ensureActive = {
                if (problem.numberOfEvaluations == 250) throw Cancelled()
            })
        }
        assertEquals(250, problem.numberOfEvaluations)
    }

    @Test
    fun search_can_be_cancelled_while_no_tour_changes() {
        // With such a rare mutation most generations have nothing to evaluate.
        val problem = TSP(scatteredCities(10), maxEvaluations = 25)
        var checks = 0
        RandomUtils.setSeed(1)

        GA(20, 0.0, 0.0001).execute(problem, ensureActive = { checks++ })

        assertTrue(checks > 10 * problem.numberOfEvaluations, "only $checks checks")
    }

    private fun solve(vararg coordinates: String): TSP.Tour =
        GA(100, 0.8, 0.1).execute(TSP(coordinateProblem(*coordinates), maxEvaluations = 10))

    private fun trueLength(text: String, tour: TSP.Tour): Double {
        val problem = TSP(text, maxEvaluations = 1)
        return TSP.Tour(tour.path.map { problem.cities[it.index] }.toTypedArray()).also(problem::evaluate).distance
    }

    /** Cities spread over a square without a pattern, the same on every run. */
    private fun scatteredCities(count: Int): String =
        coordinateProblem(*Array(count) { "${(it * 37 + 11) % 101} ${(it * it * 53 + 7) % 97}" })

    private fun permutations(items: List<Int>): List<List<Int>> =
        if (items.isEmpty()) listOf(emptyList())
        else items.flatMap { first -> permutations(items - first).map { listOf(first) + it } }
}
