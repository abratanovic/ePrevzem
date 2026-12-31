package si.mentis.eprevzemmobile.feature.route

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import si.mentis.eprevzemmobile.core.designsystem.components.buttons.EPrimaryButton
import si.mentis.eprevzemmobile.core.designsystem.components.buttons.ESecondaryButton
import si.mentis.eprevzemmobile.core.designsystem.components.feedback.EErrorBanner
import si.mentis.eprevzemmobile.core.designsystem.components.feedback.EErrorState
import si.mentis.eprevzemmobile.core.designsystem.components.feedback.EProgressBar
import si.mentis.eprevzemmobile.core.designsystem.components.inputs.ESegmentedControl
import si.mentis.eprevzemmobile.core.designsystem.components.layout.EDivider
import si.mentis.eprevzemmobile.core.designsystem.components.layout.EScaffold
import si.mentis.eprevzemmobile.core.designsystem.components.map.EMapPoint
import si.mentis.eprevzemmobile.core.designsystem.components.map.EMapStop
import si.mentis.eprevzemmobile.core.designsystem.components.map.ERouteMap
import si.mentis.eprevzemmobile.core.designsystem.components.navigation.ETopBar
import si.mentis.eprevzemmobile.core.designsystem.components.navigation.ETopBarVariant
import si.mentis.eprevzemmobile.core.designsystem.icons.EPrevzemIcons
import si.mentis.eprevzemmobile.core.designsystem.theme.EPrevzemTheme
import si.mentis.eprevzemmobile.data.route.OptimizedRoute
import si.mentis.eprevzemmobile.data.route.RouteGoal
import si.mentis.eprevzemmobile.data.route.RouteLocation

@Composable
fun RouteMapScreen(
    state: RouteMapState,
    onEvent: (RouteMapEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = EPrevzemTheme.colors
    val spacing = EPrevzemTheme.spacing

    EScaffold(
        modifier = modifier,
        topBar = {
            ETopBar(
                variant = ETopBarVariant.Detail,
                title = when {
                    state.phase == RouteMapPhase.Searching -> "Iskanje poti"
                    state.goal == RouteGoal.Distance -> "Najkrajša pot"
                    else -> "Najhitrejša pot"
                },
                onBack = { onEvent(RouteMapEvent.BackClicked) },
            )
        },
        bottomBar = {
            if (state.phase != RouteMapPhase.SearchFailed) ResultPanel(state = state, onEvent = onEvent)
        },
    ) {
        if (state.phase == RouteMapPhase.SearchFailed) {
            EErrorState(
                title = "Poti ni bilo mogoče izračunati",
                message = "Vrnite se in spremenite izbor paketnikov.",
                retryLabel = "Spremeni izbor",
                onRetry = { onEvent(RouteMapEvent.BackClicked) },
            )
            return@EScaffold
        }
        Column {
            ESegmentedControl(
                options = listOf("Zemljevid", "Seznam postankov"),
                selectedIndex = if (state.showList) 1 else 0,
                onSelect = { onEvent(RouteMapEvent.ViewSelected(showList = it == 1)) },
                modifier = Modifier.padding(horizontal = spacing.screenHorizontal, vertical = spacing.sm),
            )
            Box(modifier = Modifier.weight(1f)) {
                // Stays under the list, so that it keeps its position and zoom.
                RouteMap(state = state, modifier = Modifier.fillMaxSize())
                if (state.showList) {
                    StopList(
                        stops = state.route?.locations.orEmpty(),
                        modifier = Modifier.fillMaxSize().background(colors.surface),
                    )
                }
            }
        }
    }
}

@Composable
private fun RouteMap(state: RouteMapState, modifier: Modifier) {
    val searching = state.phase == RouteMapPhase.Searching
    // The order still changes during the search, so the markers do not show it yet.
    val ordered = if (searching) null else state.route?.locations
    val stops = remember(ordered, state.locations) {
        ordered?.mapIndexed { index, stop -> stop.toMapStop("${index + 1}. ${stop.name}") }
            ?: state.locations.map { it.toMapStop(it.name) }
    }
    val line = remember(state.phase, state.route, state.roads) {
        when (state.phase) {
            RouteMapPhase.Done -> state.roads
            // A straight line must not pass for the final route.
            RouteMapPhase.RoadsFailed, RouteMapPhase.SearchFailed -> emptyList()
            RouteMapPhase.Searching, RouteMapPhase.LoadingRoads ->
                state.route?.locations.orEmpty().let { it + it.take(1) }.map { EMapPoint(it.latitude, it.longitude) }
        }
    }
    ERouteMap(
        stops = stops,
        line = line,
        numbered = !searching,
        lineDashed = state.phase != RouteMapPhase.Done,
        modifier = modifier,
    )
}

private fun RouteLocation.toMapStop(title: String) = EMapStop(EMapPoint(latitude, longitude), title, address)

@Composable
private fun StopList(stops: List<RouteLocation>, modifier: Modifier) {
    LazyColumn(modifier = modifier) {
        itemsIndexed(stops) { index, stop ->
            StopRow(number = "${index + 1}", title = stop.name, subtitle = stop.address)
            EDivider()
        }
        stops.firstOrNull()?.let { start ->
            item { StopRow(number = "", title = "Vrnitev na začetek", subtitle = "${start.name}, ${start.address}") }
        }
    }
}

@Composable
private fun StopRow(number: String, title: String, subtitle: String) {
    val colors = EPrevzemTheme.colors
    val typo = EPrevzemTheme.typography
    val spacing = EPrevzemTheme.spacing
    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = spacing.screenHorizontal, vertical = spacing.sm),
    ) {
        Text(
            text = number,
            style = typo.body.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
            color = colors.primary,
            modifier = Modifier.widthIn(min = spacing.xxl),
        )
        Column {
            Text(text = title, style = typo.body.copy(fontWeight = FontWeight.Medium), color = colors.textPrimary)
            Text(text = subtitle, style = typo.bodySmall, color = colors.textSecondary)
        }
    }
}

