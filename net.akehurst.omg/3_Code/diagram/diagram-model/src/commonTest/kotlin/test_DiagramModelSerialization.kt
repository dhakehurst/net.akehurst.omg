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

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(kotlin.time.ExperimentalTime::class)
class test_DiagramModelSerialization {

    private val json = DiagramModelJson.default

    private fun row(id: String, vararg v: Any?) = TableRow().also { it.id = id; it.cell = v.toList() }
    private fun para(id: String, vararg runs: TextRun) = Paragraph().also { it.id = id; it.run = runs.toList() }
    private fun tr(text: String, style: Set<TextStyle> = emptySet(), ref: String? = null, href: String? = null) =
        TextRun().also { it.text = text; it.style = style; it.ref = ref; it.href = href }

    private fun section(id: String, title: String, numbered: Boolean = true, vararg blocks: Block) = Section().also {
        it.id = id; it.title = title; it.numbered = numbered; it.block = blocks.toList()
    }

    private fun typedTable() = Table().apply {
        name = "parts"
        kind = "PartTable"
        column = listOf(
            TableColumn("Name"),
            TableColumn("Count", ColumnKind.INTEGER),
            TableColumn("Mass", ColumnKind.NUMBER, "kg"),
            TableColumn("Due", ColumnKind.DATE),
            TableColumn("Changed", ColumnKind.DATETIME),
            TableColumn("Done", ColumnKind.BOOLEAN),
        )
        row = listOf(
            row("a", "alpha", 10L, 2.5, LocalDate(2026, 12, 9), LocalDateTime(2026, 12, 9, 16, 12, 5), true),
            row("b", "beta", 9L, 3.0, LocalDate(2025, 1, 31), kotlin.time.Instant.parse("2026-01-02T03:04:05Z"), false),
            row("c", "gamma", null, 100, null, null, null),
            row("d", "delta", 7, 0.1f, LocalDate(2024, 2, 29), null, true),
        )
    }

    private fun graph() = Diagram().apply {
        name = "Vehicle"
        kind = "ClassDiagram"
        val port = Node().also { it.id = "p1"; it.shape = "Port"; it.label = "power" }
        val inner = Node().also {
            it.id = "n2"; it.shape = "Class"; it.label = "Engine"; it.keyword = listOf("block"); it.option = listOf("abstract")
            it.compartment = listOf(Compartment().also { c -> c.name = "attributes"; c.item = listOf("+ mass: Real") })
            it.port = listOf(port)
        }
        val container = Node().also { it.id = "n1"; it.shape = "Package"; it.label = "Vehicle"; it.child = listOf(inner) }
        val other = Node().also { it.id = "n3"; it.shape = "Class"; it.label = "Battery" }
        node = listOf(container, other)
        edge = listOf(Edge().also {
            it.id = "e1"; it.shape = "Association"; it.label = "supplies"; it.sourceId = "n3"; it.targetId = "p1"
            it.option = listOf("dashed")
            it.sourceEnd = EdgeEnd().also { e -> e.decoration = "filledDiamond"; e.label = listOf("1") }
            it.targetEnd = EdgeEnd().also { e -> e.decoration = "openArrow"; e.label = listOf("engine", "0..*") }
        })
    }

    private fun ladder() = Ladder().apply {
        name = "Start"
        kind = "SequenceDiagram"
        rail = listOf(Rail().also { it.id = "r1"; it.label = "driver" }, Rail().also { it.id = "r2"; it.label = "car" })
        val m1 = Step().also { it.id = "s1"; it.shape = "Message"; it.label = "start()"; it.sourceId = "r1"; it.targetId = "r2" }
        val m2 = Step().also { it.id = "s3"; it.shape = "Reply"; it.sourceId = "r2"; it.targetId = "r1" }
        val alt = Step().also {
            it.id = "s2"; it.shape = "alt"; it.covered = listOf("r1", "r2")
            it.operand = listOf(Operand().also { o -> o.guard = "[ok]"; o.step = listOf(m2) }, Operand().also { o -> o.guard = "[else]" })
        }
        step = listOf(m1, alt)
        bar = listOf(LadderBar().also { it.id = "b1"; it.railId = "r2"; it.startId = "s1"; it.finishId = "s3" })
    }

