package com.patrickzedler.grocy.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
actual fun Modifier.fileDragSource(bytes: ByteArray?, fileName: String): Modifier = this

actual fun Modifier.textDragSource(text: String): Modifier = this
