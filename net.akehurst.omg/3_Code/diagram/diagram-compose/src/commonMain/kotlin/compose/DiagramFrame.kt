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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
 * Draws [content] in a frame with the heading of [framed] in a name tab at the top left
 * (UML 2.5.1 Annex A; SysML v2.0 view-frame). With [show] false, or no heading, only the content is drawn.
 * The frame wraps whatever size the content takes, so use it round views that size to their content (trees, tables).
 */
@Composable
fun DiagramFrame(
    framed: Framed,
    modifier: Modifier = Modifier,
    show: Boolean = true,
    style: DiagramFrameStyle = DiagramFrameStyle(),
    content: @Composable () -> Unit
) = DiagramFrame(framed.frameHeading, modifier, show, style, content)

/** Draws [content] in a frame with [heading] in a name tab at the top left. See the [Framed] variant. */
@Composable
fun DiagramFrame(
    heading: String,
    modifier: Modifier = Modifier,
    show: Boolean = true,
    style: DiagramFrameStyle = DiagramFrameStyle(),
    content: @Composable () -> Unit
) {
    if (!show || heading.isEmpty()) {
        Box(modifier) { content() }
    } else {
        val line = if (style.lineColor == Color.Unspecified) MaterialTheme.colorScheme.onSurface else style.lineColor
        Column(modifier.border(style.lineWidth, line)) {
            FrameTab(heading, line, style.lineWidth, style.cornerCut)
            Box(Modifier.padding(style.contentPadding)) { content() }
        }
    }
}

/** The name tab of a frame: [heading] with a line under it and on its right, the corner between them cut off. */
@Composable
fun FrameTab(heading: String, line: Color, lineWidth: Dp = 1.dp, cornerCut: Dp = 8.dp) = Text(
    text = heading,
    style = TextStyle(fontWeight = FontWeight.Bold, color = line),
    modifier = Modifier
        .drawBehind {
            val w = lineWidth.toPx()
            val cut = cornerCut.toPx()
            val b = size.height - w / 2
            val r = size.width - w / 2
            // bottom edge, the cut-off corner, then the right edge up to the frame's top
            drawLine(line, Offset(0f, b), Offset(r - cut, b), w)
            drawLine(line, Offset(r - cut, b), Offset(r, b - cut), w)
            drawLine(line, Offset(r, b - cut), Offset(r, 0f), w)
        }
        .padding(start = 6.dp, top = 3.dp, end = 6.dp + cornerCut, bottom = 3.dp)
)

/**
 * The content of the frame node that [Diagram.toCompoundGraphState] adds round a framed diagram:
 * a rectangle with the [heading] tab at the top left and the diagram's nodes ([children]) below it.
 * With [rounded] true it is instead a round-cornered rectangle with [heading] (then just the name) at its upper left
 * and no tab (UML 2.5.1 activity frame, [net.akehurst.omg.diagram.Diagram.frameRounded]).
 */
@Composable
fun FrameNodeView(
    heading: String,
    stroke: Color = DiagramStyle.stroke,
    fill: Color = DiagramStyle.fill,
    rounded: Boolean = false,
    children: @Composable () -> Unit,
) = when {
    rounded -> Column(Modifier.diagramNode().diagramOutline(RoundedFrameShape, stroke, fill)) {
        DiagramText(heading, Modifier.align(Alignment.Start).padding(start = 10.dp, top = 6.dp, end = 10.dp), stroke, bold = true)
        ChildrenCompartment(children)
    }

    else -> Column(Modifier.diagramNode().diagramOutline(RectangleShape, stroke, fill)) {
        FrameTab(heading, stroke, DiagramStyle.strokeWidth)
        ChildrenCompartment(children)
    }
}

/** The outline of a [FrameNodeView] drawn with rounded corners. */
val RoundedFrameShape = RoundedCornerShape(16.dp)
