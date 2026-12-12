package com.patrickzedler.grocy.feature.stock.impl.scan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.design.component.LeadingTrailingContentWrapper
import com.patrickzedler.grocy.core.design.component.ScrollableAlertDialog
import com.patrickzedler.grocy.core.design.component.ScrollableAlertDialogContent
import com.patrickzedler.grocy.core.design.component.SegmentedListDefaults
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.design.withTabularNumbers
import com.patrickzedler.grocy.core.model.server.ServerConfig
import com.patrickzedler.grocy.core.model.stock.BookingKind
import com.patrickzedler.grocy.core.productcard.icon
import com.patrickzedler.grocy.core.productcard.title
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_cancel
import com.patrickzedler.grocy.core.resources.scan_open_with
import com.patrickzedler.grocy.core.scanner.UnclaimedScanEffect
import com.patrickzedler.grocy.feature.stock.api.scanBookingKinds
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Asks where a code of a hardware scanner goes that no scanner field took, e.g. scanned on the
 * start screen: the bookings of Grocy's scan menu, of which [onBookingChosen] opens the chosen
 * one as if the code was scanned there. Only while the server's [config] has the stock on; a
 * newer code replaces the one asked about.
 */
@Composable
fun UnclaimedScanHost(
    config: ServerConfig?,
    onBookingChosen: (kind: BookingKind, code: String) -> Unit,
) {
    // Saved, so the question survives rotating or folding
    var code by rememberSaveable { mutableStateOf<String?>(null) }
    UnclaimedScanEffect(enabled = config?.stock == true) { code = it }
    val shown = code ?: return
    UnclaimedScanDialog(
        code = shown,
        kinds = scanBookingKinds(config?.stockLocationTracking == true),
        onChoose = { kind ->
            code = null
            onBookingChosen(kind, shown)
        },
        onDismissRequest = { code = null },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UnclaimedScanDialog(
    code: String,
    kinds: List<BookingKind>,
    onChoose: (BookingKind) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    ScrollableAlertDialog(onDismissRequest = onDismissRequest) {
        ScrollableAlertDialogContent(
            title = { Text(stringResource(Res.string.scan_open_with)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptic.confirm()
                        onDismissRequest()
                    },
                    modifier = Modifier.clickCursor(),
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = code,
                    style = MaterialTheme.typography.bodyLarge.withTabularNumbers(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                    kinds.forEachIndexed { index, kind ->
                        SegmentedListItem(
                            onClick = {
                                haptic.confirm()
                                onChoose(kind)
                            },
                            modifier = Modifier.clickCursor(),
                            shapes = ListItemDefaults.segmentedShapes(
                                index = index,
                                count = kinds.size,
                            ),
                            colors = SegmentedListDefaults.colors(),
                            leadingContent = {
                                LeadingTrailingContentWrapper {
                                    Icon(painterResource(kind.icon), contentDescription = null)
                                }
                            },
                        ) {
                            Text(stringResource(kind.title))
                        }
                    }
                }
            }
        }
    }
}
