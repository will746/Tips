package com.tips.app.service

import com.tips.app.model.IndexedNote
import com.tips.app.model.NoteSearchResult
import com.tips.app.model.SearchMatch
import com.tips.app.model.VaultNode
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** Fast pre-normalized in-memory full-text, multi-token, fuzzy title, tag, and backlink index. */
class SearchService {
    private data class IndexedSearchDoc(
        val note: IndexedNote,
        val titleLower: String,
        val pathLower: String,
        val contentLower: String,
        val lines: List<String>,
        val linesLower: List<String>,
        val tagsLower: Set<String>,
        val wikilinksLower: List<String>,
    )

    @Volatile
    private var index = ConcurrentHashMap<String, IndexedSearchDoc>()

    val indexedCount: Int get() = index.size

    fun clear() {
        index = ConcurrentHashMap()
    }

    fun getCachedContent(filePath: String): String? = index[filePath]?.note?.content

    fun buildIndex(vaultRoot: String, files: List<VaultNode>) {
        val next = ConcurrentHashMap<String, IndexedSearchDoc>(files.size.coerceAtLeast(8))
        for (node in files) {
            try {
                val content = File(node.path).readText(Charsets.UTF_8)
                next[node.path] = createDoc(vaultRoot, node.path, content)
            } catch (_: Exception) {
                // Skip unreadable files.
            }
        }
        index = next
    }

    fun upsertNote(vaultRoot: String, filePath: String, content: String) {
        index[filePath] = createDoc(vaultRoot, filePath, content)
    }

    fun removeNote(filePath: String) {
        index.remove(filePath)
    }

    private fun createDoc(vaultRoot: String, filePath: String, content: String): IndexedSearchDoc {
        val file = File(filePath)
        val root = File(vaultRoot)
        val rel = try {
            file.relativeTo(root).path.replace('\\', '/')
        } catch (_: Exception) {
            file.name
        }
        val title = file.nameWithoutExtension
        val tags = MarkdownParserHelper.extractTags(content)
        val wikilinks = MarkdownParserHelper.extractWikilinks(content)
        val note = IndexedNote(
            path = filePath,
            relativePath = rel,
            title = title,
            content = content,
            tags = tags,
            wikilinks = wikilinks,
        )
        val lines = content.split('\n')
        return IndexedSearchDoc(
            note = note,
            titleLower = title.lowercase(),
            pathLower = rel.lowercase(),
            contentLower = content.lowercase(),
            lines = lines,
            linesLower = lines.map { it.lowercase() },
            tagsLower = tags.map { it.lowercase() }.toSet(),
            wikilinksLower = wikilinks.map { it.trim().replace('\\', '/').lowercase() },
        )
    }

    private fun isSubsequence(needle: String, haystack: String): Boolean {
        if (needle.isEmpty()) return true
        if (needle.length > haystack.length) return false
        var ni = 0
        for (hi in haystack.indices) {
            if (haystack[hi] == needle[ni]) {
                ni++
                if (ni == needle.length) return true
            }
        }
        return false
    }

    private data class RankedResult(
        val rank: Int,
        val result: NoteSearchResult,
        val titleLower: String,
    )

    fun search(
        query: String,
        tagFilter: String? = null,
        maxMatchesPerNote: Int = 5,
    ): List<NoteSearchResult> {
        val trimmed = query.trim().lowercase()
        val normalizedTag = tagFilter?.trim()?.lowercase()
        val tokens = if (trimmed.isEmpty()) emptyList() else trimmed.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val ranked = mutableListOf<RankedResult>()

        for (doc in index.values) {
            if (!normalizedTag.isNullOrEmpty() && normalizedTag !in doc.tagsLower) {
                continue
            }

            if (tokens.isEmpty()) {
                ranked.add(
                    RankedResult(
                        rank = 0,
                        result = NoteSearchResult(
                            notePath = doc.note.path,
                            relativePath = doc.note.relativePath,
                            title = doc.note.title,
                            filenameMatched = false,
                            matches = emptyList(),
                            tags = doc.note.tags,
                        ),
                        titleLower = doc.titleLower,
                    ),
                )
                continue
            }

            // Fast pre-check: every token must match path, content, or fuzzy title subsequence
            var allTokensMatch = true
            var allTokensInPathOrTitle = true
            var allTokensSubstringInPathOrTitle = true
            var anyTokenInContent = false
            for (token in tokens) {
                val inPathOrTitleSub = doc.titleLower.contains(token) || doc.pathLower.contains(token)
                val inTitleFuzzy = !inPathOrTitleSub && isSubsequence(token, doc.titleLower)
                val inContent = doc.contentLower.contains(token)
                if (inContent) anyTokenInContent = true
                if (!inPathOrTitleSub && !inTitleFuzzy && !inContent) {
                    allTokensMatch = false
                    break
                }
                if (!inPathOrTitleSub) allTokensSubstringInPathOrTitle = false
                if (!inPathOrTitleSub && !inTitleFuzzy) allTokensInPathOrTitle = false
            }
            if (!allTokensMatch) continue

            val filenameMatched = allTokensInPathOrTitle

            val matches = if (anyTokenInContent && maxMatchesPerNote > 0) {
                val found = mutableListOf<SearchMatch>()
                for (i in doc.linesLower.indices) {
                    val lowerLine = doc.linesLower[i]
                    if (tokens.any { lowerLine.contains(it) }) {
                        found.add(SearchMatch(lineNumber = i + 1, lineText = doc.lines[i].trim()))
                        if (found.size >= maxMatchesPerNote) break
                    }
                }
                found
            } else {
                emptyList()
            }

            val rank = when {
                doc.titleLower == trimmed -> 5
                doc.titleLower.startsWith(trimmed) -> 4
                allTokensSubstringInPathOrTitle -> 3
                filenameMatched -> 2
                else -> 1
            }

            ranked.add(
                RankedResult(
                    rank = rank,
                    result = NoteSearchResult(
                        notePath = doc.note.path,
                        relativePath = doc.note.relativePath,
                        title = doc.note.title,
                        filenameMatched = filenameMatched,
                        matches = matches,
                        tags = doc.note.tags,
                    ),
                    titleLower = doc.titleLower,
                ),
            )
        }

        ranked.sortWith(
            compareByDescending<RankedResult> { it.rank }
                .thenByDescending { it.result.matches.size }
                .thenBy { it.titleLower },
        )
        return ranked.map { it.result }
    }

    fun allTags(): List<Pair<String, Int>> {
        val counts = linkedMapOf<String, Int>()
        for (doc in index.values) {
            for (tag in doc.note.tags) {
                counts[tag] = (counts[tag] ?: 0) + 1
            }
        }
        return counts.entries
            .sortedWith(
                compareByDescending<Map.Entry<String, Int>> { it.value }
                    .thenBy { it.key.lowercase() },
            )
            .map { it.key to it.value }
    }

    fun findBacklinks(targetNote: VaultNode): List<IndexedNote> {
        val targetName = targetNote.nameWithoutExtension.lowercase()
        val targetFull = targetNote.name.lowercase()
        val targetRelNoExt = targetNote.relativePathWithoutExtension.lowercase()
        val targetRel = targetNote.relativePath.lowercase()

        return index.values
            .filter { doc ->
                doc.note.path != targetNote.path && doc.wikilinksLower.any { norm ->
                    norm == targetRelNoExt || norm == targetRel ||
                        norm == targetName || norm == targetFull
                }
            }
            .map { it.note }
            .sortedBy { it.title.lowercase() }
    }
}
