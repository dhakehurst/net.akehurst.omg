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
 * A generic document, e.g. a specification or a report, whose whole content is made by an agl-m2m transform.
 * It holds only structure: page layout, section numbering and the table of contents are done by the view
 * (see `DocumentModelView`). Like the diagram model it knows nothing of the modelling language: the [DiagramElement.id]
 * of a block, and the [TextRun.ref] of a text run, are the links back to the model elements they are about.
 */
@Serializable
@SerialName("Document")
class Document {
    var title: String = ""
    var subtitle: String? = null

    /** Named texts about the document, e.g. 'version', 'date', 'author', in order. */
    var property: Map<String, String> = emptyMap()

    /** The top level blocks, in the order the transform made them; views show [shownBlock]. */
    var block: List<Block> = emptyList()

    /** When true, the top level sections are shown ordered by their [Section.sortKey] (see [shownBlock]). */
    var sortSections: Boolean = false

    /** The top level blocks in the order they are shown (see [Section.shownBlocks]). */
    val shownBlock: List<Block> get() = Section.shownBlocks(block, sortSections)

    /** All blocks, depth first and in the order they are shown, including those in sections and list items. */
    val allBlock: List<Block> get() = shownBlock.flatMap { it.allBlock }

    /**
     * The number of each numbered section, e.g. "2.3.1", by section (identity), in the order the sections are shown
     * ([shownBlock]). An unnumbered section ([Section.numbered] false) gets no number and neither do the sections in it.
     */
    fun sectionNumbers(): Map<Section, String> {
        val result = LinkedHashMap<Section, String>()
        fun number(prefix: String, blocks: List<Block>) {
            var n = 0
            blocks.filterIsInstance<Section>().forEach { s ->
                if (s.numbered) {
                    n++
                    val num = if (prefix.isEmpty()) "$n" else "$prefix.$n"
                    result[s] = num
                    number(num, s.shownBlock)
                }
            }
        }
        number("", shownBlock)
        return result
    }

    /**
     * The sections in the order they are shown, each with its depth (1 for a top level section); for a table of
     * contents.
     */
    fun sectionOutline(): List<Pair<Section, Int>> = buildList {
        fun walk(blocks: List<Block>, depth: Int) {
            blocks.filterIsInstance<Section>().forEach { s -> add(s to depth); walk(s.shownBlock, depth + 1) }
        }
        walk(shownBlock, 1)
    }
}

/** A part of a [Document]. Its [id] links it to what it shows; [label], [keyword] and [option] are free for views. */
@Serializable
@SerialName("Block")
abstract class Block : DiagramElement() {
    /** This block and the blocks nested in it, depth first. */
    open val allBlock: List<Block> get() = listOf(this)
}

/** A section with a heading [title] and its own [block]s, nested to any depth. */
@Serializable
@SerialName("Section")
class Section : Block() {
    var title: String = ""

    /** false for a section without a number (e.g. a preface); the sections in it are not numbered either. */
    var numbered: Boolean = true

    /** The blocks of this section, in the order the transform made them; views show [shownBlock]. */
    var block: List<Block> = emptyList()

    /**
     * Where this section goes among its sibling sections when its holder (the [Section] or [Document] whose block it
     * is) has `sortSections` true. An agl-m2m relation makes one section per source object but cannot sort, so the
     * transform gives each section a key here. Keys are compared as text (so give numbers the same width, e.g. '007');
     * sections without a key come after those with one.
     */
    var sortKey: String? = null

    /** When true, the sub-sections of this section are shown ordered by their [sortKey] (see [shownBlock]). */
    var sortSections: Boolean = false

    /** The blocks of this section in the order they are shown (see [shownBlocks]). */
    val shownBlock: List<Block> get() = shownBlocks(block, sortSections)

    override val allBlock: List<Block> get() = listOf(this) + shownBlock.flatMap { it.allBlock }

    companion object {
        /** Orders sections by [sortKey] (sections without one last), then by [title]. */
        val SORT_ORDER: Comparator<Section> = compareBy<Section, String?>(nullsLast()) { it.sortKey }.thenBy { it.title }

        /**
         * [blocks] in the order they are shown: as they are when not [sortSections]; else the blocks that are not
         * sections first, in their order, then the sections ordered by [SORT_ORDER] (sections that compare equal keep
         * their order).
         */
        fun shownBlocks(blocks: List<Block>, sortSections: Boolean): List<Block> = when {
            sortSections.not() -> blocks
            else -> {
                val (sections, others) = blocks.partition { it is Section }
                others + sections.map { it as Section }.sortedWith(SORT_ORDER)
            }
        }
    }
}

/** A paragraph of text [run]s. */
@Serializable
@SerialName("Paragraph")
class Paragraph : Block() {
    var run: List<TextRun> = emptyList()

