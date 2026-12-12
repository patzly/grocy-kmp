package com.patrickzedler.grocy.apps.wear

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.remote.creation.compose.action.rememberPendingIntentAction
import androidx.compose.remote.creation.compose.capture.RemoteImageVector
import androidx.compose.remote.creation.compose.capture.vectorResource
import androidx.compose.remote.creation.compose.layout.RemoteAlignment
import androidx.compose.remote.creation.compose.layout.RemoteArrangement
import androidx.compose.remote.creation.compose.layout.RemoteColumn
import androidx.compose.remote.creation.compose.layout.RemoteComposable
import androidx.compose.remote.creation.compose.layout.RemoteRow
import androidx.compose.remote.creation.compose.modifier.RemoteModifier
import androidx.compose.remote.creation.compose.modifier.RemoteRole
import androidx.compose.remote.creation.compose.modifier.clickable
import androidx.compose.remote.creation.compose.modifier.fillMaxSize
import androidx.compose.remote.creation.compose.modifier.fillMaxWidth
import androidx.compose.remote.creation.compose.modifier.size
import androidx.compose.remote.creation.compose.state.rdp
import androidx.compose.runtime.Composable
import androidx.glance.wear.AssociateWithGlanceWearWidget
import androidx.glance.wear.GlanceWearWidget
import androidx.glance.wear.GlanceWearWidgetService
import androidx.glance.wear.WearWidgetData
import androidx.glance.wear.core.WearWidgetParams
import androidx.wear.compose.remote.material3.RemoteButtonDefaults
import androidx.wear.compose.remote.material3.RemoteCompactButton
import androidx.wear.compose.remote.material3.RemoteIcon
import androidx.wear.compose.remote.material3.RemoteMaterialTheme
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.login_title
import com.patrickzedler.grocy.core.resources.wear_area_off
import com.patrickzedler.grocy.core.resources.wear_login_waiting
import com.patrickzedler.grocy.core.wear.WearAreaWidget
import com.patrickzedler.grocy.core.wear.WearSection
import com.patrickzedler.grocy.core.wear.WearWidgetLine
import com.patrickzedler.grocy.core.wear.WearWidgetState
import com.patrickzedler.grocy.core.wear.WearWidgetTarget
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString

/**
 * The widget of an area: the start page's counts and, where there is room, the next items, each
 * opening its page, the rest of the card the area. Answers from the database at once; the graph
 * asks for an update when the data changes.
 */
abstract class AreaWidget(private val area: WearAreaWidget) : GlanceWearWidget() {
    override suspend fun provideWidgetData(
        context: Context,
        params: WearWidgetParams,
    ): WearWidgetData {
        val graph = (context.applicationContext as WearApplication).graph
        val state = graph.widgetState(area).first()
        if (state is WearWidgetState.Shown) graph.appScope.launch { graph.widgets.refresh(area) }
        val layout = widgetLayoutOf(params.containerType, params.heightDp)
        val texts = AreaTexts(
            title = when (area) {
                // The widget's name in the picker, chores and tasks together
                WearAreaWidget.DUE_TODAY -> context.getString(R.string.widget_chores_and_tasks)
                else -> getString(area.sections.single().title)
            },
            headline = when (state) {
                WearWidgetState.LoggedOut -> getString(Res.string.wear_login_waiting)
                WearWidgetState.Unavailable -> getString(Res.string.wear_area_off)
                is WearWidgetState.Shown -> areaStatusParts(
                    status = state.status,
                    plural = { text, count -> getPluralString(text, count, count) },
                    string = { getString(it) },
                ).joinToString(" · ")
            },
            lines = (state as? WearWidgetState.Shown)?.lines.orEmpty().take(layout.items),
            login = if (showsLoginButton(layout.kind, state == WearWidgetState.LoggedOut)) {
                getString(Res.string.login_title)
            } else {
                null
            },
        )
        val section = (state as? WearWidgetState.Shown)?.section ?: area.sections.first()
        return grocyWidgetDocument(layout.kind) {
            AreaContent(texts, area.icon, section, layout.kind)
        }
    }

    private class AreaTexts(
        val title: String,
        val headline: String,
        val lines: List<WearWidgetLine>,
        val login: String?,
    )

