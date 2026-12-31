package si.mentis.eprevzemmobile.feature.route

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import si.mentis.eprevzemmobile.core.designsystem.components.buttons.EPrimaryButton
import si.mentis.eprevzemmobile.core.designsystem.components.buttons.ESecondaryButton
import si.mentis.eprevzemmobile.core.designsystem.components.buttons.ETextButton
import si.mentis.eprevzemmobile.core.designsystem.components.feedback.EEmptyState
import si.mentis.eprevzemmobile.core.designsystem.components.feedback.ELoadingState
import si.mentis.eprevzemmobile.core.designsystem.components.inputs.ECheckRow
import si.mentis.eprevzemmobile.core.designsystem.components.inputs.ESegmentedControl
import si.mentis.eprevzemmobile.core.designsystem.components.inputs.ESlider
import si.mentis.eprevzemmobile.core.designsystem.components.inputs.ETextField
import si.mentis.eprevzemmobile.core.designsystem.components.layout.EDivider
import si.mentis.eprevzemmobile.core.designsystem.icons.EPrevzemIconSize
import si.mentis.eprevzemmobile.core.designsystem.icons.EPrevzemIcons
import si.mentis.eprevzemmobile.core.designsystem.theme.EPrevzemTheme
import si.mentis.eprevzemmobile.data.route.RouteGoal