    private fun document() = Document().apply {
        title = "Vehicle report"
        subtitle = "draft"
        property = linkedMapOf("version" to "1.0", "author" to "someone")
        val chart = ChartBlock().also {
            it.id = "chart"; it.table = typedTable(); it.kind = ChartKind.XY; it.categoryColumn = 3; it.valueColumn = listOf(1, 2); it.caption = "Mass by date"
        }
        val list = ListBlock().also {
            it.id = "list"; it.ordered = true
            it.item = listOf(ListItem().also { i -> i.text = "first" }, ListItem().also { i -> i.block = listOf(para("li2", tr("second", setOf(TextStyle.ITALIC)))) })
        }
        block = listOf(
            TableOfContents().also { it.id = "toc" },
            section(
                "pre", "Preface", false,
                para("p0", tr("unnumbered"))
            ),
            section(
                "s1", "Structure", true,
                para("p1", tr("The "), tr("Engine", setOf(TextStyle.BOLD), ref = "n2"), tr(" is "), tr("documented", setOf(TextStyle.ITALIC, TextStyle.CODE), href = "https://example.org/engine")),
                section("s1.1", "Parts", true, list, TableBlock().also { it.id = "tb"; it.table = typedTable(); it.caption = "Parts" }),
                section("s1.2", "Diagram", true, DiagramBlock().also { it.id = "db1"; it.diagram = graph(); it.caption = "Vehicle" }),
            ),
            PageBreak().also { it.id = "pb" },
            section(
                "s2", "Behaviour", true,
                chart,
                DiagramBlock().also { it.id = "db2"; it.diagram = ladder() },
                DiagramBlock().also { it.id = "db3" },
            ),
        )
    }

    private fun roundTrip(d: Document): Document = json.decodeFromString(Document.serializer(), json.encodeToString(Document.serializer(), d))

    private fun Diagram.text(): String = (allNode.map { n ->
        "${n.id}|${n.shape}|${n.label}|${n.keyword}|${n.option}|${n.compartment.map { it.name to it.item }}|${n.child.map { it.id }}|${n.port.map { it.id }}"
    } + edge.map { e ->
        "${e.id}|${e.shape}|${e.label}|${e.option}|${e.sourceId}->${e.targetId}|${e.sourceEnd.decoration}${e.sourceEnd.label}|${e.targetEnd.decoration}${e.targetEnd.label}"
    }).joinToString("\n")

    private fun Ladder.text(): String = (rail.map { "${it.id}|${it.label}" } +
            allStep.map { s -> "${s.id}|${s.shape}|${s.label}|${s.sourceId}->${s.targetId}|${s.covered}|${s.operand.map { it.guard to it.step.map { x -> x.id } }}" } +
            bar.map { "${it.id}|${it.railId}|${it.startId}|${it.finishId}" }).joinToString("\n")

    @Test
    fun document_round_trip_keeps_structure() {
        val before = document()
        val after = roundTrip(before)

        assertEquals(before.title, after.title)
        assertEquals(before.subtitle, after.subtitle)
        assertEquals(listOf("version", "author"), after.property.keys.toList())
        assertEquals(before.property, after.property)
        assertEquals(before.allBlock.map { it::class to it.id }, after.allBlock.map { it::class to it.id })
        assertEquals(before.sectionNumbers().map { (s, n) -> s.id to n }, after.sectionNumbers().map { (s, n) -> s.id to n })
        assertEquals(listOf("s1" to "1", "s1.1" to "1.1", "s1.2" to "1.2", "s2" to "2"), after.sectionNumbers().map { (s, n) -> s.id to n })
        assertEquals(before.sectionOutline().map { (s, d) -> s.title to d }, after.sectionOutline().map { (s, d) -> s.title to d })
    }