    @RemoteComposable
    @Composable
    private fun AreaContent(
        texts: AreaTexts,
        @DrawableRes icon: Int,
        section: WearSection,
        kind: WidgetKind,
    ) {
        val open = rememberPendingIntentAction { it.openIntent(WearWidgetTarget(section)) }
        val colors = RemoteMaterialTheme.colorScheme
        val typography = RemoteMaterialTheme.typography
        val card = RemoteModifier.fillMaxSize().clickable(open, role = RemoteRole.Button)
        if (kind == WidgetKind.SMALL) {
            RemoteRow(
                modifier = card,
                verticalAlignment = RemoteAlignment.CenterVertically,
                horizontalArrangement = RemoteArrangement.spacedBy(ICON_SPACING.rdp),
            ) {
                AreaIcon(icon)
                RemoteColumn {
                    RoundedText(texts.title, typography.titleSmall)
                    RoundedText(
                        text = texts.headline,
                        style = typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            return
        }
        RemoteColumn(
            modifier = card,
            verticalArrangement = RemoteArrangement.spacedBy(LINE_SPACING.rdp),
        ) {
            // Full screen, the system shows the name above it
            if (kind != WidgetKind.FULL_SCREEN) {
                RemoteRow(
                    verticalAlignment = RemoteAlignment.CenterVertically,
                    horizontalArrangement = RemoteArrangement.spacedBy(ICON_SPACING.rdp),
                ) {
                    AreaIcon(icon)
                    RoundedText(texts.title, typography.titleSmall)
                }
            }
            RoundedText(
                text = texts.headline,
                style = typography.bodySmall,
                color = colors.onSurfaceVariant,
                // Without items the counts may take more lines, e.g. when the area is off
                maxLines = if (texts.lines.isEmpty()) 3 else 1,
            )
            texts.lines.forEach { LineButton(it) }
            texts.login?.let { LoginButton(it) }
        }
    }

    @RemoteComposable
    @Composable
    private fun AreaIcon(@DrawableRes icon: Int) {
        RemoteIcon(
            imageVector = RemoteImageVector.vectorResource(icon),
            contentDescription = null,
            modifier = RemoteModifier.size(ICON_SIZE.rdp),
            tint = RemoteMaterialTheme.colorScheme.primary,
        )
    }

    /** An item: overdue or expired ones in the error colors, always with their name. */
    @RemoteComposable
    @Composable
    private fun LineButton(line: WearWidgetLine) {
        val open = rememberPendingIntentAction { it.openIntent(line.target) }
        val colors = RemoteMaterialTheme.colorScheme
        RemoteCompactButton(
            onClick = open,
            modifier = RemoteModifier.fillMaxWidth(),
            colors = if (line.alert) {
                RemoteButtonDefaults.buttonColors(
                    containerColor = colors.errorContainer,
                    contentColor = colors.onErrorContainer,
                    iconColor = colors.onErrorContainer,
                )
            } else {
                RemoteButtonDefaults.filledTonalButtonColors()
            },
            label = { RoundedText(line.title, RemoteMaterialTheme.typography.labelMedium) },
        )
    }

    private companion object {
        const val ICON_SIZE = 20
        const val ICON_SPACING = 6
        const val LINE_SPACING = 4
    }
}

@get:DrawableRes
private val WearAreaWidget.icon: Int
    get() = when (this) {
        WearAreaWidget.DUE_TODAY -> R.drawable.ic_widget_today
        WearAreaWidget.CHORES -> R.drawable.ic_widget_cleaning_services
        WearAreaWidget.TASKS -> R.drawable.ic_widget_checklist
        WearAreaWidget.BATTERIES -> R.drawable.ic_widget_battery_charging_full
        WearAreaWidget.DUE_PRODUCTS -> R.drawable.ic_widget_kitchen
        WearAreaWidget.MEAL_PLAN -> R.drawable.ic_widget_restaurant
    }

/** The widget of each area; the graph updates them, the services hand them to the system. */
class DueTodayWidget : AreaWidget(WearAreaWidget.DUE_TODAY)

class ChoresWidget : AreaWidget(WearAreaWidget.CHORES)

class TasksWidget : AreaWidget(WearAreaWidget.TASKS)

class BatteriesWidget : AreaWidget(WearAreaWidget.BATTERIES)

class DueProductsWidget : AreaWidget(WearAreaWidget.DUE_PRODUCTS)

class MealPlanWidget : AreaWidget(WearAreaWidget.MEAL_PLAN)

/** The Glance widget of an area, to push its update. */
internal fun WearAreaWidget.glanceWidget(): AreaWidget = when (this) {
    WearAreaWidget.DUE_TODAY -> DueTodayWidget()
    WearAreaWidget.CHORES -> ChoresWidget()
    WearAreaWidget.TASKS -> TasksWidget()
    WearAreaWidget.BATTERIES -> BatteriesWidget()
    WearAreaWidget.DUE_PRODUCTS -> DueProductsWidget()
    WearAreaWidget.MEAL_PLAN -> MealPlanWidget()
}

// The services hand the widgets to the system

@AssociateWithGlanceWearWidget(DueTodayWidget::class)
class DueTodayWidgetService : GlanceWearWidgetService() {
    override val widget: GlanceWearWidget = DueTodayWidget()
}

@AssociateWithGlanceWearWidget(ChoresWidget::class)
class ChoresWidgetService : GlanceWearWidgetService() {
    override val widget: GlanceWearWidget = ChoresWidget()
}

@AssociateWithGlanceWearWidget(TasksWidget::class)
class TasksWidgetService : GlanceWearWidgetService() {
    override val widget: GlanceWearWidget = TasksWidget()
}

@AssociateWithGlanceWearWidget(BatteriesWidget::class)
class BatteriesWidgetService : GlanceWearWidgetService() {
    override val widget: GlanceWearWidget = BatteriesWidget()
}

@AssociateWithGlanceWearWidget(DueProductsWidget::class)
class DueProductsWidgetService : GlanceWearWidgetService() {
    override val widget: GlanceWearWidget = DueProductsWidget()
}

@AssociateWithGlanceWearWidget(MealPlanWidget::class)
class MealPlanWidgetService : GlanceWearWidgetService() {
    override val widget: GlanceWearWidget = MealPlanWidget()
}
