/**
 * Copyright (C) 2026 Dr. David H. Akehurst (http://dr.david.h.akehurst.net)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */


package net.akehurst.omg.diagram.compose

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.akehurst.kotlin.compose.components.tree.TreeView
import net.akehurst.kotlin.compose.components.tree.TreeViewStateHolder
import net.akehurst.kotlin.compose.layout.graph.CompoundGraphLayoutView
import net.akehurst.kotlin.compose.layout.graph.GraphLayoutViewState
import net.akehurst.kotlin.compose.layout.ladder.LadderLayoutView
import net.akehurst.omg.diagram.Block
import net.akehurst.omg.diagram.ChartBlock
import net.akehurst.omg.diagram.Diagram
import net.akehurst.omg.diagram.DiagramBlock
import net.akehurst.omg.diagram.Document
import net.akehurst.omg.diagram.Ladder
import net.akehurst.omg.diagram.ListBlock
import net.akehurst.omg.diagram.PageBreak
import net.akehurst.omg.diagram.Paragraph
import net.akehurst.omg.diagram.Section
import net.akehurst.omg.diagram.TableBlock
import net.akehurst.omg.diagram.TableOfContents
import net.akehurst.omg.diagram.TextRun
import net.akehurst.omg.diagram.Tree

/**
 * Draws the diagram of a [DiagramBlock]: gives the content for a diagram object, or null when this renderer does not
 * know that kind of object. Like a [ShapeRegistry] does for shapes, renderers let a document hold diagrams of any
 * diagram module.
 */
fun interface DocumentDiagramRenderer {
    fun content(diagram: Any): (@Composable () -> Unit)?
}

/** Asks each of [renderers] in turn; the first that knows the diagram draws it. */
class DocumentDiagramRenderers(private vararg val renderers: DocumentDiagramRenderer) : DocumentDiagramRenderer {
    override fun content(diagram: Any): (@Composable () -> Unit)? = renderers.firstNotNullOfOrNull { it.content(diagram) }

    companion object {
        /** Draws a [Diagram] with the layout-graph view, with the shapes of [shapes], in a box [height] high. */
        fun graph(shapes: ShapeRegistry, height: Dp = 400.dp) = DocumentDiagramRenderer { d ->
            (d as? Diagram)?.let { diagram ->
                {
                    val state = remember(diagram) { diagram.toCompoundGraphState(shapes) }
                    Box(Modifier.fillMaxWidth().height(height)) {
                        CompoundGraphLayoutView(state = state, viewState = GraphLayoutViewState(), updateView = { _, _ -> })
                    }
                }
            }
        }

        /** Draws a [Ladder] (e.g. a sequence diagram) with the layout-graph ladder view, in a box [height] high. */
        fun ladder(shapes: LadderShapeRegistry, height: Dp = 400.dp) = DocumentDiagramRenderer { d ->
            (d as? Ladder)?.let { ladder ->
                {
                    val state = remember(ladder) { ladder.toLadderLayoutState(shapes) }
                    Box(Modifier.fillMaxWidth().height(height)) {
                        LadderLayoutView(state = state, viewState = GraphLayoutViewState(), updateView = { _, _ -> })
                    }
                }
            }
        }

        /** Draws a [Tree] with the components TreeView, in a box [height] high. */
        fun tree(shapes: TreeShapeRegistry = PlainTreeShapes, height: Dp = 300.dp) = DocumentDiagramRenderer { d ->
            (d as? Tree)?.let { tree ->
                {
                    val holder = remember(tree) { TreeViewStateHolder().also { it.updateItems(tree.toTreeViewNodes(shapes)) } }
                    Box(Modifier.fillMaxWidth().height(height)) { TreeView(stateHolder = holder) }
                }
            }
        }
    }
}

/** The colours of a [DocumentModelView] / [LazyDocumentModelView] that are not taken from the text style. */
data class DocumentModelColors(
    /** text of a run with a [TextRun.ref] or [TextRun.href] (also underlined) */
    val link: Color,
    /** background of a [net.akehurst.omg.diagram.TextStyle.CODE] run */
    val codeBackground: Color,
    /** text of a [net.akehurst.omg.diagram.TextStyle.CODE] run (a link in code keeps [link]) */
    val codeText: Color,
    /** border of the box shown for a chart or diagram that has no renderer */
    val placeholderBorder: Color,
)

