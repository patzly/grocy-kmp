package com.patrickzedler.grocy.core.ui

/** [this] as text of an HTML page: nothing of it is read as markup. */
fun String.escapeHtml(): String = buildString(length) {
    for (char in this@escapeHtml) {
        when (char) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            '"' -> append("&quot;")
            '\'' -> append("&#39;")
            else -> append(char)
        }
    }
}

/**
 * A page to print like Grocy's print views: black on white, Grocy's sans serif, headlines and
 * lists, [body] (escaped by its builder) under [title]. [language] is the app's, so the browser
 * and the printer hyphenate and order right to left texts like the app. [landscape] asks for
 * pages in landscape, e.g. for a week's columns.
 */
fun printPage(title: String, language: String, body: String, landscape: Boolean = false): String {
    val direction = if (language.substringBefore('-') in RightToLeftLanguages) "rtl" else "ltr"
    return """<!DOCTYPE html>
<html lang="${language.escapeHtml()}" dir="$direction">
<head>
<meta charset="utf-8">
<title>${title.escapeHtml()}</title>
<style>$PRINT_STYLE${if (landscape) LANDSCAPE_STYLE else ""}</style>
</head>
<body>
$body
</body>
</html>
"""
}

// Hebrew, the app's only right to left language, under both of its codes
private val RightToLeftLanguages = setOf("he", "iw")

private const val LANDSCAPE_STYLE = "@page { size: landscape; }\n"

private const val PRINT_STYLE = """
@page { margin: 15mm; }
body { font-family: -apple-system, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
  color: #000; background: #fff; font-size: 11pt; line-height: 1.4; margin: 0; }
h1 { font-size: 18pt; margin: 0 0 8pt; }
h2 { font-size: 15pt; margin: 14pt 0 6pt; }
h3 { font-size: 13pt; margin: 12pt 0 4pt; }
h4 { font-size: 11pt; margin: 8pt 0 2pt; }
ul { list-style: none; padding: 0; margin: 0; }
li { padding: 3pt 0; border-bottom: 0.5pt solid #ccc; break-inside: avoid; }
table { border-collapse: collapse; width: 100%; }
th, td { text-align: start; padding: 3pt 6pt 3pt 0; border-bottom: 0.5pt solid #ccc;
  vertical-align: top; }
.center { text-align: center; }
tr.group th { padding-top: 8pt; }
.muted { color: #555; }
.small { font-size: 9pt; }
.end { float: inline-end; font-style: italic; margin-inline-start: 8pt; }
.facts span { margin-inline-end: 16pt; }
.text { white-space: pre-wrap; }
.timestamp { font-size: 9pt; color: #555; }
table.week { table-layout: fixed; }
.entry { margin-bottom: 6pt; break-inside: avoid; }
.done { text-decoration: line-through; color: #555; }
"""
