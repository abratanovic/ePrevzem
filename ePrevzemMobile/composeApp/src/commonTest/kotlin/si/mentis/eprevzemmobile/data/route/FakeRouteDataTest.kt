package si.mentis.eprevzemmobile.data.route

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeRouteDataTest {

    private val roads: RoadGeometryRepository = FakeRoadGeometryRepository()

    @Test
    fun ten_sample_locations_have_unique_ids() = runTest {
        val locations = FakeLocationRepository().getLocations()

        assertEquals(10, locations.size)
        assertEquals(locations.size, locations.distinctBy { it.id }.size)
    }

    @Test
    fun legs_follow_the_stops_and_lead_back_to_the_start() = runTest {
        val (a, b, c) = FakeLocationRepository().getLocations()

        val legs = roads.getLegs(listOf(b, a, c)).getOrThrow()

        assertEquals(listOf(b to a, a to c, c to b), legs.map { it.from to it.to })
        legs.forEach { leg ->
            assertEquals(GeoPoint(leg.from.latitude, leg.from.longitude), leg.points.first())
            assertEquals(GeoPoint(leg.to.latitude, leg.to.longitude), leg.points.last())
        }
    }

    @Test
    fun fewer_than_two_stops_have_no_legs() = runTest {
        val location = FakeLocationRepository().getLocations().first()

        assertEquals(emptyList(), roads.getLegs(emptyList()).getOrThrow())
        assertEquals(emptyList(), roads.getLegs(listOf(location)).getOrThrow())
    }
}
