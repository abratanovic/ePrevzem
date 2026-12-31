package si.mentis.eprevzemmobile.feature.route

import androidx.compose.runtime.Immutable
import si.mentis.eprevzemmobile.data.route.RouteGoal
import si.mentis.eprevzemmobile.data.route.RouteLocation
import si.mentis.eprevzemmobile.data.route.RouteSettings
import kotlin.math.roundToInt

@Immutable
data class RoutePlanState(
    /** Null while the lockers are loading. */
    val locations: List<RouteLocation>? = null,
    val selectedIds: Set<String> = emptySet(),
    val query: String = "",
    val goal: RouteGoal = RouteGoal.Distance,
    val settings: SearchSettings = SearchSettings(),
    val settingsExpanded: Boolean = false,
) {
    val visibleLocations: List<RouteLocation> = locations.orEmpty().filter { location ->
        val text = searchable("${location.name} ${location.address}")
        searchable(query).split(" ").all { it in text }
    }
    val allVisibleSelected: Boolean = visibleLocations.all { it.id in selectedIds }
    val canSearch: Boolean = selectedIds.size >= 2

    /** All lockers are selected at first. */
    fun withLocations(locations: List<RouteLocation>): RoutePlanState =
        copy(locations = locations, selectedIds = locations.map { it.id }.toSet())

    fun withSelection(id: String, selected: Boolean): RoutePlanState =
        copy(selectedIds = if (selected) selectedIds + id else selectedIds - id)

    /** Selects the visible lockers, or clears them if they are all selected. */
    fun withVisibleToggled(): RoutePlanState {
        val visibleIds = visibleLocations.map { it.id }.toSet()
        return copy(selectedIds = if (allVisibleSelected) selectedIds - visibleIds else selectedIds + visibleIds)
    }

    fun toRequest(): RouteRequest {
        val selected = locations.orEmpty().filter { it.id in selectedIds }
        return RouteRequest(selected, goal, settings.toRouteSettings(selected.size))
    }
}

/** What to search for on the map screen. */
@Immutable
data class RouteRequest(
    val locations: List<RouteLocation>,
    val goal: RouteGoal,
    val settings: RouteSettings,
)

enum class SearchEffort(val evaluationsPerLocation: Int) {
    Quick(1000),
    Normal(RouteSettings.EVALUATIONS_PER_LOCATION),
    Thorough(20_000),
}

/** Genetic algorithm settings in the units of the screen; the defaults are those of [RouteSettings]. */
@Immutable
data class SearchSettings(
    val effort: SearchEffort = SearchEffort.Normal,
    val populationSize: Int = DEFAULTS.populationSize,
    val crossoverPercent: Int = (DEFAULTS.crossoverProbability * 100).roundToInt(),
    val mutationPercent: Int = (DEFAULTS.mutationProbability * 100).roundToInt(),
) {
    fun toRouteSettings(locationCount: Int) = RouteSettings(
        populationSize = populationSize,
        crossoverProbability = crossoverPercent / 100.0,
        mutationProbability = mutationPercent / 100.0,
        maxEvaluations = effort.evaluationsPerLocation * locationCount,
    )

    companion object {
        private val DEFAULTS = RouteSettings()

        // Every value in these ranges is valid, so the screen needs no error messages for them.
        val POPULATION_RANGE = 10..200 step 10
        val CROSSOVER_RANGE = 0..100 step 5

        /** Not from 0, because a search without crossover and mutation could never change a route. */
        val MUTATION_RANGE = 5..100 step 5
    }
}

/** Lower case without Slovenian diacritics, so that "crnomelj" finds "Črnomelj". */
private fun searchable(text: String): String = text.trim().lowercase()
    .replace('č', 'c').replace('ć', 'c').replace('š', 's').replace('ž', 'z').replace('đ', 'd')
