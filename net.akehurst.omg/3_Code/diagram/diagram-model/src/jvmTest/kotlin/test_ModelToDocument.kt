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
import net.akehurst.language.types.builder.typesDomain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * agl-m2m transforms from a small library model (a test metamodel, below) to a typed [Table] and to a [Document].
 */
class test_ModelToDocument {

    abstract class LibElement {
        var name: String = ""
    }

    class Library : LibElement() {
        var book: List<Book> = emptyList()
    }

    class Book : LibElement() {
        var pages: Long = 0
        var weight: Double = 0.0
        var published: String = ""
        var available: Boolean = true
    }

    private val libTypes = typesDomain("Lib", true) {
        namespace("test.lib") {
            data("LibElement", implementation = LibElement::class) {
                propertyOfWithBinding<LibElement, Any?>(setOf(CMP, VAR, STR), "name", "String", accessor = { s: LibElement -> s.name }, mutator = { s: LibElement, v: Any? -> s.name = v as String })
            }
            data("Library", implementation = Library::class) {
                supertypes("LibElement")
                propertyOfWithBinding<Library, Any?>(setOf(CMP, VAR, STR), "book", "List", accessor = { s: Library -> s.book }, mutator = { _: Library, _: Any? -> }) { typeArgument("Book") }
            }
            data("Book", implementation = Book::class) {
                supertypes("LibElement")
                propertyOfWithBinding<Book, Any?>(setOf(CMP, VAR, STR), "pages", "Integer", accessor = { s: Book -> s.pages }, mutator = { _: Book, _: Any? -> })
                propertyOfWithBinding<Book, Any?>(setOf(CMP, VAR, STR), "weight", "Real", accessor = { s: Book -> s.weight }, mutator = { _: Book, _: Any? -> })
                propertyOfWithBinding<Book, Any?>(setOf(CMP, VAR, STR), "published", "String", accessor = { s: Book -> s.published }, mutator = { _: Book, _: Any? -> })
                propertyOfWithBinding<Book, Any?>(setOf(CMP, VAR, STR), "available", "Boolean", accessor = { s: Book -> s.available }, mutator = { _: Book, _: Any? -> })
            }
        }
    }

    private fun book(n: String, p: Long, w: Double, d: String, a: Boolean) = Book().also { it.name = n; it.pages = p; it.weight = w; it.published = d; it.available = a }

    private val library = Library().also {
        it.name = "Shelf"
        it.book = listOf(
            book("Kotlin", 400, 0.8, "2024-03-01", true),
            book("Models", 95, 0.25, "2019-11-20", false),
            book("Parsing", 1200, 2.0, "2021-06-15", true),
        )
    }

    private fun m2d() = ModelToDiagram(libTypes, listOf("test.lib"), "test.lib" to "LibElement", "src")

    private val idOf: (Any) -> String? = { e -> (e as? LibElement)?.name }

    private val tableTransform = """
        namespace test.tables
        transform LibraryToTable(src: Lib, dgm: Diagram) {
            import-types test.lib
            import-types net.akehurst.omg.diagram

            top relation LibraryToTable {
                pivot n: String
                domain src l: Library { name == n  book == l_books }
                domain dgm t: Table {
                    name == n
                    column == List(
                        'Title',
                        TableColumn(name := 'Pages', kind := 'INTEGER'.toEnum<ColumnKind>()) {},
                        TableColumn(name := 'Weight', kind := 'NUMBER'.toEnum<ColumnKind>(), unit := 'kg') {},
                        TableColumn(name := 'Published', kind := 'DATE'.toEnum<ColumnKind>()) {},
                        TableColumn(name := 'Available', kind := 'BOOLEAN'.toEnum<ColumnKind>()) {}
                    )
                    row == t_rows
                }
                where {
                    relate all BookToRow { src := l_books  dgm := t_rows }
                }
            }

            relation BookToRow {
                domain src b: Book { }
                domain dgm r: TableRow {
                    id == b.diagramId
                    cell == List(b.name, b.pages, b.weight, LocalDate(iso := b.published) {}, b.available)
                }
            }
        }
    """.trimIndent()

