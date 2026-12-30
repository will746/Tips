package com.tips.app.service

import com.tips.app.model.OutlineItem
import com.tips.app.model.VaultNode
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/** Pure-Kotlin Markdown helpers for outlines, wikilinks, tags, and link preprocessing. */
object MarkdownParserHelper {
    private val fencePattern = Regex("^\\s{0,3}(`{3,}|~{3,})")
    private val headingPattern = Regex("^(#{1,6})\\s+(.+?)\\s*#*\\s*$")
    private val inlineCodePattern = Regex("`[^`]*`")
    private val urlPattern = Regex("https?://\\S+")
    private val obsidianEmbedPattern = Regex("!\\[\\[([^\\]|]+)(?:\\|([^\\]]+))?]]")
    private val standardImagePattern = Regex("!\\[([^\\]]*)]\\(([^)\\s]+)(?:\\s+\"[^\"]*\")?\\)")
    private val combinedImagePattern = Regex("!\\[\\[([^\\]|]+)(?:\\|([^\\]]+))?]]|!\\[([^\\]]*)]\\(([^)\\s]+)(?:\\s+\"[^\"]*\")?\\)")
    private val standaloneEmbedLinePattern = Regex("^(\\s*(?:>+\\s*)*)!\\[\\[([^\\]|]+)(?:\\|([^\\]]+))?]]\\s*$")
    private val wikilinkPattern = Regex("\\[\\[([^\\]|]+)(?:\\|([^\\]]+))?]]")
    private val tagPattern = Regex("(?:^|[\\s(\\[{,，。；;])#([\\p{L}\\p{N}_\\-/]+)")
    private val pureDigitsPattern = Regex("^\\d+$")

    fun extractOutline(content: String): List<OutlineItem> {
        val items = mutableListOf<OutlineItem>()
        val lines = content.split('\n')
        var activeFence: Char? = null

        lines.forEachIndexed { idx, line ->
            val fence = fencePattern.find(line)
            if (fence != null) {
                val marker = fence.groupValues[1][0]
                activeFence = when {
                    activeFence == null -> marker
                    activeFence == marker -> null
                    else -> activeFence
                }
                return@forEachIndexed
            }
            if (activeFence != null) return@forEachIndexed

            val match = headingPattern.find(line)
            if (match != null) {
                items.add(
                    OutlineItem(
                        level = match.groupValues[1].length,
                        title = match.groupValues[2].trim(),
                        lineNumber = idx + 1,
                    ),
                )
            }
        }
        return items
    }

    fun extractWikilinks(content: String): List<String> {
        val cleaned = obsidianEmbedPattern.replace(stripCodeAndFences(content), " ")
        val seen = linkedSetOf<String>()
        for (match in wikilinkPattern.findAll(cleaned)) {
            val target = match.groupValues[1].trim()
            if (target.isNotEmpty()) {
                seen.add(target)
            }
        }
        return seen.toList()
    }

    /**
     * Extracts local image embeds (`![[target|alias]]` and `![alt](path)`) in document order,
     * skipping fenced/inline code and remote `http(s)://` URLs.
     * Returns `(rawTarget, displayLabel)` pairs deduplicated by rawTarget.
     */
    fun extractLocalImageEmbeds(content: String): List<Pair<String, String>> {
        val cleaned = stripCodeAndFences(content)
        val seen = linkedSetOf<String>()
        val out = mutableListOf<Pair<String, String>>()
        for (match in combinedImagePattern.findAll(cleaned)) {
            val rawTarget: String
            val label: String
            if (match.groups[1] != null) {
                rawTarget = match.groupValues[1].trim()
                val alias = match.groupValues[2].trim()
                label = alias.ifEmpty { rawTarget }
            } else {
                val alt = match.groupValues[3].trim()
                rawTarget = match.groupValues[4].trim()
                label = alt.ifEmpty { rawTarget }
            }
            if (rawTarget.isEmpty()) continue
            if (rawTarget.startsWith("http://", ignoreCase = true) ||
                rawTarget.startsWith("https://", ignoreCase = true)
            ) {
                continue
            }
            if (seen.add(rawTarget)) {
                out.add(rawTarget to label)
            }
        }
        return out
    }

    fun extractTags(content: String): List<String> {
        val lines = content.split('\n')
        var activeFence: Char? = null
        val seen = linkedSetOf<String>()

        for (rawLine in lines) {
            val fence = fencePattern.find(rawLine)
            if (fence != null) {
                val marker = fence.groupValues[1][0]
                activeFence = when {
                    activeFence == null -> marker
                    activeFence == marker -> null
                    else -> activeFence
                }
                continue
            }
            if (activeFence != null) continue
            if (headingPattern.matches(rawLine.trimStart())) continue

            var line = inlineCodePattern.replace(rawLine, " ")
            line = urlPattern.replace(line, " ")

            for (match in tagPattern.findAll(line)) {
                val tag = match.groupValues[1].trim()
                if (tag.isNotEmpty() && !pureDigitsPattern.matches(tag)) {
                    seen.add(tag)
                }
            }
        }
        return seen.toList()
    }

