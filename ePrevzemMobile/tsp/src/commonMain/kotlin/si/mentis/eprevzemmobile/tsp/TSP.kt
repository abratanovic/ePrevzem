package si.mentis.eprevzemmobile.tsp

import kotlin.math.sqrt

/**
 * A travelling salesman problem read from TSPLIB [text]. Every evaluated tour
 * counts toward [maxEvaluations] (maxFes).
 */
class TSP(text: String, val maxEvaluations: Int) {

    /** [index] is the position in the file, counted from 0. */
    class City(val index: Int, val x: Double, val y: Double)

    /** One solution: the order of visits. The way back to the first city is implied. */
    class Tour(val path: Array<City>, var distance: Double = Double.MAX_VALUE) {
        fun clone(): Tour = Tour(path.copyOf(), distance)
    }

    val cities: List<City> = loadData(text)
    val numberOfCities: Int get() = cities.size

    var numberOfEvaluations: Int = 0
        private set

    /** The start city; it is always first in a tour. */
    private val start: City = cities.first()

    fun evaluate(tour: Tour) {
        var distance = 0.0
        for (index in tour.path.indices) {
            val next = if (index + 1 < tour.path.size) tour.path[index + 1] else start
            distance += calculateDistance(tour.path[index], next)
        }
        tour.distance = distance
        numberOfEvaluations++
    }

    /** Random tour: shuffles all cities except the start (Fisher-Yates). */
    fun generateTour(): Tour {
        val path = cities.toTypedArray()
        for (last in path.lastIndex downTo 2) {
            val other = RandomUtils.nextInt(1, last + 1)
            val city = path[last]
            path[last] = path[other]
            path[other] = city
        }
        return Tour(path)
    }

    /** Euclidean distance rounded to the nearest integer, as TSPLIB defines EUC_2D. */
    private fun calculateDistance(from: City, to: City): Double {
        val dx = from.x - to.x
        val dy = from.y - to.y
        return (sqrt(dx * dx + dy * dy) + 0.5).toInt().toDouble()
    }

    private fun loadData(text: String): List<City> =
        text.lines()
            .map { it.trim() }
            .dropWhile { it != "NODE_COORD_SECTION" }
            .drop(1)
            .takeWhile { it.isNotEmpty() && it != "EOF" }
            .mapIndexed { index, line ->
                val (_, x, y) = line.split(WHITESPACE)
                City(index, x.toDouble(), y.toDouble())
            }

    private companion object {
        val WHITESPACE = Regex("\\s+")
    }
}
