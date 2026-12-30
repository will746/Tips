package com.tips.app

import com.tips.app.model.VaultNode
import com.tips.app.service.MarkdownParserHelper
import com.tips.app.theme.ObsidianLightPalette
import com.tips.app.ui.buildLiveStyledMarkdown
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MarkdownParserHelperTest {
    @Test
    fun extractOutlineSkipsFencedCodeBlocks() {
        val md = """
            # Title
            ## Section One
            ```markdown
            # Ignored
            ### Ignored
            ```
            ~~~bash
            ## Also Ignored
            ~~~
            ### Sub Section ###
        """.trimIndent()

        val outline = MarkdownParserHelper.extractOutline(md)
        assertEquals(3, outline.size)
        assertEquals("Title", outline[0].title)
        assertEquals(1, outline[0].level)
        assertEquals("Section One", outline[1].title)
        assertEquals("Sub Section", outline[2].title)
    }

    @Test
    fun extractWikilinksAndPreprocess() {
        val md = """
            Link [[快速上手]] and [[笔记/Git 同步指南|Git 指南]].
            Inline `[[Ignored]]` must stay untouched.
            ```
            [[InFence]]
            ```
        """.trimIndent()

        assertEquals(listOf("快速上手", "笔记/Git 同步指南"), MarkdownParserHelper.extractWikilinks(md))
        val processed = MarkdownParserHelper.preprocessWikilinks(md)
        assertTrue(processed.contains("[快速上手](wikilink://"))
        assertTrue(processed.contains("[Git 指南](wikilink://"))
        assertTrue(processed.contains("`[[Ignored]]`"))
        assertTrue(processed.contains("[[InFence]]"))
    }

    @Test
    fun extractTagsAndResolveWikilink() {
        val md = """
            # Heading Not Tag
            Tags #Tips #工作流 #dev/kmp https://example.com/#skip `#skip` #123
        """.trimIndent()
        assertEquals(listOf("Tips", "工作流", "dev/kmp"), MarkdownParserHelper.extractTags(md))

        val files = listOf(
            VaultNode("欢迎使用 Tips.md", "/v/欢迎使用 Tips.md", "欢迎使用 Tips.md", false, 0L),
            VaultNode("Git 同步指南.md", "/v/笔记/Git 同步指南.md", "笔记/Git 同步指南.md", false, 0L),
        )
        assertEquals("/v/欢迎使用 Tips.md", MarkdownParserHelper.resolveWikilinkTarget("欢迎使用 tips", files)?.path)
        assertEquals("/v/笔记/Git 同步指南.md", MarkdownParserHelper.resolveWikilinkTarget("Git 同步指南", files)?.path)
        assertNull(MarkdownParserHelper.resolveWikilinkTarget("不存在", files))
    }

    @Test
    fun preprocessesObsidianImageEmbedsSeparatelyFromWikilinks() {
        val md = "关联：[[项目说明]]\n![[architecture-diagram.jpg]]\n`![[Ignored.png]]`"
        assertEquals(listOf("项目说明"), MarkdownParserHelper.extractWikilinks(md))
        val processed = MarkdownParserHelper.preprocessWikilinks(md)
        assertTrue(processed.contains("[项目说明](wikilink://"))
        assertTrue(processed.contains("![architecture-diagram.jpg](vaultimg://"))
        assertTrue(processed.contains("`![[Ignored.png]]`"))
    }

    @Test
    fun liveStyledMarkdownPreservesExactTextLength() {
        val md = """
            # 迭代周期记录
            关联：[[项目说明]] ｜ **重点** *斜体* ~~删除~~ `code`
            > 提示信息
            - [x] 已完成
            ![[architecture-diagram.jpg]]
            | 项目 | 金额 |
            | :--- | ---: |
            | **合计** | 1,280.00 |
            ```kotlin
            val x = "# not heading"
            ```
            #标签
        """.trimIndent()
        val styled = buildLiveStyledMarkdown(md, ObsidianLightPalette, isMobile = false)
        assertEquals(md, styled.text)
        assertTrue(styled.spanStyles.isNotEmpty())
    }

    @Test
    fun extractsLocalImageEmbedsInDocumentOrder() {
        val md = """
            ![[img1.jpg]]
            >![[img2.jpg|说明图]]
            ![本地截图](assets/local.png)
            ![远程图](https://example.com/a.png)
            `![[ignored.png]]`
            ```
            ![[in_fence.png]]
            ```
        """.trimIndent()
        val embeds = MarkdownParserHelper.extractLocalImageEmbeds(md)
        assertEquals(
            listOf(
                "img1.jpg" to "img1.jpg",
                "img2.jpg" to "说明图",
                "assets/local.png" to "本地截图",
            ),
            embeds,
        )
    }
}
