package com.patrickzedler.grocy.core.design.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type

/** A key with its modifiers; Ctrl stands for Cmd too, like on macOS and ChromeOS keyboards. */
@Immutable
data class KeyChord(val key: Key, val ctrl: Boolean = false, val shift: Boolean = false)

/**
 * The app's keyboard shortcuts for frequent actions, [chords] as the list of shortcuts shows
 * them, [otherChords] the same keys on other keyboards. Letters without Ctrl only reach the app
 * outside of text fields, which take typed letters themselves.
 */
enum class ShortcutAction(
    val chords: List<KeyChord>,
    val otherChords: List<KeyChord> = emptyList(),
) {
    Search(listOf(KeyChord(Key.F, ctrl = true))),
    New(listOf(KeyChord(Key.N, ctrl = true))),
    Save(listOf(KeyChord(Key.S, ctrl = true))),
    Refresh(listOf(KeyChord(Key.R, ctrl = true), KeyChord(Key.F5))),
    Undo(listOf(KeyChord(Key.Z, ctrl = true))),

    // Google Calendar's keys for the period before and after and for today
    Previous(listOf(KeyChord(Key.K))),
    Next(listOf(KeyChord(Key.J))),
    Today(listOf(KeyChord(Key.T))),
    Shortcuts(listOf(KeyChord(Key.Slash, ctrl = true))),

    // A browser's zoom; plus is Shift and equals on US keyboards, its own key on others
    ZoomIn(
        listOf(KeyChord(Key.Plus, ctrl = true)),
        listOf(
            KeyChord(Key.Equals, ctrl = true),
            KeyChord(Key.Equals, ctrl = true, shift = true),
            KeyChord(Key.Plus, ctrl = true, shift = true),
            KeyChord(Key.NumPadAdd, ctrl = true),
        ),
    ),
    ZoomOut(
        listOf(KeyChord(Key.Minus, ctrl = true)),
        listOf(KeyChord(Key.NumPadSubtract, ctrl = true)),
    ),
    ZoomReset(listOf(KeyChord(Key.Zero, ctrl = true)), listOf(KeyChord(Key.NumPad0, ctrl = true))),
}

/** The action of a pressed key, null for keys that are no shortcut (Alt never is one). */
fun shortcutActionOf(
    key: Key,
    ctrl: Boolean,
    shift: Boolean,
    alt: Boolean,
    meta: Boolean,
): ShortcutAction? {
    if (alt) return null
    val chord = KeyChord(key, ctrl = ctrl || meta, shift = shift)
    return ShortcutAction.entries.firstOrNull { chord in it.chords || chord in it.otherChords }
}

/** The action of a pressed key's [KeyEvent], null for releases and other keys. */
fun shortcutActionOf(event: KeyEvent): ShortcutAction? =
    if (event.type == KeyEventType.KeyDown) {
        shortcutActionOf(
            key = event.key,
            ctrl = event.isCtrlPressed,
            shift = event.isShiftPressed,
            alt = event.isAltPressed,
            meta = event.isMetaPressed,
        )
    } else {
        null
    }

/** What a shown screen does on [action], [label] naming it in the list of shortcuts. */
class ShortcutRegistration internal constructor(
    val action: ShortcutAction,
    val label: String,
    internal val pane: ScreenPane?,
    internal val onAction: () -> Unit,
)

/**
 * The shortcuts of one window: screens add theirs with [KeyboardShortcutEffect] while they are
 * shown, the window passes its keys to [handle].
 */
@Stable
class ShortcutRegistry {
    private val registrations = mutableStateListOf<ShortcutRegistration>()

    /** The pane that has the keyboard's focus, whose shortcuts win over the other one's. */
    internal var focusedPane by mutableStateOf<ScreenPane?>(null)

    /** Opens the list of shortcuts, set by the window that shows it. */
    var onShowShortcuts: (() -> Unit)? = null

    /** The list's own texts in the app's language, set by the window's composition. */
    var helpTexts: ShortcutHelpTexts? = null

    /** The list of shortcuts as it is now, empty before the window set [helpTexts]. */
    fun groups(): List<ShortcutGroup> = helpTexts?.let { shortcutGroups(shown(), it) }.orEmpty()

    internal fun register(registration: ShortcutRegistration) {
        registrations += registration
    }

    internal fun unregister(registration: ShortcutRegistration) {
        registrations -= registration
    }

    /** Runs what the shortcut of [event] does; false where it is none or nothing takes it. */
    fun handle(event: KeyEvent): Boolean = shortcutActionOf(event)?.let(::handle) ?: false

    /** Runs what [action] does on the shown screens; false where none takes it. */
    fun handle(action: ShortcutAction): Boolean {
        if (action == ShortcutAction.Shortcuts) {
            val show = onShowShortcuts ?: return false
            show()
            return true
        }
        val registration = handlerFor(action, registrations, focusedPane) ?: return false
        registration.onAction()
        return true
    }

    /** The shortcuts the shown screens take now, one per action in the order of the actions. */
    fun shown(): List<ShortcutRegistration> = ShortcutAction.entries.mapNotNull { action ->
        handlerFor(action, registrations, focusedPane)
    }
}

/**
 * Who takes [action]: the pane with the focus first, then the detail before the list (it is
 * what the user works on), then the screen shown last.
 */
internal fun handlerFor(
    action: ShortcutAction,
    registrations: List<ShortcutRegistration>,
    focusedPane: ScreenPane?,
): ShortcutRegistration? {
    val candidates = registrations.filter { it.action == action }
    return candidates.lastOrNull { focusedPane != null && it.pane == focusedPane }
        ?: candidates.lastOrNull { it.pane == ScreenPane.Detail }
        ?: candidates.lastOrNull()
}

