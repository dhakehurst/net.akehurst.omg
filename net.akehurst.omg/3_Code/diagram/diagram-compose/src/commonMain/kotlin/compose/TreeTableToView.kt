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

import net.akehurst.omg.diagram.Table
import net.akehurst.omg.diagram.TableRow
import net.akehurst.omg.diagram.Tree
import net.akehurst.omg.diagram.TreeItem
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.akehurst.kotlin.compose.components.table.TableState
import net.akehurst.kotlin.compose.components.table.TableView
import net.akehurst.kotlin.compose.components.tree.TreeViewNode

/** Draws the items of a [Tree] by their shape names. */
fun interface TreeShapeRegistry {
    fun itemContent(item: TreeItem): @Composable () -> Unit
}

/**
 * Shows each item as a small symbol, chosen by [iconOf], followed by its keywords and label, e.g. “▭ «Class» Car”.
 * Language shape registries give [iconOf] a mapping from their item shapes to [TreeIcon]s.
 */
fun IconTreeShapes(iconOf: (TreeItem) -> TreeIcon) = TreeShapeRegistry { item ->
    {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TreeIconView(iconOf(item))
            Spacer(Modifier.width(4.dp))
            val text = (item.keyword.map { "«$it»" } + item.label).joinToString(" ")
            Text(text = text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Shows each item as its keywords and label on one line, e.g. “«Class» Car”. */
val PlainTreeShapes = TreeShapeRegistry { item ->
    {
        val text = (item.keyword.map { "«$it»" } + item.label).joinToString(" ")
        Text(text = text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Converts this tree to the nodes of the components TreeView (put them in a TreeViewStateHolder with updateItems).
 * Each node's id is the path of item ids from the top, so items need only differ from their siblings;
 * an item with a blank or repeated id is given its shape and position instead. The [TreeItem] is in the node's data as "item".
 */
fun Tree.toTreeViewNodes(shapes: TreeShapeRegistry = PlainTreeShapes): List<TreeViewNode> {
    fun nodes(parentPath: String, items: List<TreeItem>): List<TreeViewNode> {
        val used = mutableSetOf<String>()
        return items.mapIndexed { i, item ->
            val local = item.id.takeIf { it.isNotBlank() && used.add(it) } ?: "${item.shape}[$i]"
            val path = if (parentPath.isEmpty()) local else "$parentPath/$local"
            TreeViewNode(path).also { n ->
                n.content = shapes.itemContent(item)
                n.hasChildren = item.child.isNotEmpty()
                n.data["item"] = item
                val children = nodes(path, item.child)
                n.children.update { children }
            }
        }
    }
    return nodes("", item)
}

/**
 * The colours of a [TableModelView]. [headerText] and [bodyText] may be [Color.Unspecified]: the text then takes the
 * current content colour. [bodyBackground] [Color.Unspecified] draws no background behind the rows.
 * Get the defaults, taken from the current `MaterialTheme`, with [TableModelDefaults.colors].
 */
@Immutable
data class TableModelColors(
    val headerBackground: Color,
    val headerText: Color,
    val headerLine: Color,
    val border: Color,
    val bodyBackground: Color,
    val bodyText: Color,
)

/** Defaults of [TableModelView]. */
object TableModelDefaults {
    /**
     * Colours from the current `MaterialTheme`, so the table can be read in light and dark themes: the header is
     * `surfaceVariant` with `onSurfaceVariant` text, the line under it `outline`, the cell borders `outlineVariant`.
     * The rows have no background of their own and their text takes the current content colour (in a `Surface`,
     * its content colour, e.g. `onSurface`).
     */
    @Composable
    fun colors(
        headerBackground: Color = MaterialTheme.colorScheme.surfaceVariant,
        headerText: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        headerLine: Color = MaterialTheme.colorScheme.outline,
        border: Color = MaterialTheme.colorScheme.outlineVariant,
        bodyBackground: Color = Color.Unspecified,
        bodyText: Color = Color.Unspecified,
    ) = TableModelColors(headerBackground, headerText, headerLine, border, bodyBackground, bodyText)
}

/**
 * Shows this table with the components TableView: a header row of the column headings (with a thick line
 * under it), then one row per [TableRow]. Each column is as wide as its widest text; NUMBER and INTEGER columns are
 * right aligned. Cells show [Table.text]. The [colors] default to the current `MaterialTheme`
 * (see [TableModelDefaults.colors]).
 * When [sortable], clicking a heading sorts the rows by that column's values (again: the other way round; a third time:
 * the table's own order, [Table.shownRow]). [onRowClick] is called with a clicked row (its id is the link to what it shows).
 * [cell] draws one cell; by default its text.
 * When [lazy], only the rows on screen are composed and the rows scroll under a header that stays in place: give the
 * table a bounded height (e.g. `Modifier.height(..)`, `fillMaxSize()` or a `weight`), and do not put it in a
 * vertically scrolling parent. When not [lazy] (the default) every row is composed and the table is as tall as its rows,
 * e.g. for a table in a scrolling document.
 */
@Composable
fun TableModelView(
    table: Table,
    modifier: Modifier = Modifier,
    sortable: Boolean = true,
    lazy: Boolean = false,
    colors: TableModelColors = TableModelDefaults.colors(),
    onRowClick: ((TableRow) -> Unit)? = null,
    cell: @Composable (row: TableRow, column: Int, text: String) -> Unit = { _, _, text -> Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis) },
) {
    val state = remember(table, lazy) { TableState(isLazy = lazy) }
    // column to sort by (or null) and the direction
    var sort by remember(table) { mutableStateOf<Pair<Int, Boolean>?>(null) }
    val rows = sort?.let { (c, asc) -> table.rowsSortedBy(c, asc) } ?: table.shownRow
    val cellPadding = 6.dp
    val cellModifier = Modifier.border(1.dp, colors.border).padding(horizontal = cellPadding, vertical = 2.dp)
    // each column is as wide as its widest text (heading or cell), not an equal share of the width
    val measurer = rememberTextMeasurer()
    val headerStyle = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
    val bodyStyle = LocalTextStyle.current
    val density = LocalDensity.current
    // the mark shows the clicked sort, else the table's own (Table.sortColumn)
    val modelSort = table.sortColumn?.takeIf { it in table.column.indices }?.let { it to !table.sortDescending }
    val sortMark = { i: Int -> (sort ?: modelSort)?.takeIf { it.first == i }?.let { if (it.second) " ▲" else " ▼" } ?: "" }
    val columnWidths = remember(table, headerStyle, bodyStyle, density) {
        table.column.indices.map { i ->
            val texts = table.row.map { table.text(it, i) }
            val widest = maxOf(
                measurer.measure(table.column[i].heading + " ▲", headerStyle).size.width,
                texts.maxOfOrNull { measurer.measure(it, bodyStyle).size.width } ?: 0
            )
            with(density) { widest.toDp() } + cellPadding * 2 + 2.dp
        }
    }
    val bodyContentColor = colors.bodyText.takeOrElse { LocalContentColor.current }
    TableView(
        state,
        tableModifier = modifier,
        headerModifier = Modifier.background(colors.headerBackground).drawWithContent {
            drawContent() // the line goes over the cell borders
            val y = size.height - 1.dp.toPx()
            drawLine(colors.headerLine, Offset(0f, y), Offset(size.width, y), strokeWidth = 2.dp.toPx())
        },
        bodyModifier = if (colors.bodyBackground.isSpecified) Modifier.background(colors.bodyBackground) else Modifier,
        headerContent = {
            tableHeader {
                table.column.forEachIndexed { i, col ->
                    val click = if (sortable) Modifier.clickable {
                        sort = when {
                            sort?.first != i -> i to true
                            sort?.second == true -> i to false
                            else -> null
                        }
                    } else Modifier
                    tableHeaderCell(i, boxModifier = cellModifier.width(columnWidths[i]).then(click)) {
                        Text(
                            col.heading + sortMark(i), style = headerStyle, maxLines = 1,
                            color = colors.headerText.takeOrElse { LocalContentColor.current },
                            modifier = Modifier.align(if (col.kind.isNumeric) Alignment.CenterEnd else Alignment.CenterStart)
                        )
                    }
                }
            }
        }
    ) {
        // one declaration for all rows: in lazy mode only the rows on screen are composed
        tableRows(rows, rowModifier = { r -> onRowClick?.let { f -> Modifier.clickable { f(r) } } ?: Modifier }) { r ->
            CompositionLocalProvider(LocalContentColor provides bodyContentColor) {
                table.column.indices.forEach { i ->
                    // the column width is known here, so the cells have it from the first frame
                    // (the TableView would give them the measured width of their header cell only from the next frame)
                    tableCell(i, boxModifier = cellModifier.width(columnWidths[i])) {
                        Box(Modifier.align(if (table.column[i].kind.isNumeric) Alignment.CenterEnd else Alignment.CenterStart)) {
                            cell(r, i, table.text(r, i))
                        }
                    }
                }
            }
        }
    }
}
