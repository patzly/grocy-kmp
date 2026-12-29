package com.patrickzedler.grocy.core.forms

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.placeCursorAtEnd
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import com.patrickzedler.grocy.core.model.text.centsPriceOf
import com.patrickzedler.grocy.core.model.text.centsPriceText

/** The behaviour setting whether price fields take their last digits as the cents (issue #35). */
val LocalCentsPrices = staticCompositionLocalOf { false }

/** Typed digits of a price come in from the right like at a cash register ([centsPriceText]). */
internal class CentsPriceTransformation(
    private val decimals: Int,
    private val separator: Char,
) : InputTransformation {

    override fun TextFieldBuffer.transformInput() {
        val text = asCharSequence().toString()
        val price = centsPriceText(text, originalText.toString(), decimals, separator) ?: return
        if (price != text) replace(0, length, price)
        // New digits always go to the end, wherever the cursor was
        placeCursorAtEnd()
    }
}

/**
 * A price the app sets, which no [CentsPriceTransformation] sees, gets all its places
 * ([centsPriceOf]), so digits typed after it are its cents too.
 */
@Composable
internal fun CentsPriceEffect(state: TextFieldState, decimals: Int, separator: Char) {
    LaunchedEffect(state, decimals, separator) {
        snapshotFlow { state.text.toString() }.collect { text ->
            centsPriceOf(text, decimals, separator)?.let(state::setTextAndPlaceCursorAtEnd)
        }
    }
}