    @Test
    fun a_transform_makes_a_typed_table() {
        val res = m2d().transform(tableTransform, listOf(library), idOf)
        println("table m2m issues: ${res.issues}")
        assertEquals(1, res.tables.size, res.issues.toString())
        val t = res.tables[0]
        assertEquals(listOf("Title: TEXT", "Pages: INTEGER", "Weight: NUMBER [kg]", "Published: DATE", "Available: BOOLEAN"), t.column.map { it.toString() })
        val k = t.row.first { it.id == "Kotlin" }
        assertEquals(listOf("Kotlin", 400L, 0.8, LocalDate(2024, 3, 1), true), k.cell)
        assertEquals(emptyList(), t.check())
        assertEquals(listOf("Models", "Kotlin", "Parsing"), t.rowsSortedBy(1).map { it.id })
        assertEquals("2024-03-01", t.text(k, 3))
        assertTrue(res.issues.warnings.isEmpty(), res.issues.toString())
    }

    private val documentTransform = """
        namespace test.documents
        transform LibraryToDocument(src: Lib, dgm: Diagram) {
            import-types test.lib
            import-types net.akehurst.omg.diagram

            top relation LibraryToDocument {
                pivot n: String
                domain src l: Library { name == n  book == l_books }
                domain dgm d: Document {
                    title == n
                    subtitle == 'A catalogue'
                    property == Map(Pair('version', '1.0'), Pair('author', 'test'))
                    block == [
                        TableOfContents { },
                        Section {
                            title == 'Introduction'
                            numbered == false
                            block == [
                                Paragraph {
                                    run == List(
                                        'The library ',
                                        TextRun(text := n) { ref := l.diagramId  style := Set(TextStyle.BOLD) },
                                        ' has these books:'
                                    )
                                },
                                ListBlock { ordered == false  item == li_books }
                            ]
                        },
                        Section {
                            title == 'Books'
                            block == [
                                Section { title == 'Table'  block == [ TableBlock { table == tb  caption == 'The books' } ] },
                                Section { title == 'Chart'  block == [ ChartBlock { table == tb  kind == 'BAR'  categoryColumn == 0  valueColumn == List(1) } ] },
                                Section { title == 'Diagram'  block == [ DiagramBlock { diagram == dg  caption == 'The shelf' } ] }
                            ]
                        }
                    ]
                }
                where {
                    relate all BookToItem { src := l_books  dgm := li_books }
                    relate LibraryToTable { src := l  dgm := tb }
                    relate LibraryToDiagram { src := l  dgm := dg }
                }
            }

            relation BookToItem {
                domain src b: Book { }
                domain dgm i: ListItem { text == b.name }
            }

            relation LibraryToTable {
                domain src l: Library { book == l_books }
                domain dgm t: Table {
                    name == l.name
                    column == List('Title', TableColumn(name := 'Pages', kind := 'INTEGER'.toEnum<ColumnKind>()) {})
                    row == t_rows
                }
                where {
                    relate all BookToRow { src := l_books  dgm := t_rows }
                }
            }

            relation BookToRow {
                domain src b: Book { }
                domain dgm r: TableRow { id == b.diagramId  cell == List(b.name, b.pages) }
            }

            relation LibraryToDiagram {
                domain src l: Library { book == l_books }
                domain dgm g: Diagram { name == l.name  kind == 'Library'  node == g_nodes }
                where {
                    relate all BookToNode { src := l_books  dgm := g_nodes }
                }
            }

            relation BookToNode {
                domain src b: Book { }
                domain dgm n: Node { id == b.diagramId  shape == 'Book'  label == b.name }
            }
        }
    """.trimIndent()

