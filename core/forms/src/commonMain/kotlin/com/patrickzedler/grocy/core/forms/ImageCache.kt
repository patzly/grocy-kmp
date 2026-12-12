package com.patrickzedler.grocy.core.forms

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap

/**
 * Keeps the most recently used values up to [maxSize] in total ([sizeOf] each), dropping the
 * least recently used first. A value larger than [maxSize] is not kept. Used on the main thread
 * only.
 */
internal class LruCache<K : Any, V : Any>(
    private val maxSize: Long,
    private val sizeOf: (V) -> Long,
) {
    // Insertion ordered; a read moves the entry to the end, so the first is the oldest
    private val entries = LinkedHashMap<K, V>()
    private var size = 0L

    operator fun get(key: K): V? {
        val value = entries.remove(key) ?: return null
        entries[key] = value
        return value
    }

    fun put(key: K, value: V) {
        entries.remove(key)?.let { size -= sizeOf(it) }
        val valueSize = sizeOf(value)
        if (valueSize > maxSize) return
        entries[key] = value
        size += valueSize
        while (size > maxSize) {
            val oldest = entries.keys.first()
            size -= sizeOf(entries.remove(oldest)!!)
        }
    }

    fun clear() {
        entries.clear()
        size = 0
    }
}

/**
 * Decoded pictures of the whole app, so a screen opened again shows them in its first frame
 * instead of reading and decoding each one anew (in browsers through the database's worker, one
 * after the other). Grocy gives every uploaded picture a new file name, so a name never shows an
 * old picture.
 */
private val pictures = LruCache<Any, ImageBitmap>(
    maxSize = PICTURE_CACHE_BYTES,
    sizeOf = { it.width.toLong() * it.height * 4 },
)

/**
 * Drops the decoded pictures kept for screens opened again, so an app nobody sees holds no
 * bitmaps for them; pictures on screens that still exist stay with their screens. Call it on the
 * main thread, like the cache's other uses.
 */
fun releasePictures() {
    pictures.clear()
}

/**
 * The picture [load] reads, decoded; null while loading and when it is no picture. With a
 * [cacheKey] (what the picture is, e.g. its file name) it comes from memory when it was shown
 * before; without one, e.g. for a picture just chosen, it is read again when [key] changes.
 */
@Composable
fun rememberPicture(
    key: Any,
    cacheKey: Any?,
    load: suspend () -> ByteArray?,
): ImageBitmap? {
    // Keyed, unlike produceState, whose value would stay the former picture for a moment
    val image = remember(key, cacheKey) { mutableStateOf(cacheKey?.let { pictures[it] }) }
    LaunchedEffect(image) {
        if (image.value != null) return@LaunchedEffect
        val bitmap = load()?.let { bytes ->
            // Off the main thread where there is another one; decoding takes a while
            withContext(Dispatchers.Default) {
                try {
                    bytes.decodeToImageBitmap()
                } catch (_: Exception) {
                    // Not an image Compose can show
                    null
                }
            }
        }
        if (bitmap != null && cacheKey != null) pictures.put(cacheKey, bitmap)
        image.value = bitmap
    }
    return image.value
}

// Room for about a dozen recipe pictures (1200 pixels wide) and many product thumbnails
private const val PICTURE_CACHE_BYTES = 64L * 1024 * 1024
