package com.quickgit.shared.markdown

import org.commonmark.ext.autolink.AutolinkExtension
import org.commonmark.ext.gfm.strikethrough.Strikethrough
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension
import org.commonmark.ext.gfm.tables.TableBlock
import org.commonmark.ext.gfm.tables.TableCell
import org.commonmark.ext.gfm.tables.TableRow
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.ext.task.list.items.TaskListItemMarker
import org.commonmark.ext.task.list.items.TaskListItemsExtension
import org.commonmark.node.*
import org.commonmark.parser.Parser

/** One run of identically styled text, or an image when [image] is set (then [text] is its alt). */
data class MdSpan(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val code: Boolean = false,
    val strike: Boolean = false,
    val link: String? = null,
    val image: String? = null
)

data class MdItem(val checked: Boolean?, val blocks: List<MdBlock>)

sealed interface MdBlock {
    data class Heading(val level: Int, val spans: List<MdSpan>) : MdBlock
    data class Paragraph(val spans: List<MdSpan>) : MdBlock
    data class Code(val code: String, val language: String) : MdBlock
    data class Quote(val blocks: List<MdBlock>) : MdBlock
    data class Items(val ordered: Boolean, val start: Int, val items: List<MdItem>) : MdBlock
    /** The first row is the header. */
    data class Table(val rows: List<List<List<MdSpan>>>) : MdBlock
    data object Rule : MdBlock
}

fun isMarkdownFile(path: String): Boolean =
    path.substringAfterLast('.', "").lowercase() in setOf("md", "markdown", "mdown", "mkd")

/** GitHub-flavoured Markdown to a UI-independent block list. */
object Markdown {
    private val extensions = listOf(
        TablesExtension.create(), StrikethroughExtension.create(),
        TaskListItemsExtension.create(), AutolinkExtension.create()
    )
    private val parser: Parser = Parser.builder().extensions(extensions).build()
    private val frontMatter = Regex("""\A---\r?\n(.*?)\r?\n---\r?(\n|\z)""", RegexOption.DOT_MATCHES_ALL)

    fun parse(source: String): List<MdBlock> {
        val text = source.removePrefix("\uFEFF")
        // CommonMark would read YAML front matter as a rule plus a heading.
        val meta = frontMatter.find(text)
        val body = if (meta != null) text.substring(meta.range.last + 1) else text
        val head = meta?.let { listOf(MdBlock.Code(it.groupValues[1], "yaml")) }.orEmpty()
        return head + blocks(parser.parse(body))
    }

    private fun Node.children(): List<Node> = generateSequence(firstChild) { it.next }.toList()

    private fun blocks(parent: Node): List<MdBlock> = parent.children().flatMap { block(it) }

    private fun block(node: Node): List<MdBlock> = when (node) {
        is Heading -> listOf(MdBlock.Heading(node.level, inline(node)))
        is Paragraph -> listOf(MdBlock.Paragraph(inline(node)))
        is FencedCodeBlock -> listOf(
            MdBlock.Code(node.literal.trimEnd('\n'), node.info.orEmpty().trim().substringBefore(' '))
        )
        is IndentedCodeBlock -> listOf(MdBlock.Code(node.literal.trimEnd('\n'), ""))
        is BlockQuote -> listOf(MdBlock.Quote(alert(blocks(node))))
        is BulletList -> listOf(MdBlock.Items(false, 1, items(node)))
        is OrderedList -> {
            @Suppress("DEPRECATION")
            val start = node.startNumber
            listOf(MdBlock.Items(true, start, items(node)))
        }
        is ThematicBreak -> listOf(MdBlock.Rule)
        is TableBlock -> listOf(MdBlock.Table(rows(node)))
        is HtmlBlock -> Html().apply { feed(node.literal) }.finish()
        else -> blocks(node)
    }

    /** Turns GitHub's "> [!NOTE]" marker into a bold label. */
    private fun alert(inner: List<MdBlock>): List<MdBlock> {
        val first = inner.firstOrNull() as? MdBlock.Paragraph ?: return inner
        val joined = first.spans.joinToString("") { it.text }
        val m = Regex("""^\[!(NOTE|TIP|IMPORTANT|WARNING|CAUTION)]\s*""").find(joined) ?: return inner
        var drop = m.value.length
        val rest = first.spans.mapNotNull { s ->
            val n = minOf(drop, s.text.length)
            drop -= n
            s.copy(text = s.text.substring(n)).takeIf { it.text.isNotEmpty() || it.image != null }
        }
        val label = m.groupValues[1].lowercase().replaceFirstChar { it.uppercase() }
        return listOf(MdBlock.Paragraph(listOf(MdSpan(label, bold = true)))) +
            (if (rest.isEmpty()) emptyList() else listOf(MdBlock.Paragraph(rest))) +
            inner.drop(1)
    }

    private fun items(list: Node): List<MdItem> = list.children().map { item ->
        // Depending on the extension version the marker is a child of the item or of
        // its first paragraph, so look in both places.
        val marker = (item.children() + item.firstChild?.children().orEmpty())
            .filterIsInstance<TaskListItemMarker>().firstOrNull()
        MdItem(marker?.isChecked, blocks(item))
    }