/** Defaults of [DocumentModelView] and [LazyDocumentModelView]. */
object DocumentModelDefaults {
    /**
     * Colours from the current `MaterialTheme`, so a document can be read in light and dark themes: links are
     * `primary`, code runs `onSurfaceVariant` on `surfaceVariant`, the box of a missing chart or diagram renderer
     * `outlineVariant`. Tables in the document take their colours from [TableModelDefaults.colors].
     */
    @Composable
    fun colors(
        link: Color = MaterialTheme.colorScheme.primary,
        codeBackground: Color = MaterialTheme.colorScheme.surfaceVariant,
        codeText: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        placeholderBorder: Color = MaterialTheme.colorScheme.outlineVariant,
    ) = DocumentModelColors(link, codeBackground, codeText, placeholderBorder)
}

/**
 * Shows a [Document]: the title, subtitle and properties, then the blocks: numbered section headings (numbers from
 * [Document.sectionNumbers]), paragraphs of styled text runs, bulleted and numbered lists, tables (with
 * [TableModelView]), charts (drawn by [chart], which the caller gives, so this module needs no chart library),
 * diagrams (drawn by [diagrams]) and a table of contents.
 *
 * Everything is drawn by Compose, with no platform views, so the same content can be drawn off screen
 * (e.g. into an image, an SVG or a PDF canvas). The view does not scroll: put it in a scrolling container on screen.
 * [onElementClick] is called with the id of the model element of a clicked text run ([TextRun.ref]) or table row
 * ([net.akehurst.omg.diagram.TableRow.id]). A run's [TextRun.href] is opened as a link.
 * [pageBreak] is drawn for a [PageBreak] (by default nothing); a printer can use it to start a new page.
 * The link and code colours ([colors]) default to the current `MaterialTheme` (see [DocumentModelDefaults.colors]);
 * other text takes the current content colour, so put the view in a `Surface` (or give a `LocalContentColor`).
 *
 * This view composes the whole document at once, which suits drawing it in one go (e.g. to an image or a PDF).
 * To show a long document on screen, use [LazyDocumentModelView].
 */
@Composable
fun DocumentModelView(
    document: Document,
    modifier: Modifier = Modifier,
    diagrams: DocumentDiagramRenderer = DocumentDiagramRenderer { null },
    chart: (@Composable (ChartBlock) -> Unit)? = null,
    onElementClick: (id: String) -> Unit = {},
    pageBreak: @Composable () -> Unit = {},
    colors: DocumentModelColors = DocumentModelDefaults.colors(),
) {
    val numbers = remember(document) { document.sectionNumbers() }
    val ctx = DocumentViewContext(document, numbers, diagrams, chart, onElementClick, pageBreak, colors)
    Column(modifier = modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (document.hasHeader) DocumentHeader(document)
        document.shownBlock.forEach { BlockView(ctx, it, 1) }
    }
}

internal class DocumentViewContext(
    val document: Document,
    val numbers: Map<Section, String>,
    val diagrams: DocumentDiagramRenderer,
    val chart: (@Composable (ChartBlock) -> Unit)?,
    val onElementClick: (String) -> Unit,
    val pageBreak: @Composable () -> Unit,
    val colors: DocumentModelColors,
    /** when not null, the entries of a table of contents are clickable and call this with their section */
    val onSectionClick: ((Section) -> Unit)? = null,
)

@Composable
private fun headingStyle(depth: Int): TextStyle = when (depth) {
    1 -> MaterialTheme.typography.headlineSmall
    2 -> MaterialTheme.typography.titleLarge
    3 -> MaterialTheme.typography.titleMedium
    else -> MaterialTheme.typography.titleSmall
}

/** Whether the document has a title, subtitle or properties to show above its blocks. */
internal val Document.hasHeader: Boolean get() = title.isNotBlank() || null != subtitle || property.isNotEmpty()