@Composable
private fun ResultPanel(state: RouteMapState, onEvent: (RouteMapEvent) -> Unit) {
    val colors = EPrevzemTheme.colors
    val spacing = EPrevzemTheme.spacing
    Column(modifier = Modifier.background(colors.surface)) {
        EDivider()
        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.md),
        ) {
            Totals(route = state.route, goal = state.goal)
            when (state.phase) {
                RouteMapPhase.Searching -> {
                    Status(text = "Preverjeno ${state.percent} %", progress = state.percent / 100f)
                    ESecondaryButton(
                        label = "Ustavi in uporabi to pot",
                        enabled = state.route != null,
                        onClick = { onEvent(RouteMapEvent.StopClicked) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                RouteMapPhase.LoadingRoads -> Status(text = "Nalagam potek cest…", progress = null)

                RouteMapPhase.RoadsFailed -> {
                    EErrorBanner(
                        title = "Poteka cest ni bilo mogoče naložiti",
                        message = "Vrstni red postankov je izračunan. Preverite internetno povezavo.",
                    )
                    EPrimaryButton(
                        label = "Naloži ceste znova",
                        icon = EPrevzemIcons.refresh(),
                        onClick = { onEvent(RouteMapEvent.RetryRoadsClicked) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                RouteMapPhase.Done -> ESecondaryButton(
                    label = "Poišči znova",
                    icon = EPrevzemIcons.refresh(),
                    onClick = { onEvent(RouteMapEvent.SearchAgainClicked) },
                    modifier = Modifier.fillMaxWidth(),
                )

                RouteMapPhase.SearchFailed -> Unit
            }
        }
    }
}

@Composable
private fun Status(text: String, progress: Float?) {
    Column(verticalArrangement = Arrangement.spacedBy(EPrevzemTheme.spacing.xs)) {
        EProgressBar(progress = progress)
        Text(text = text, style = EPrevzemTheme.typography.bodySmall, color = EPrevzemTheme.colors.textSecondary)
    }
}

/** Both totals; the one that the search minimises comes first and stands out. */
@Composable
private fun Totals(route: OptimizedRoute?, goal: RouteGoal) {
    val colors = EPrevzemTheme.colors
    val distance = "Skupna dolžina" to (route?.let { formatDistance(it.totalDistanceMeters) } ?: "–")
    val duration = "Skupni čas vožnje" to (route?.let { formatDuration(it.totalDurationSeconds) } ?: "–")
    val (main, other) = if (goal == RouteGoal.Distance) distance to duration else duration to distance
    Row(horizontalArrangement = Arrangement.spacedBy(EPrevzemTheme.spacing.md)) {
        Total(main, colors.primary, Modifier.weight(1f))
        Total(other, colors.textPrimary, Modifier.weight(1f))
    }
}

@Composable
private fun Total(total: Pair<String, String>, color: Color, modifier: Modifier) {
    val typo = EPrevzemTheme.typography
    val (label, value) = total
    Column(modifier = modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.Start) {
        Text(text = label, style = typo.bodySmall, color = EPrevzemTheme.colors.textSecondary)
        Text(text = value, style = typo.title.copy(fontFeatureSettings = "tnum"), color = color)
    }
}
