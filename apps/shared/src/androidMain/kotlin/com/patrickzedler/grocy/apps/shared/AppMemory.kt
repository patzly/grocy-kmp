package com.patrickzedler.grocy.apps.shared

import android.content.ComponentCallbacks2
import com.patrickzedler.grocy.core.forms.releasePictures

/**
 * Frees what the app can load again when Android asks for memory with [level] (the value of
 * [ComponentCallbacks2.onTrimMemory]). The Application class of each phone app calls it, so Play's
 * limits for bitmaps in the background and cache hold.
 */
fun trimAppMemory(level: Int, releaseCachedPictures: () -> Unit = ::releasePictures) {
    // From UI_HIDDEN on no screen is visible; a screen opened again decodes its pictures anew
    if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) releaseCachedPictures()
}
