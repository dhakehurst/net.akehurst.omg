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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import net.akehurst.omg.diagram.Block
import net.akehurst.omg.diagram.ChartBlock
import net.akehurst.omg.diagram.Document
import net.akehurst.omg.diagram.ListBlock
import net.akehurst.omg.diagram.Section
import net.akehurst.omg.diagram.TableBlock

/** One item of a [LazyDocumentModelView]. */
sealed class DocumentLazyItem {
    /** The document's title, subtitle and properties (only when it has any). */
    data object Header : DocumentLazyItem()

    /** The heading of a [section]; its blocks are the items that follow. [depth] is 1 for a top level section. */
    class Heading(val section: Section, val depth: Int) : DocumentLazyItem()

    /** A block that is not a section, with everything nested in it (e.g. the blocks of a list's items). */
    class Content(val block: Block, val depth: Int) : DocumentLazyItem()
}

/**
 * A [Document] cut into the items of a [LazyDocumentModelView]: the header, then, depth first, one item per section
 * heading and one per other block. Finds the item of an element by its id, to scroll to it (see [scrollToElement]).
 *
 * The ids found are those of the blocks (a block nested in a list item gives its list's item) and of the rows of
 * table blocks (they give their table's item). When an id is used more than once, the first use wins.
 * Make it once per document (e.g. `remember(document) { DocumentLazyItems(document) }`) and give the same object to
 * the view and to [scrollToElement]. The document's blocks must not change while it is in use.
 */
class DocumentLazyItems(val document: Document) {

    val items: List<DocumentLazyItem>
    private val indexById: Map<String, Int>
    private val indexBySection: List<Pair<Section, Int>>

    init {
        val list = mutableListOf<DocumentLazyItem>()
        val byId = mutableMapOf<String, Int>()
        val bySection = mutableListOf<Pair<Section, Int>>()
        fun id(id: String, index: Int) {
            if (id.isNotEmpty() && id !in byId) byId[id] = index
        }

        fun walk(blocks: List<Block>, depth: Int) {
            blocks.forEach { b ->
                val index = list.size
                when (b) {
                    is Section -> {
                        list.add(DocumentLazyItem.Heading(b, depth))
                        bySection.add(b to index)
                        id(b.id, index)
                        walk(b.shownBlock, depth + 1)
                    }

                    else -> {
                        list.add(DocumentLazyItem.Content(b, depth))
                        b.allBlock.forEach { id(it.id, index) }
                        when (b) {
                            is TableBlock -> b.table.shownRow.forEach { id(it.id, index) }
                            is ListBlock -> b.allBlock.filterIsInstance<TableBlock>().forEach { t -> t.table.shownRow.forEach { id(it.id, index) } }
                            else -> Unit
                        }
                    }
                }
            }
        }
        if (document.hasHeader) list.add(DocumentLazyItem.Header)
        walk(document.shownBlock, 1)
        items = list
        indexById = byId
        indexBySection = bySection
    }

    /** The index of the item that shows the element with [id] (a block or a table row), or null when there is none. */
    fun indexOf(id: String): Int? = indexById[id]

    /** The index of the heading item of [section] (by identity), or null when it is not in the document. */
    fun indexOf(section: Section): Int? = indexBySection.firstOrNull { it.first === section }?.second
}

/**
 * Scrolls so that the item showing the element with [id] (see [DocumentLazyItems.indexOf]) is at the top, animated
 * when [animate]. Returns false, without scrolling, when no item shows that id.
 */
suspend fun LazyListState.scrollToElement(items: DocumentLazyItems, id: String, animate: Boolean = true): Boolean {
    val index = items.indexOf(id) ?: return false
    if (animate) animateScrollToItem(index) else scrollToItem(index)
    return true
}

/**
 * Shows a [Document] like [DocumentModelView], but in a [LazyColumn] that composes only the items on screen, so a long
 * document (e.g. hundreds of sections) shows quickly and scrolls. The items are given by [items]: one per section
 * heading and one per other block (a list, table, chart or diagram is one item).
 *
 * The view scrolls itself: give it a bounded height and do not put it in a vertically scrolling parent.
 * Give [state] to control the scrolling, e.g. `state.scrollToElement(items, id)` to show a section or a search hit;
 * use the same [items] for the view and for the scrolling. When [tocNavigates], clicking an entry of a
 * [net.akehurst.omg.diagram.TableOfContents] scrolls to its section.
 * [diagrams], [chart], [onElementClick], [pageBreak] and [colors] are as for [DocumentModelView].
 */
@Composable
fun LazyDocumentModelView(
    document: Document,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    items: DocumentLazyItems = remember(document) { DocumentLazyItems(document) },
    diagrams: DocumentDiagramRenderer = DocumentDiagramRenderer { null },
    chart: (@Composable (ChartBlock) -> Unit)? = null,
    onElementClick: (id: String) -> Unit = {},
    pageBreak: @Composable () -> Unit = {},
    tocNavigates: Boolean = true,
    colors: DocumentModelColors = DocumentModelDefaults.colors(),
) {
    val numbers = remember(document) { document.sectionNumbers() }
    val scope = rememberCoroutineScope()
    val onSectionClick: ((Section) -> Unit)? = when {
        tocNavigates -> { s -> items.indexOf(s)?.let { i -> scope.launch { state.animateScrollToItem(i) } } }
        else -> null
    }
    val ctx = DocumentViewContext(document, numbers, diagrams, chart, onElementClick, pageBreak, colors, onSectionClick)
    LazyColumn(
        modifier = modifier,
        state = state,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        this.items(
            count = items.items.size,
            contentType = { i ->
                when (val it = items.items[i]) {
                    is DocumentLazyItem.Header -> "Header"
                    is DocumentLazyItem.Heading -> "Heading"
                    is DocumentLazyItem.Content -> it.block::class.simpleName ?: "Block"
                }
            }
        ) { i ->
            when (val it = items.items[i]) {
                is DocumentLazyItem.Header -> DocumentHeader(document)
                is DocumentLazyItem.Heading -> SectionHeading(ctx, it.section, it.depth)
                is DocumentLazyItem.Content -> BlockView(ctx, it.block, it.depth)
            }
        }
    }
}
