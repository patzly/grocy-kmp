package com.patrickzedler.grocy.apps.shared

/** Whether the keyboard has Cmd instead of Ctrl, like on a Mac, an iPhone or an iPad. */
internal expect fun isApplePlatform(): Boolean
