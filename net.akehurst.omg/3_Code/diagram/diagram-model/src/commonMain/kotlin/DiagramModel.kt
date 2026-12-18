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


package net.akehurst.omg.diagram

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * A generic diagram: nodes (some of which contain other nodes) and edges between nodes.
 * It knows nothing about the modelling language. Each element names the shape that draws it,
 * and carries the texts and options that shape needs. A [ShapeRegistry] turns shape names into drawings.
 *
 * The classes are deliberately simple and mutable, so that an agl-m2m transform can create and fill them
 * through [DiagramTypesDomain].
 */
/**
 * A diagram, ladder, tree or table that may be drawn in a frame with a heading in a tab at its top left
 * (UML 2.5.1 Annex A: `[<kind>]<name>[<parameters>]`, e.g. "sd Checkout" or "pkg Shopping";
 * SysML v2.0 8.2.3.26 view-frame: "«view» Name : ViewDefinition").
 * The heading is [frameKind] and [frameName]; both empty means no heading.
 */
interface Framed {
    /** The heading's kind, e.g. 'sd', 'pkg', 'stm' or '«view»'. */
    var frameKind: String

    /** The heading's name (and parameters), e.g. 'Checkout' or 'vehicle : GeneralView'. */
    var frameName: String

    /** The heading text, e.g. "sd Checkout"; empty when there is none. */
    val frameHeading: String get() = listOf(frameKind, frameName).filter { it.isNotEmpty() }.joinToString(" ")

    /**
     * The lines of the info compartment in the frame's top right corner; empty for none.
     * SysML v2.0 8.2.3.26 framed-view: `view-frame-info-compartment-tr`, holding `view-frame-info-contents`
     * (the view's expose, its filter and annotating elements such as comments).
     */
    var frameInfoTopRight: List<String>

    /** As [frameInfoTopRight], for the bottom left corner (`view-frame-info-compartment-bl`). */
    var frameInfoBottomLeft: List<String>

    /** As [frameInfoTopRight], for the bottom right corner (`view-frame-info-compartment-br`). */
    var frameInfoBottomRight: List<String>

    /** The lines of the info compartment in [corner]. */
    fun frameInfo(corner: FrameCorner): List<String> = when (corner) {
        FrameCorner.TOP_RIGHT -> frameInfoTopRight
        FrameCorner.BOTTOM_LEFT -> frameInfoBottomLeft
        FrameCorner.BOTTOM_RIGHT -> frameInfoBottomRight
    }

    /** True when any corner has an info compartment. */
    val hasFrameInfo: Boolean get() = FrameCorner.entries.any { frameInfo(it).isNotEmpty() }
}

/** The corners of a frame that may hold an info compartment (the top left one holds the heading). */
enum class FrameCorner { TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

@Serializable
@SerialName("Diagram")
class Diagram : Framed {

    override var frameKind: String = ""
    override var frameName: String = ""
    override var frameInfoTopRight: List<String> = emptyList()
    override var frameInfoBottomLeft: List<String> = emptyList()
    override var frameInfoBottomRight: List<String> = emptyList()
    /** Shown as the diagram's title. */
    var name: String = ""

    /** The kind of diagram, e.g. 'ClassDiagram'. Used to choose how to lay it out. */
    var kind: String = ""

    /**
     * The id of the top level node that the frame stands for, or empty when the frame stands for no node.
     * UML 2.5.1 Annex A: the frame may be the element the diagram shows, e.g. "class Car" for a composite structure
     * diagram, "stm Door" or "act ProcessOrder"; that element's border elements (ports, entry and exit points,
     * activity parameter nodes) are then drawn on the frame (UML 11.3.4, 14.2.4, 15.2.4).
     * When the diagram is drawn in a frame, that node is drawn as the frame: its children inside the frame,
     * its ports on the frame's border. Drawn without a frame, it is an ordinary node.
     */
    var frameNodeId: String = ""

    /**
     * When true, the frame is drawn as a round-cornered rectangle with only [frameName] at its upper left, no kind
     * and no name tab, instead of the rectangle with the heading in a tab (UML 2.5.1 15.2.4 activity notation and
     * Annex B UMLActivityDiagram::isActivityFrame). The frame still stands for the [frameNodeId] node, if any.
     */
    var frameRounded: Boolean = false

    /** The text drawn in the frame: [frameName] for a [frameRounded] frame, else the [frameHeading]. */
    val frameLabel: String get() = if (frameRounded) frameName else frameHeading

    /** The top level nodes. Nested nodes are in [Node.child]. */
    var node: List<Node> = emptyList()

    /** All edges of the diagram, whatever nodes they connect. */
    var edge: List<Edge> = emptyList()

    /** All nodes, including nested nodes and ports. */
    val allNode: List<Node> get() = node.flatMap { it.allNode }

