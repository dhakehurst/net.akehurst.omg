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


package net.akehurst.omg.uml.v2_5_1.diagrams.compose

import net.akehurst.omg.diagram.compose.*

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import net.akehurst.kotlin.compose.layout.graph.GraphLayoutEdgeContent

/**
 * Shapes for UML use case diagrams (UML 2.5.1, 18.1 UseCases).
 */
object UseCaseDiagram : BehaviorDiagram {

    /** An ellipse filling the bounds of the shape. */
    val EllipseShape = GenericShape { size, _ -> addOval(Rect(0f, 0f, size.width, size.height)) }

    /**
     * An Actor is shown as a “stick man” figure with the name of the Actor below the figure (18.1.4).
     */
    @Composable
    fun ActorView(
        name: String,
        keywords: List<String> = emptyList(),
        stroke: Color = DiagramStyle.stroke,
    ) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(width = 24.dp, height = 40.dp)) {
            val sw = DiagramStyle.strokeWidth.toPx()
            val w = size.width
            val h = size.height
            val headR = h * 0.12f
            val cx = w / 2f
            val neck = 2f * headR + sw
            val hip = h * 0.62f
            drawCircle(stroke, radius = headR, center = Offset(cx, headR + sw / 2f), style = Stroke(sw))
            drawLine(stroke, Offset(cx, neck), Offset(cx, hip), sw)
            drawLine(stroke, Offset(sw, h * 0.40f), Offset(w - sw, h * 0.40f), sw)
            drawLine(stroke, Offset(cx, hip), Offset(sw, h - sw / 2f), sw)
            drawLine(stroke, Offset(cx, hip), Offset(w - sw, h - sw / 2f), sw)
        }
        keywords.forEach { DiagramText(guillemets(it), stroke = stroke) }
        DiagramText(name, stroke = stroke, bold = true)
    }

    /**
     * A UseCase is shown as an ellipse containing its name (18.1.4). Its ExtensionPoints, if any, are listed
     * inside the ellipse below a line, under the heading “extension points”.
     */
    @Composable
    fun UseCaseView(
        name: String,
        extensionPoints: List<String> = emptyList(),
        keywords: List<String> = emptyList(),
        stroke: Color = DiagramStyle.stroke,
        fill: Color = DiagramStyle.fill,
    ) = Box(Modifier.diagramNode().diagramOutline(EllipseShape, stroke, fill), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = if (extensionPoints.isEmpty()) 10.dp else 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            NameCompartment(name, keywords, stroke)
            if (extensionPoints.isNotEmpty()) {
                HorizontalDivider(thickness = DiagramStyle.strokeWidth, color = stroke)
                DiagramText("extension points", stroke = stroke)
                extensionPoints.forEach { DiagramText(it, stroke = stroke, textAlign = TextAlign.Start) }
            }
        }
    }

    /**
     * The subject of UseCases is shown as a rectangle with its name (and keywords) at the top,
     * the UseCases that apply to it ([children]) inside (18.1.4).
     */
    @Composable
    fun SubjectView(
        name: String,
        keywords: List<String> = emptyList(),
        stroke: Color = DiagramStyle.stroke,
        fill: Color = DiagramStyle.fill,
        children: @Composable () -> Unit,
    ) = Column(Modifier.diagramNode().diagramOutline(RectangleShape, stroke, fill)) {
        NameCompartment(name, keywords, stroke)
        ChildrenCompartment(children)
    }

    /** An Include is a dashed arrow with an open arrowhead from the including UseCase to the included one, keyword «include». */
    fun IncludeEdge(stroke: Color = DiagramStyle.stroke): GraphLayoutEdgeContent = AnyDiagram.DependencyEdge("include", stroke = stroke)

    /**
     * An Extend is a dashed arrow with an open arrowhead from the extending UseCase to the extended one, keyword «extend».
     * UML shows the condition in a Comment attached to the Extend; here it is shown below the keyword as `condition: {...}`.
     */
    fun ExtendEdge(condition: String = "", stroke: Color = DiagramStyle.stroke): GraphLayoutEdgeContent =
        AnyDiagram.DependencyEdge("extend", if (condition.isEmpty()) "" else "condition: {$condition}", stroke)
}
