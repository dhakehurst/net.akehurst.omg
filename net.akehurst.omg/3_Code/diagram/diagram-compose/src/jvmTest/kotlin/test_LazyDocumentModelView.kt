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

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import kotlinx.coroutines.runBlocking
import net.akehurst.omg.diagram.Block
import net.akehurst.omg.diagram.ChartBlock
import net.akehurst.omg.diagram.ColumnKind
import net.akehurst.omg.diagram.Document
import net.akehurst.omg.diagram.ListBlock
import net.akehurst.omg.diagram.ListItem
import net.akehurst.omg.diagram.Paragraph
import net.akehurst.omg.diagram.Section
import net.akehurst.omg.diagram.Table
import net.akehurst.omg.diagram.TableBlock
import net.akehurst.omg.diagram.TableColumn
import net.akehurst.omg.diagram.TableOfContents
import net.akehurst.omg.diagram.TableRow
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * [LazyDocumentModelView] composes only the items on screen of a long document, and scrolls to an element by its id.
 * The images are written to <tmpdir>/lazy-document-view/.
 */
class test_LazyDocumentModelView {

    private val out = File(System.getProperty("java.io.tmpdir"), "lazy-document-view").also { it.mkdirs() }

    private fun para(id: String, text: String) = Paragraph().also { it.id = id; it.text = text }

    /** [n] requirement sections, each with a paragraph and a chart; section 2 also has a list and a table. */
    private fun document(n: Int) = Document().apply {
        title = "Requirements"
        block = listOf(TableOfContents().also { it.id = "toc" }) + (1..n).map { i ->
            Section().also { s ->
                s.id = "req$i"
                s.title = "Requirement $i"
                val blocks = mutableListOf<Block>(
                    para("req$i.text", "The system shall do thing $i."),
                    ChartBlock().also { c -> c.id = "req$i.chart"; c.table = Table() },
                )
                if (i == 2) {
                    blocks += ListBlock().also { l ->
                        l.id = "req2.list"
                        l.item = listOf(ListItem().also { it.block = listOf(para("req2.list.p", "nested")) })
                    }
                    blocks += TableBlock().also { tb ->
                        tb.id = "req2.table"
                        tb.table = Table().also { t ->
                            t.column = listOf(TableColumn("Name"), TableColumn("Value", ColumnKind.INTEGER))
                            t.row = listOf(TableRow().also { r -> r.id = "row1"; r.cell = listOf("a", 1L) })
                        }
                    }
                }
                s.block = blocks
            }
        }
    }

    @Test
    fun items_are_headings_and_blocks_and_find_ids() {
        val items = DocumentLazyItems(document(3))
        val kinds = items.items.map {
            when (it) {
                is DocumentLazyItem.Header -> "H"
                is DocumentLazyItem.Heading -> "S:" + it.section.id + ":" + it.depth
                is DocumentLazyItem.Content -> it.block.id + ":" + it.depth
            }
        }
        assertEquals(
            listOf(
                "H", "toc:1",
                "S:req1:1", "req1.text:2", "req1.chart:2",
                "S:req2:1", "req2.text:2", "req2.chart:2", "req2.list:2", "req2.table:2",
                "S:req3:1", "req3.text:2", "req3.chart:2",
            ), kinds
        )
        assertEquals(5, items.indexOf("req2"))
        assertEquals(6, items.indexOf("req2.text"))
        assertEquals(8, items.indexOf("req2.list.p"), "a block in a list item gives its list")
        assertEquals(9, items.indexOf("row1"), "a table row gives its table")
        assertNull(items.indexOf("nothing"))
        val s3 = assertIs<DocumentLazyItem.Heading>(items.items[10]).section
        assertEquals(10, items.indexOf(s3))
    }

    @Test
    fun only_visible_items_are_composed_and_scroll_to_id() {
        val doc = document(500)
        val items = DocumentLazyItems(doc)
        val state = LazyListState()
        val charts = mutableSetOf<String>()
        ImageComposeScene(600, 400, Density(1f)) {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    LazyDocumentModelView(
                        doc, Modifier.fillMaxSize(), state = state, items = items,
                        chart = { c: ChartBlock -> charts.add(c.id); Text("chart ${c.id}") },
                    )
                }
            }
        }.use { scene ->
            scene.render()
            // the table of contents (500 entries) fills the screen
            assertEquals(0, state.firstVisibleItemIndex)
            assertEquals(emptySet(), charts, "no chart is on screen")

            assertTrue(runBlocking { state.scrollToElement(items, "req1", animate = false) })
            scene.render()
            assertTrue(charts.size in 1..20, "only the charts on screen are composed, not 500: ${charts.size}")
            assertTrue("req1.chart" in charts)

            charts.clear()
            val found = runBlocking { state.scrollToElement(items, "req400", animate = false) }
            assertTrue(found)
            val img = scene.render()
            File(out, "scrolled-to-req400.png").writeBytes(img.encodeToData(EncodedImageFormat.PNG)!!.bytes)
            assertEquals(items.indexOf("req400"), state.firstVisibleItemIndex)
            assertTrue("req400.chart" in charts, charts.toString())
            assertTrue(charts.size in 1..20, "${charts.size}")

            assertEquals(false, runBlocking { state.scrollToElement(items, "nothing", animate = false) })
        }
    }

    @Test
    fun non_lazy_view_still_draws_everything() {
        val doc = document(30)
        val charts = mutableSetOf<String>()
        ImageComposeScene(600, 400, Density(1f)) {
            MaterialTheme {
                DocumentModelView(doc, chart = { c: ChartBlock -> charts.add(c.id); Text("chart ${c.id}") })
            }
        }.use { it.render() }
        assertEquals(30, charts.size)
    }

    @Test
    fun sorted_sections_are_listed_and_numbered_in_their_sort_order() {
        fun sec(title: String, key: String) = Section().also { it.id = title; it.title = title; it.sortKey = key; it.block = listOf(para("$title.p", title)) }
        val doc = Document().apply {
            title = "Sorted"
            sortSections = true
            block = listOf(sec("C", "3"), TableOfContents(), sec("A", "1"), sec("B", "2"))
        }
        val items = DocumentLazyItems(doc)
        assertEquals(listOf("A", "B", "C"), items.items.filterIsInstance<DocumentLazyItem.Heading>().map { it.section.title })
        assertEquals(listOf("1 A", "2 B", "3 C"), doc.sectionNumbers().map { (s, n) -> "$n ${s.title}" })
        val toc = items.items.indexOfFirst { it is DocumentLazyItem.Content && it.block is TableOfContents }
        val firstHeading = items.items.indexOfFirst { it is DocumentLazyItem.Heading }
        assertTrue(toc in 0 until firstHeading, "other blocks come before the sections")
    }
}