/** The title, subtitle and properties of the document. */
@Composable
internal fun DocumentHeader(document: Document) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (document.title.isNotBlank()) Text(document.title, style = MaterialTheme.typography.headlineMedium)
        document.subtitle?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
        if (document.property.isNotEmpty()) {
            Column {
                document.property.forEach { (k, v) ->
                    Text("$k: $v", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

/** The (numbered) heading of [section], without its blocks. */
@Composable
internal fun SectionHeading(ctx: DocumentViewContext, section: Section, depth: Int) {
    val heading = ctx.numbers[section]?.let { "$it  ${section.title}" } ?: section.title
    Text(heading, style = headingStyle(depth), modifier = Modifier.padding(top = 8.dp))
}

@Composable
internal fun BlockView(ctx: DocumentViewContext, block: Block, depth: Int) {
    when (block) {
        is Section -> {
            SectionHeading(ctx, block, depth)
            block.shownBlock.forEach { BlockView(ctx, it, depth + 1) }
        }

        is Paragraph -> RunsText(ctx, block.run)
        is ListBlock -> ListView(ctx, block, depth)
        is TableBlock -> Column {
            TableModelView(table = block.table, onRowClick = { r -> if (r.id.isNotEmpty()) ctx.onElementClick(r.id) })
            block.caption?.let { Caption(it) }
        }

        is ChartBlock -> Column {
            val c = ctx.chart
            when (c) {
                null -> Box(Modifier.border(1.dp, ctx.colors.placeholderBorder).padding(8.dp)) {
                    Text("${block.kind} chart of '${block.table.name}' (no chart renderer)", style = MaterialTheme.typography.bodySmall)
                }

                else -> c(block)
            }
            block.caption?.let { Caption(it) }
        }

        is DiagramBlock -> Column {
            val content = block.diagram?.let { ctx.diagrams.content(it) }
            when (content) {
                null -> Box(Modifier.border(1.dp, ctx.colors.placeholderBorder).padding(8.dp)) {
                    Text("No renderer for diagram ${block.diagram?.let { it::class.simpleName }}", style = MaterialTheme.typography.bodySmall)
                }

                else -> content()
            }
            block.caption?.let { Caption(it) }
        }

        is TableOfContents -> TocView(ctx)
        is PageBreak -> ctx.pageBreak()
        else -> Text("[${block::class.simpleName}]")
    }
}

@Composable
private fun Caption(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic), modifier = Modifier.padding(top = 4.dp))
}

/**
 * The text of [runs], styled, with clickable [TextRun.ref] and [TextRun.href] runs drawn in [colors]' link colour and
 * CODE runs in its code colours (e.g. `DocumentModelDefaults.colors()` inside a composable).
 */
fun runsAnnotatedString(runs: List<TextRun>, onRefClick: (String) -> Unit, colors: DocumentModelColors): AnnotatedString = buildAnnotatedString {
    runs.forEach { r ->
        val style = SpanStyle(
            fontWeight = if (net.akehurst.omg.diagram.TextStyle.BOLD in r.style) FontWeight.Bold else null,
            fontStyle = if (net.akehurst.omg.diagram.TextStyle.ITALIC in r.style) FontStyle.Italic else null,
            fontFamily = if (net.akehurst.omg.diagram.TextStyle.CODE in r.style) FontFamily.Monospace else null,
            color = if (net.akehurst.omg.diagram.TextStyle.CODE in r.style) colors.codeText else Color.Unspecified,
            background = if (net.akehurst.omg.diagram.TextStyle.CODE in r.style) colors.codeBackground else Color.Unspecified,
        )
        val ref = r.ref
        val href = r.href
        val linkStyles = TextLinkStyles(style = SpanStyle(color = colors.link, textDecoration = TextDecoration.Underline))
        when {
            null != href -> withLink(LinkAnnotation.Url(href, linkStyles)) { withStyle(style) { append(r.text) } }
            null != ref -> withLink(LinkAnnotation.Clickable(ref, linkStyles) { onRefClick(ref) }) { withStyle(style) { append(r.text) } }
            else -> withStyle(style) { append(r.text) }
        }
    }
}

@Composable
private fun RunsText(ctx: DocumentViewContext, runs: List<TextRun>) {
    val text = remember(runs, ctx.colors) { runsAnnotatedString(runs, ctx.onElementClick, ctx.colors) }
    Text(text, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun ListView(ctx: DocumentViewContext, list: ListBlock, depth: Int) {
    Column(Modifier.padding(start = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        list.item.forEachIndexed { i, item ->
            Row {
                Text(if (list.ordered) "${i + 1}." else "•", modifier = Modifier.width(24.dp), style = MaterialTheme.typography.bodyMedium)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    item.block.forEach { BlockView(ctx, it, depth) }
                }
            }
        }
    }
}

@Composable
private fun TocView(ctx: DocumentViewContext) {
    val outline = remember(ctx.document) { ctx.document.sectionOutline() }
    Column(Modifier.padding(vertical = 8.dp)) {
        Text("Contents", style = MaterialTheme.typography.titleMedium)
        outline.forEach { (s, d) ->
            val n = ctx.numbers[s]
            val click = ctx.onSectionClick
            Text(
                (n?.let { "$it  " } ?: "") + s.title,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = (16 * (d - 1)).dp).let { m -> click?.let { f -> m.clickable { f(s) } } ?: m }
            )
        }
    }
}