    private fun rows(table: Node): List<List<List<MdSpan>>> =
        table.children().flatMap { section -> section.children() }
            .filterIsInstance<TableRow>()
            .map { row -> row.children().filterIsInstance<TableCell>().map { inline(it) } }

    private fun inline(parent: Node): List<MdSpan> {
        val html = Html()
        walk(parent, MdSpan(""), html)
        return html.spans.toList()
    }

    /** [style] carries the formatting inherited from enclosing Markdown nodes. */
    private fun walk(parent: Node, style: MdSpan, out: Html) {
        parent.children().forEach { n ->
            when (n) {
                is Text -> out.text(n.literal, style)
                is Code -> out.text(n.literal, style.copy(code = true))
                is Emphasis -> walk(n, style.copy(italic = true), out)
                is StrongEmphasis -> walk(n, style.copy(bold = true), out)
                is Strikethrough -> walk(n, style.copy(strike = true), out)
                is Link -> walk(n, style.copy(link = n.destination), out)
                is Image -> out.image(
                    n.destination,
                    n.children().filterIsInstance<Text>().joinToString("") { it.literal },
                    style
                )
                is SoftLineBreak -> out.text(" ", style)
                is HardLineBreak -> out.text("\n", style)
                is HtmlInline -> out.feed(n.literal, style)
                else -> walk(n, style, out)
            }
        }
    }

    /**
     * Handles the small HTML subset READMEs commonly use (centred logos, badge rows,
     * headings, <br>, <details>). Layout attributes such as align are ignored and
     * unknown tags are dropped while their text is kept. Nothing is ever executed.
     */
    private class Html {
        val spans = mutableListOf<MdSpan>()
        private val done = mutableListOf<MdBlock>()
        private val open = mutableListOf<Pair<String, String?>>() // tag name to href
        private var heading = 0
        private var pre = false

        private val token = Regex("""<!--.*?-->|</?[a-zA-Z][^>]*>|[^<]+|<""", RegexOption.DOT_MATCHES_ALL)
        private fun attr(tag: String, name: String): String? =
            Regex("""\s$name\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s"'>]+))""", RegexOption.IGNORE_CASE)
                .find(tag)?.let { m -> m.groupValues.drop(1).firstOrNull { it.isNotEmpty() } }
                ?.let(::unescape)

        private fun unescape(s: String) = s.replace("&lt;", "<").replace("&gt;", ">")
            .replace("&quot;", "\"").replace("&#39;", "'").replace("&nbsp;", " ").replace("&amp;", "&")

        private fun styled(base: MdSpan) = base.copy(
            bold = base.bold || open.any { it.first == "b" || it.first == "strong" || it.first == "summary" },
            italic = base.italic || open.any { it.first == "i" || it.first == "em" },
            code = base.code || open.any { it.first == "code" || it.first == "kbd" },
            link = open.lastOrNull { it.second != null }?.second ?: base.link
        )

        fun text(value: String, style: MdSpan = MdSpan("")) {
            if (value.isNotEmpty()) spans += styled(style).copy(text = value)
        }

        fun image(src: String, alt: String, style: MdSpan = MdSpan("")) {
            spans += styled(style).copy(text = alt, image = src)
        }

        private fun flush() {
            if (spans.any { it.image != null || it.text.isNotBlank() }) {
                val copy = spans.toList()
                done += when {
                    pre -> MdBlock.Code(copy.joinToString("") { it.text }.trim('\n'), "")
                    heading > 0 -> MdBlock.Heading(heading, copy)
                    else -> MdBlock.Paragraph(copy)
                }
            }
            spans.clear()
        }

        fun feed(source: String, style: MdSpan = MdSpan("")) {
            token.findAll(source).forEach { m ->
                val t = m.value
                when {
                    t.startsWith("<!--") -> Unit
                    t.length > 1 && t[0] == '<' -> tag(t)
                    pre -> text(unescape(t), style)
                    else -> {
                        val collapsed = unescape(t.replace(Regex("\\s+"), " "))
                        // Indentation between tags is not content.
                        if (collapsed.isNotBlank() || spans.isNotEmpty()) text(collapsed, style)
                    }
                }
            }
        }

        private fun tag(t: String) {
            val closing = t.startsWith("</")
            val name = t.trimStart('<', '/').takeWhile { it.isLetterOrDigit() }.lowercase()
            val level = if (name.length == 2 && name[0] == 'h' && name[1] in '1'..'6') name[1] - '0' else 0
            when {
                name == "img" -> attr(t, "src")?.let { image(it, attr(t, "alt").orEmpty()) }
                name == "br" -> text("\n")
                name == "hr" -> { flush(); done += MdBlock.Rule }
                level > 0 -> { flush(); heading = if (closing) 0 else level }
                name == "pre" -> { flush(); pre = !closing }
                name in setOf("p", "div", "tr", "li", "ul", "ol", "table", "details", "blockquote") -> flush()
                name == "td" || name == "th" -> text(" ")
                closing -> {
                    val i = open.indexOfLast { it.first == name }
                    if (i >= 0) open.removeAt(i)
                    if (name == "summary") flush()
                }
                !t.endsWith("/>") && name != "source" -> open += name to attr(t, "href")
            }
        }

        fun finish(): List<MdBlock> { flush(); return done }
    }
}
