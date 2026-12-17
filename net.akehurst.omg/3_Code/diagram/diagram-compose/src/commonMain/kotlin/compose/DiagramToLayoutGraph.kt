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

import net.akehurst.omg.diagram.Diagram
import net.akehurst.omg.diagram.DiagramElement
import net.akehurst.omg.diagram.Edge
import net.akehurst.omg.diagram.Node
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextAlign
import net.akehurst.kotlin.compose.layout.graph.EdgeRouting
import net.akehurst.kotlin.compose.layout.graph.FlowSide
import net.akehurst.kotlin.compose.layout.graph.GraphLayoutCompoundEdge
import net.akehurst.kotlin.compose.layout.graph.GraphLayoutCompoundGraph
import net.akehurst.kotlin.compose.layout.graph.GraphLayoutCompoundGraphState
import net.akehurst.kotlin.compose.layout.graph.GraphLayoutCompoundNode
import net.akehurst.kotlin.compose.layout.graph.GraphLayoutCompoundPort
import net.akehurst.kotlin.compose.layout.graph.GraphLayoutEdgeContent

/**
 * Draws diagram elements: maps the [DiagramElement.shape] name to the Compose content for a node,
 * or the line style of an edge.
 */
interface ShapeRegistry {

    /**
     * The content of a node. For a container, [children] draws the contained nodes and must be placed by the content.
     */
    fun nodeContent(node: Node): @Composable (children: @Composable () -> Unit) -> Unit

    /** The line style, end symbols and texts of an edge. */
    fun edgeContent(edge: Edge): GraphLayoutEdgeContent

    /**
     * The label of a port, or null for none. The layout places it beside the port, outside the port's owner,
     * keeps room for it and routes edges around it. The default shows [Node.label] when it is not empty.
     */
    fun portLabelContent(port: Node): (@Composable () -> Unit)? =
        if (port.label.isEmpty()) null else { -> DiagramText(port.label, textAlign = TextAlign.Start) }

    /**
     * The sides of a node where the ends of edges that enter it may attach, relative to the layout's flow
     * (e.g. only [FlowSide.UPSTREAM] for the long side of a fork bar); null (the default) for any side.
     */
    fun incomingSides(node: Node): Set<FlowSide>? = null

    /** As [incomingSides], for the ends of edges that leave the node. */
    fun outgoingSides(node: Node): Set<FlowSide>? = null

    /**
     * Edges with the same bus group that meet a node on the same side (with the same end symbol there) are drawn with
     * one shared trunk and bus, e.g. the generalisation tree of a class diagram. Null (the default): the edge shares
     * with no other. When any edge of a diagram has a group, the diagram is laid out with layout-graph's BUS routing.
     */
    fun busGroup(edge: Edge): String? = null
}

/**
 * Converts a [Diagram] into the state shown by layout-graph's CompoundGraphLayoutView.
 * Nodes with children become nested graphs; ports become border nodes, with their labels from
 * [ShapeRegistry.portLabelContent];
 * each edge is placed in the innermost graph that contains both of its ends.
 * With [frame] true and a [Diagram.frameHeading], all nodes are put in one outer container node with id [FRAME_NODE_ID],
 * drawn as the diagram's frame ([FrameNodeView]) with the heading in its name tab, so the frame moves and zooms with
 * the diagram.
 */
