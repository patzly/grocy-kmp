package com.patrickzedler.grocy.feature.shoppinglist.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.data.settings.ShoppingListOptionsRepository
import com.patrickzedler.grocy.core.forms.ProductPictureViewer
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListField
import com.patrickzedler.grocy.core.network.GrocyApiException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

/** The product pictures of the shopping list and the shopping mode. */
internal class ShoppingListPictures(
    private val masterData: MasterDataRepository,
    private val options: ShoppingListOptionsRepository,
) {

    /**
     * A product's list picture, stored for offline use; null when it is not stored and cannot
     * be downloaded, e.g. offline.
     */
    suspend fun thumbnail(fileName: String): ByteArray? =
        orNull { masterData.productThumbnail(fileName) }

    /** The picture for the viewer, offline the smaller list picture. */
    suspend fun picture(fileName: String, maxWidth: Int): ByteArray? =
        orNull { masterData.productPictureOrThumbnail(fileName, maxWidth) }

    /** Downloads what the list needs to show its pictures in a store without network. */
    suspend fun downloadIfShown() {
        val fields = options.options.filterNotNull().first().fields
        if (ShoppingListField.PICTURE in fields) download()
    }

    suspend fun download() {
        orNull { masterData.downloadMissingThumbnails() }
    }

    private suspend fun <T> orNull(load: suspend () -> T): T? = try {
        load()
    } catch (e: CancellationException) {
        throw e
    } catch (_: GrocyApiException) {
        null
    }
}

/** The picture of [row] while its field is shown, null for none. */
internal fun ShoppingListRowStyle.pictureOf(row: ShoppingListRow): String? =
    row.pictureFileName?.takeIf { ShoppingListField.PICTURE in fields }

/**
 * Which row's picture is shown large. Belongs to the screen instead of the row, so the picture
 * stays open when someone else checks the item off and its row moves or goes.
 */
@Stable
internal class ShownPicture(fileName: String? = null, productName: String = "") {
    var fileName by mutableStateOf(fileName)
        private set
    var productName by mutableStateOf(productName)
        private set

    fun show(row: ShoppingListRow) {
        productName = row.title
        fileName = row.pictureFileName
    }

    fun hide() {
        fileName = null
    }

    companion object {
        val Saver: Saver<ShownPicture, List<String>> = Saver(
            save = { shown -> shown.fileName?.let { listOf(it, shown.productName) }.orEmpty() },
            restore = { ShownPicture(it.getOrNull(0), it.getOrNull(1).orEmpty()) },
        )
    }
}

@Composable
internal fun rememberShownPicture(): ShownPicture =
    rememberSaveable(saver = ShownPicture.Saver) { ShownPicture() }

/** The picture of [shown] over the whole window, while there is one. */
@Composable
internal fun ShownPictureViewer(shown: ShownPicture, pictures: ShoppingListPictures) {
    val fileName = shown.fileName ?: return
    ProductPictureViewer(
        fileName = fileName,
        description = shown.productName,
        loadThumbnail = pictures::thumbnail,
        loadPicture = pictures::picture,
        onDismissRequest = shown::hide,
    )
}