    /** The whole text, without styles. Setting it makes the paragraph one plain run. */
    var text: String
        get() = run.joinToString("") { it.text }
        set(value) {
            run = listOf(TextRun().also { it.text = value })
        }
}

/** How a [TextRun] is drawn; no style (or only PLAIN) is plain text. */
enum class TextStyle { PLAIN, BOLD, ITALIC, CODE }

/**
 * A piece of text with one set of [style]s. [ref] is the id of the model element the text is about (clicking it
 * reports that id); [href] is a link to elsewhere, e.g. a URL.
 */
@Serializable
@SerialName("TextRun")
class TextRun {
    var text: String = ""
    var style: Set<TextStyle> = emptySet()
    var ref: String? = null
    var href: String? = null

    override fun toString(): String = text
}

/** A bulleted ([ordered] false) or numbered list. */
@Serializable
@SerialName("ListBlock")
class ListBlock : Block() {
    var ordered: Boolean = false
    var item: List<ListItem> = emptyList()
    override val allBlock: List<Block> get() = listOf(this) + item.flatMap { i -> i.block.flatMap { it.allBlock } }
}

/** An item of a [ListBlock]: blocks, e.g. paragraphs and nested lists. */
@Serializable
@SerialName("ListItem")
class ListItem {
    var block: List<Block> = emptyList()

    /** Sets the item to one plain paragraph. */
    var text: String
        get() = block.filterIsInstance<Paragraph>().joinToString(" ") { it.text }
        set(value) {
            block = listOf(Paragraph().also { it.text = value })
        }
}

/** A [table] with an optional [caption]. */
@Serializable
@SerialName("TableBlock")
class TableBlock : Block() {
    var table: Table = Table()
    var caption: String? = null
}

/**
 * The kinds of chart a [ChartBlock] can be drawn as.
 * [BAR], [STACKED_BAR], [LINE] and [PIE] plot values against categories; [XY] is an x-y (scatter) chart that plots
 * values against a numeric or time x axis.
 */
enum class ChartKind { BAR, STACKED_BAR, LINE, PIE, XY }

/**
 * A chart of a [table]: the model holds no chart data of its own. Each column in [valueColumn] is a series of values
 * (NUMBER or INTEGER columns). Drawn by a chart renderer that the caller of the view gives.
 *
 * For [ChartKind.BAR], [ChartKind.STACKED_BAR], [ChartKind.LINE] and [ChartKind.PIE], column [categoryColumn] gives
 * the categories (x axis, or pie slices), one per row.
 *
 * For [ChartKind.XY], column [categoryColumn] is the x axis and must be a [ColumnKind.NUMBER], [ColumnKind.INTEGER],
 * [ColumnKind.DATE] or [ColumnKind.DATETIME] column (see [isCategoryColumnValid]); each row is one point, at x = its value in
 * [categoryColumn], with one y value per series.
 *
 * A chart renderer takes the rows in [Table.shownRow] order, so that the order the transform gave the table
 * ([Table.sortColumn]) is also the order of the categories or points.
 */
@Serializable
@SerialName("ChartBlock")
class ChartBlock : Block() {
    var table: Table = Table()
    var kind: ChartKind = ChartKind.BAR
    var categoryColumn: Int = 0
    var valueColumn: List<Int> = emptyList()
    var caption: String? = null

    companion object {
        /** The [ColumnKind]s that the x column ([categoryColumn]) of an [ChartKind.XY] chart may have. */
        val XY_X_COLUMN_KINDS: Set<ColumnKind> = setOf(ColumnKind.NUMBER, ColumnKind.INTEGER, ColumnKind.DATE, ColumnKind.DATETIME)
    }

    /**
     * Whether [categoryColumn] fits [kind]: it must be a column of [table], and for [ChartKind.XY] one of
     * [XY_X_COLUMN_KINDS].
     */
    val isCategoryColumnValid: Boolean
        get() = categoryColumn in table.column.indices &&
                (kind != ChartKind.XY || table.column[categoryColumn].kind in XY_X_COLUMN_KINDS)
}

/**
 * A diagram: any diagram model object, e.g. a [Diagram], [Ladder] or [Tree], or an object of another
 * diagram module, drawn by a renderer registered with the view.
 */
@Serializable
@SerialName("DiagramBlock")
class DiagramBlock : Block() {
    @Serializable(with = DiagramContentSerializer::class)
    var diagram: Any? = null
    var caption: String? = null
}

/** A table of contents, made by the view from the sections. */
@Serializable
@SerialName("TableOfContents")
class TableOfContents : Block()

/** Starts a new page when the document is printed; nothing on screen. */
@Serializable
@SerialName("PageBreak")
class PageBreak : Block()
