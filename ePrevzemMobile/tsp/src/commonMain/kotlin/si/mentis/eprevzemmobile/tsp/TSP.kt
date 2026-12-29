package si.mentis.eprevzemmobile.tsp

/**
 * A travelling salesman problem read from TSPLIB [text]. Every evaluated tour
 * counts toward [maxEvaluations] (maxFes).
 */
class TSP(text: String, val maxEvaluations: Int) {

    /** [index] is the position in the file, counted from 0. Matrix problems have no coordinates. */
    class City(val index: Int, val x: Double? = null, val y: Double? = null)

    /** One solution: the order of visits. The way back to the first city is implied. */
    class Tour(val path: Array<City>, var distance: Double = NOT_EVALUATED) {
        val isEvaluated: Boolean get() = distance != NOT_EVALUATED

        fun clone(): Tour = Tour(path.copyOf(), distance)
    }

    /** `weights[from][to]`; the two directions may differ. */
    private val weights: Array<DoubleArray>

    val cities: List<City>
    val numberOfCities: Int get() = cities.size

    init {
        val data = TsplibData.parse(text)
        cities = data.cities
        weights = data.weights
    }

    var numberOfEvaluations: Int = 0
        private set

    val hasEvaluationsLeft: Boolean get() = numberOfEvaluations < maxEvaluations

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

    private fun calculateDistance(from: City, to: City): Double = weights[from.index][to.index]

    companion object {
        /** Distance of a new or changed tour whose length is not known yet. */
        const val NOT_EVALUATED = Double.MAX_VALUE
    }
}
