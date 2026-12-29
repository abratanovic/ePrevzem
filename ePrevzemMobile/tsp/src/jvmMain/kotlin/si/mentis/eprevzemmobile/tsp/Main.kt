package si.mentis.eprevzemmobile.tsp

/** Loads a benchmark problem bundled with the module, for example "eil101". */
fun loadProblem(name: String): TSP {
    val text = checkNotNull(TSP::class.java.getResourceAsStream("/$name.tsp")) { "$name.tsp not found" }
        .bufferedReader()
        .use { it.readText() }
    val cityCount = TSP(text, maxEvaluations = 0).numberOfCities
    return TSP(text, maxEvaluations = 1000 * cityCount)
}

fun main() {
    val problem = loadProblem("eil101")
    val tour = problem.generateTour()
    problem.evaluate(tour)
    println("eil101: ${problem.numberOfCities} cities, random tour ${tour.distance}, seed ${RandomUtils.getSeed()}")
}
