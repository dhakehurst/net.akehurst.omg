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


package net.akehurst.omg.sysml.v2_0.diagrams.compose

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import net.akehurst.kotlin.compose.layout.graph.FlowSide
import androidx.compose.foundation.border
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import net.akehurst.kotlin.compose.layout.graph.GraphLayoutEdgeContent
import net.akehurst.omg.diagram.Edge
import net.akehurst.omg.diagram.Node
import net.akehurst.omg.diagram.compose.ShapeRegistry
import net.akehurst.omg.diagram.compose.*

/**
 * Shapes for SysML v2 General and Interconnection Views (SysML 2.0, 8.2.3).
 *
 * Node shapes: 'Definition' (a rectangle), 'Usage' (a rectangle with rounded corners), 'Port' (a small rounded
 * square on the border of its owner, its name beside it, outside), 'Package' (a tabbed folder, holding its members when it has any). A definition or usage
 * with child nodes draws them inside, below its name. 'Parameter' (as a port), 'ForkJoin' (a thick bar),
 * 'DecisionMerge' (a diamond), 'Initial' (a filled circle), 'Start' (a filled circle, start-node in SysML 2.0 Part 1,
 * 8.2.3.17), 'Done' (a circle with a filled circle inside it, done-node).
 * Edge shapes: 'Subclassification' (hollow triangle), 'Subsetting' (hollow triangle, as subclassification),
 * 'Redefinition' (hollow triangle with a bar across the line), 'Composition' (filled diamond at the owner), 'Reference' (open arrow at the
 * referenced feature), 'Dependency' (dashed, open arrow), 'Connection', 'Interface' and 'Connector' (a plain line
 * with the connector's name), 'Binding' (a plain line with '='), 'Flow' (a filled arrow at the target, with the name), 'Succession' (dashed, open arrow),
 * 'SuccessionFlow' (dashed, filled arrow), 'Transition' (solid, open arrow, with
 * the 'trigger [guard] / effect' label).
 */
object SysmlShapeRegistry : ShapeRegistry {

    /** A diamond filling its bounds. */
    val DiamondShape = GenericShape { size, _ ->
        moveTo(size.width / 2f, 0f)
        lineTo(size.width, size.height / 2f)
        lineTo(size.width / 2f, size.height)
        lineTo(0f, size.height / 2f)
        close()
    }

    val nodeShapes = setOf("Definition", "Usage", "Port", "Package", "Parameter", "ForkJoin", "DecisionMerge", "Initial", "Start", "Done")
    val edgeShapes = setOf("Subclassification", "Subsetting", "Redefinition", "Composition", "Reference", "Dependency", "Connection", "Interface", "Connector", "Binding", "Flow", "Succession", "SuccessionFlow", "Transition")

    override fun nodeContent(node: Node): @Composable (children: @Composable () -> Unit) -> Unit {
        val comps = node.compartment.filter { it.item.isNotEmpty() }.map { it.item }
        val isAbstract = "abstract" in node.option
        val hasChildren = node.child.isNotEmpty()
        return when (node.shape) {
            "Definition" -> { children -> DefinitionView(node.label, node.keyword, comps, isAbstract, if (hasChildren) children else null) }
            "Usage" -> { children -> UsageView(node.label, node.keyword, comps, isAbstract, if (hasChildren) children else null) }
            "Port", "Parameter" -> { _ -> PortView() }
            "ForkJoin" -> { _ -> ForkJoinView() }
            "DecisionMerge" -> { _ -> DecisionMergeView() }
            "Initial", "Start" -> { _ -> InitialView() }
            "Done" -> { _ -> DoneView() }
            "Package" -> { children -> PackageView(node.label, if (hasChildren) children else null) }
            else -> { _ -> DefinitionView(node.label, listOf("unknown shape '${node.shape}'") + node.keyword, comps, false) }
        }
    }

    /** A fork/join bar lies across the flow: edges enter on its upstream long side and leave from its downstream one. */
    override fun incomingSides(node: Node): Set<FlowSide>? = if (node.shape == "ForkJoin") setOf(FlowSide.UPSTREAM) else null

    override fun outgoingSides(node: Node): Set<FlowSide>? = if (node.shape == "ForkJoin") setOf(FlowSide.DOWNSTREAM) else null

    /** Subclassifications to a common general type are drawn as one tree. */
    override fun busGroup(edge: Edge): String? = if (edge.shape == "Subclassification") "subclassification" else null

