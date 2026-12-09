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

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.akehurst.kotlin.compose.layout.graph.EdgeContentPosition
import net.akehurst.kotlin.compose.layout.graph.GraphLayoutEdgeContent
import net.akehurst.kotlin.compose.layout.graph.GraphLayoutEdgeSymbol
import net.akehurst.kotlin.compose.layout.graph.GraphLayoutEdgeText

/**
 * Default colours and sizes shared by the diagram shapes.
 */
object DiagramStyle {
    val stroke = Color.Black
    val fill = Color.White
    val strokeWidth: Dp = 1.5.dp
    val padding: Dp = 4.dp

    /** Side of the square drawn for a port. */
    val portSize: Dp = 12.dp

    /** Edge line dash pattern for dashed lines (e.g. dependencies), in dp. */
    val dashed = listOf(6f, 4f)
}

/** «keyword» text, as used for keywords and stereotypes. */
fun guillemets(keyword: String) = "«$keyword»"

/**
 * A single line of text inside a shape.
 */
@Composable
fun DiagramText(
    text: String,
    modifier: Modifier = Modifier,
    stroke: Color = DiagramStyle.stroke,
    bold: Boolean = false,
    italic: Boolean = false,
    underline: Boolean = false,
    textAlign: TextAlign = TextAlign.Center,
) = Text(
    text = text,
    modifier = modifier,
    style = MaterialTheme.typography.labelSmall,
    color = stroke,
    fontWeight = if (bold) FontWeight.Bold else null,
    fontStyle = if (italic) FontStyle.Italic else null,
    textDecoration = if (underline) TextDecoration.Underline else null,
    textAlign = textAlign,
    softWrap = false,
)

/**
 * The name compartment of a classifier-like shape: keywords/stereotypes on their own lines above the name.
 */
@Composable
fun ColumnScope.NameCompartment(
    name: String,
    keywords: List<String>,
    stroke: Color,
    italic: Boolean = false,
    underline: Boolean = false,
    bold: Boolean = true,
) {
    keywords.forEach { kw ->
        DiagramText(guillemets(kw), Modifier.align(Alignment.CenterHorizontally).padding(horizontal = DiagramStyle.padding), stroke)
    }
    DiagramText(
        name,
        Modifier.align(Alignment.CenterHorizontally).padding(horizontal = DiagramStyle.padding, vertical = 2.dp),
        stroke, bold = bold, italic = italic, underline = underline
    )
}

/**
 * A list compartment (attributes, operations, literals, slots, ...) separated from what is above it by a line.
 */
@Composable
fun ColumnScope.ListCompartment(items: List<String>, stroke: Color) {
    HorizontalDivider(thickness = DiagramStyle.strokeWidth, color = stroke)
    Column(Modifier.fillMaxWidth().padding(horizontal = DiagramStyle.padding, vertical = 2.dp)) {
        items.forEach { item ->
            DiagramText(item, Modifier.align(Alignment.Start), stroke, textAlign = TextAlign.Start)
        }
    }
}

/**
 * Box holding the contained (child) nodes of a container shape, below the rest of the shape.
 */
@Composable
fun ColumnScope.ChildrenCompartment(children: @Composable () -> Unit) = Box(
    modifier = Modifier
        .fillMaxWidth()
        .weight(1f)
        .padding(DiagramStyle.padding)
) {
    children()
}

/**
 * A port: a small square of side [size] (outline [shape]), as placed on the border of its owner. The [label] is drawn beside it,
 * above and to the right, outside the square's bounds, so that the layout sees only the square and the label does
 * not cover the owner's name.
 */
@Composable
fun PortSquare(label: String, size: Dp = DiagramStyle.portSize, shape: Shape = RectangleShape, stroke: Color = DiagramStyle.stroke, fill: Color = DiagramStyle.fill) = Layout(
    content = {
        Box(Modifier.diagramOutline(shape, stroke, fill))
        DiagramText(label, stroke = stroke, textAlign = TextAlign.Start)
    }
) { measurables, _ ->
    val side = size.roundToPx()
    val square = measurables[0].measure(Constraints.fixed(side, side))
    val text = measurables[1].measure(Constraints())
    layout(side, side) {
        square.place(0, 0)
        text.place(side + 2.dp.roundToPx(), -text.height)
    }
}

/** A shape outline filled with [fill] and stroked with [stroke]. */
fun Modifier.diagramOutline(shape: Shape, stroke: Color, fill: Color) =
    this.background(fill, shape).border(DiagramStyle.strokeWidth, stroke, shape)

/** Fills the bounds the layout gives a node. */
fun Modifier.diagramNode() = this.fillMaxSize()

/**
 * Symbols drawn at the ends of edges.
 *
 * Each symbol is given for the END of an edge: its tip is at (0,0), pointing in +X towards the node.
 * Use [atStart] to get the same symbol for the START of an edge.
 */
object DiagramEdgeSymbols {

    /** Open (stick) arrow head: navigability, dependency, flow. */
    fun openArrow(stroke: Color = DiagramStyle.stroke) = GraphLayoutEdgeSymbol(
        pathPoints = listOf(Offset(-10f, 6f), Offset(0f, 0f), Offset(-10f, -6f)),
        isClosed = false,
        strokeColor = stroke,
    )

    /** Filled arrow head. */
    fun filledArrow(stroke: Color = DiagramStyle.stroke) = GraphLayoutEdgeSymbol(
        pathPoints = listOf(Offset(0f, 0f), Offset(-10f, 5f), Offset(-10f, -5f)),
        fillColor = stroke,
        strokeColor = stroke,
    )

