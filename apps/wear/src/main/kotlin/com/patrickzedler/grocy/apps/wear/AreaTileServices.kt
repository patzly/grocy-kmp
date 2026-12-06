package com.patrickzedler.grocy.apps.wear

import android.content.ComponentName
import androidx.wear.protolayout.ActionBuilders.AndroidExtra
import androidx.wear.protolayout.ActionBuilders.intExtra
import androidx.wear.protolayout.ActionBuilders.launchAction
import androidx.wear.protolayout.ActionBuilders.stringExtra
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.LayoutElementBuilders.Column
import androidx.wear.protolayout.LayoutElementBuilders.FontSetting
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.LayoutElementBuilders.Spacer
import androidx.wear.protolayout.ModifiersBuilders.Clickable
import androidx.wear.protolayout.TimelineBuilders.Timeline
import androidx.wear.protolayout.layout.androidImageResource
import androidx.wear.protolayout.layout.imageResource
import androidx.wear.protolayout.material3.ButtonColors
import androidx.wear.protolayout.material3.ButtonDefaults.filledTonalButtonColors
import androidx.wear.protolayout.material3.MaterialScope
import androidx.wear.protolayout.material3.Typography
import androidx.wear.protolayout.material3.compactButton
import androidx.wear.protolayout.material3.icon
import androidx.wear.protolayout.material3.iconEdgeButton
import androidx.wear.protolayout.material3.primaryLayout
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.modifiers.LayoutModifier
import androidx.wear.protolayout.modifiers.clickable
import androidx.wear.protolayout.modifiers.contentDescription
import androidx.wear.protolayout.types.layoutString
import androidx.wear.tiles.Material3TileService
import androidx.wear.tiles.RequestBuilders.TileRequest
import androidx.wear.tiles.TileBuilders.Tile
import androidx.wear.tiles.tile
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.chores_status_due_today
import com.patrickzedler.grocy.core.resources.wear_area_off
import com.patrickzedler.grocy.core.resources.wear_login_waiting
import com.patrickzedler.grocy.core.wear.WearSection
import com.patrickzedler.grocy.core.wear.WearTile
import com.patrickzedler.grocy.core.wear.WearTileLine
import com.patrickzedler.grocy.core.wear.WearTileState
import com.patrickzedler.grocy.core.wear.WearTileTarget
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString

/**
 * A tile of an area: the start page's counts and the next items, each opening its page, the edge
 * button the area. Answers from the database at once; the graph asks for an update when the data
 * changes. Takes the watch face's colors where the system offers them.
 */
