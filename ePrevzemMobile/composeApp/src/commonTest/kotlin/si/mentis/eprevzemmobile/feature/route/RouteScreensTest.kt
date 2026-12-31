package si.mentis.eprevzemmobile.feature.route

import si.mentis.eprevzemmobile.data.route.OptimizedRoute
import si.mentis.eprevzemmobile.data.route.RouteGoal
import si.mentis.eprevzemmobile.data.route.RouteLocation
import si.mentis.eprevzemmobile.data.route.RouteRejection
import si.mentis.eprevzemmobile.data.route.RouteSettings
import si.mentis.eprevzemmobile.data.route.RouteUpdate
import si.mentis.eprevzemmobile.data.route.rejectionFor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RouteScreensTest {

    private val crnomelj = location("1", "Črnomelj", "Kolodvorska cesta 30 A")
    private val ljubljana = location("2", "Ljubljana", "Dunajska cesta 141")
    private val siska = location("3", "Preddvor", "Šiška 1")
    private val plan = RoutePlanState().withLocations(listOf(crnomelj, ljubljana, siska))

    @Test
    fun all_lockers_are_selected_at_first() {
        assertEquals(setOf("1", "2", "3"), plan.selectedIds)
        assertTrue(plan.canSearch)
    }

    @Test
    fun search_ignores_case_and_diacritics_and_looks_at_the_address() {
        assertEquals(listOf(crnomelj), plan.copy(query = "crnom").visibleLocations)
        assertEquals(listOf(siska), plan.copy(query = "ŠIŠ").visibleLocations)
        assertEquals(listOf(ljubljana), plan.copy(query = " ljubljana 141 ").visibleLocations)
        assertEquals(emptyList(), plan.copy(query = "Koper").visibleLocations)
    }

    @Test
    fun toggling_all_only_changes_the_visible_lockers() {
        val cleared = plan.copy(query = "ljubljana").withVisibleToggled()
        assertEquals(setOf("1", "3"), cleared.selectedIds)
        assertEquals(setOf("1", "2", "3"), cleared.withVisibleToggled().selectedIds)
        // A partly selected list is filled first.
        assertEquals(setOf("1", "2", "3"), cleared.copy(query = "").withVisibleToggled().selectedIds)
    }

    @Test
    fun fewer_than_two_lockers_cannot_be_searched() {
        val one = plan.withSelection("1", false).withSelection("2", false)
        assertFalse(one.canSearch)
        assertTrue(one.withSelection("1", true).canSearch)
    }

    @Test
    fun request_keeps_the_list_order_and_the_default_settings() {
        val request = plan.withSelection("1", false).withSelection("1", true).withSelection("2", false).toRequest()

        assertEquals(listOf(crnomelj, siska), request.locations)
        assertEquals(RouteSettings(maxEvaluations = RouteSettings().evaluationsFor(2)), request.settings)
    }

    @Test
    fun every_setting_the_screen_allows_is_accepted() {
        for (population in SearchSettings.POPULATION_RANGE) for (crossover in SearchSettings.CROSSOVER_RANGE)
            for (mutation in SearchSettings.MUTATION_RANGE) for (effort in SearchEffort.entries) {
                val settings = SearchSettings(effort, population, crossover, mutation).toRouteSettings(3)
                assertNull(rejectionFor(plan.locations.orEmpty(), settings))
            }
    }

    @Test
    fun map_state_follows_the_search() {
        val route = OptimizedRoute(listOf(ljubljana, siska), 1.0, 2.0)
        val better = route.copy(totalDistanceMeters = 0.5)

        val searching = RouteMapState(listOf(ljubljana, siska), RouteGoal.Distance)
            .after(RouteUpdate.Improved(route)).after(RouteUpdate.Progress(40))
        assertEquals(RouteMapPhase.Searching, searching.phase)
        assertEquals(route, searching.route)
        assertEquals(40, searching.percent)

        val finished = searching.after(RouteUpdate.Finished(better))
        assertEquals(RouteMapPhase.LoadingRoads, finished.phase)
        assertEquals(better, finished.route)

        assertEquals(
            RouteMapPhase.SearchFailed,
            searching.after(RouteUpdate.Rejected(RouteRejection.UnknownLocation)).phase,
        )
    }

    @Test
    fun distances_and_times_are_written_in_slovenian_format() {
        assertEquals("850 m", formatDistance(850.4))
        assertEquals("1,0 km", formatDistance(999.6))
        assertEquals("12,4 km", formatDistance(12_350.0))
        assertEquals("100 km", formatDistance(99_960.0))
        assertEquals("1.543 km", formatDistance(1_543_210.0))
        assertEquals("0 min", formatDuration(0.0))
        assertEquals("1 h 0 min", formatDuration(3_599.0))
        assertEquals("27 h 14 min", formatDuration(98_040.0))
    }

    private fun location(id: String, name: String, address: String) = RouteLocation(id, name, address, 46.0, 15.0)
}