fun Diagram.toCompoundGraphState(shapes: ShapeRegistry, stateId: String = name, frame: Boolean = false): GraphLayoutCompoundGraphState {
    val framed = frame && frameHeading.isNotEmpty()
    val root = GraphLayoutCompoundGraph(id = "root")
    val graphOfNode = mutableMapOf<String, String>() // node (or port) id -> id of the graph that owns it
    val parentOfGraph = mutableMapOf<String, String?>(root.id to null)

    fun checkUnique(id: String) = check(id !in graphOfNode) { "Diagram '$name': more than one node or port with id '$id'" }
    fun addNode(owner: GraphLayoutCompoundGraph, node: Node) {
        checkUnique(node.id)
        node.port.flatMap { it.allNode }.forEach { checkUnique(it.id) }
        owner.nodes[node.id] = GraphLayoutCompoundNode(
            id = node.id,
            ports = node.port.map { it.toPort() },
            incomingSides = shapes.incomingSides(node),
            outgoingSides = shapes.outgoingSides(node),
        )
        graphOfNode[node.id] = owner.id
        node.port.flatMap { it.allNode }.forEach { graphOfNode[it.id] = owner.id }
        if (node.child.isNotEmpty()) {
            val g = GraphLayoutCompoundGraph(id = node.id)
            owner.children[node.id] = g
            parentOfGraph[g.id] = owner.id
            node.child.forEach { addNode(g, it) }
        }
    }
    if (framed) {
        checkUnique(FRAME_NODE_ID)
        root.nodes[FRAME_NODE_ID] = GraphLayoutCompoundNode(id = FRAME_NODE_ID)
        graphOfNode[FRAME_NODE_ID] = root.id
        val g = GraphLayoutCompoundGraph(id = FRAME_NODE_ID)
        root.children[FRAME_NODE_ID] = g
        parentOfGraph[g.id] = root.id
        node.forEach { addNode(g, it) }
    } else {
        node.forEach { addNode(root, it) }
    }

    val graphById = mutableMapOf<String, GraphLayoutCompoundGraph>()
    fun index(g: GraphLayoutCompoundGraph) {
        graphById[g.id] = g; g.children.values.forEach { index(it) }
    }
    index(root)

    edge.groupBy { it.id }.filter { it.value.size > 1 }.keys.firstOrNull()?.let { error("Diagram '$name': more than one edge with id '$it'") }
    val busGroups = edge.associate { it.id to shapes.busGroup(it) }
    // an end may be another edge (e.g. a comment anchored to a relationship): place edges after the edges they end on
    val edgeIds = edge.map { it.id }.toSet()
    val nodeIds = graphOfNode.keys.toSet()
    val ordered = mutableListOf<Edge>()
    var rest = edge
    while (rest.isNotEmpty()) {
        val placed = ordered.map { it.id }.toSet()
        val (ready, waiting) = rest.partition { e -> listOf(e.sourceId, e.targetId).all { it !in edgeIds || it in placed } }
        if (ready.isEmpty()) error("Diagram '$name': edges end on each other in a cycle: ${waiting.map { it.id }}")
        ordered += ready
        rest = waiting
    }
    ordered.forEach { e ->
        val s = graphOfNode[e.sourceId] ?: error("Edge '${e.id}': no node or edge with id '${e.sourceId}'")
        val t = graphOfNode[e.targetId] ?: error("Edge '${e.id}': no node or edge with id '${e.targetId}'")
        val owner = lowestCommonGraph(s, t, parentOfGraph, root.id)
        graphById.getValue(owner).edges[e.id] = GraphLayoutCompoundEdge(
            id = e.id, sourceId = e.sourceId, targetId = e.targetId,
            // edges without a group get one of their own, so that they share no bus (null would share with other nulls)
            busGroup = busGroups[e.id] ?: "edge:${e.id}"
        )
        check(e.id !in nodeIds) { "Diagram '$name': id '${e.id}' is both a node and an edge" }
        graphOfNode[e.id] = owner // an edge ending on this edge is placed in this edge's graph or above
    }

    val routing = if (busGroups.values.any { it != null }) EdgeRouting.BUS else EdgeRouting.RECTILINEAR
    return GraphLayoutCompoundGraphState(id = stateId, routing = routing, root = root).also { state ->
        if (framed) {
            val heading = frameHeading
            state.addNodeContent(FRAME_NODE_ID) { children -> FrameNodeView(heading, children = children) }
        }
        allNode.forEach { n -> state.addNodeContent(n.id, shapes.nodeContent(n)) }
        edge.forEach { e -> state.addEdgeContent(e.id, shapes.edgeContent(e)) }
        allNode.flatMap { it.port }.forEach { p -> shapes.portLabelContent(p)?.let { state.addPortLabelContent(p.id, it) } }
    }
}

/** The id of the frame node added by [toCompoundGraphState] when asked for a frame. */
const val FRAME_NODE_ID = "#frame"

private fun Node.toPort(): GraphLayoutCompoundPort = GraphLayoutCompoundPort(id = id, ports = port.map { it.toPort() })

private fun lowestCommonGraph(a: String, b: String, parentOf: Map<String, String?>, rootId: String): String {
    val ancestorsOfA = generateSequence(a) { parentOf[it] }.toSet()
    return generateSequence(b) { parentOf[it] }.firstOrNull { it in ancestorsOfA } ?: rootId
}
