package si.mentis.eprevzemmobile.tsp

import kotlin.math.sqrt

/**
 * Reads the parts of TSPLIB that the project needs: EUC_2D coordinates and
 * EXPLICIT weights in a FULL_MATRIX. Anything else is rejected with an
 * [IllegalArgumentException] that names the wrong keyword or section.
 */
internal class TsplibData private constructor(
    val cities: List<TSP.City>,
    val weights: Array<DoubleArray>,
) {
    companion object {
        private val WHITESPACE = Regex("\\s+")

        fun parse(text: String): TsplibData {
            val headers = mutableMapOf<String, String>()
            val sections = mutableMapOf<String, MutableList<String>>()
            splitFile(text, headers, sections)

            val dimension = headers["DIMENSION"]?.toIntOrNull()
            require(dimension != null && dimension > 0) { "DIMENSION is missing or is not a positive number" }
            requireValue(headers, "TYPE", "TSP", "ATSP")
            requireValue(headers, "EDGE_WEIGHT_TYPE", "EUC_2D", "EXPLICIT")

            if (headers["EDGE_WEIGHT_TYPE"] == "EUC_2D") {
                val cities = readCoordinates(sections, dimension)
                return TsplibData(cities, euclideanWeights(cities))
            }
            requireValue(headers, "EDGE_WEIGHT_FORMAT", "FULL_MATRIX")
            return TsplibData(List(dimension) { TSP.City(it) }, readMatrix(sections, dimension))
        }

        /** Splits the file into "KEYWORD : value" headers and the tokens of each section. */
        private fun splitFile(
            text: String,
            headers: MutableMap<String, String>,
            sections: MutableMap<String, MutableList<String>>,
        ) {
            var section: MutableList<String>? = null
            for (line in text.lines().map { it.trim() }.filter { it.isNotEmpty() }) {
                if (line == "EOF") return
                val keyword = line.substringBefore(':').trim()
                if (keyword.endsWith("_SECTION")) {
                    section = sections.getOrPut(keyword) { mutableListOf() }
                } else if (':' in line) {
                    headers[keyword] = line.substringAfter(':').trim()
                } else {
                    requireNotNull(section) { "Unexpected line outside a section: $line" }
                    section.addAll(line.split(WHITESPACE))
                }
            }
        }

        private fun requireValue(headers: Map<String, String>, keyword: String, vararg supported: String) {
            val value = headers[keyword]
            require(value in supported) {
                "$keyword must be ${supported.joinToString(" or ")}, but is ${value ?: "missing"}"
            }
        }

        /** Each city has three numbers: its number in the file, x and y. */
        private fun readCoordinates(sections: Map<String, List<String>>, dimension: Int): List<TSP.City> {
            val numbers = readNumbers(sections, "NODE_COORD_SECTION", 3L * dimension)
            for (index in 0 until dimension) {
                require(numbers[3 * index] == index + 1.0) {
                    "NODE_COORD_SECTION must number the cities 1, 2, 3, ..., but city ${index + 1} has another number"
                }
            }
            return List(dimension) { TSP.City(it, x = numbers[3 * it + 1], y = numbers[3 * it + 2]) }
        }

        /** The matrix is one stream of numbers, because a row may continue on the next line. */
        private fun readMatrix(sections: Map<String, List<String>>, dimension: Int): Array<DoubleArray> {
            val numbers = readNumbers(sections, "EDGE_WEIGHT_SECTION", dimension.toLong() * dimension)
            return Array(dimension) { from -> DoubleArray(dimension) { to -> numbers[from * dimension + to] } }
        }

        private fun readNumbers(sections: Map<String, List<String>>, name: String, expected: Long): List<Double> {
            val tokens = requireNotNull(sections[name]) { "$name is missing" }
            require(tokens.size.toLong() == expected) {
                "$name must have $expected numbers for this DIMENSION, but has ${tokens.size}"
            }
            return tokens.map { token ->
                val number = token.toDoubleOrNull()
                require(number != null && number.isFinite()) { "$name contains '$token', which is not a number" }
                number
            }
        }

        private fun euclideanWeights(cities: List<TSP.City>): Array<DoubleArray> =
            Array(cities.size) { from -> DoubleArray(cities.size) { to -> euclideanDistance(cities[from], cities[to]) } }

        /** Euclidean distance rounded to the nearest integer, as TSPLIB defines EUC_2D. */
        private fun euclideanDistance(from: TSP.City, to: TSP.City): Double {
            val dx = from.x!! - to.x!!
            val dy = from.y!! - to.y!!
            return (sqrt(dx * dx + dy * dy) + 0.5).toInt().toDouble()
        }
    }
}