abstract class AreaTileService(private val tile: WearTile) : Material3TileService(
    allowDynamicTheme = true,
    defaultColorScheme = GrocyTileColorScheme,
) {
    override suspend fun MaterialScope.tileResponse(requestParams: TileRequest): Tile {
        val graph = (application as WearApplication).graph
        val state = graph.tileState(tile).first()
        if (state is WearTileState.Shown) graph.appScope.launch { graph.tiles.refresh(tile) }
        val title = getString(tile.title)
        val headline = when (state) {
            WearTileState.LoggedOut -> getString(Res.string.wear_login_waiting)
            WearTileState.Unavailable -> getString(Res.string.wear_area_off)
            is WearTileState.Shown -> areaStatusParts(
                status = state.status,
                plural = { text, count -> getPluralString(text, count, count) },
                string = { getString(it) },
            ).joinToString(" · ")
        }
        val section = (state as? WearTileState.Shown)?.section ?: tile.sections.first()
        val lines = (state as? WearTileState.Shown)?.lines.orEmpty()
            .take(if (requestParams.deviceConfiguration.screenHeightDp >= LARGE_SCREEN_DP) 3 else 2)
        return tile(
            timeline = Timeline.fromLayoutElement(layout(title, headline, lines, section)),
            freshness = FRESHNESS,
        )
    }

    private fun MaterialScope.layout(
        title: String,
        headline: String,
        lines: List<WearTileLine>,
        section: WearSection,
    ): LayoutElement = primaryLayout(
        titleSlot = { roundedText(title, Typography.TITLE_SMALL) },
        mainSlot = {
            // Without items the headline may take more lines, e.g. when the area is off
            val headlineLines = if (lines.isEmpty()) 3 else 1
            val column = Column.Builder().setWidth(expand())
                .addContent(roundedText(headline, Typography.TITLE_MEDIUM, headlineLines))
            lines.forEach { line ->
                column.addContent(Spacer.Builder().setHeight(LINE_SPACING).build())
                column.addContent(lineButton(line))
            }
            column.build()
        },
        bottomSlot = {
            iconEdgeButton(
                onClick = open(WearTileTarget(section)),
                modifier = LayoutModifier.contentDescription(title),
            ) {
                icon(imageResource(androidImageResource(tile.icon)))
            }
        },
    )

    /** An item: overdue or expired ones in the error colors, always with their name. */
    private fun MaterialScope.lineButton(line: WearTileLine): LayoutElement = compactButton(
        onClick = open(line.target),
        width = expand(),
        colors = if (line.alert) {
            ButtonColors(
                containerColor = colorScheme.errorContainer,
                labelColor = colorScheme.onErrorContainer,
                iconColor = colorScheme.onErrorContainer,
            )
        } else {
            filledTonalButtonColors()
        },
        labelContent = { roundedText(line.title, Typography.LABEL_MEDIUM) },
    )

    private fun open(target: WearTileTarget): Clickable = clickable(
        action = launchAction(
            ComponentName(packageName, MainActivity::class.java.name),
            target.extras(),
        ),
        // Each target needs its own id, or the system takes every tap for the first one
        id = "${target.section}-${target.id}",
    )

    private fun MaterialScope.roundedText(
        value: String,
        typography: Int,
        maxLines: Int = 1,
    ): LayoutElement = text(
        text = value.layoutString,
        typography = typography,
        maxLines = maxLines,
        settings = listOf(FontSetting.roundness(100)),
    )

    private companion object {
        // A changed state requests an update by itself, this is for changes made elsewhere
        val FRESHNESS = 15.minutes

        // Round screens from 225 dp have room for a third item
        const val LARGE_SCREEN_DP = 225
        val LINE_SPACING = dp(4f)
    }
}

/** What the activity gets to open [WearTileTarget] directly. */
internal fun WearTileTarget.extras(): Map<String, AndroidExtra> = buildMap {
    put(EXTRA_SECTION, stringExtra(section.name))
    id?.let { put(EXTRA_ID, intExtra(it)) }
}

internal const val EXTRA_SECTION = "com.patrickzedler.grocy.wear.SECTION"
internal const val EXTRA_ID = "com.patrickzedler.grocy.wear.ID"

private val WearTile.title
    get() = when (this) {
        WearTile.DUE_TODAY -> Res.string.chores_status_due_today
        else -> sections.single().title
    }

private val WearTile.icon: Int
    get() = when (this) {
        WearTile.DUE_TODAY -> R.drawable.ic_tile_today
        WearTile.CHORES -> R.drawable.ic_tile_cleaning_services
        WearTile.TASKS -> R.drawable.ic_tile_checklist
        WearTile.BATTERIES -> R.drawable.ic_tile_battery_charging_full
        WearTile.DUE_PRODUCTS -> R.drawable.ic_tile_kitchen
        WearTile.MEAL_PLAN -> R.drawable.ic_tile_restaurant
    }

/** The tile of the given area; the manifest names each one. */
class DueTodayTileService : AreaTileService(WearTile.DUE_TODAY)

class ChoresTileService : AreaTileService(WearTile.CHORES)

class TasksTileService : AreaTileService(WearTile.TASKS)

class BatteriesTileService : AreaTileService(WearTile.BATTERIES)

class DueProductsTileService : AreaTileService(WearTile.DUE_PRODUCTS)

class MealPlanTileService : AreaTileService(WearTile.MEAL_PLAN)

/** The service of [tile], to ask the system for its update. */
internal fun WearTile.serviceClass(): Class<out AreaTileService> = when (this) {
    WearTile.DUE_TODAY -> DueTodayTileService::class.java
    WearTile.CHORES -> ChoresTileService::class.java
    WearTile.TASKS -> TasksTileService::class.java
    WearTile.BATTERIES -> BatteriesTileService::class.java
    WearTile.DUE_PRODUCTS -> DueProductsTileService::class.java
    WearTile.MEAL_PLAN -> MealPlanTileService::class.java
}

/** The area a target names, null for a section the app does not know (any more). */
internal fun wearTileTargetOf(section: String?, id: Int?): WearTileTarget? =
    WearSection.entries.firstOrNull { it.name == section }?.let { WearTileTarget(it, id) }
