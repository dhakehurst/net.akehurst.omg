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

import net.akehurst.language.types.builder.typesDomain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Edges made without an id get one from their ends and label; duplicates are reported. */
class test_EdgeIds {

    private fun edge(source: String, target: String, label: String = "", id: String = "") = Edge().also {
        it.id = id; it.sourceId = source; it.targetId = target; it.label = label
    }

    private fun node(id: String) = Node().also { it.id = id }

    @Test
    fun an_edge_without_an_id_derives_one_from_its_ends_and_label() {
        assertEquals("a-owns->b", edge("a", "b", "owns").id)
        assertEquals("a->b", edge("a", "b").id)
        assertEquals("e1", edge("a", "b", "owns", id = "e1").id, "a given id is kept")
    }

    @Test
    fun the_derived_id_follows_the_ends_and_label_set_after_creation() {
        val e = Edge()
        e.sourceId = "a"
        e.label = "x"
        e.targetId = "b"
        assertEquals("a-x->b", e.id)
    }

    @Test
    fun an_edge_may_end_on_an_edge_with_a_derived_id() {
        val d = Diagram().apply {
            node = listOf(node("a"), node("b"), node("note"))
            edge = listOf(edge("a", "b", "owns"), edge("note", "a-owns->b", "anchor"))
        }
        assertEquals(2, d.edgesWithEnds(d.allNode.map { it.id }.toSet()).first.size)
    }

    @Test
    fun duplicate_derived_ids_are_reported_not_merged() {
        val d = Diagram().apply {
            node = listOf(node("a"), node("b"))
            edge = listOf(edge("a", "b", "owns"), edge("a", "b", "owns"), edge("a", "b", "uses"), edge("b", "a", "owns"))
        }
        assertEquals(4, d.edge.size)
        assertEquals(mapOf("a-owns->b" to 2), d.duplicateIds())
    }

    @Test
    fun derived_ids_survive_serialisation() {
        val d = Diagram().apply {
            node = listOf(node("a"), node("b"))
            edge = listOf(edge("a", "b", "owns"))
        }
        val json = DiagramModelJson.default
        val copy = json.decodeFromString(Diagram.serializer(), json.encodeToString(Diagram.serializer(), d))
        assertEquals("a-owns->b", copy.edge[0].id)
    }

    // --- in a transform ---

    abstract class ShelfElement {
        var name: String = ""
    }

    class Shelf : ShelfElement() {
        var book: List<Book> = emptyList()
    }

    class Book : ShelfElement()

    private val shelfTypes = typesDomain("Shelf", true) {
        namespace("test.shelf") {
            data("ShelfElement", implementation = ShelfElement::class) {
                propertyOfWithBinding<ShelfElement, Any?>(setOf(CMP, VAR, STR), "name", "String", accessor = { s: ShelfElement -> s.name }, mutator = { _: ShelfElement, _: Any? -> })
            }
            data("Shelf", implementation = Shelf::class) {
                supertypes("ShelfElement")
                propertyOfWithBinding<Shelf, Any?>(setOf(CMP, VAR, STR), "book", "List", accessor = { s: Shelf -> s.book }, mutator = { _: Shelf, _: Any? -> }) { typeArgument("Book") }
            }
            data("Book", implementation = Book::class) {
                supertypes("ShelfElement")
            }
        }
    }

    /** one node per book and one edge per book, from [edgeSource] to the book, labelled [edgeLabel] */
    private fun transform(edgeSource: String, edgeLabel: String) = """
        namespace test.edges
        transform ShelfToDiagram(src: Shelf, dgm: Diagram) {
            import-types test.shelf
            import-types net.akehurst.omg.diagram

            top relation ShelfToDiagram {
                pivot n: String
                domain src s: Shelf { name == n  book == s_books }
                domain dgm d: Diagram {
                    name == n
                    node == d_nodes
                    edge == d_edges
                }
                where {
                    relate all BookToNode { src := s_books  dgm := d_nodes }
                    relate all BookToEdge { src := s_books  dgm := d_edges }
                }
            }

            relation BookToNode {
                domain src b: Book { }
                domain dgm n: Node { id == b.diagramId  label == b.name }
            }

            relation BookToEdge {
                domain src b: Book { }
                domain dgm e: Edge { sourceId == $edgeSource  targetId == b.diagramId  label == '$edgeLabel' }
            }
        }
    """.trimIndent()

    private fun book(n: String) = Book().also { it.name = n }
    private val shelf = Shelf().also { it.name = "Shelf"; it.book = listOf(book("Kotlin"), book("Models")) }

    private fun m2d() = ModelToDiagram(shelfTypes, listOf("test.shelf"), "test.shelf" to "ShelfElement", "src")

    private val idOf: (Any) -> String? = { e -> (e as? ShelfElement)?.name }

    @Test
    fun a_transform_need_not_give_edge_ids() {
        // each book has an edge to itself
        val res = m2d().transform(transform("b.diagramId", "self"), listOf(shelf), idOf)
        println("edge id m2m issues: ${res.issues}")
        assertEquals(1, res.diagrams.size, res.issues.toString())
        val d = res.diagrams[0]
        assertEquals(listOf("Kotlin-self->Kotlin", "Models-self->Models"), d.edge.map { it.id }.sorted())
        assertTrue(res.issues.errors.isEmpty(), res.issues.toString())
    }

    @Test
    fun a_transform_that_makes_edges_with_the_same_ends_and_label_is_told() {
        // each book makes an edge from 'Kotlin' to 'Kotlin' labelled 'same'
        val res = m2d().transform(transform("'Kotlin'", "same").replace("targetId == b.diagramId", "targetId == 'Kotlin'"), listOf(shelf), idOf)
        println("duplicate edge id m2m issues: ${res.issues}")
        assertEquals(1, res.diagrams.size, res.issues.toString())
        assertEquals(2, res.diagrams[0].edge.size, "both edges are kept")
        val errors = res.issues.errors.map { it.message }
        assertEquals(listOf("Diagram 'Shelf': 2 elements have the id 'Kotlin-same->Kotlin'"), errors)
    }
}