    @Test
    fun paragraph_runs_keep_styles_and_links() {
        val after = roundTrip(document())
        val p = after.allBlock.first { it.id == "p1" } as Paragraph
        assertEquals(listOf("The ", "Engine", " is ", "documented"), p.run.map { it.text })
        assertEquals(listOf(emptySet(), setOf(TextStyle.BOLD), emptySet(), setOf(TextStyle.ITALIC, TextStyle.CODE)), p.run.map { it.style })
        assertEquals(listOf(null, "n2", null, null), p.run.map { it.ref })
        assertEquals("https://example.org/engine", p.run[3].href)
        assertEquals("The Engine is documented", p.text)
    }

    @Test
    fun ordered_list_round_trip() {
        val l = roundTrip(document()).allBlock.first { it.id == "list" } as ListBlock
        assertTrue(l.ordered)
        assertEquals(listOf("first", "second"), l.item.map { it.text })
        assertEquals(setOf(TextStyle.ITALIC), (l.item[1].block[0] as Paragraph).run[0].style)
    }

    @Test
    fun typed_table_round_trip() {
        val before = (document().allBlock.first { it.id == "tb" } as TableBlock).table
        val tb = roundTrip(document()).allBlock.first { it.id == "tb" } as TableBlock
        val after = tb.table
        assertEquals("Parts", tb.caption)
        assertEquals(before.name, after.name)
        assertEquals(before.kind, after.kind)
        assertEquals(before.column.map { it.toString() }, after.column.map { it.toString() })
        assertEquals(before.row.map { it.id }, after.row.map { it.id })
        // same values of the same classes
        assertEquals(before.row.map { it.cell }, after.row.map { it.cell })
        assertEquals(before.row.map { r -> r.cell.map { it?.let { v -> v::class } } }, after.row.map { r -> r.cell.map { it?.let { v -> v::class } } })
        assertEquals(emptyList(), after.check())
        after.column.indices.forEach { c ->
            assertEquals(before.rowsSortedBy(c).map { it.id }, after.rowsSortedBy(c).map { it.id }, "column $c")
            assertEquals(before.rowsSortedBy(c, false).map { it.id }, after.rowsSortedBy(c, false).map { it.id }, "column $c descending")
            assertEquals(before.row.map { before.text(it, c) }, after.row.map { after.text(it, c) }, "column $c text")
        }
    }

    @Test
    fun chart_block_round_trip() {
        val c = roundTrip(document()).allBlock.first { it.id == "chart" } as ChartBlock
        assertEquals(ChartKind.XY, c.kind)
        assertEquals(3, c.categoryColumn)
        assertEquals(listOf(1, 2), c.valueColumn)
        assertEquals("Mass by date", c.caption)
        assertTrue(c.isCategoryColumnValid)
        assertEquals(emptyList(), c.table.check())
    }

    @Test
    fun diagram_block_with_diagram_round_trip() {
        val db = roundTrip(document()).allBlock.first { it.id == "db1" } as DiagramBlock
        val d = assertIs<Diagram>(db.diagram)
        assertEquals("Vehicle", db.caption)
        assertEquals("Vehicle", d.name)
        assertEquals("ClassDiagram", d.kind)
        assertEquals(graph().text(), d.text())
        assertEquals(listOf("n1", "n2", "p1", "n3"), d.allNode.map { it.id })
    }

    @Test
    fun rounded_frame_round_trip() {
        val g = graph().apply { frameKind = "act"; frameName = "Vehicle"; frameNodeId = "n1"; frameRounded = true }
        val doc = Document().apply { block = listOf(DiagramBlock().also { it.id = "db"; it.diagram = g }) }
        val d = assertIs<Diagram>((roundTrip(doc).allBlock.first { it.id == "db" } as DiagramBlock).diagram)
        assertTrue(d.frameRounded)
        assertEquals("Vehicle", d.frameLabel)
        assertEquals("act Vehicle", d.frameHeading)
        assertEquals("n1", d.frameNodeId)
    }

