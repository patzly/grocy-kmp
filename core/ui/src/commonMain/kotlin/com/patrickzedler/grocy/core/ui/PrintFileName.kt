package com.patrickzedler.grocy.core.ui

/**
 * The file name a print saved as PDF gets: [title] without characters file systems refuse,
 * ending in ".pdf".
 */
internal fun printFileNameOf(title: String): String {
    val name = title.replace(Regex("""[\\/:*?"<>|\p{Cntrl}]"""), " ")
        .replace(Regex("""\s+"""), " ")
        .trim()
        .ifEmpty { "Grocy" }
    return if (name.endsWith(".pdf", ignoreCase = true)) name else "$name.pdf"
}
