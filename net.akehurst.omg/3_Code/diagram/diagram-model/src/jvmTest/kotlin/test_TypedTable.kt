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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class test_TypedTable {

    private fun row(id: String, vararg v: Any?) = TableRow().also { it.id = id; it.cell = v.toList() }

    private val table = Table().apply {
        name = "t"
        column = listOf(
            TableColumn("Name"),
            TableColumn("Count", ColumnKind.INTEGER),
            TableColumn("Mass", ColumnKind.NUMBER, "kg"),
            TableColumn("Due", ColumnKind.DATE),
            TableColumn("Done", ColumnKind.BOOLEAN),
        )
        row = listOf(
            row("a", "alpha", 10L, 2.5, LocalDate(2026, 12, 9), true),
            row("b", "beta", 9L, 3.0, LocalDate(2025, 1, 31), false),
            row("c", "gamma", null, 100, null, null),
        )
    }

    @Test
    fun text_formats_values_by_kind() {
        val a = table.row[0]
        assertEquals(listOf("alpha", "10", "2.5", "2026-12-09", "true"), table.column.indices.map { table.text(a, it) })
        assertEquals("3", table.text(table.row[1], 2), "a whole Double has no decimal point")
        assertEquals("", table.text(table.row[2], 1), "no value is empty text")
        assertEquals("Mass [kg]", table.column[2].heading)
        assertEquals("2026-12-09 16:12", TableCellFormat.text(LocalDateTime(2026, 12, 9, 16, 12), ColumnKind.DATETIME))
    }

    @Test
    fun values_that_fit_their_columns_give_no_issues() {
        assertEquals(emptyList(), table.check())
    }

    @Test
    fun values_that_do_not_fit_their_columns_are_reported() {
        val t = Table().apply {
            column = listOf(TableColumn("Count", ColumnKind.INTEGER), TableColumn("Due", ColumnKind.DATE))
            row = listOf(row("x", 1.5, "2026-12-09"), row("y", 1L, null, "extra"))
        }
        val issues = t.check()
        assertEquals(listOf(0 to 0, 0 to 1, 1 to 2), issues.map { it.row to it.column }, issues.toString())
        assertEquals("x", issues[0].rowId)
    }

    @Test
    fun sorting_uses_the_typed_values() {
        // as text "10" < "9"; as integers 9 < 10; no value first
        assertEquals(listOf("c", "b", "a"), table.rowsSortedBy(1).map { it.id })
        assertEquals(listOf("a", "b", "c"), table.rowsSortedBy(1, ascending = false).map { it.id })
        // a Long and Doubles in one NUMBER column
        assertEquals(listOf("a", "b", "c"), table.rowsSortedBy(2).map { it.id })
        assertEquals(listOf("c", "b", "a"), table.rowsSortedBy(3).map { it.id })
    }

    @Test
    fun without_a_sort_column_the_rows_are_shown_as_made() {
        assertEquals(listOf("a", "b", "c"), table.shownRow.map { it.id })
        val t = Table().apply { column = table.column; row = table.row; sortColumn = 99 }
        assertEquals(listOf("a", "b", "c"), t.shownRow.map { it.id }, "a sort column that is not a column is ignored")
    }

    @Test
    fun a_sort_column_orders_the_shown_rows_with_no_value_last() {
        val t = Table().apply { column = table.column; row = table.row + row("d", "delta", 1L, 1.0, LocalDate(2027, 1, 1), true) }
        t.sortColumn = 1
        assertEquals(listOf("d", "b", "a", "c"), t.shownRow.map { it.id }, "ascending, 'c' has no value")
        t.sortDescending = true
        assertEquals(listOf("a", "b", "d", "c"), t.shownRow.map { it.id }, "descending, 'c' still last")
        t.sortColumn = 3
        t.sortDescending = false
        assertEquals(listOf("b", "a", "d", "c"), t.shownRow.map { it.id }, "by date")
        assertEquals(listOf("a", "b", "c", "d"), t.row.map { it.id }, "the rows as made are unchanged")
    }

    @Test
    fun rows_with_equal_values_keep_their_order() {
        val t = Table().apply {
            column = listOf(TableColumn("Name"), TableColumn("Group", ColumnKind.INTEGER))
            row = listOf(row("x", "x", 2L), row("y", "y", 1L), row("z", "z", 2L), row("w", "w", 1L))
            sortColumn = 1
        }
        assertEquals(listOf("y", "w", "x", "z"), t.shownRow.map { it.id })
    }

    @Test
    fun numeric_columns_are_right_aligned() {
        assertEquals(listOf(false, true, true, false, false), table.column.map { it.kind.isNumeric })
    }

    @Test
    fun kinds_accept_their_values() {
        assertTrue(ColumnKind.INTEGER.accepts(3))
        assertTrue(ColumnKind.NUMBER.accepts(3.0f))
        assertTrue(ColumnKind.DATETIME.accepts(LocalDateTime(2026, 1, 1, 0, 0)))
        assertTrue(ColumnKind.TEXT.accepts(null))
        assertTrue(!ColumnKind.BOOLEAN.accepts("true"))
    }
}
