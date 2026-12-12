package com.patrickzedler.grocy.apps.wear

import android.content.Context
import androidx.compose.remote.creation.compose.action.rememberPendingIntentAction
import androidx.compose.remote.creation.compose.capture.RemoteImageVector
import androidx.compose.remote.creation.compose.capture.vectorResource
import androidx.compose.remote.creation.compose.layout.RemoteAlignment
import androidx.compose.remote.creation.compose.layout.RemoteArrangement
import androidx.compose.remote.creation.compose.layout.RemoteBox
import androidx.compose.remote.creation.compose.layout.RemoteColumn
import androidx.compose.remote.creation.compose.layout.RemoteComposable
import androidx.compose.remote.creation.compose.layout.RemoteRow
import androidx.compose.remote.creation.compose.modifier.RemoteModifier
import androidx.compose.remote.creation.compose.modifier.RemoteRole
import androidx.compose.remote.creation.compose.modifier.clickable
import androidx.compose.remote.creation.compose.modifier.fillMaxSize
import androidx.compose.remote.creation.compose.modifier.size
import androidx.compose.remote.creation.compose.state.rdp
import androidx.compose.remote.creation.compose.state.rf
import androidx.compose.runtime.Composable
import androidx.glance.wear.AssociateWithGlanceWearWidget
import androidx.glance.wear.GlanceWearWidget
import androidx.glance.wear.GlanceWearWidgetService
import androidx.glance.wear.WearWidgetData
import androidx.glance.wear.core.WearWidgetParams
import androidx.wear.compose.remote.material3.RemoteCircularProgressIndicator
import androidx.wear.compose.remote.material3.RemoteIcon
import androidx.wear.compose.remote.material3.RemoteMaterialTheme
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.login_title
import com.patrickzedler.grocy.core.resources.shopping_list_list
import com.patrickzedler.grocy.core.resources.shopping_list_status_done
import com.patrickzedler.grocy.core.resources.shopping_list_status_undone
import com.patrickzedler.grocy.core.resources.wear_list_empty
import com.patrickzedler.grocy.core.resources.wear_login_waiting
import com.patrickzedler.grocy.core.wear.WearSection
import com.patrickzedler.grocy.core.wear.WearWidgetSummary
import com.patrickzedler.grocy.core.wear.WearWidgetTarget
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

/**
 * The widget of the shopping list: a ring of how much is done, how much is left and, where there
 * is room, what comes next. A tap opens the list.
 */
class ShoppingListWidget : GlanceWearWidget() {
    override suspend fun provideWidgetData(
        context: Context,
        params: WearWidgetParams,
    ): WearWidgetData {
        val graph = (context.applicationContext as WearApplication).graph
        val summary = graph.widgetSummary.first()
        // The stored list answers at once, a change arrives through the graph's update request
        if (summary != null) graph.appScope.launch { graph.shoppingList.refreshForWidget() }
        val layout = widgetLayoutOf(params.containerType, params.heightDp)
        val texts = ShoppingTexts(
            title = summary?.listName?.ifEmpty { null } ?: getString(Res.string.shopping_list_list),
            headline = summary?.let { headlineOf(it) } ?: getString(Res.string.wear_login_waiting),
            body = summary?.nextItems?.takeIf { it.isNotEmpty() && layout.kind != WidgetKind.SMALL }
                ?.joinToString(", "),
            login = if (showsLoginButton(layout.kind, isLoggedOut = summary == null)) {
                getString(Res.string.login_title)
            } else {
                null
            },
        )
        val progress = summary?.takeIf { it.total > 0 }?.let { 1f - it.left.toFloat() / it.total }
        return grocyWidgetDocument(layout.kind) { ShoppingContent(texts, progress) }
    }

    private suspend fun headlineOf(summary: WearWidgetSummary): String = when {
        summary.total == 0 -> getString(Res.string.wear_list_empty)
        summary.left == 0 -> getString(Res.string.shopping_list_status_done, summary.total)
        else -> getString(Res.string.shopping_list_status_undone, summary.left)
    }

    private class ShoppingTexts(
        val title: String,
        val headline: String,
        val body: String?,
        val login: String?,
    )

    @RemoteComposable
    @Composable
    private fun ShoppingContent(texts: ShoppingTexts, progress: Float?) {
        val open = rememberPendingIntentAction {
            it.openIntent(WearWidgetTarget(WearSection.SHOPPING_LIST))
        }
        val colors = RemoteMaterialTheme.colorScheme
        val typography = RemoteMaterialTheme.typography
        RemoteColumn(
            modifier = RemoteModifier.fillMaxSize().clickable(open, role = RemoteRole.Button),
            verticalArrangement = RemoteArrangement.spacedBy(SPACING.rdp),
        ) {
            RemoteRow(
                verticalAlignment = RemoteAlignment.CenterVertically,
                horizontalArrangement = RemoteArrangement.spacedBy(SPACING.rdp),
            ) {
                ProgressRing(progress)
                RemoteColumn {
                    RoundedText(texts.headline, typography.titleSmall)
                    RoundedText(texts.title, typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }
            texts.body?.let {
                RoundedText(it, typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 3)
            }
            texts.login?.let { LoginButton(it) }
        }
    }

    /** The cart in a ring of what is done, an empty ring while there is no list. */
    @RemoteComposable
    @Composable
    private fun ProgressRing(progress: Float?) {
        RemoteBox(
            modifier = RemoteModifier.size(RING_SIZE.rdp),
            contentAlignment = RemoteAlignment.Center,
        ) {
            RemoteCircularProgressIndicator(
                progress = (progress ?: 0f).rf,
                modifier = RemoteModifier.fillMaxSize(),
                strokeWidth = RING_STROKE.rdp,
            )
            RemoteIcon(
                imageVector = RemoteImageVector.vectorResource(R.drawable.ic_widget_shopping_cart),
                contentDescription = null,
                modifier = RemoteModifier.size(CART_SIZE.rdp),
                tint = RemoteMaterialTheme.colorScheme.primary,
            )
        }
    }

    private companion object {
        const val RING_SIZE = 40
        const val RING_STROKE = 4
        const val CART_SIZE = 20
        const val SPACING = 8
    }
}

/** Hands the shopping list's widget to the system. */
@AssociateWithGlanceWearWidget(ShoppingListWidget::class)
class ShoppingListWidgetService : GlanceWearWidgetService() {
    override val widget: GlanceWearWidget = ShoppingListWidget()
}
