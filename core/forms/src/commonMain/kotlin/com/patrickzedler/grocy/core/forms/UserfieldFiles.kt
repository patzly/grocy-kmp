package com.patrickzedler.grocy.core.forms

import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.data.masterdata.cleanFileName
import kotlin.io.encoding.Base64
import kotlin.random.Random

/** The file of a file or picture userfield: [storedName] in Grocy's files, [name] as shown. */
data class UserfieldFile(val storedName: String, val name: String)

/** What happens to the file of a file or picture userfield when the form is saved. */
sealed interface UserfieldFileChange {
    data object Delete : UserfieldFileChange

    /** A chosen file, uploaded as [file] before the value that refers to it is saved. */
    class Replace(val file: UserfieldFile, val bytes: ByteArray) : UserfieldFileChange
}

/**
 * The file a userfield's value refers to like Grocy stores it, the stored and the shown name
 * each in Base64 joined by "_"; null for none or another value.
 */
fun decodeUserfieldFile(value: String?): UserfieldFile? {
    val parts = value?.split('_')?.takeIf { it.size == 2 } ?: return null
    return try {
        UserfieldFile(
            storedName = Base64.decode(parts[0]).decodeToString(),
            name = Base64.decode(parts[1]).decodeToString(),
        ).takeIf { it.storedName.isNotEmpty() }
    } catch (_: IllegalArgumentException) {
        null
    }
}

/** The value of a userfield that refers to [file], as Grocy's web frontend writes it. */
fun encodeUserfieldFile(file: UserfieldFile): String =
    Base64.encode(file.storedName.encodeToByteArray()) + "_" +
        Base64.encode(file.name.encodeToByteArray())

/**
 * The file a chosen [fileName] becomes, like in Grocy's web frontend: stored under a random new
 * name with its extension (Grocy's files need one), shown with its cleaned name.
 */
fun newUserfieldFile(fileName: String, random: Random = Random.Default): UserfieldFile {
    val prefix = (1..STORED_NAME_LENGTH)
        .map { STORED_NAME_CHARS[random.nextInt(STORED_NAME_CHARS.length)] }
        .joinToString("")
    val extension = cleanFileName(fileName.substringAfterLast('.'))
    return UserfieldFile(storedName = "$prefix.$extension", name = cleanFileName(fileName))
}

/**
 * Saves these inputs with [save] like Grocy's web frontend: the chosen files are uploaded first,
 * so no value refers to a missing file; after the save the files replaced or deleted go.
 */
suspend fun <T> List<UserfieldInput>.savingFiles(
    repository: MasterDataRepository,
    save: suspend () -> T,
): T {
    forEach { input ->
        val change = input.fileChange as? UserfieldFileChange.Replace ?: return@forEach
        repository.uploadUserfile(change.file.storedName, change.bytes)
    }
    val result = save()
    forEach { input ->
        if (input.fileChange == null) return@forEach
        decodeUserfieldFile(input.savedValue)?.let { repository.deleteUserfile(it.storedName) }
        input.fileSaved()
    }
    return result
}

private const val STORED_NAME_LENGTH = 16
private const val STORED_NAME_CHARS = "abcdefghijklmnopqrstuvwxyz0123456789"
