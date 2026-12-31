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
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import si.mentis.eprevzemmobile.data.api.ApiClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HttpRoadGeometryRepositoryTest {

    private var requestCount = 0

    @Test
    fun legs_follow_the_roads_and_lead_back_to_the_start() = runTest {
        val stops = stops(3)

        val legs = repository().getLegs(stops).getOrThrow()

        assertEquals(listOf(stops[0] to stops[1], stops[1] to stops[2], stops[2] to stops[0]), legs.map { it.from to it.to })
        assertEquals(listOf(GeoPoint(46.0, 14.0), GeoPoint(46.5, 14.5)), legs.first().points)
    }

    @Test
    fun long_route_is_loaded_in_parts() = runTest {
        val stops = stops(45)

        val legs = repository().getLegs(stops).getOrThrow()

        assertEquals(3, requestCount)
        assertEquals(stops, legs.map { it.from })
        assertEquals(stops.drop(1) + stops.first(), legs.map { it.to })
    }

    @Test
    fun failed_request_is_reported() = runTest {
        val result = repository(HttpStatusCode.BadRequest).getLegs(stops(3))

        assertTrue(result.isFailure)
    }

    @Test
    fun fewer_than_two_stops_have_no_legs() = runTest {
        assertEquals(emptyList(), repository().getLegs(stops(1)).getOrThrow())
        assertEquals(0, requestCount)
    }

    private fun stops(count: Int) = List(count) { RouteLocation("$it", "Locker $it", "Street $it", 46.0, 14.0) }

    private fun repository(status: HttpStatusCode = HttpStatusCode.OK): HttpRoadGeometryRepository {
        val engine = MockEngine { request ->
            requestCount++
            val legCount = request.url.encodedPath.split(";", "%3B").size - 1
            val leg = """{"steps": [{"geometry": {"coordinates": [[14.0, 46.0], [14.5, 46.5]]}}]}"""
            respond(
                content = """{"code": "Ok", "routes": [{"legs": [${List(legCount) { leg }.joinToString()}]}]}""",
                status = status,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val client = HttpClient(engine) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
        return HttpRoadGeometryRepository(ApiClient(baseUrl = "https://roads.test", httpClient = client))
    }
}
