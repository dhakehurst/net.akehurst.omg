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
import net.akehurst.omg.diagram.Edge
import net.akehurst.omg.diagram.Node
import androidx.compose.runtime.Composable
import net.akehurst.kotlin.compose.layout.graph.GraphLayoutEdgeContent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class test_DiagramToLayoutGraph {

    private object NoShapes : ShapeRegistry {
        override fun nodeContent(node: Node): @Composable (children: @Composable () -> Unit) -> Unit = { _ -> }
        override fun edgeContent(edge: Edge): GraphLayoutEdgeContent = GraphLayoutEdgeContent()
    }

    private fun node(id: String, vararg child: Node, port: List<Node> = emptyList()) = Node().apply {
        this.id = id; this.label = id; this.child = child.toList(); this.port = port
    }

    private fun edge(id: String, source: String, target: String) = Edge().apply { this.id = id; sourceId = source; targetId = target }

    @Test
    fun nested_nodes_become_nested_graphs_and_an_edge_goes_in_the_innermost_common_graph() {
        val d = Diagram().apply {
            name = "d"
            node = listOf(node("A", node("A1"), node("A2", port = listOf(node("p")))), node("B"))
            edge = listOf(edge("inA", "A1", "p"), edge("top", "A1", "B"))
        }
        val root = d.toCompoundGraphState(NoShapes).root
        assertEquals(setOf("A", "B"), root.nodes.keys)
        assertEquals(setOf("A"), root.children.keys)
        val a = root.children.getValue("A")
        assertEquals(setOf("A1", "A2"), a.nodes.keys)
        assertEquals(listOf("p"), a.nodes.getValue("A2").ports.map { it.id })
        assertEquals(setOf("inA"), a.edges.keys)
        assertEquals(setOf("top"), root.edges.keys)
    }

    @Test
    fun the_same_label_in_two_places_is_fine_when_the_ids_differ() {
        val d = Diagram().apply {
            name = "d"
            node = listOf(node("P1", node("P1.X")), node("P2", node("P2.X")))
            node.flatMap { it.child }.forEach { it.label = "X" }
            edge = listOf(edge("e", "P1.X", "P2.X"))
        }
        val root = d.toCompoundGraphState(NoShapes).root
        assertEquals(setOf("e"), root.edges.keys)
    }

    @Test
    fun duplicate_node_ids_fail() {
        val d = Diagram().apply { name = "d"; node = listOf(node("P1", node("X")), node("P2", node("X"))) }
        val ex = assertFailsWith<IllegalStateException> { d.toCompoundGraphState(NoShapes) }
        assertTrue(ex.message!!.contains("'X'"), ex.message)
    }

    @Test
    fun a_port_id_that_repeats_a_node_id_fails() {
        val d = Diagram().apply { name = "d"; node = listOf(node("A", port = listOf(node("B"))), node("B")) }
        assertFailsWith<IllegalStateException> { d.toCompoundGraphState(NoShapes) }
    }

    @Test
    fun duplicate_edge_ids_fail() {
        val d = Diagram().apply { name = "d"; node = listOf(node("A"), node("B")); edge = listOf(edge("e", "A", "B"), edge("e", "B", "A")) }
        val ex = assertFailsWith<IllegalStateException> { d.toCompoundGraphState(NoShapes) }
        assertTrue(ex.message!!.contains("edge"), ex.message)
    }

    @Test
    fun an_edge_to_an_unknown_node_fails() {
        val d = Diagram().apply { name = "d"; node = listOf(node("A")); edge = listOf(edge("e", "A", "Z")) }
        val ex = assertFailsWith<IllegalStateException> { d.toCompoundGraphState(NoShapes) }
        assertTrue(ex.message!!.contains("'Z'"), ex.message)
    }

    @Test
    fun showOnly_keeps_chosen_nodes_moves_orphans_up_and_drops_edges_to_removed_nodes() {
        val d = Diagram().apply {
            name = "d"
            node = listOf(node("P", node("A", port = listOf(node("a.p"))), node("B")), node("C"))
            edge = listOf(edge("AB", "A", "B"), edge("AC", "a.p", "C"))
        }.showOnly(setOf("A", "C"))
        assertEquals(listOf("A", "C"), d.node.map { it.id })
        assertEquals(listOf("a.p"), d.node[0].port.map { it.id })
        assertEquals(listOf("AC"), d.edge.map { it.id })
    }

    @Test
    fun a_frame_gets_the_ports_and_children_of_the_node_it_stands_for() {
        val d = Diagram().apply {
            name = "d"; frameKind = "class"; frameName = "Car"; frameNodeId = "Car"
            node = listOf(node("Car", node("engine"), node("wheels"), port = listOf(node("ignition"))), node("note"))
            edge = listOf(edge("start", "ignition", "engine"), edge("axle", "engine", "wheels"))
        }
        val root = d.toCompoundGraphState(NoShapes, frame = true).root
        assertEquals(setOf("Car"), root.nodes.keys)
        assertEquals(listOf("ignition"), root.nodes.getValue("Car").ports.map { it.id })
        val inside = root.children.getValue("Car")
        assertEquals(setOf("engine", "wheels", "note"), inside.nodes.keys)
        // an edge from a frame port to a node inside goes in the graph that holds the frame, as for any port of a container
        assertEquals(setOf("start"), root.edges.keys)
        assertEquals(setOf("axle"), inside.edges.keys)
    }

    @Test
    fun without_a_frame_the_frame_node_is_an_ordinary_node() {
        val d = Diagram().apply {
            name = "d"; frameKind = "class"; frameName = "Car"; frameNodeId = "Car"
            node = listOf(node("Car", node("engine"), port = listOf(node("ignition"))))
        }
        val root = d.toCompoundGraphState(NoShapes, frame = false).root
        assertEquals(setOf("Car"), root.nodes.keys)
        assertEquals(listOf("ignition"), root.nodes.getValue("Car").ports.map { it.id })
        assertEquals(setOf("engine"), root.children.getValue("Car").nodes.keys)
    }

    @Test
    fun a_frame_without_a_frame_node_holds_all_nodes() {
        val d = Diagram().apply { name = "d"; frameKind = "pkg"; frameName = "P"; node = listOf(node("A"), node("B")) }
        val root = d.toCompoundGraphState(NoShapes, frame = true).root
        assertEquals(setOf(FRAME_NODE_ID), root.nodes.keys)
        assertEquals(setOf("A", "B"), root.children.getValue(FRAME_NODE_ID).nodes.keys)
    }

    @Test
    fun a_frameNodeId_that_is_not_a_top_level_node_fails() {
        val d = Diagram().apply { name = "d"; frameKind = "class"; frameName = "X"; frameNodeId = "A1"; node = listOf(node("A", node("A1"))) }
        assertFailsWith<IllegalStateException> { d.toCompoundGraphState(NoShapes, frame = true) }
    }

    @Test
    fun showOnly_without_the_frame_node_clears_frameNodeId() {
        val d = Diagram().apply { name = "d"; frameNodeId = "Car"; node = listOf(node("Car", node("engine"))) }.showOnly(setOf("engine"))
        assertEquals("", d.frameNodeId)
        assertEquals(listOf("engine"), d.node.map { it.id })
    }
}