    override fun edgeContent(edge: Edge): GraphLayoutEdgeContent = when (edge.shape) {
        "Subclassification" -> diagramEdge(end = DiagramEdgeSymbols.hollowTriangle())
        "Subsetting" -> diagramEdge(end = DiagramEdgeSymbols.hollowTriangle())
        "Redefinition" -> diagramEdge(end = DiagramEdgeSymbols.hollowTriangleWithBar())
        "Composition" -> diagramEdge(start = DiagramEdgeSymbols.filledDiamond())
        "Reference" -> diagramEdge(end = DiagramEdgeSymbols.openArrow())
        "Dependency" -> diagramEdge(end = DiagramEdgeSymbols.openArrow(), dashed = true, middleText = listOf(edge.label).filter { it.isNotEmpty() })
        "Connection", "Interface", "Connector" -> diagramEdge(middleText = listOf(edge.label).filter { it.isNotEmpty() })
        "Binding" -> diagramEdge(middleText = listOf("="))
        "Flow" -> diagramEdge(end = DiagramEdgeSymbols.filledArrow(), middleText = listOf(edge.label).filter { it.isNotEmpty() })
        "Transition" -> diagramEdge(end = DiagramEdgeSymbols.openArrow(), middleText = listOf(edge.label).filter { it.isNotEmpty() })
        "Succession" -> diagramEdge(end = DiagramEdgeSymbols.openArrow(), dashed = true, middleText = listOf(edge.label).filter { it.isNotEmpty() })
        "SuccessionFlow" -> diagramEdge(end = DiagramEdgeSymbols.filledArrow(), dashed = true, middleText = listOf(edge.label).filter { it.isNotEmpty() })
        else -> diagramEdge(middleText = listOf("unknown shape '${edge.shape}'"))
    }

    /** A definition: a rectangle with «keyword», the name, compartments and any child nodes. Abstract names are in italics. */
    @Composable
    fun DefinitionView(name: String, keywords: List<String>, compartments: List<List<String>>, isAbstract: Boolean, children: (@Composable () -> Unit)? = null, stroke: Color = DiagramStyle.stroke, fill: Color = DiagramStyle.fill) =
        Column(modifier = Modifier.diagramNode().diagramOutline(RectangleShape, stroke, fill)) {
            NameCompartment(name, keywords, stroke, italic = isAbstract)
            compartments.forEach { ListCompartment(it, stroke) }
            if (children != null) ChildrenCompartment(children)
        }

    /** A usage: as a definition, but with rounded corners. */
    @Composable
    fun UsageView(name: String, keywords: List<String>, compartments: List<List<String>>, isAbstract: Boolean, children: (@Composable () -> Unit)? = null, stroke: Color = DiagramStyle.stroke, fill: Color = DiagramStyle.fill) =
        Column(modifier = Modifier.diagramNode().diagramOutline(RoundedCornerShape(8.dp), stroke, fill).padding(horizontal = 2.dp)) {
            NameCompartment(name, keywords, stroke, italic = isAbstract)
            compartments.forEach { ListCompartment(it, stroke) }
            if (children != null) ChildrenCompartment(children)
        }

    /** A port: a small rounded square on its owner's border. Its name and type are its label, beside it, outside. */
    @Composable
    fun PortView(stroke: Color = DiagramStyle.stroke, fill: Color = DiagramStyle.fill) = PortSquare(shape = RoundedCornerShape(3.dp), stroke = stroke, fill = fill)

    /** A fork or join node: a thick bar. */
    @Composable
    fun ForkJoinView(stroke: Color = DiagramStyle.stroke) =
        Box(modifier = Modifier.requiredSize(width = 60.dp, height = 6.dp).background(stroke))

    /** A decision or merge node: a diamond. */
    @Composable
    fun DecisionMergeView(stroke: Color = DiagramStyle.stroke, fill: Color = DiagramStyle.fill) =
        Box(modifier = Modifier.requiredSize(20.dp).diagramOutline(DiamondShape, stroke, fill))

    /** An initial node (e.g. a state's entry action): a filled circle. */
    @Composable
    fun InitialView(stroke: Color = DiagramStyle.stroke) =
        Box(modifier = Modifier.requiredSize(14.dp).background(stroke, CircleShape))

    /** A done node (the `done` of an action): a circle with a filled circle inside it. */
    @Composable
    fun DoneView(stroke: Color = DiagramStyle.stroke, fill: Color = DiagramStyle.fill) = Canvas(Modifier.requiredSize(18.dp)) {
        val sw = DiagramStyle.strokeWidth.toPx()
        val r = size.minDimension / 2f - sw / 2f
        drawCircle(fill, radius = r)
        drawCircle(stroke, radius = r, style = Stroke(sw))
        drawCircle(stroke, radius = r * 0.6f)
    }

    /** A package: a tab above a rectangle; the name is in the tab when the package shows its members. */
    @Composable
    fun PackageView(name: String, children: (@Composable () -> Unit)?, stroke: Color = DiagramStyle.stroke, fill: Color = DiagramStyle.fill) =
        Column(modifier = Modifier.diagramNode()) {
            Box(modifier = Modifier.background(fill).border(DiagramStyle.strokeWidth, stroke).padding(horizontal = 6.dp, vertical = 1.dp)) {
                if (children != null) Column { NameCompartment(name, emptyList(), stroke) } else DiagramText(" ", stroke = stroke)
            }
            Column(modifier = Modifier.fillMaxWidth().weight(1f).diagramOutline(RectangleShape, stroke, fill)) {
                if (children != null) ChildrenCompartment(children) else NameCompartment(name, emptyList(), stroke)
            }
        }
}
