package com.patrickzedler.grocy.core.forms

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.ic_rounded_image
import com.patrickzedler.grocy.core.resources.picture_show
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * A product's picture as square with small corners, the size of a list item's image. Shows the
 * picture icon while loading and when the picture is neither stored nor downloadable. A picture
 * shown before comes from memory ([rememberPicture]), in the first frame.
 */
@Composable
fun ProductThumbnail(
    fileName: String,
    load: suspend (fileName: String) -> ByteArray?,
    modifier: Modifier = Modifier,
) {
    ProductThumbnail(
        image = rememberPicture(key = fileName, cacheKey = fileName) { load(fileName) },
        modifier = modifier,
    )
}

/** [ProductThumbnail] of the image [load] reads, read again when [key] changes. */
@Composable
fun ProductThumbnail(
    key: Any,
    load: suspend () -> ByteArray?,
    modifier: Modifier = Modifier,
) {
    ProductThumbnail(image = rememberPicture(key = key, cacheKey = null, load = load), modifier)
}

/**
 * [ProductThumbnail] as a button that shows the picture large ([ProductPictureViewer]), for
 * items whose own tap does something else; nothing to show without a loaded picture.
 */
@Composable
fun ProductThumbnailButton(
    fileName: String,
    load: suspend (fileName: String) -> ByteArray?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val description = stringResource(Res.string.picture_show)
    val image = rememberPicture(key = fileName, cacheKey = fileName) { load(fileName) }
    ProductThumbnail(
        image = image,
        modifier = modifier,
        contentModifier = Modifier
            .clickCursor(enabled = image != null)
            .clickable(enabled = image != null, role = Role.Button) {
                haptic.confirm()
                onClick()
            }
            .semantics { contentDescription = description },
    )
}

/**
 * The product picture [fileName] over the whole window ([PictureViewerDialog]), the list
 * picture until [loadPicture] has a sharper one. [description] is the product's name.
 */
@Composable
fun ProductPictureViewer(
    fileName: String,
    description: String,
    loadThumbnail: suspend (fileName: String) -> ByteArray?,
    loadPicture: suspend (fileName: String, maxWidth: Int) -> ByteArray?,
    onDismissRequest: () -> Unit,
) {
    PictureViewerDialog(
        description = description,
        preview = rememberPicture(key = fileName, cacheKey = fileName) { loadThumbnail(fileName) },
        storedWidth = MasterDataRepository.THUMBNAIL_WIDTH,
        load = { maxWidth -> loadPicture(fileName, maxWidth) },
        onDismissRequest = onDismissRequest,
    )
}

@Composable
private fun ProductThumbnail(
    image: ImageBitmap?,
    modifier: Modifier,
    contentModifier: Modifier = Modifier,
) {

    Box(
        modifier = modifier
            .size(ThumbnailSize)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .then(contentModifier),
        contentAlignment = Alignment.Center,
    ) {
        val bitmap = image
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                // The item describes that it has a picture
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(ThumbnailSize),
            )
        } else {
            Icon(
                painter = painterResource(Res.drawable.ic_rounded_image),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// Material's size for the image of a list item
private val ThumbnailSize = 56.dp
