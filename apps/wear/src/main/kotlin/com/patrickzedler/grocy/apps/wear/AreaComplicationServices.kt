package com.patrickzedler.grocy.apps.wear

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationText
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.MonochromaticImage
import androidx.wear.watchface.complications.data.NoDataComplicationData
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.RangedValueComplicationData
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.chores_status_due_today
import com.patrickzedler.grocy.core.resources.wear_area_off
import com.patrickzedler.grocy.core.resources.wear_login_waiting
import com.patrickzedler.grocy.core.wear.WearComplication
import com.patrickzedler.grocy.core.wear.WearComplicationProgress
import com.patrickzedler.grocy.core.wear.WearComplicationState
import com.patrickzedler.grocy.core.wear.WearSection
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString

/**
 * A number for the watch face with the area's icon, a tap opens the area. Answers from the
 * database at once; the graph asks for an update when the number changes.
 */
abstract class AreaComplicationService(
    private val complication: WearComplication,
) : SuspendingComplicationDataSourceService() {

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData {
        val graph = (application as WearApplication).graph
        val state = graph.complicationState(complication).first()
        if (state is WearComplicationState.Shown) {
            graph.appScope.launch { graph.complications.refresh(complication) }
        }
        val texts = complicationTexts(
            state = state,
            title = getString(complication.title),
            plural = { text, count -> getPluralString(text, count, count) },
            string = { getString(it) },
        )
        val section = (state as? WearComplicationState.Shown)?.section
            ?: complication.sections.first()
        val progress = (state as? WearComplicationState.Shown)?.progress
        return data(request.complicationType, texts, progress, open(section))
    }

    override fun getPreviewData(type: ComplicationType): ComplicationData = data(
        type = type,
        texts = ComplicationTexts(
            short = PREVIEW_COUNT.toString(),
            description = getString(complication.label),
        ),
        progress = WearComplicationProgress(done = 2, total = 2 + PREVIEW_COUNT),
        tap = null,
    )

    private fun data(
        type: ComplicationType,
        texts: ComplicationTexts,
        progress: WearComplicationProgress?,
        tap: PendingIntent?,
    ): ComplicationData {
        val text = texts.short.plain()
        val description = texts.description.plain()
        val image = MonochromaticImage.Builder(
            Icon.createWithResource(this, complication.icon),
        ).build()
        return when {
            type == ComplicationType.SHORT_TEXT ->
                ShortTextComplicationData.Builder(text, description)
                    .setMonochromaticImage(image)
                    .setTapAction(tap)
                    .build()
            type == ComplicationType.RANGED_VALUE &&
                complication == WearComplication.SHOPPING_LIST ->
                RangedValueComplicationData.Builder(
                    value = progress?.done?.toFloat() ?: 0f,
                    min = 0f,
                    // An empty list or one not downloaded yet shows an empty ring
                    max = progress?.total?.takeIf { it > 0 }?.toFloat() ?: 1f,
                    contentDescription = description,
                )
                    .setText(text)
                    .setMonochromaticImage(image)
                    .setTapAction(tap)
                    .build()
            else -> NoDataComplicationData()
        }
    }

    /** Opens [section] in the app; one intent per area, each with its own extras. */
    private fun open(section: WearSection): PendingIntent = PendingIntent.getActivity(
        this,
        section.ordinal,
        Intent(this, MainActivity::class.java)
            .putExtra(EXTRA_SECTION, section.name)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun String.plain(): ComplicationText = PlainComplicationText.Builder(this).build()

    private companion object {
        const val PREVIEW_COUNT = 3
    }
}

/** The number on the watch face and what a screen reader says instead. */
internal data class ComplicationTexts(val short: String, val description: String)

/**
 * The texts of a complication named [title]: its number, or a dash while there is none, and the
 * start page's sentences for the screen reader.
 */
internal inline fun complicationTexts(
    state: WearComplicationState,
    title: String,
    plural: (PluralStringResource, Int) -> String,
    string: (StringResource) -> String,
): ComplicationTexts {
    val details = when (state) {
        WearComplicationState.LoggedOut -> listOf(string(Res.string.wear_login_waiting))
        WearComplicationState.Unavailable -> listOf(string(Res.string.wear_area_off))
        is WearComplicationState.Shown -> areaStatusParts(state.status, plural, string)
    }
    return ComplicationTexts(
        short = (state as? WearComplicationState.Shown)?.count?.toString() ?: NO_NUMBER,
        description = (listOf(title) + details).joinToString(", "),
    )
}

private const val NO_NUMBER = "–"

private val WearComplication.title: StringResource
    get() = when (this) {
        WearComplication.DUE_TODAY -> Res.string.chores_status_due_today
        else -> sections.single().title
    }

/** The name in the watch face's list, the same as the tile's. */
private val WearComplication.label: Int
    get() = when (this) {
        WearComplication.SHOPPING_LIST -> R.string.tile_shopping_list
        WearComplication.DUE_TODAY -> R.string.tile_due_today
        WearComplication.DUE_PRODUCTS -> R.string.tile_due_products
    }

private val WearComplication.icon: Int
    get() = when (this) {
        WearComplication.SHOPPING_LIST -> R.drawable.ic_tile_shopping_cart
        WearComplication.DUE_TODAY -> R.drawable.ic_tile_today
        WearComplication.DUE_PRODUCTS -> R.drawable.ic_tile_kitchen
    }

/** The complication of the given area; the manifest names each one. */
class ShoppingListComplicationService : AreaComplicationService(WearComplication.SHOPPING_LIST)

class DueTodayComplicationService : AreaComplicationService(WearComplication.DUE_TODAY)

class DueProductsComplicationService : AreaComplicationService(WearComplication.DUE_PRODUCTS)

/** The service of [complication], to ask the system for its update. */
internal fun WearComplication.serviceClass(): Class<out AreaComplicationService> = when (this) {
    WearComplication.SHOPPING_LIST -> ShoppingListComplicationService::class.java
    WearComplication.DUE_TODAY -> DueTodayComplicationService::class.java
    WearComplication.DUE_PRODUCTS -> DueProductsComplicationService::class.java
}
