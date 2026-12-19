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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import net.akehurst.kotlin.compose.layout.graph.portKeepOut
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.akehurst.omg.diagram.FrameCorner
import net.akehurst.omg.diagram.Framed

/** Colours and sizes of a [DiagramFrame]. */
data class DiagramFrameStyle(
    val lineColor: Color = Color.Unspecified,
    val lineWidth: Dp = 1.dp,
    /** Space between the frame and the content. */
    val contentPadding: PaddingValues = PaddingValues(8.dp),
    /** The size of the tab's cut-off corner. */
    val cornerCut: Dp = 8.dp,
)

/**
 * Draws [content] in a frame with the heading of [framed] in a name tab at the top left and its info compartments
 * ([Framed.frameInfoTopRight], [Framed.frameInfoBottomLeft], [Framed.frameInfoBottomRight]) in the other corners
 * (UML 2.5.1 Annex A; SysML v2.0 framed-view). With [show] false, or no heading, only the content is drawn.
 * The frame wraps whatever size the content takes (at least the width of its tabs), so use it round views that size
 * to their content (trees, tables); given a fixed size (e.g. fillMaxSize), the content gets what is left.
 */
@Composable
fun DiagramFrame(
    framed: Framed,
    modifier: Modifier = Modifier,
    show: Boolean = true,
    style: DiagramFrameStyle = DiagramFrameStyle(),
    content: @Composable () -> Unit
) = DiagramFrame(framed.frameHeading, modifier, show, style, FrameCorner.entries.associateWith { framed.frameInfo(it) }, content)

/**
 * Draws [content] in a frame with [heading] in a name tab at the top left, and the lines of [info] in an info
 * compartment at each of the other corners that has any. See the [Framed] variant.
 */
@Composable
fun DiagramFrame(
    heading: String,
    modifier: Modifier = Modifier,
    show: Boolean = true,
    style: DiagramFrameStyle = DiagramFrameStyle(),
    info: Map<FrameCorner, List<String>> = emptyMap(),
    content: @Composable () -> Unit
) {
    if (!show || heading.isEmpty()) {
        Box(modifier) { content() }
    } else {
        val line = if (style.lineColor == Color.Unspecified) MaterialTheme.colorScheme.onSurface else style.lineColor
        FrameLayout(
            heading = heading,
            info = info,
            line = line,
            lineWidth = style.lineWidth,
            cornerCut = style.cornerCut,
            modifier = modifier.border(style.lineWidth, line),
            content = { Box(Modifier.padding(style.contentPadding)) { content() } }
        )
    }
}

/** The name tab of a frame: [heading] with a line under it and on its right, the corner between them cut off. */
@Composable
fun FrameTab(heading: String, line: Color, lineWidth: Dp = 1.dp, cornerCut: Dp = 8.dp) = Text(
    text = heading,
    style = TextStyle(fontWeight = FontWeight.Bold, color = line),
    modifier = Modifier
        .frameTabLines(null, line, lineWidth, cornerCut)
        .padding(start = 6.dp, top = 3.dp, end = 6.dp + cornerCut, bottom = 3.dp)
)

/**
 * An info compartment of a frame, in [corner]: the [lines] of text with a line on the two sides that face into the
 * frame, the corner between them cut off (SysML v2.0 8.2.3.26 `view-frame-info-compartment-tr`, `-bl`, `-br`).
 */
@Composable
fun FrameInfoCompartment(corner: FrameCorner, lines: List<String>, line: Color, lineWidth: Dp = 1.dp, cornerCut: Dp = 8.dp) = Text(
    text = lines.joinToString("\n"),
    style = TextStyle(color = line),
    modifier = Modifier
        .frameTabLines(corner, line, lineWidth, cornerCut)
        .padding(
            start = 6.dp + if (corner != FrameCorner.BOTTOM_LEFT) cornerCut else 0.dp,
            top = 3.dp,
            end = 6.dp + if (corner == FrameCorner.BOTTOM_LEFT) cornerCut else 0.dp,
            bottom = 3.dp
        )
)

/**
 * Draws the two lines of a tab in a frame's corner that face into the frame, with the corner between them cut off.
 * [corner] is the frame corner the tab is in; null for the top left (the name tab).
 */
private fun Modifier.frameTabLines(corner: FrameCorner?, line: Color, lineWidth: Dp, cornerCut: Dp) = this.drawBehind {
    val w = lineWidth.toPx()
    val cut = cornerCut.toPx()
    val l = w / 2
    val t = w / 2
    val r = size.width - w / 2
    val b = size.height - w / 2
    when (corner) {
        // lines below and on the right, from the frame's left edge to its top edge
        null -> {
            drawLine(line, Offset(0f, b), Offset(r - cut, b), w)
            drawLine(line, Offset(r - cut, b), Offset(r, b - cut), w)
            drawLine(line, Offset(r, b - cut), Offset(r, 0f), w)
        }
        // lines on the left and below, from the frame's top edge to its right edge
        FrameCorner.TOP_RIGHT -> {
            drawLine(line, Offset(l, 0f), Offset(l, b - cut), w)
            drawLine(line, Offset(l, b - cut), Offset(l + cut, b), w)
            drawLine(line, Offset(l + cut, b), Offset(size.width, b), w)
        }
        // lines above and on the right, from the frame's left edge to its bottom edge
        FrameCorner.BOTTOM_LEFT -> {
            drawLine(line, Offset(0f, t), Offset(r - cut, t), w)
            drawLine(line, Offset(r - cut, t), Offset(r, t + cut), w)
            drawLine(line, Offset(r, t + cut), Offset(r, size.height), w)
        }
        // lines on the left and above, from the frame's bottom edge to its right edge
        FrameCorner.BOTTOM_RIGHT -> {
            drawLine(line, Offset(l, size.height), Offset(l, t + cut), w)
            drawLine(line, Offset(l, t + cut), Offset(l + cut, t), w)
            drawLine(line, Offset(l + cut, t), Offset(size.width, t), w)
        }
    }
}

