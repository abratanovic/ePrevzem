package si.mentis.eprevzemmobile.tsp

/**
 * A travelling salesman problem. Every evaluated tour counts toward
 * [maxEvaluations] (maxFes). `weights[from][to]` may differ per direction.
 */
class TSP private constructor(
    val cities: List<City>,
    private val weights: Array<DoubleArray>,
    val maxEvaluations: Int,
) {
    /** Reads a problem from TSPLIB [text]. */
    constructor(text: String, maxEvaluations: Int) : this(TsplibData.parse(text), maxEvaluations)

    private constructor(data: TsplibData, maxEvaluations: Int) : this(data.cities, data.weights, maxEvaluations)

    /**
     * [index] is the position in this problem, counted from 0, and [originalIndex] the
     * position in the file; they differ only in a [subset]. Matrix problems have no coordinates.
     */
    class City(val index: Int, val x: Double? = null, val y: Double? = null, val originalIndex: Int = index)

    /** One solution: the order of visits. The way back to the first city is implied. */
    class Tour(val path: Array<City>, var distance: Double = NOT_EVALUATED) {
        val isEvaluated: Boolean get() = distance != NOT_EVALUATED

        fun clone(): Tour = Tour(path.copyOf(), distance)
    }

    val numberOfCities: Int get() = cities.size

    var numberOfEvaluations: Int = 0
        private set

    val hasEvaluationsLeft: Boolean get() = numberOfEvaluations < maxEvaluations

    /** The start city; it is always first in a tour. */
    private val start: City = cities.first()

    /** Sets the length of [tour] and counts one evaluation. */
    fun evaluate(tour: Tour) {
        tour.distance = length(tour)
        numberOfEvaluations++
    }

    /** Length of the round trip, for reporting; does not count as an evaluation. */
    fun length(tour: Tour): Double {
        var length = 0.0
        for (index in tour.path.indices) {
            val next = if (index + 1 < tour.path.size) tour.path[index + 1] else start
            length += calculateDistance(tour.path[index], next)
        }
        return length
    }

    /** A smaller problem with only the cities at [indices], in that order; the first one is the start. */
    fun subset(indices: List<Int>, maxEvaluations: Int): TSP {
        require(indices.isNotEmpty()) { "A subset needs at least one city" }
        require(indices.distinct().size == indices.size) { "A subset must not repeat a city" }
        require(indices.all { it in cities.indices }) { "A subset contains an unknown city" }
        val subsetCities = indices.mapIndexed { newIndex, index ->
            City(newIndex, cities[index].x, cities[index].y, cities[index].originalIndex)
        }
        val subsetWeights = Array(indices.size) { from ->
            DoubleArray(indices.size) { to -> weights[indices[from]][indices[to]] }
        }
        return TSP(subsetCities, subsetWeights, maxEvaluations)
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

    private fun calculateDistance(from: City, to: City): Double = weights[from.index][to.index]

    companion object {
        /** Distance of a new or changed tour whose length is not known yet. */
        const val NOT_EVALUATED = Double.MAX_VALUE
    }
}
