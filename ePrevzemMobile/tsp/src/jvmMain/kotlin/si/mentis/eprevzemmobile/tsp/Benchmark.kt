package si.mentis.eprevzemmobile.tsp

import java.io.File
import java.util.Locale

private const val TEAM_NAME = "mentis"
private const val BENCHMARK_REPETITIONS = 30
private val BENCHMARK_PROBLEMS = listOf("bays29", "eil101", "a280", "pr1002", "dca1389")

fun runBenchmark(problemName: String, repetitions: Int): List<Double> {
    val problemText = loadProblemText(problemName)
    val algorithm = GA(popSize = 100, cr = 0.8, pm = 0.1)
    return List(repetitions) {
        algorithm.execute(problemWithRequiredBudget(problemText)).distance
    }
}

fun saveResults(folder: File, problemName: String, distances: List<Double>): File {
    folder.mkdirs()
    val file = File(folder, "${TEAM_NAME}_$problemName.txt")
    file.writeText(distances.joinToString("\n") { String.format(Locale.ROOT, "%.20f", it) })
    return file
}

fun main(args: Array<String>) {
    RandomUtils.setSeedFromTime()
    println("Seed: ${RandomUtils.getSeed()}")

    val problems = if (args.isEmpty()) BENCHMARK_PROBLEMS else args.toList()
    for (problem in problems) {
        val distances = runBenchmark(problem, BENCHMARK_REPETITIONS)
        val file = saveResults(File("results"), problem, distances)
        println("$problem: best ${distances.min()}, average ${distances.average()}, saved to ${file.absolutePath}")
    }
}