@Composable
fun RoutePlanScreen(
    state: RoutePlanState,
    onEvent: (RoutePlanEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.locations == null) {
        ELoadingState(message = "Nalagam paketnike…", modifier = modifier)
        return
    }
    val colors = EPrevzemTheme.colors
    val spacing = EPrevzemTheme.spacing

    Column(modifier = modifier.fillMaxSize().imePadding()) {
        LazyColumn(modifier = Modifier.weight(1f)) {
            item(key = "options") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                    modifier = Modifier.padding(horizontal = spacing.screenHorizontal, vertical = spacing.md),
                ) {
                    Text(
                        text = "Načrt poti",
                        style = EPrevzemTheme.typography.title,
                        color = colors.textPrimary,
                    )
                    ESegmentedControl(
                        options = listOf("Najkrajša pot", "Najhitrejša pot"),
                        selectedIndex = state.goal.ordinal,
                        onSelect = { onEvent(RoutePlanEvent.GoalSelected(RouteGoal.entries[it])) },
                    )
                    SettingsSection(state = state, onEvent = onEvent)
                }
            }
            stickyHeader(key = "search") {
                LocationsHeader(state = state, onEvent = onEvent)
            }
            if (state.visibleLocations.isEmpty()) {
                item(key = "empty") {
                    EEmptyState(
                        title = "Ni zadetkov",
                        message = "Preverite ime kraja ali ulice.",
                        icon = EPrevzemIcons.search(),
                    )
                }
            }
            items(state.visibleLocations, key = { it.id }) { location ->
                ECheckRow(
                    title = location.name,
                    subtitle = location.address,
                    checked = location.id in state.selectedIds,
                    onCheckedChange = { onEvent(RoutePlanEvent.LocationToggled(location.id, it)) },
                    modifier = Modifier.background(colors.surface),
                )
                EDivider()
            }
        }
        EDivider()
        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.sm),
        ) {
            if (!state.canSearch) {
                Text(
                    text = "Za pot izberite vsaj dva paketnika.",
                    style = EPrevzemTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            EPrimaryButton(
                label = "Poišči pot",
                icon = EPrevzemIcons.route(),
                enabled = state.canSearch,
                onClick = { onEvent(RoutePlanEvent.SearchClicked) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun LocationsHeader(state: RoutePlanState, onEvent: (RoutePlanEvent) -> Unit) {
    val colors = EPrevzemTheme.colors
    val typo = EPrevzemTheme.typography
    val spacing = EPrevzemTheme.spacing
    val filtered = state.query.isNotBlank()

    Column(modifier = Modifier.background(colors.background)) {
        Column(
            modifier = Modifier.padding(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                bottom = spacing.sm,
            ),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Paketniki", style = typo.section, color = colors.textPrimary)
                    Text(
                        text = "Izbranih ${state.selectedIds.size} od ${state.locations.orEmpty().size}",
                        style = typo.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                if (state.visibleLocations.isNotEmpty()) {
                    ETextButton(
                        label = when {
                            state.allVisibleSelected -> if (filtered) "Počisti najdene" else "Počisti vse"
                            else -> if (filtered) "Izberi najdene" else "Izberi vse"
                        },
                        onClick = { onEvent(RoutePlanEvent.VisibleToggled) },
                    )
                }
            }
            ETextField(
                value = state.query,
                onValueChange = { onEvent(RoutePlanEvent.QueryChanged(it)) },
                placeholder = "Kraj ali ulica",
                leadingIcon = EPrevzemIcons.search(),
                onClear = { onEvent(RoutePlanEvent.QueryChanged("")) },
                modifier = Modifier.padding(top = spacing.xs),
            )
        }
        EDivider()
    }
}

@Composable
private fun SettingsSection(state: RoutePlanState, onEvent: (RoutePlanEvent) -> Unit) {
    val colors = EPrevzemTheme.colors
    val typo = EPrevzemTheme.typography
    val spacing = EPrevzemTheme.spacing
    val settings = state.settings
    val isDefault = settings == SearchSettings()
    fun change(changed: SearchSettings) = onEvent(RoutePlanEvent.SettingsChanged(changed))

    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { onEvent(RoutePlanEvent.SettingsToggled) }
                .semantics { stateDescription = if (state.settingsExpanded) "Odprto" else "Zaprto" }
                .heightIn(min = spacing.huge),
        ) {
            Icon(
                painter = EPrevzemIcons.settings(),
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(EPrevzemIconSize.Medium),
            )
            Text(
                text = "Nastavitve iskanja",
                style = typo.body,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = if (isDefault) "Priporočene" else "Prilagojene",
                style = typo.bodySmall,
                color = colors.textSecondary,
            )
            Icon(
                painter = EPrevzemIcons.chevronDown(),
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier
                    .size(EPrevzemIconSize.Medium)
                    .rotate(if (state.settingsExpanded) 180f else 0f),
            )
        }
        AnimatedVisibility(visible = state.settingsExpanded) {
            Column(
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
                modifier = Modifier.padding(top = spacing.xs),
            ) {
                Text(text = "Temeljitost", style = typo.label, color = colors.textPrimary)
                ESegmentedControl(
                    options = listOf("Hitro", "Običajno", "Temeljito"),
                    selectedIndex = settings.effort.ordinal,
                    onSelect = { change(settings.copy(effort = SearchEffort.entries[it])) },
                )
                ESlider(
                    label = "Velikost populacije",
                    helper = "Koliko poti primerjamo hkrati.",
                    value = settings.populationSize,
                    range = SearchSettings.POPULATION_RANGE,
                    onValueChange = { change(settings.copy(populationSize = it)) },
                )
                ESlider(
                    label = "Križanje",
                    helper = "Kako pogosto združimo dve dobri poti.",
                    value = settings.crossoverPercent,
                    valueLabel = "${settings.crossoverPercent} %",
                    range = SearchSettings.CROSSOVER_RANGE,
                    onValueChange = { change(settings.copy(crossoverPercent = it)) },
                )
                ESlider(
                    label = "Mutacija",
                    helper = "Kako pogosto zamenjamo dva postanka.",
                    value = settings.mutationPercent,
                    valueLabel = "${settings.mutationPercent} %",
                    range = SearchSettings.MUTATION_RANGE,
                    onValueChange = { change(settings.copy(mutationPercent = it)) },
                )
                if (!isDefault) {
                    ESecondaryButton(
                        label = "Ponastavi na priporočene",
                        onClick = { change(SearchSettings()) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
