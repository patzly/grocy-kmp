package com.patrickzedler.grocy.core.data.settings

/**
 * Files another app opened with this one (e.g. a settings backup tapped in a file manager), held
 * until the page of the window it opened takes it. The page's route carries only the number, so
 * the file's content never lands in the browser history or saved state.
 */
class OpenedFiles {
    private val files = mutableMapOf<Long, ByteArray>()
    private var next = 1L

    /** Keeps [bytes] and returns the number the page takes it with. */
    fun put(bytes: ByteArray): Long {
        val id = next++
        files[id] = bytes
        return id
    }

    /** The file [id] once, null when it was taken or the process started anew. */
    fun take(id: Long): ByteArray? = files.remove(id)
}