    @Test
    fun a_transform_makes_a_document() {
        val res = m2d().transform(documentTransform, listOf(library), idOf)
        println("document m2m issues: ${res.issues}")
        assertEquals(1, res.documents.size, res.issues.toString())
        val d = res.documents[0]
        assertEquals("Shelf", d.title)
        assertEquals(mapOf("version" to "1.0", "author" to "test"), d.property)
        assertEquals(listOf("TableOfContents", "Section", "Section"), d.block.map { it::class.simpleName })
        assertEquals(listOf("1 Books", "1.1 Table", "1.2 Chart", "1.3 Diagram"), d.sectionNumbers().map { (s, n) -> "$n ${s.title}" })

        val intro = d.block[1] as Section
        val p = intro.block[0] as Paragraph
        assertEquals("The library Shelf has these books:", p.text)
        val linked = p.run[1]
        assertEquals("Shelf", linked.ref)
        assertEquals(setOf(TextStyle.BOLD), linked.style)
        val list = intro.block[1] as ListBlock
        assertEquals(listOf("Kotlin", "Models", "Parsing"), list.item.map { it.text })

        val table = d.allBlock.filterIsInstance<TableBlock>().single().table
        assertEquals(listOf(ColumnKind.TEXT, ColumnKind.INTEGER), table.column.map { it.kind })
        assertEquals(listOf(400L, 95L, 1200L), table.row.map { it.cell[1] })
        val chart = d.allBlock.filterIsInstance<ChartBlock>().single()
        assertTrue(chart.table === table, "the chart shows the same table")
        assertEquals(ChartKind.BAR, chart.kind)
        assertEquals(listOf(1), chart.valueColumn)
        val diagram = d.allBlock.filterIsInstance<DiagramBlock>().single().diagram as Diagram
        assertEquals(listOf("Kotlin", "Models", "Parsing"), diagram.node.map { it.id })
    }

    private val sortedTransform = """
        namespace test.documents
        transform LibraryToSortedDocument(src: Lib, dgm: Diagram) {
            import-types test.lib
            import-types net.akehurst.omg.diagram

            top relation LibraryToDocument {
                pivot n: String
                domain src l: Library { name == n  book == l_books }
                domain dgm d: Document {
                    title == n
                    sortSections == true
                    block == [
                        TableOfContents { },
                        Section {
                            title == 'Books by date'
                            sortKey == '0'
                            sortSections == true
                            block == d_sections
                        },
                        Section { title == 'Table'  sortKey == '1'  block == [ TableBlock { table == tb } ] }
                    ]
                }
                where {
                    relate all BookToSection { src := l_books  dgm := d_sections }
                    relate LibraryToTable { src := l  dgm := tb }
                }
            }

            relation BookToSection {
                domain src b: Book { }
                domain dgm s: Section {
                    id == b.diagramId
                    title == b.name
                    sortKey == b.published
                    block == [ Paragraph { run == List('Published ', TextRun(text := b.published) { style := Set(TextStyle.ITALIC) }) } ]
                }
            }

            relation LibraryToTable {
                domain src l: Library { book == l_books }
                domain dgm t: Table {
                    name == l.name
                    column == List('Title', TableColumn(name := 'Pages', kind := 'INTEGER'.toEnum<ColumnKind>()) {})
                    row == t_rows
                    sortColumn == 1
                    sortDescending == true
                }
                where {
                    relate all BookToRow { src := l_books  dgm := t_rows }
                }
            }

            relation BookToRow {
                domain src b: Book { }
                domain dgm r: TableRow { id == b.diagramId  cell == List(b.name, b.pages) }
            }
        }
    """.trimIndent()

    @Test
    fun a_transform_sorts_the_table_rows_and_the_sections() {
        val res = m2d().transform(sortedTransform, listOf(library), idOf)
        println("sorted m2m issues: ${res.issues}")
        assertEquals(1, res.documents.size, res.issues.toString())
        val d = res.documents[0]

        val table = d.allBlock.filterIsInstance<TableBlock>().single().table
        assertEquals(1, table.sortColumn)
        assertTrue(table.sortDescending)
        assertEquals(listOf("Kotlin", "Models", "Parsing"), table.row.map { it.id }, "as the relation made them")
        assertEquals(listOf("Parsing", "Kotlin", "Models"), table.shownRow.map { it.id }, "by pages, largest first")

        assertEquals(listOf("Kotlin", "Models", "Parsing"), (d.block[1] as Section).block.map { (it as Section).title }, "as the relation made them")
        assertEquals(
            listOf("1 Books by date", "1.1 Models", "1.2 Parsing", "1.3 Kotlin", "2 Table"),
            d.sectionNumbers().map { (s, n) -> "$n ${s.title}" }
        )
        assertEquals(listOf("Books by date", "Models", "Parsing", "Kotlin", "Table"), d.sectionOutline().map { it.first.title })
        val models = d.allBlock.filterIsInstance<Section>().first { it.id == "Models" }
        assertEquals("2019-11-20", models.sortKey)
        assertEquals("Published 2019-11-20", (models.block[0] as Paragraph).text)
        assertEquals(setOf(TextStyle.ITALIC), (models.block[0] as Paragraph).run[1].style)

        // the order survives serialisation
        val json = DiagramModelJson.default
        val copy = json.decodeFromString(Document.serializer(), json.encodeToString(Document.serializer(), d))
        assertEquals(d.sectionNumbers().map { (s, n) -> "$n ${s.title}" }, copy.sectionNumbers().map { (s, n) -> "$n ${s.title}" })
        assertEquals(listOf("Parsing", "Kotlin", "Models"), copy.allBlock.filterIsInstance<TableBlock>().single().table.shownRow.map { it.id })
    }