    @Test
    fun sort_keys_round_trip() {
        val t = typedTable().apply { sortColumn = 1; sortDescending = true }
        val inner = section("s", "S", true, section("b", "B").also { it.sortKey = "2" }, section("a", "A").also { it.sortKey = "1" }).also { it.sortSections = true }
        val doc = Document().apply { sortSections = true; block = listOf(inner, TableBlock().also { it.id = "tb"; it.table = t }) }
        val after = roundTrip(doc)
        assertTrue(after.sortSections)
        val t2 = (after.allBlock.first { it.id == "tb" } as TableBlock).table
        assertEquals(1, t2.sortColumn)
        assertTrue(t2.sortDescending)
        assertEquals(t.shownRow.map { it.id }, t2.shownRow.map { it.id })
        assertEquals(listOf("1 S", "1.1 A", "1.2 B"), after.sectionNumbers().map { (s, n) -> "$n ${s.title}" })
    }

    @Test
    fun derived_edge_id_round_trip() {
        val g = Diagram().apply {
            node = listOf(Node().also { it.id = "a" }, Node().also { it.id = "b" })
            edge = listOf(Edge().also { it.sourceId = "a"; it.targetId = "b"; it.label = "owns" })
        }
        val doc = Document().apply { block = listOf(DiagramBlock().also { it.id = "db"; it.diagram = g }) }
        val d = assertIs<Diagram>((roundTrip(doc).allBlock.first { it.id == "db" } as DiagramBlock).diagram)
        assertEquals("a-owns->b", d.edge[0].id)
    }

    @Test
    fun diagram_block_with_ladder_round_trip() {
        val after = roundTrip(document())
        val l = assertIs<Ladder>((after.allBlock.first { it.id == "db2" } as DiagramBlock).diagram)
        assertEquals("SequenceDiagram", l.kind)
        assertEquals(ladder().text(), l.text())
        assertNull((after.allBlock.first { it.id == "db3" } as DiagramBlock).diagram)
    }

    @Test
    fun tree_and_table_as_diagram_round_trip() {
        val tree = Tree().apply {
            name = "Containment"; kind = "ContainmentTree"
            item = listOf(TreeItem().also { it.id = "t1"; it.label = "Vehicle"; it.child = listOf(TreeItem().also { c -> c.id = "t2"; c.label = "Engine"; c.shape = "Class" }) })
        }
        val doc = Document().apply {
            block = listOf(DiagramBlock().also { it.diagram = tree }, DiagramBlock().also { it.diagram = typedTable() })
        }
        val after = roundTrip(doc)
        val t = assertIs<Tree>((after.block[0] as DiagramBlock).diagram)
        assertEquals(listOf("t1:Vehicle", "t2:Engine"), t.allItem.map { "${it.id}:${it.label}" })
        assertEquals("Class", t.allItem[1].shape)
        val tb = assertIs<Table>((after.block[1] as DiagramBlock).diagram)
        assertEquals(emptyList(), tb.check())
    }

    @Serializable
    class OtherDiagram {
        var title: String = ""
    }

    class UnknownDiagram {
        override fun toString(): String = "unknown"
    }

    @Test
    fun unregistered_diagram_object_fails_naming_its_class() {
        val doc = Document().apply { block = listOf(DiagramBlock().also { it.diagram = UnknownDiagram() }) }
        val e = assertFailsWith<SerializationException> { json.encodeToString(Document.serializer(), doc) }
        assertTrue(e.message!!.contains("UnknownDiagram"), e.message)
    }

    @Test
    fun caller_registers_own_diagram_object() {
        val j = DiagramModelJson.json(SerializersModule { polymorphic(Any::class) { subclass(OtherDiagram.serializer()) } })
        val doc = Document().apply { block = listOf(DiagramBlock().also { it.diagram = OtherDiagram().also { o -> o.title = "mine" } }) }
        val after = j.decodeFromString(Document.serializer(), j.encodeToString(Document.serializer(), doc))
        assertEquals("mine", assertIs<OtherDiagram>((after.block[0] as DiagramBlock).diagram).title)
    }

    @Test
    fun unsupported_cell_value_fails_naming_its_class() {
        val t = Table().apply { column = listOf(TableColumn("x")); row = listOf(row("r", UnknownDiagram())) }
        val e = assertFailsWith<SerializationException> { json.encodeToString(Table.serializer(), t) }
        assertTrue(e.message!!.contains("UnknownDiagram"), e.message)
    }
}
