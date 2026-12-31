package si.mentis.eprevzemmobile.data.route

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import si.mentis.eprevzemmobile.data.api.ApiClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class HttpLocationRepositoryTest {

    private val bundled = listOf("1", "2", "3").map { RouteLocation(it, "Bundled $it", "Street $it", 46.0, 14.0) }
    private val bundledRepository = object : LocationRepository {
        override suspend fun getLocations() = bundled
    }
    private var requestedPath: String? = null

    @Test
    fun stations_of_the_organization_get_the_id_from_their_serial_number() = runTest {
        val locations = repository("[${station("D4M-002")}, ${station("D4M-126")}]").getLocations()

        assertEquals("/api/org/pickups/stations", requestedPath)
        assertEquals(listOf("2", "126"), locations.map { it.id })
        assertEquals(RouteLocation("2", "Bled", "Ljubljanska cesta 10, 4260 Bled", 46.3, 14.1), locations.first())
    }

    @Test
    fun stations_without_a_row_in_the_matrices_are_skipped() = runTest {
        val serials = listOf("EP-PM-001", "D4M-000", "D4M-127", "D4M-1", "D4M-0001", "XD4M-001", "D4M-003")

        val locations = repository(serials.joinToString(prefix = "[", postfix = "]") { station(it) }).getLocations()

        assertEquals(listOf("3"), locations.map { it.id })
    }

    @Test
    fun bundled_locations_are_used_when_the_server_has_no_usable_answer() = runTest {
        assertEquals(bundled, repository("[]").getLocations())
        assertEquals(bundled, repository("[${station("EP-PM-001")}]").getLocations())
        assertEquals(bundled, repository("{}", HttpStatusCode.Unauthorized).getLocations())
        assertEquals(bundled, repository("not json").getLocations())
    }

    @Test
    fun cancellation_is_not_replaced_with_bundled_locations() = runTest {
        val engine = MockEngine { throw CancellationException("cancelled") }

        assertFailsWith<CancellationException> { repository(engine).getLocations() }
    }

    @Test
    fun distances_are_right_when_the_server_returns_another_order() = runTest {
        val matrices = RouteMatrixSource {
            RouteMatrices(
                locationIds = bundledRepository.getLocations().map { it.id },
                distanceMeters = matrix("0 1 20", "300 0 4000", "50000 600000 0"),
                durationSeconds = matrix("0 1 2", "3 0 4", "5 6 0"),
            )
        }
        val stations = repository("[${station("D4M-003")}, ${station("D4M-001")}]").getLocations()

        val route = assertIs<RouteUpdate.Finished>(
            GeneticRouteOptimizer(matrices, seed = 123).optimize(stations, RouteGoal.Distance).last(),
        ).route

        assertEquals(listOf("3", "1"), route.locations.map { it.id })
        assertEquals(50_020.0, route.totalDistanceMeters)
        assertEquals(7.0, route.totalDurationSeconds)
    }

    private fun station(serial: String) = """
        {"id": "b1c1", "name": "$serial", "address": "Ljubljanska cesta 10, 4260 Bled", "city": "Bled",
         "latitude": 46.3, "longitude": 14.1}
    """.trimIndent()

    private fun repository(content: String, status: HttpStatusCode = HttpStatusCode.OK) = repository(
        MockEngine { request ->
            requestedPath = request.url.encodedPath
            respond(content, status, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
        },
    )

    private fun repository(engine: MockEngine): HttpLocationRepository {
        val client = HttpClient(engine) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
        return HttpLocationRepository(ApiClient(baseUrl = "https://api.test", httpClient = client), bundledRepository)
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