    private val xyChartTransform = """
        namespace test.documents
        transform LibraryToXyChart(src: Lib, dgm: Diagram) {
            import-types test.lib
            import-types net.akehurst.omg.diagram

            top relation LibraryToDocument {
                pivot n: String
                domain src l: Library { name == n }
                domain dgm d: Document {
                    title == n
                    block == [ ChartBlock { table == tb  kind == 'XY'  categoryColumn == 1  valueColumn == List(2, 3)  caption == 'Pages and weight by date' } ]
                }
                where {
                    relate LibraryToTable { src := l  dgm := tb }
                }
            }

            relation LibraryToTable {
                domain src l: Library { book == l_books }
                domain dgm t: Table {
                    name == l.name
                    column == List(
                        'Title',
                        TableColumn(name := 'Published', kind := 'DATE'.toEnum<ColumnKind>()) {},
                        TableColumn(name := 'Pages', kind := 'INTEGER'.toEnum<ColumnKind>()) {},
                        TableColumn(name := 'Weight', kind := 'NUMBER'.toEnum<ColumnKind>(), unit := 'kg') {}
                    )
                    row == t_rows
                }
                where {
                    relate all BookToRow { src := l_books  dgm := t_rows }
                }
            }

            relation BookToRow {
                domain src b: Book { }
                domain dgm r: TableRow { id == b.diagramId  cell == List(b.name, LocalDate(iso := b.published) {}, b.pages, b.weight) }
            }
        }
    """.trimIndent()

    @Test
    fun a_transform_makes_an_xy_chart() {
        val res = m2d().transform(xyChartTransform, listOf(library), idOf)
        println("xy chart m2m issues: ${res.issues}")
        assertEquals(1, res.documents.size, res.issues.toString())
        val chart = res.documents[0].allBlock.filterIsInstance<ChartBlock>().single()
        assertEquals(ChartKind.XY, chart.kind)
        assertEquals(1, chart.categoryColumn)
        assertEquals(listOf(2, 3), chart.valueColumn)
        assertEquals(ColumnKind.DATE, chart.table.column[chart.categoryColumn].kind)
        assertTrue(chart.isCategoryColumnValid)
        // each row is one point: x = the date, one y value per series
        assertEquals(LocalDate(2019, 11, 20), chart.table.value(chart.table.row.first { it.id == "Models" }, 1))
        assertEquals(emptyList(), chart.table.check())
    }

    @Test
    fun the_x_column_of_an_xy_chart_must_be_numeric_or_a_date() {
        val t = Table().also {
            it.column = ColumnKind.entries.map { k -> TableColumn().also { c -> c.name = k.name; c.kind = k } }
        }
        val valid = ColumnKind.entries.filter { k ->
            ChartBlock().also { c -> c.table = t; c.kind = ChartKind.XY; c.categoryColumn = k.ordinal }.isCategoryColumnValid
        }
        assertEquals(listOf(ColumnKind.NUMBER, ColumnKind.INTEGER, ColumnKind.DATE, ColumnKind.DATETIME), valid)
        // other kinds take any column as categories
        assertTrue(ChartBlock().also { c -> c.table = t; c.kind = ChartKind.BAR; c.categoryColumn = ColumnKind.TEXT.ordinal }.isCategoryColumnValid)
        assertTrue(!ChartBlock().also { c -> c.table = t; c.kind = ChartKind.BAR; c.categoryColumn = t.column.size }.isCategoryColumnValid)
    }
}
