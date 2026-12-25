/*
 * Shared by the Android and desktop modules through `srcDir` rather than living in
 * chrome-shell: it needs the JVM-only shared-data module, which a multiplatform
 * commonMain source set cannot depend on.
 */
package com.quickgit.markdown

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.quickgit.shared.markdown.Markdown
import com.quickgit.shared.markdown.MdBlock
import com.quickgit.shared.markdown.MdSpan

/** Platform hooks: image loading, code colouring and link handling differ per host. */
class MarkdownHost(
    val image: @Composable (source: String, alt: String, onClick: (() -> Unit)?) -> Unit,
    val highlight: @Composable (code: String, language: String) -> AnnotatedString,
    val openLink: (String) -> Unit
)

/** The "Preview | Code" switch shown above Markdown files. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviewCodeToggle(preview: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = preview, onClick = { onChange(true) }, label = { Text("Preview") })
        FilterChip(selected = !preview, onClick = { onChange(false) }, label = { Text("Code") })
    }
}

@Composable
fun MarkdownView(source: String, host: MarkdownHost, modifier: Modifier = Modifier) {
    val blocks = remember(source) { Markdown.parse(source) }
    SelectionContainer(modifier) {
        // Lazy, so long documents only compose what is on screen.
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(blocks) { Block(it, host) }
        }
    }
}

@Composable
private fun Blocks(blocks: List<MdBlock>, host: MarkdownHost) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        blocks.forEach { Block(it, host) }
    }
}

@Composable
private fun Block(block: MdBlock, host: MarkdownHost) {
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    when (block) {
        is MdBlock.Heading -> Column(Modifier.fillMaxWidth()) {
            val style = when (block.level) {
                1 -> type.headlineMedium
                2 -> type.titleLarge
                3 -> type.titleMedium
                else -> type.titleSmall
            }
            Inline(block.spans, style.copy(fontWeight = FontWeight.SemiBold), host)
            // GitHub underlines the two top heading levels.
            if (block.level <= 2) HorizontalDivider(Modifier.padding(top = 6.dp))
        }
        is MdBlock.Paragraph -> Inline(block.spans, type.bodyMedium, host)
        is MdBlock.Code -> Box(
            Modifier
                .fillMaxWidth()
                .background(colors.surfaceVariant, MaterialTheme.shapes.extraSmall)
                .horizontalScroll(rememberScrollState())
                .padding(12.dp)
        ) {
            Text(
                host.highlight(block.code, block.language),
                style = type.bodySmall,
                fontFamily = FontFamily.Monospace,
                softWrap = false
            )
        }
        is MdBlock.Quote -> {
            val bar = colors.outline
            Box(
                Modifier
                    .fillMaxWidth()
                    .drawBehind { drawRect(bar, Offset.Zero, Size(4.dp.toPx(), size.height)) }
                    .padding(start = 16.dp)
            ) { Blocks(block.blocks, host) }
        }
        is MdBlock.Items -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            block.items.forEachIndexed { index, item ->
                Row {
                    val marker = when {
                        item.checked == true -> "☑"
                        item.checked == false -> "☐"
                        block.ordered -> "${block.start + index}."
                        else -> "•"
                    }
                    Text(marker, Modifier.widthIn(min = 28.dp), style = type.bodyMedium)
                    Blocks(item.blocks, host)
                }
            }
        }
        is MdBlock.Table -> Column(Modifier.horizontalScroll(rememberScrollState())) {
            block.rows.forEachIndexed { r, row ->
                Row(Modifier.height(IntrinsicSize.Min)) {
                    row.forEach { cell ->
                        // Equal fixed columns keep rows aligned; wide tables scroll.
                        Box(
                            Modifier
                                .width(160.dp)
                                .fillMaxHeight()
                                .border(0.5.dp, colors.outlineVariant)
                                .padding(8.dp)
                        ) {
                            val style = if (r == 0) type.bodySmall.copy(fontWeight = FontWeight.Bold)
                            else type.bodySmall
                            Inline(cell, style, host)
                        }
                    }
                }
            }
        }
        MdBlock.Rule -> HorizontalDivider(thickness = 2.dp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Inline(spans: List<MdSpan>, style: TextStyle, host: MarkdownHost) {
    if (spans.none { it.image != null }) {
        Runs(spans, style, host)
        return
    }
    // Images cannot sit inside a text run without knowing their size up front, so
    // lay text and images out side by side and let badge rows wrap.
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val pending = mutableListOf<MdSpan>()
        val groups = mutableListOf<Any>()
        fun flush() {
            // add() keeps the run as one group; += on a List would try to splice it in.
            if (pending.any { it.text.isNotBlank() }) groups.add(pending.toList())
            pending.clear()
        }
        spans.forEach { if (it.image == null) pending += it else { flush(); groups += it } }
        flush()
        groups.forEach { group ->
            if (group is MdSpan) {
                host.image(group.image!!, group.text, group.link?.let { url -> { host.openLink(url) } })
            } else {
                @Suppress("UNCHECKED_CAST")
                Box(Modifier.align(Alignment.CenterVertically)) {
                    Runs(group as List<MdSpan>, style, host)
                }
            }
        }
    }
}

@Composable
private fun Runs(spans: List<MdSpan>, style: TextStyle, host: MarkdownHost) {
    val colors = MaterialTheme.colorScheme
    val text = buildAnnotatedString {
        spans.forEach { s ->
            val start = length
            val decorations = listOfNotNull(
                TextDecoration.LineThrough.takeIf { s.strike },
                TextDecoration.Underline.takeIf { s.link != null }
            )
            pushStyle(
                SpanStyle(
                    color = if (s.link != null) colors.primary else colors.onSurface,
                    fontWeight = if (s.bold) FontWeight.Bold else null,
                    fontStyle = if (s.italic) FontStyle.Italic else null,
                    fontFamily = if (s.code) FontFamily.Monospace else null,
                    background = if (s.code) colors.surfaceVariant else androidx.compose.ui.graphics.Color.Unspecified,
                    textDecoration = TextDecoration.combine(decorations)
                )
            )
            append(s.text)
            pop()
            s.link?.let { addStringAnnotation("url", it, start, length) }
        }
    }
    ClickableText(text, style = style) { offset ->
        text.getStringAnnotations("url", offset, offset).firstOrNull()?.let { host.openLink(it.item) }
    }
}