    fun resolveWikilinkTarget(target: String, allFiles: List<VaultNode>): VaultNode? {
        val normalized = normalize(target)
        if (normalized.isEmpty()) return null

        return allFiles.firstOrNull { normalize(it.relativePathWithoutExtension) == normalized }
            ?: allFiles.firstOrNull { normalize(it.relativePath) == normalized }
            ?: allFiles.firstOrNull { normalize(it.nameWithoutExtension) == normalized }
            ?: allFiles.firstOrNull { normalize(it.name) == normalized }
    }

    /**
     * Converts Obsidian `[[Target]]` / `[[Target|Alias]]` outside fenced/inline code
     * into standard Markdown links `[Alias](wikilink://encodedTarget)`.
     */
    fun preprocessWikilinks(content: String): String {
        val lines = content.split('\n')
        var activeFence: Char? = null
        val out = StringBuilder(content.length + 32)
        var prevLineWasContent = false
        var prevLineWasEmbed = false
        var prevEmbedQuotePrefix: String? = null

        lines.forEachIndexed { idx, line ->
            val fence = fencePattern.find(line)
            if (fence != null) {
                val marker = fence.groupValues[1][0]
                activeFence = when {
                    activeFence == null -> marker
                    activeFence == marker -> null
                    else -> activeFence
                }
                out.append(line)
                prevLineWasContent = true
                prevLineWasEmbed = false
                prevEmbedQuotePrefix = null
            } else if (activeFence != null) {
                out.append(line)
                prevLineWasContent = line.isNotBlank()
                prevLineWasEmbed = false
                prevEmbedQuotePrefix = null
            } else {
                val embedLine = standaloneEmbedLinePattern.find(line)
                if (embedLine != null) {
                    val quotePrefix = embedLine.groupValues[1].trimEnd()
                    if (prevLineWasContent) {
                        val sepLine = if (prevLineWasEmbed) {
                            if (prevEmbedQuotePrefix == quotePrefix && quotePrefix.isNotEmpty()) quotePrefix else ""
                        } else {
                            if (quotePrefix.isNotEmpty()) quotePrefix else ""
                        }
                        out.append(sepLine).append('\n')
                    }
                    val target = embedLine.groupValues[2].trim()
                    val alias = embedLine.groupValues[3].trim()
                    val label = alias.ifEmpty { target }
                    val encoded = URLEncoder.encode(target, StandardCharsets.UTF_8.name())
                    out.append(embedLine.groupValues[1]).append("![$label](vaultimg://$encoded)")
                    prevLineWasContent = true
                    prevLineWasEmbed = true
                    prevEmbedQuotePrefix = quotePrefix
                } else {
                    if (prevLineWasEmbed && line.isNotBlank()) {
                        out.append('\n')
                    }
                    out.append(replaceWikilinksOutsideInlineCode(line))
                    prevLineWasContent = line.replace(">", "").isNotBlank()
                    prevLineWasEmbed = false
                    prevEmbedQuotePrefix = null
                }
            }
            if (idx < lines.lastIndex) out.append('\n')
        }
        return out.toString()
    }

    private fun replaceWikilinksOutsideInlineCode(line: String): String {
        val result = StringBuilder(line.length)
        var cursor = 0
        for (codeMatch in inlineCodePattern.findAll(line)) {
            val before = line.substring(cursor, codeMatch.range.first)
            result.append(replaceWikilinks(before))
            result.append(codeMatch.value)
            cursor = codeMatch.range.last + 1
        }
        result.append(replaceWikilinks(line.substring(cursor)))
        return result.toString()
    }

    private fun replaceWikilinks(segment: String): String {
        val withImages = obsidianEmbedPattern.replace(segment) { match ->
            val target = match.groupValues[1].trim()
            val alias = match.groupValues[2].trim()
            if (target.isEmpty()) {
                match.value
            } else {
                val label = alias.ifEmpty { target }
                val encoded = URLEncoder.encode(target, StandardCharsets.UTF_8.name())
                "![$label](vaultimg://$encoded)"
            }
        }
        return wikilinkPattern.replace(withImages) { match ->
            val target = match.groupValues[1].trim()
            val alias = match.groupValues[2].trim()
            if (target.isEmpty()) {
                match.value
            } else {
                val label = alias.ifEmpty { target }
                val encoded = URLEncoder.encode(target, StandardCharsets.UTF_8.name())
                "[$label](wikilink://$encoded)"
            }
        }
    }

    private fun stripCodeAndFences(content: String): String {
        val lines = content.split('\n')
        var activeFence: Char? = null
        val sb = StringBuilder()

        for (line in lines) {
            val fence = fencePattern.find(line)
            if (fence != null) {
                val marker = fence.groupValues[1][0]
                activeFence = when {
                    activeFence == null -> marker
                    activeFence == marker -> null
                    else -> activeFence
                }
                continue
            }
            if (activeFence != null) continue
            sb.appendLine(inlineCodePattern.replace(line, " "))
        }
        return sb.toString()
    }

    private fun normalize(value: String): String =
        value.trim().replace('\\', '/').lowercase()
}