    /**
     * Keeps only the nodes whose id is in [ids], and the edges between them (or their ports).
     * A kept node keeps its ports and its kept children; a kept node inside a node that is not kept moves up to the
     * nearest kept container (or the top level). When the [frameNodeId] node is not kept, the frame stands for no node.
     * Returns this diagram, changed.
     */
    fun showOnly(ids: Set<String>): Diagram {
        fun keep(nodes: List<Node>): List<Node> = nodes.flatMap { n ->
            val children = keep(n.child)
            when (n.id) {
                in ids -> listOf(n.also { it.child = children })
                else -> children
            }
        }
        node = keep(node)
        if (node.none { it.id == frameNodeId }) frameNodeId = ""
        edge = edgesWithEnds(allNode.map { it.id }.toSet()).first
        return this
    }

    /**
     * The ids that more than one node, port or edge of this diagram has, with how many have each. A diagram can only be
     * drawn when this is empty. Edges made without an id with the same ends and label (see [Edge.derivedId]) show here.
     */
    fun duplicateIds(): Map<String, Int> =
        (allNode.map { it.id } + edge.map { it.id }).groupingBy { it }.eachCount().filterValues { it > 1 }

    /**
     * Splits [edge] into the edges whose ends are all present and the others. An end is present when it is one of
     * [nodeIds] (nodes and ports), or another present edge: an edge may end on an edge, e.g. a comment anchored to a
     * relationship.
     */
    fun edgesWithEnds(nodeIds: Set<String>): Pair<List<Edge>, List<Edge>> {
        val present = nodeIds.toMutableSet()
        var shown = emptyList<Edge>()
        do {
            val before = shown.size
            shown = edge.filter { it.sourceId in present && it.targetId in present }
            present.addAll(shown.map { it.id })
        } while (shown.size != before)
        return shown to edge.filter { it !in shown }
    }
}

/**
 * Something that is drawn and shows (part of) a model element.
 */
@Serializable
@SerialName("DiagramElement")
abstract class DiagramElement {
    /**
     * Unique within the diagram; also used as the layout id. When none is set (empty), the element's [derivedId], if
     * it has one, e.g. an [Edge]'s.
     */
    var id: String = ""
        get() = field.ifEmpty { derivedId() }

    /** The id of this element when none is set; empty by default. */
    protected open fun derivedId(): String = ""

    /** Name of the shape that draws this element, looked up in a [ShapeRegistry]. */
    var shape: String = ""

    /** The main text, usually the element's name. */
    var label: String = ""

    /** Extra texts shown with the label, e.g. keywords and stereotypes. */
    var keyword: List<String> = emptyList()

    /** Shape specific on/off options, e.g. 'abstract', 'dashed'. */
    var option: List<String> = emptyList()
}

/**
 * A node: a box-like shape. A node with [child] nodes is a container. [port] nodes sit on its border.
 */
@Serializable
@SerialName("Node")
class Node : DiagramElement() {
    /** Named lists of texts, e.g. the attributes and operations of a class. */
    var compartment: List<Compartment> = emptyList()

    /** Contained nodes. */
    var child: List<Node> = emptyList()

    /** Nodes on the border of this node. */
    var port: List<Node> = emptyList()

    /** This node and all nodes nested in it, including ports. */
    val allNode: List<Node> get() = listOf(this) + port.flatMap { it.allNode } + child.flatMap { it.allNode }
}

/** A named list of texts in a node. */
@Serializable
@SerialName("Compartment")
class Compartment {
    var name: String = ""
    var item: List<String> = emptyList()
}

/**
 * An edge: a line from the node [sourceId] to the node [targetId], with optional decorations and texts at each end.
 * An edge made without an [id] gets one from its ends and [label] (see [derivedId]), so that a transform that knows only
 * the two ends and the name of the link need not invent one. Two such edges with the same ends and label get the same
 * id: that is reported (see [Diagram.duplicateIds]), not merged.
 */
@Serializable
@SerialName("Edge")
class Edge : DiagramElement() {
    /** `<sourceId>-<label>-><targetId>`, or `<sourceId>-><targetId>` when there is no label. */
    override fun derivedId(): String = when {
        label.isEmpty() -> "$sourceId->$targetId"
        else -> "$sourceId-$label->$targetId"
    }

    /** [Node.id] of the source node (or port). */
    var sourceId: String = ""

    /** [Node.id] of the target node (or port). */
    var targetId: String = ""
    var sourceEnd: EdgeEnd = EdgeEnd()
    var targetEnd: EdgeEnd = EdgeEnd()
}

/** What is drawn at one end of an edge. */
@Serializable
@SerialName("EdgeEnd")
class EdgeEnd {
    /** Name of the symbol at this end, e.g. 'openArrow', 'filledDiamond'; empty for none. */
    var decoration: String = ""

    /** Texts near this end, e.g. role name and multiplicity. */
    var label: List<String> = emptyList()
}
