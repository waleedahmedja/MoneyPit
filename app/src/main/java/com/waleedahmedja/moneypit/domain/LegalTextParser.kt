package com.waleedahmedja.moneypit.domain

sealed interface LegalBlock {
    data class Heading(val text: String, val level: Int) : LegalBlock
    data class Paragraph(val text: String) : LegalBlock
    data class Bullet(val text: String) : LegalBlock
}

/**
 * Reads the bundled legal documents, which are plain text with a tiny set of conventions:
 *   "# Title"        -> heading level 1
 *   "## Section"     -> heading level 2
 *   "- item"         -> bullet
 *   anything else    -> paragraph; consecutive lines are joined, a blank line starts a new paragraph.
 */
object LegalTextParser {
    fun parse(text: String): List<LegalBlock> {
        val blocks = mutableListOf<LegalBlock>()
        val paragraph = StringBuilder()

        fun flush() {
            if (paragraph.isNotEmpty()) {
                blocks += LegalBlock.Paragraph(paragraph.toString())
                paragraph.clear()
            }
        }

        for (rawLine in text.lines()) {
            val line = rawLine.trim()
            when {
                line.isEmpty() -> flush()
                line.startsWith("## ") -> {
                    flush()
                    blocks += LegalBlock.Heading(line.removePrefix("## ").trim(), 2)
                }
                line.startsWith("# ") -> {
                    flush()
                    blocks += LegalBlock.Heading(line.removePrefix("# ").trim(), 1)
                }
                line.startsWith("- ") -> {
                    flush()
                    blocks += LegalBlock.Bullet(line.removePrefix("- ").trim())
                }
                else -> {
                    if (paragraph.isNotEmpty()) paragraph.append(' ')
                    paragraph.append(line)
                }
            }
        }
        flush()
        return blocks
    }
}
