package com.patrickzedler.grocy.apps.wear

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.compose.remote.creation.compose.action.rememberPendingIntentAction
import androidx.compose.remote.creation.compose.layout.RemoteBox
import androidx.compose.remote.creation.compose.layout.RemoteComposable
import androidx.compose.remote.creation.compose.modifier.RemoteModifier
import androidx.compose.remote.creation.compose.modifier.background
import androidx.compose.remote.creation.compose.modifier.fillMaxSize
import androidx.compose.remote.creation.compose.modifier.fillMaxWidth
import androidx.compose.remote.creation.compose.state.RemoteColor
import androidx.compose.remote.creation.compose.state.rf
import androidx.compose.remote.creation.compose.state.rs
import androidx.compose.remote.creation.compose.text.RemoteFontVariation
import androidx.compose.remote.creation.compose.text.RemoteTextOverflow
import androidx.compose.remote.creation.compose.text.RemoteTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.glance.wear.WearWidgetDocument
import androidx.glance.wear.core.ContainerInfo
import androidx.wear.compose.remote.material3.RemoteCompactButton
import androidx.wear.compose.remote.material3.RemoteMaterialTheme
import androidx.wear.compose.remote.material3.RemoteText
import androidx.wear.compose.remote.material3.dynamicRemoteColorScheme
import com.patrickzedler.grocy.core.wear.WearPalette
import com.patrickzedler.grocy.core.wear.WearSection
import com.patrickzedler.grocy.core.wear.WearWidgetTarget

/** What a widget has room for: its kind and how many items fit below the counts. */
internal data class WidgetLayout(val kind: WidgetKind, val items: Int)

/** The containers the system puts a widget in. */
internal enum class WidgetKind {
    /** A short card, room for the name and one line. */
    SMALL,

    /** A square card, room for items below the counts. */
    LARGE,

    /** Full screen on watches without widget cards, the system shows the name above it. */
    FULL_SCREEN,
}

/** The layout of a widget in the container of [containerType], whose content is [heightDp]. */
internal fun widgetLayoutOf(containerType: Int, heightDp: Float): WidgetLayout {
    val kind = when (containerType) {
        ContainerInfo.CONTAINER_TYPE_SMALL -> WidgetKind.SMALL
        ContainerInfo.CONTAINER_TYPE_TILE_COMPAT -> WidgetKind.FULL_SCREEN
        else -> WidgetKind.LARGE
    }
    val header = if (kind == WidgetKind.FULL_SCREEN) LINE_DP else 2 * LINE_DP
    val items = when (kind) {
        WidgetKind.SMALL -> 0
        else -> ((heightDp - header) / ITEM_DP).toInt().coerceIn(0, MAX_ITEMS)
    }
    return WidgetLayout(kind, items)
}

/** A tap of a widget that opens [target] in the app. */
internal fun Context.openIntent(target: WearWidgetTarget): PendingIntent =
    PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java)
            // Each target needs its own, or the system hands every tap the first one's extras
            .setIdentifier(target.key)
            .putExtra(EXTRA_SECTION, target.section.name)
            .apply { target.id?.let { putExtra(EXTRA_ID, it) } },
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

/** A tap of a widget that opens the app at its start page, its login while logged out. */
internal fun Context.openAppIntent(): PendingIntent =
    PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java).setIdentifier(APP_INTENT_KEY),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

// Apart from the targets' intents, whose keys always name a section
private const val APP_INTENT_KEY = "app"

/** Whether a logged out widget of [kind] has room for its Login button. */
internal fun showsLoginButton(kind: WidgetKind, isLoggedOut: Boolean): Boolean =
    isLoggedOut && kind != WidgetKind.SMALL

/** Whether a widget of [kind] fills the screen, which is black on Wear OS, not a card. */
internal fun widgetBackgroundIsBlack(kind: WidgetKind): Boolean = kind == WidgetKind.FULL_SCREEN

/** What tells the intents of two targets apart. */
internal val WearWidgetTarget.key: String
    get() = "${section.name}-${id ?: ""}"

/** The area a target names, null for a section the app does not know (any more). */
internal fun wearWidgetTargetOf(section: String?, id: Int?): WearWidgetTarget? =
    WearSection.entries.firstOrNull { it.name == section }?.let { WearWidgetTarget(it, id) }

internal const val EXTRA_SECTION = "com.patrickzedler.grocy.wear.SECTION"
internal const val EXTRA_ID = "com.patrickzedler.grocy.wear.ID"

/**
 * A widget's document: the card in the watch face's colors where the system offers them,
 * otherwise the app's green, [content] on it; full screen on black like every Wear OS screen.
 */
internal fun grocyWidgetDocument(
    kind: WidgetKind,
    content: @RemoteComposable @Composable () -> Unit,
): WearWidgetDocument = WearWidgetDocument(
    background = {
        GrocyWidgetTheme {
            RemoteBox(
                modifier = RemoteModifier
                    .fillMaxSize()
                    .background(
                        if (widgetBackgroundIsBlack(kind)) {
                            RemoteColor(Color(WearPalette.background))
                        } else {
                            RemoteMaterialTheme.colorScheme.surfaceContainerLow
                        },
                    ),
            )
        }
    },
    content = { GrocyWidgetTheme(content) },
)

@RemoteComposable
@Composable
private fun GrocyWidgetTheme(content: @RemoteComposable @Composable () -> Unit) {
    RemoteMaterialTheme(
        colorScheme = dynamicRemoteColorScheme(fallbackColorScheme = GrocyColorScheme),
        content = content,
    )
}

/** The call to log in of a logged out widget; it opens the app's login. */
@RemoteComposable
@Composable
internal fun LoginButton(label: String) {
    val open = rememberPendingIntentAction { it.openAppIntent() }
    RemoteCompactButton(
        onClick = open,
        modifier = RemoteModifier.fillMaxWidth(),
        label = { RoundedText(label, RemoteMaterialTheme.typography.labelMedium) },
    )
}

/** Text in the rounded form of the system's font, widgets cannot load the app's. */
@RemoteComposable
@Composable
internal fun RoundedText(
    text: String,
    style: RemoteTextStyle,
    modifier: RemoteModifier = RemoteModifier,
    color: RemoteColor? = null,
    maxLines: Int = 1,
) {
    RemoteText(
        text = text.rs,
        modifier = modifier,
        color = color,
        overflow = RemoteTextOverflow.Ellipsis,
        maxLines = maxLines,
        fontVariationSettings = RemoteFontVariation.Settings(
            RemoteFontVariation.Setting(ROUNDNESS_AXIS, FULL_ROUNDNESS.rf),
        ),
        style = style,
    )
}

private const val ROUNDNESS_AXIS = "ROND"
private const val FULL_ROUNDNESS = 100f

// A line of the counts or the name, and a compact button with the space above it
private const val LINE_DP = 20f
private const val ITEM_DP = 36f
private const val MAX_ITEMS = 3
