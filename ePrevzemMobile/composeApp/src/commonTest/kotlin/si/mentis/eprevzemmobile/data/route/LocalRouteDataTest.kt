package si.mentis.eprevzemmobile.data.route

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class LocalRouteDataTest {

    private val files = mapOf(
        "locations.json" to """
            [
              {"id": "1", "name": "Bled", "address": "Ljubljanska cesta 10", "postCode": "4260", "latitude": 46.3, "longitude": 14.1},
              {"id": "2", "name": "Celje", "address": "Krekov trg 9", "postCode": "3101", "latitude": 46.2, "longitude": 15.2}
            ]
        """.trimIndent(),
        "distances.tsp" to matrix("0 100", "120 0"),
        "durations.tsp" to matrix("0 10", "15 0"),
    )
    private val locationRepository = LocalLocationRepository { files.getValue(it) }

    @Test
    fun locations_are_read_from_the_file() = runTest {
        val locations = locationRepository.getLocations()

        assertEquals(2, locations.size)
        assertEquals(RouteLocation("1", "Bled", "Ljubljanska cesta 10", 46.3, 14.1), locations.first())
    }

    @Test
    fun matrices_keep_the_order_of_locations_and_both_directions() = runTest {
        val matrices = LocalRouteMatrixSource(locationRepository) { files.getValue(it) }.load()

        assertEquals(listOf("1", "2"), matrices.locationIds)
        assertEquals(220.0, matrices.distances.length(matrices.distances.generateTour()))
        assertEquals(25.0, matrices.durations.length(matrices.durations.generateTour()))
    }

    private fun matrix(vararg rows: String): String = """
        TYPE: ATSP
        DIMENSION: ${rows.size}
        EDGE_WEIGHT_TYPE: EXPLICIT
        EDGE_WEIGHT_FORMAT: FULL_MATRIX
        EDGE_WEIGHT_SECTION
        ${rows.joinToString("\n")}
        EOF
    """.trimIndent()
}
