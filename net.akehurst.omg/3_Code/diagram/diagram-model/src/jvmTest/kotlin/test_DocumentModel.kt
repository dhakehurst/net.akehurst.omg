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

import kotlin.test.Test
import kotlin.test.assertEquals

class test_DocumentModel {

    private fun section(title: String, vararg block: Block, numbered: Boolean = true) = Section().also {
        it.title = title; it.numbered = numbered; it.block = block.toList()
    }

    @Test
    fun sections_are_numbered_by_nesting_and_unnumbered_sections_are_skipped() {
        val d = Document().apply {
            block = listOf(
                section("Preface", section("Inside preface"), numbered = false),
                section("One", Paragraph().also { it.text = "p" }, section("One.One"), section("One.Two", section("Deep"))),
                TableOfContents(),
                section("Two"),
            )
        }
        val n = d.sectionNumbers().map { (s, num) -> "$num ${s.title}" }
        assertEquals(listOf("1 One", "1.1 One.One", "1.2 One.Two", "1.2.1 Deep", "2 Two"), n)
        assertEquals(
            listOf("Preface" to 1, "Inside preface" to 2, "One" to 1, "One.One" to 2, "One.Two" to 2, "Deep" to 3, "Two" to 1),
            d.sectionOutline().map { (s, depth) -> s.title to depth }
        )
    }

    private fun keyed(title: String, key: String?, vararg block: Block) = section(title, *block).also { it.sortKey = key }

    @Test
    fun sections_are_not_sorted_unless_the_holder_says_so() {
        val d = Document().apply { block = listOf(keyed("B", "2"), keyed("A", "1")) }
        assertEquals(listOf("1 B", "2 A"), d.sectionNumbers().map { (s, n) -> "$n ${s.title}" })
    }

    @Test
    fun sorted_sections_are_shown_numbered_and_outlined_by_sort_key_then_title() {
        val intro = Paragraph().also { it.text = "intro" }
        val toc = TableOfContents()
        val inner = keyed("Inner", "b",
            keyed("z", "2"),
            Paragraph().also { it.text = "p" },
            keyed("y", "1"),
            keyed("x", "1"),
        ).also { it.sortSections = true }
        val d = Document().apply {
            sortSections = true
            block = listOf(
                keyed("No key", null),
                intro,
                inner,
                keyed("First", "a"),
                toc,
            )
        }
        // blocks that are not sections keep their order, before the sections
        assertEquals(listOf("Paragraph", "TableOfContents", "Section", "Section", "Section"), d.shownBlock.map { it::class.simpleName })
        assertEquals(listOf("First", "Inner", "No key"), d.shownBlock.filterIsInstance<Section>().map { it.title })
        assertEquals(listOf("Paragraph", "Section", "Section", "Section"), inner.shownBlock.map { it::class.simpleName })
        // equal keys are ordered by title; no key last
        assertEquals(
            listOf("1 First", "2 Inner", "2.1 x", "2.2 y", "2.3 z", "3 No key"),
            d.sectionNumbers().map { (s, n) -> "$n ${s.title}" }
        )
        assertEquals(
            listOf("First" to 1, "Inner" to 1, "x" to 2, "y" to 2, "z" to 2, "No key" to 1),
            d.sectionOutline().map { (s, depth) -> s.title to depth }
        )
        assertEquals(listOf("Paragraph", "TableOfContents", "Section", "Section", "Paragraph", "Section", "Section", "Section", "Section"), d.allBlock.map { it::class.simpleName })
        assertEquals(listOf("No key", "intro", "Inner", "First", "toc"), d.block.map { (it as? Section)?.title ?: (it as? Paragraph)?.text ?: "toc" }, "the blocks as made are unchanged")
    }

    @Test
    fun allBlock_reaches_into_sections_and_list_items() {
        val p = Paragraph().also { it.text = "in a list" }
        val d = Document().apply {
            block = listOf(section("S", ListBlock().also { l -> l.item = listOf(ListItem().also { it.block = listOf(p) }) }))
        }
        assertEquals(listOf("Section", "ListBlock", "Paragraph"), d.allBlock.map { it::class.simpleName })
    }

    @Test
    fun paragraph_text_is_one_plain_run() {
        val p = Paragraph().also { it.text = "hello" }
        assertEquals(1, p.run.size)
        assertEquals(emptySet(), p.run[0].style)
        assertEquals("hello", p.text)
    }
}
