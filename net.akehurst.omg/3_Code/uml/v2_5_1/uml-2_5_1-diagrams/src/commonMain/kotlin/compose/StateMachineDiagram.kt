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
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.akehurst.kotlin.compose.layout.graph.GraphLayoutEdgeContent

/**
 * Shapes for UML state machine diagrams (UML 2.5.1, 14.2 Behavior StateMachines).
 */
object StateMachineDiagram : BehaviorDiagram {

    private val stateCorner = RoundedCornerShape(10.dp)

    /**
     * A StateMachine is shown here as a rectangle with 'stm' and its name at the top left
     * (as in the frame of a state machine diagram, Annex A), and its states inside ([children]).
     */
    @Composable
    fun StateMachineView(
        name: String,
        stroke: Color = DiagramStyle.stroke,
        fill: Color = DiagramStyle.fill,
        children: @Composable () -> Unit,
    ) = Column(Modifier.diagramNode().diagramOutline(RoundedCornerShape(2.dp), stroke, fill).padding(6.dp)) {
        DiagramText("stm $name", Modifier.align(Alignment.Start), stroke, bold = true)
        ChildrenCompartment(children)
    }

    /**
     * A State is shown as a rectangle with rounded corners and its name inside (14.2.4.4); below a line, the
     * internal behaviors and internal transitions ([internal]); when it is composite, its substates ([children]).
     */
    @Composable
    fun StateView(
        name: String,
        internal: List<String> = emptyList(),
        stroke: Color = DiagramStyle.stroke,
        fill: Color = DiagramStyle.fill,
        children: (@Composable () -> Unit)? = null,
    ) = Column(Modifier.diagramNode().diagramOutline(stateCorner, stroke, fill)) {
        NameCompartment(name, emptyList(), stroke)
        if (internal.isNotEmpty()) ListCompartment(internal, stroke)
        if (children != null) {
            ListCompartment(emptyList(), stroke)
            ChildrenCompartment(children)
        }
    }

    /**
     * A Region of a composite State or StateMachine with more than one Region: UML separates the regions by dashed lines;
     * here each Region is a dashed rectangle with its name, if it has one, at the top left.
     */
    @Composable
    fun RegionView(
        name: String,
        stroke: Color = DiagramStyle.stroke,
        children: @Composable () -> Unit,
    ) = Column(Modifier.diagramNode().dashedOutline(stroke).padding(4.dp)) {
        if (name.isNotEmpty()) DiagramText(name, Modifier.align(Alignment.Start), stroke)
        ChildrenCompartment(children)
    }

    /** A FinalState is shown as a circle surrounding a small solid filled circle. */
    @Composable
    fun FinalStateView(stroke: Color = DiagramStyle.stroke, fill: Color = DiagramStyle.fill) = ActivityDiagram.ActivityFinalNodeView(stroke, fill)

    /** An initial Pseudostate is shown as a small solid filled circle. */
    @Composable
    fun InitialView(stroke: Color = DiagramStyle.stroke) = ActivityDiagram.InitialNodeView(stroke)

    /** A junction is shown as a small black circle. */
    @Composable
    fun JunctionView(stroke: Color = DiagramStyle.stroke) = Canvas(Modifier.size(10.dp)) { drawCircle(stroke) }

    /** A choice is shown as a diamond. */
    @Composable
    fun ChoiceView(stroke: Color = DiagramStyle.stroke, fill: Color = DiagramStyle.fill) = ActivityDiagram.DecisionNodeView("", stroke, fill)

    /** A fork or join is shown as a short heavy bar. */
    @Composable
    fun ForkJoinView(horizontal: Boolean = true, stroke: Color = DiagramStyle.stroke) = ActivityDiagram.ForkNodeView(horizontal, stroke)

    /** A shallow history is a small circle containing 'H'; a deep history ([deep]) contains 'H*'. */
    @Composable
    fun HistoryView(deep: Boolean, stroke: Color = DiagramStyle.stroke, fill: Color = DiagramStyle.fill) =
        Box(Modifier.size(22.dp).diagramOutline(RoundedCornerShape(50), stroke, fill), contentAlignment = Alignment.Center) {
            DiagramText(if (deep) "H*" else "H", stroke = stroke, bold = true)
        }

    /** A terminate Pseudostate is shown as a cross. */
    @Composable
    fun TerminateView(stroke: Color = DiagramStyle.stroke) = Canvas(Modifier.size(14.dp)) {
        val sw = DiagramStyle.strokeWidth.toPx()
        drawLine(stroke, Offset(0f, 0f), Offset(size.width, size.height), sw)
        drawLine(stroke, Offset(size.width, 0f), Offset(0f, size.height), sw)
    }

    /** An entry point is a small circle on the border of the StateMachine or composite State; its name is beside it. */
    @Composable
    fun EntryPointView(size: Dp = DiagramStyle.portSize, stroke: Color = DiagramStyle.stroke, fill: Color = DiagramStyle.fill) =
        Canvas(Modifier.requiredSize(size)) {
            val sw = DiagramStyle.strokeWidth.toPx()
            val r = this.size.minDimension / 2f - sw / 2f
            drawCircle(fill, radius = r)
            drawCircle(stroke, radius = r, style = Stroke(sw))
        }

    /** An exit point is a small circle with a cross on the border of the StateMachine or composite State. */
    @Composable
    fun ExitPointView(size: Dp = DiagramStyle.portSize, stroke: Color = DiagramStyle.stroke, fill: Color = DiagramStyle.fill) =
        Canvas(Modifier.requiredSize(size)) {
            val sw = DiagramStyle.strokeWidth.toPx()
            val r = this.size.minDimension / 2f - sw / 2f
            val c = center
            val d = r * 0.7071f
            drawCircle(fill, radius = r)
            drawCircle(stroke, radius = r, style = Stroke(sw))
            drawLine(stroke, Offset(c.x - d, c.y - d), Offset(c.x + d, c.y + d), sw)
            drawLine(stroke, Offset(c.x + d, c.y - d), Offset(c.x - d, c.y + d), sw)
        }

    /** A Transition is a solid line with an open arrowhead, labelled 'triggers [guard] / effect'. */
    fun TransitionEdge(text: String = "", stroke: Color = DiagramStyle.stroke): GraphLayoutEdgeContent =
        diagramEdge(end = DiagramEdgeSymbols.openArrow(stroke), middleText = listOf(text), stroke = stroke)

    private fun Modifier.dashedOutline(stroke: Color) = this.drawBehind {
        val sw = DiagramStyle.strokeWidth.toPx()
        drawRect(
            stroke,
            style = Stroke(sw, pathEffect = PathEffect.dashPathEffect(DiagramStyle.dashed.map { it * density }.toFloatArray()))
        )
    }
}