/**
 * Lays out a frame's inside: the name tab and the top right compartment in a row at the top, [content] below them and
 * the bottom left and bottom right compartments in a row at the bottom. Wraps the content (but is at least as wide as
 * each row of tabs); in a dimension where the constraints fix the size, the content gets what the tabs leave.
 */
@Composable
private fun FrameLayout(
    heading: String,
    info: Map<FrameCorner, List<String>>,
    line: Color,
    lineWidth: Dp,
    cornerCut: Dp,
    modifier: Modifier,
    rounded: Boolean = false,
    content: @Composable () -> Unit,
) {
    val corners = FrameCorner.entries.filter { info[it].orEmpty().isNotEmpty() }
    Layout(
        modifier = modifier,
        content = {
            // in a graph frame node, ports (the frame's border elements) keep off the tabs (layout-graph portKeepOut;
            // it does nothing outside a CompoundGraphLayoutView)
            Box(Modifier.layoutId("tab").portKeepOut()) {
                when {
                    rounded -> DiagramText(heading, Modifier.padding(start = 10.dp, top = 6.dp, end = 10.dp), line, bold = true)
                    else -> FrameTab(heading, line, lineWidth, cornerCut)
                }
            }
            corners.forEach { c -> Box(Modifier.layoutId(c).portKeepOut()) { FrameInfoCompartment(c, info.getValue(c), line, lineWidth, cornerCut) } }
            Box(Modifier.layoutId("content")) { content() }
        }
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val tab = measurables.first { it.layoutId == "tab" }.measure(loose)
        val tabs = corners.associateWith { c -> measurables.first { it.layoutId == c }.measure(loose) }
        val tr = tabs[FrameCorner.TOP_RIGHT]
        val bl = tabs[FrameCorner.BOTTOM_LEFT]
        val br = tabs[FrameCorner.BOTTOM_RIGHT]
        val topH = maxOf(tab.height, tr?.height ?: 0)
        val bottomH = maxOf(bl?.height ?: 0, br?.height ?: 0)
        val contentMeasurable = measurables.first { it.layoutId == "content" }
        val fixedW = constraints.hasFixedWidth
        val fixedH = constraints.hasFixedHeight
        val cw = if (fixedW) constraints.maxWidth else 0
        val ch = if (fixedH) (constraints.maxHeight - topH - bottomH).coerceAtLeast(0) else 0
        val maxCh = if (constraints.hasBoundedHeight) (constraints.maxHeight - topH - bottomH).coerceAtLeast(0) else Constraints.Infinity
        val c = contentMeasurable.measure(Constraints(minWidth = cw, maxWidth = constraints.maxWidth, minHeight = ch, maxHeight = maxCh))
        val width = maxOf(c.width, tab.width + (tr?.width ?: 0), (bl?.width ?: 0) + (br?.width ?: 0)).coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = (topH + c.height + bottomH).coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(width, height) {
            tab.place(0, 0)
            tr?.place(width - tr.width, 0)
            c.place(0, topH)
            bl?.place(0, height - bl.height)
            br?.place(width - br.width, height - br.height)
        }
    }
}

/**
 * The content of the frame node that [Diagram.toCompoundGraphState] adds round a framed diagram:
 * a rectangle with the [heading] tab at the top left, the info compartments of [info] in the other corners, and the
 * diagram's nodes ([children]) in between.
 * With [rounded] true it is instead a round-cornered rectangle with [heading] (then just the name) at its upper left
 * and no tab (UML 2.5.1 activity frame, [net.akehurst.omg.diagram.Diagram.frameRounded]).
 */
@Composable
fun FrameNodeView(
    heading: String,
    info: Map<FrameCorner, List<String>> = emptyMap(),
    stroke: Color = DiagramStyle.stroke,
    fill: Color = DiagramStyle.fill,
    rounded: Boolean = false,
    children: @Composable () -> Unit,
) = FrameLayout(
    heading = heading,
    info = info,
    line = stroke,
    lineWidth = DiagramStyle.strokeWidth,
    cornerCut = 8.dp,
    modifier = Modifier.diagramNode().diagramOutline(if (rounded) RoundedFrameShape else RectangleShape, stroke, fill),
    rounded = rounded,
    content = { Box(Modifier.diagramNode().padding(DiagramStyle.padding)) { children() } }
)

/** The outline of a [FrameNodeView] drawn with rounded corners. */
val RoundedFrameShape = RoundedCornerShape(16.dp)