/** The [ShortcutRegistry] of the window, null where shortcuts are not taken (previews). */
val LocalShortcutRegistry = staticCompositionLocalOf<ShortcutRegistry?> { null }

/** The pane of the screen around, which its shortcuts belong to. */
internal val LocalShortcutPane = compositionLocalOf<ScreenPane?> { null }

/**
 * Lets the keyboard's [action] run [onAction] while this is composed and [enabled]; [label]
 * names it in the list of shortcuts, usually the text of the button that does the same.
 */
@Composable
fun KeyboardShortcutEffect(
    action: ShortcutAction,
    label: String,
    enabled: Boolean = true,
    onAction: () -> Unit,
) {
    val registry = LocalShortcutRegistry.current ?: return
    if (!enabled) return
    val pane = LocalShortcutPane.current
    val currentOnAction by rememberUpdatedState(onAction)
    val registration = remember(action, label, pane) {
        ShortcutRegistration(action, label, pane) { currentOnAction() }
    }
    DisposableEffect(registry, registration) {
        registry.register(registration)
        onDispose { registry.unregister(registration) }
    }
}

/** A line of the list of shortcuts: what [label] names and the keys that do it. */
@Immutable
data class ShortcutEntry(val label: String, val chords: List<KeyChord>)

/** A titled part of the list of shortcuts. */
@Immutable
data class ShortcutGroup(val title: String, val entries: List<ShortcutEntry>)

/** The texts of the list of shortcuts that no screen brings. */
@Immutable
data class ShortcutHelpTexts(
    val appGroup: String,
    val generalGroup: String,
    val back: String,
    val nextPane: String,
    val shortcuts: String,
)

/**
 * The list of shortcuts: those the shown screens take now, then the ones that work everywhere
 * (back, the other pane, this list).
 */
fun shortcutGroups(
    shown: List<ShortcutRegistration>,
    texts: ShortcutHelpTexts,
): List<ShortcutGroup> = listOfNotNull(
    ShortcutGroup(
        title = texts.appGroup,
        entries = shown.map { ShortcutEntry(it.label, it.action.chords) },
    ).takeIf { it.entries.isNotEmpty() },
    ShortcutGroup(
        title = texts.generalGroup,
        entries = listOf(
            ShortcutEntry(texts.back, listOf(KeyChord(Key.Escape))),
            ShortcutEntry(texts.nextPane, listOf(KeyChord(Key.F6), KeyChord(Key.F6, shift = true))),
            ShortcutEntry(texts.shortcuts, ShortcutAction.Shortcuts.chords),
        ),
    ),
)

/** A part of how a key cap shows a chord: a key's [Name] or the [Symbol] of a modifier. */
sealed interface KeyCapPart {

    data class Name(val text: String) : KeyCapPart

    /**
     * macOS's modifier symbols, as icons: the browser's font has no ⌘ and ⇧. [spoken] is what
     * screen readers say for it.
     */
    enum class Symbol(val spoken: String) : KeyCapPart { Command("Command"), Shift("Shift") }
}

/** The parts of [chord] on a key cap, e.g. Ctrl and F; [isApple] shows macOS's symbols. */
fun chordParts(chord: KeyChord, isApple: Boolean = false): List<KeyCapPart> = buildList {
    if (chord.ctrl) add(if (isApple) KeyCapPart.Symbol.Command else KeyCapPart.Name("Ctrl"))
    if (chord.shift) add(if (isApple) KeyCapPart.Symbol.Shift else KeyCapPart.Name("Shift"))
    add(KeyCapPart.Name(keyName(chord.key)))
}

/** How [chord] reads, e.g. "Ctrl + F"; [isApple] says Command for Ctrl like macOS. */
fun chordText(chord: KeyChord, isApple: Boolean = false): String =
    chordParts(chord, isApple).joinToString(" + ") { part ->
        when (part) {
            is KeyCapPart.Name -> part.text
            is KeyCapPart.Symbol -> part.spoken
        }
    }

/** The name on the key cap of the keys shortcuts use. */
internal fun keyName(key: Key): String = when (key) {
    Key.Escape -> "Esc"
    Key.Slash -> "/"
    Key.F5 -> "F5"
    Key.F6 -> "F6"
    Key.Plus -> "+"
    Key.Minus -> "-"
    Key.Zero -> "0"
    else -> letterKeys.entries.firstOrNull { it.value == key }?.key?.toString() ?: "?"
}

private val letterKeys = mapOf(
    'F' to Key.F,
    'J' to Key.J,
    'K' to Key.K,
    'N' to Key.N,
    'R' to Key.R,
    'S' to Key.S,
    'T' to Key.T,
    'Z' to Key.Z,
)

/**
 * The key of a browser's `KeyboardEvent.code`, for the keys shortcuts use; null for others,
 * which the page leaves to Compose and the browser.
 */
fun keyOfBrowserCode(code: String): Key? = when (code) {
    "Slash" -> Key.Slash
    "F5" -> Key.F5
    "F6" -> Key.F6
    "Escape" -> Key.Escape
    "Equal" -> Key.Equals
    "Minus" -> Key.Minus
    "Digit0" -> Key.Zero
    "NumpadAdd" -> Key.NumPadAdd
    "NumpadSubtract" -> Key.NumPadSubtract
    "Numpad0" -> Key.NumPad0
    else -> if (code.startsWith("Key")) {
        code.removePrefix("Key").singleOrNull()?.let(letterKeys::get)
    } else {
        null
    }
}
