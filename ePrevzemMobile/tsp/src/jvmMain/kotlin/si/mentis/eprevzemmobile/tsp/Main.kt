package si.mentis.eprevzemmobile.tsp

/** Loads a benchmark problem bundled with the module, for example "eil101". */
fun loadProblem(name: String): TSP {
    val text = checkNotNull(TSP::class.java.getResourceAsStream("/$name.tsp")) { "$name.tsp not found" }
        .bufferedReader()
        .use { it.readText() }
    val cityCount = TSP(text, maxEvaluations = 0).numberOfCities
    return TSP(text, maxEvaluations = 1000 * cityCount)
}

/** Solves eil101 with the required settings and the default seed. */
fun main() {
    val best = GA(popSize = 100, cr = 0.8, pm = 0.1).execute(
        loadProblem("eil101"),
        onImprovement = { tour, evaluationCount -> println("$evaluationCount: ${tour.distance}") },
    )
    println("eil101: best tour ${best.distance}, seed ${RandomUtils.getSeed()}")
    println(best.path.joinToString(" ") { "${it.index + 1}" })
}
