package si.mentis.eprevzemmobile.tsp

import java.io.File
import java.util.Locale
import kotlin.math.sqrt

data class Settings(val popSize: Int, val cr: Double, val pm: Double)

/** Tour lengths of repeated runs with the same [settings]. */
class TuningResult(val settings: Settings, val lengths: List<Double>) {
    val average: Double = lengths.average()
    val best: Double = lengths.min()

    /** Sample standard deviation (divides by n - 1). */
    val standardDeviation: Double =
        if (lengths.size < 2) 0.0
        else sqrt(lengths.sumOf { (it - average) * (it - average) } / (lengths.size - 1))
}

private val GRID: List<Settings> =
    listOf(50, 100, 200).flatMap { popSize ->
        listOf(0.6, 0.8, 0.95).flatMap { cr ->
            listOf(0.05, 0.1, 0.3, 0.5, 0.8).map { pm -> Settings(popSize, cr, pm) }
        }
    }

private const val REPETITIONS = 10

/**
 * Runs the algorithm [repetitions] times with each of the [settings] and returns
 * the results, best average first. Every setting uses the same seeds and budget.
 */
fun compareSettings(problemText: String, settings: List<Settings>, repetitions: Int): List<TuningResult> =
    settings.map { setting ->
        val algorithm = GA(setting.popSize, setting.cr, setting.pm)
        val lengths = (1L..repetitions).map { seed ->
            RandomUtils.setSeed(seed)
            algorithm.execute(problemWithRequiredBudget(problemText)).distance
        }
        TuningResult(setting, lengths)
    }.sortedBy { it.average }

fun toCsv(problemName: String, results: List<TuningResult>): String = buildString {
    append("problem,population,crossover,mutation,runs,average,best,standard_deviation\n")
    for (result in results) {
        val (popSize, cr, pm) = result.settings
        val statistics = listOf(result.average, result.best, result.standardDeviation)
            .joinToString(",") { String.format(Locale.ROOT, "%.2f", it) }
        append("$problemName,$popSize,$cr,$pm,${result.lengths.size},$statistics\n")
    }
}

/**
 * Compares all settings of the grid on each given problem (a bundled name or the
 * path of a .tsp file) and writes one table per problem to build/tuning.
 */
fun main(args: Array<String>) {
    val problems = if (args.isEmpty()) arrayOf("bays29", "eil101") else args
    val folder = File("build/tuning").apply { mkdirs() }
    for (problem in problems) {
        val name = File(problem).nameWithoutExtension
        val csv = toCsv(name, compareSettings(loadProblemText(problem), GRID, REPETITIONS))
        val file = File(folder, "$name.csv").apply { writeText(csv) }
        println(csv)
        println("Written to ${file.absolutePath}")
    }
}