    /** Hollow triangle: generalization, realization. */
    fun hollowTriangle(stroke: Color = DiagramStyle.stroke, fill: Color = DiagramStyle.fill) = GraphLayoutEdgeSymbol(
        pathPoints = listOf(Offset(0f, 0f), Offset(-14f, 8f), Offset(-14f, -8f)),
        fillColor = fill,
        strokeColor = stroke,
    )

    /**
     * Hollow triangle with a bar across the line behind it: SysML v2 redefinition. Drawn as one path: the bar and
     * the short stretch of line to it have no area, so only the triangle is filled.
     */
    fun hollowTriangleWithBar(stroke: Color = DiagramStyle.stroke, fill: Color = DiagramStyle.fill) = GraphLayoutEdgeSymbol(
        pathPoints = listOf(
            Offset(0f, 0f), Offset(-14f, 8f), Offset(-14f, 0f),
            Offset(-18f, 0f), Offset(-18f, 8f), Offset(-18f, -8f), Offset(-18f, 0f),
            Offset(-14f, 0f), Offset(-14f, -8f)
        ),
        fillColor = fill,
        strokeColor = stroke,
    )

    /** Filled triangle: extension (profiles). */
    fun filledTriangle(stroke: Color = DiagramStyle.stroke) = GraphLayoutEdgeSymbol(
        pathPoints = listOf(Offset(0f, 0f), Offset(-14f, 8f), Offset(-14f, -8f)),
        fillColor = stroke,
        strokeColor = stroke,
    )

    /** Hollow diamond: shared aggregation, drawn at the end of the whole. */
    fun hollowDiamond(stroke: Color = DiagramStyle.stroke, fill: Color = DiagramStyle.fill) = GraphLayoutEdgeSymbol(
        pathPoints = listOf(Offset(0f, 0f), Offset(-9f, 5f), Offset(-18f, 0f), Offset(-9f, -5f)),
        fillColor = fill,
        strokeColor = stroke,
    )

    /** Filled diamond: composite aggregation, drawn at the end of the whole. */
    fun filledDiamond(stroke: Color = DiagramStyle.stroke) = GraphLayoutEdgeSymbol(
        pathPoints = listOf(Offset(0f, 0f), Offset(-9f, 5f), Offset(-18f, 0f), Offset(-9f, -5f)),
        fillColor = stroke,
        strokeColor = stroke,
    )

    /** A small cross: explicitly non-navigable association end. */
    fun cross(stroke: Color = DiagramStyle.stroke) = GraphLayoutEdgeSymbol(
        pathPoints = listOf(Offset(-14f, -5f), Offset(-4f, 5f), Offset(-9f, 0f), Offset(-14f, 5f), Offset(-4f, -5f)),
        isClosed = false,
        strokeColor = stroke,
    )

    /** Circle with a plus: namespace containment (owner end). */
    fun circledPlus(stroke: Color = DiagramStyle.stroke, fill: Color = DiagramStyle.fill): GraphLayoutEdgeSymbol {
        val r = 6f
        val n = 16
        val circle = (0..n).map { i ->
            val a = (2.0 * kotlin.math.PI * i / n)
            Offset((-r + r * kotlin.math.cos(a)).toFloat(), (r * kotlin.math.sin(a)).toFloat())
        }
        // circle, then the plus drawn by going through the centre
        val plus = listOf(Offset(0f, 0f), Offset(-r, 0f), Offset(-2 * r, 0f), Offset(-r, 0f), Offset(-r, -r), Offset(-r, r))
        return GraphLayoutEdgeSymbol(
            pathPoints = circle + plus,
            isClosed = false,
            fillColor = fill,
            strokeColor = stroke,
        )
    }

    /** The same symbol, for the START of an edge (mirrored so that it points back at the source node). */
    fun GraphLayoutEdgeSymbol.atStart() = this.copy(pathPoints = pathPoints.map { Offset(-it.x, it.y) })
}

/**
 * Builds the visual content of an edge. [start] and [end] symbols are given in END form (see [DiagramEdgeSymbols]);
 * the start one is mirrored here.
 */
fun diagramEdge(
    start: GraphLayoutEdgeSymbol? = null,
    end: GraphLayoutEdgeSymbol? = null,
    dashed: Boolean = false,
    startText: List<String> = emptyList(),
    middleText: List<String> = emptyList(),
    endText: List<String> = emptyList(),
    stroke: Color = DiagramStyle.stroke,
    underlineMiddle: Boolean = false,
): GraphLayoutEdgeContent {
    val texts = buildList {
        if (startText.isNotEmpty()) add(edgeText(EdgeContentPosition.START, startText, stroke, false))
        if (middleText.isNotEmpty()) add(edgeText(EdgeContentPosition.MIDDLE, middleText, stroke, underlineMiddle))
        if (endText.isNotEmpty()) add(edgeText(EdgeContentPosition.END, endText, stroke, false))
    }
    return GraphLayoutEdgeContent(
        startSymbol = start?.let { with(DiagramEdgeSymbols) { it.atStart() } },
        endSymbol = end,
        texts = texts,
        lineColor = stroke,
        lineWidth = DiagramStyle.strokeWidth.value,
        lineDash = if (dashed) DiagramStyle.dashed else null,
    )
}

private fun edgeText(position: EdgeContentPosition, lines: List<String>, stroke: Color, underline: Boolean) =
    GraphLayoutEdgeText(position) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            lines.filter { it.isNotEmpty() }.forEach { DiagramText(it, stroke = stroke, underline = underline) }
        }
    }
