package si.mentis.eprevzemmobile.tsp

import java.io.File

const val EVALUATIONS_PER_CITY = 1000

/** Text of a benchmark problem bundled with the module, for example "eil101", or of the .tsp file at a path. */
fun loadProblemText(nameOrPath: String): String {
    if (nameOrPath.endsWith(".tsp")) return File(nameOrPath).readText()
    return checkNotNull(TSP::class.java.getResourceAsStream("/$nameOrPath.tsp")) { "$nameOrPath.tsp not found" }
        .bufferedReader()
        .use { it.readText() }
}

/** Loads a problem with the required budget of 1000 evaluations per city. */
fun loadProblem(nameOrPath: String): TSP = problemWithRequiredBudget(loadProblemText(nameOrPath))

fun problemWithRequiredBudget(text: String): TSP {
    val cityCount = TSP(text, maxEvaluations = 0).numberOfCities
    return TSP(text, maxEvaluations = EVALUATIONS_PER_CITY * cityCount)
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
