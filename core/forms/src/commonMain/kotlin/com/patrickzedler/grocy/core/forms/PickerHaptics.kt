package com.patrickzedler.grocy.core.forms

import androidx.compose.material3.DatePickerState
import androidx.compose.material3.DateRangePickerState
import androidx.compose.material3.DisplayMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TimePickerSelectionMode
import androidx.compose.material3.TimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/** What a date picker shows: what changes between two frames decides its vibration. */
internal data class DatePickerSnapshot(
    val isInput: Boolean,
    val selection: List<Long?>,
    val displayedMonth: Long,
)

/**
 * Material's pickers vibrate for nothing: a chosen day and switching between calendar and input
 * confirm, a new month ticks; typed dates are text input, which never vibrates.
 */
internal fun datePickerHaptic(
    before: DatePickerSnapshot,
    after: DatePickerSnapshot,
): HapticFeedbackType? = when {
    before.isInput != after.isInput -> HapticFeedbackType.Confirm
    after.isInput -> null
    before.selection != after.selection -> HapticFeedbackType.Confirm
    before.displayedMonth != after.displayedMonth -> HapticFeedbackType.SegmentTick
    else -> null
}

/** What a time picker shows: what changes between two frames decides its vibration. */
internal data class TimePickerSnapshot(
    val isInput: Boolean,
    val hour: Int,
    val minute: Int,
    val selectsHour: Boolean,
)

/**
 * The dial ticks for every hour or minute it passes; choosing between hour and minute and between
 * AM and PM (the hour moves by 12) confirms. Typed times are text input, which never vibrates.
 */
internal fun timePickerHaptic(
    before: TimePickerSnapshot,
    after: TimePickerSnapshot,
): HapticFeedbackType? = when {
    after.isInput -> null
    before.selectsHour != after.selectsHour -> HapticFeedbackType.Confirm
    isHalfDayApart(before, after) -> HapticFeedbackType.Confirm
    before.hour != after.hour || before.minute != after.minute ->
        HapticFeedbackType.SegmentFrequentTick
    else -> null
}

private fun isHalfDayApart(before: TimePickerSnapshot, after: TimePickerSnapshot): Boolean =
    before.minute == after.minute && before.hour != after.hour &&
        (before.hour - after.hour).mod(HALF_DAY) == 0

private const val HALF_DAY = 12

/** Vibrates for the changes of Material's date picker, see [datePickerHaptic]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerHaptics(state: DatePickerState) {
    PickerHaptics(::datePickerHaptic) {
        DatePickerSnapshot(
            isInput = state.displayMode == DisplayMode.Input,
            selection = listOf(state.selectedDateMillis),
            displayedMonth = state.displayedMonthMillis,
        )
    }
}

/**
 * Vibrates for the changes of Material's date range picker, see [datePickerHaptic]; its months
 * scroll like a list, which never ticks.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateRangePickerHaptics(state: DateRangePickerState) {
    PickerHaptics(::datePickerHaptic) {
        DatePickerSnapshot(
            isInput = state.displayMode == DisplayMode.Input,
            selection = listOf(state.selectedStartDateMillis, state.selectedEndDateMillis),
            displayedMonth = 0,
        )
    }
}

/** Vibrates for the changes of Material's time picker, see [timePickerHaptic]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TimePickerHaptics(state: TimePickerState, isInput: Boolean) {
    PickerHaptics(::timePickerHaptic) {
        TimePickerSnapshot(
            isInput = isInput,
            hour = state.hour,
            minute = state.minute,
            selectsHour = state.selection == TimePickerSelectionMode.Hour,
        )
    }
}

@Composable
private fun <T> PickerHaptics(
    haptic: (before: T, after: T) -> HapticFeedbackType?,
    read: () -> T,
) {
    val feedback = LocalHapticFeedback.current
    // Read as state, so a new mode (e.g. the time picker's input) counts like a new value
    val currentRead by rememberUpdatedState(read)
    LaunchedEffect(feedback) {
        var before: T? = null
        snapshotFlow { currentRead() }.collect { after ->
            before?.let { haptic(it, after) }?.let(feedback::performHapticFeedback)
            before = after
        }
    }
}
