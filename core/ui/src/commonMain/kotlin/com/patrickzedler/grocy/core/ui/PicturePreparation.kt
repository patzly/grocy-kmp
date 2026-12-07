package com.patrickzedler.grocy.core.ui

import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Longest edge of an uploaded picture: sharp on every screen Grocy shows it on, a fraction of
 * the 5 to 15 MB of a phone photo.
 */
internal const val MAX_PICTURE_EDGE = 2048

/** JPEG quality of an uploaded picture. */
internal const val PICTURE_QUALITY = 85

internal data class PixelSize(val width: Int, val height: Int)

/** The size of a [width] x [height] picture scaled down to fit [maxEdge], never scaled up. */
internal fun scaledSize(width: Int, height: Int, maxEdge: Int = MAX_PICTURE_EDGE): PixelSize {
    val longest = max(width, height)
    if (longest <= maxEdge) return PixelSize(width, height)
    val scale = maxEdge.toDouble() / longest
    return PixelSize(
        width = (width * scale).roundToInt().coerceAtLeast(1),
        height = (height * scale).roundToInt().coerceAtLeast(1),
    )
}

/**
 * The largest power of two to decode a [width] x [height] picture with that still leaves it at
 * least [maxEdge] long, so decoding does not need the memory of the full picture.
 */
internal fun sampleSizeFor(width: Int, height: Int, maxEdge: Int = MAX_PICTURE_EDGE): Int {
    val longest = max(width, height)
    var sample = 1
    while (longest / (sample * 2) >= maxEdge) sample *= 2
    return sample
}

/** How a picture must be turned to stand upright: rotated clockwise, then mirrored. */
internal data class PictureOrientation(val rotationDegrees: Int, val mirrored: Boolean)

/** The turn that the EXIF orientation tag [exifOrientation] (1 to 8) asks for. */
internal fun pictureOrientationOf(exifOrientation: Int): PictureOrientation =
    when (exifOrientation) {
        2 -> PictureOrientation(0, mirrored = true)
        3 -> PictureOrientation(180, mirrored = false)
        4 -> PictureOrientation(180, mirrored = true)
        5 -> PictureOrientation(90, mirrored = true)
        6 -> PictureOrientation(90, mirrored = false)
        7 -> PictureOrientation(270, mirrored = true)
        8 -> PictureOrientation(270, mirrored = false)
        else -> PictureOrientation(0, mirrored = false)
    }

/** [fileName] with the extension of the format the picture was encoded in. */
internal fun preparedFileName(fileName: String, extension: String): String {
    val base = fileName.substringBeforeLast('.').ifBlank { DEFAULT_PICTURE_NAME }
    return "$base.$extension"
}

/** GIFs stay as they are, re-encoding would lose their animation. */
internal fun isGif(bytes: ByteArray): Boolean =
    bytes.size >= 4 && bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
        bytes[2] == 'F'.code.toByte() && bytes[3] == '8'.code.toByte()

internal const val DEFAULT_PICTURE_NAME = "picture"
