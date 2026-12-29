package si.mentis.eprevzemmobile.tsp

/**
 * Genetic algorithm that searches for the shortest round trip.
 *
 * [popSize] is the number of tours in a generation, [cr] the probability of
 * crossover for a pair of parents and [pm] the probability of mutation for a tour.
 */
class GA(private val popSize: Int, private val cr: Double, private val pm: Double) {

    init {
        require(popSize >= 3) { "popSize must be at least 3, otherwise two different parents cannot be selected" }
        require(cr in 0.0..1.0) { "cr must be between 0 and 1" }
        require(pm in 0.0..1.0) { "pm must be between 0 and 1" }
        require(cr > 0 || pm > 0) { "cr and pm must not both be 0, otherwise no new tour is ever made" }
    }

    /**
     * Searches until the evaluation budget of [problem] is used up and returns the best tour.
     *
     * [ensureActive] is called before every generation and evaluation; it cancels the search by throwing.
     * [onImprovement] receives a copy of each new best tour and the evaluations used so far.
     */
    fun execute(
        problem: TSP,
        ensureActive: () -> Unit = {},
        onImprovement: (tour: TSP.Tour, evaluationCount: Int) -> Unit = { _, _ -> },
    ): TSP.Tour {
        require(problem.hasEvaluationsLeft) { "The problem has no evaluations left" }
        var best = problem.generateTour()

        // Evaluates only new and changed tours; the others already know their length.
        fun evaluateChanged(tours: List<TSP.Tour>) {
            for (tour in tours) {
                if (tour.isEvaluated) continue
                if (!problem.hasEvaluationsLeft) return
                ensureActive()
                problem.evaluate(tour)
                if (tour.distance < best.distance) {
                    best = tour.clone()
                    onImprovement(best.clone(), problem.numberOfEvaluations)
                }
            }
        }

        // One or two cities have a single possible tour.
        if (problem.numberOfCities <= 2) {
            evaluateChanged(listOf(problem.generateTour()))
            return best
        }

        var population = List(popSize) { problem.generateTour() }
        evaluateChanged(population)

        while (problem.hasEvaluationsLeft) {
            // Also checked here, because a generation without changed tours evaluates nothing.
            ensureActive()
            val offspring = createOffspring(population)
            offspring.forEach { if (RandomUtils.nextDouble() < pm) swapMutation(it) }
            // Elitism: added after mutation, so the best tour always survives unchanged.
            population = offspring + best.clone()
            evaluateChanged(population)
        }
        return best
    }

    /** Makes all tours of the next generation except the elite one. */
    private fun createOffspring(population: List<TSP.Tour>): List<TSP.Tour> {
        val offspring = mutableListOf<TSP.Tour>()
        while (offspring.size < popSize - 1) {
            val parent1 = tournamentSelection(population)
            var parent2 = tournamentSelection(population)
            while (parent2 === parent1) parent2 = tournamentSelection(population)

            if (RandomUtils.nextDouble() < cr) {
                offspring += pmx(parent1, parent2)
            } else {
                offspring += parent1.clone()
                offspring += parent2.clone()
            }
        }
        // Children come in pairs, so there may be one too many.
        return offspring.take(popSize - 1)
    }

    /** Picks two different tours at random and returns the shorter one. */
    private fun tournamentSelection(population: List<TSP.Tour>): TSP.Tour {
        val (first, second) = twoDifferentNumbers(0, population.size)
        return if (population[first].distance <= population[second].distance) population[first] else population[second]
    }

    /** Partially mapped crossover: two children, each with a segment of one parent and the rest of the other. */
    private fun pmx(parent1: TSP.Tour, parent2: TSP.Tour): List<TSP.Tour> {
        // Position 0 holds the start city and is never part of the segment.
        val (cut1, cut2) = twoDifferentNumbers(1, parent1.path.size)
        val segment = minOf(cut1, cut2)..maxOf(cut1, cut2)
        return listOf(pmxChild(parent1, parent2, segment), pmxChild(parent2, parent1, segment))
    }

    /** Takes [segment] from [segmentParent] and all other positions from [otherParent]. */
    private fun pmxChild(segmentParent: TSP.Tour, otherParent: TSP.Tour, segment: IntRange): TSP.Tour {
        val path = otherParent.path.copyOf()
        // For each city in the segment: the city it pushed out of the child.
        val replacement = arrayOfNulls<TSP.City>(path.size)
        for (position in segment) {
            replacement[segmentParent.path[position].index] = path[position]
            path[position] = segmentParent.path[position]
        }
        for (position in path.indices) {
            if (position in segment) continue
            // A city that is already in the segment is replaced until the city is not in it.
            var city = path[position]
            while (true) city = replacement[city.index] ?: break
            path[position] = city
        }
        return TSP.Tour(path)
    }

    /** Swaps two different cities; the start city stays in place. */
    private fun swapMutation(tour: TSP.Tour) {
        val (first, second) = twoDifferentNumbers(1, tour.path.size)
        val city = tour.path[first]
        tour.path[first] = tour.path[second]
        tour.path[second] = city
        tour.distance = TSP.NOT_EVALUATED
    }

    /** Two different random numbers from [from] (inclusive) to [until] (exclusive). */
    private fun twoDifferentNumbers(from: Int, until: Int): Pair<Int, Int> {
        val first = RandomUtils.nextInt(from, until)
        var second = RandomUtils.nextInt(from, until)
        while (second == first) second = RandomUtils.nextInt(from, until)
        return first to second
    }
}
