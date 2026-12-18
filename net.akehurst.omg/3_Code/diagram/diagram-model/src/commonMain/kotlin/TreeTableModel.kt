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
 * A generic tree, e.g. a model browser. What it shows is decided by the transform that makes it.
 */
@Serializable
@SerialName("Tree")
class Tree : Framed {

    override var frameKind: String = ""
    override var frameName: String = ""
    override var frameInfoTopRight: List<String> = emptyList()
    override var frameInfoBottomLeft: List<String> = emptyList()
    override var frameInfoBottomRight: List<String> = emptyList()
    var name: String = ""
    var kind: String = ""

    /** The top level items. */
    var item: List<TreeItem> = emptyList()

    /** All items, depth first. */
    val allItem: List<TreeItem> get() = item.flatMap { it.allItem }
}

/** An item of a [Tree]: drawn by its [shape] (e.g. an icon and the label), with nested [child] items. */
@Serializable
@SerialName("TreeItem")
class TreeItem : DiagramElement() {
    var child: List<TreeItem> = emptyList()

    /** This item and all items nested in it, depth first. */
    val allItem: List<TreeItem> get() = listOf(this) + child.flatMap { it.allItem }
}

/**
 * A generic table: typed [column]s and [row]s of values. What it shows is decided by the transform that makes it.
 * A cell keeps the value the transform gave it (a String, Long, Double, Boolean, date, or null for no value), so that
 * the table can be sorted, and drawn as a chart, by value. [text] gives a cell as display text.
 */
@Serializable
@SerialName("Table")
class Table : Framed {

    override var frameKind: String = ""
    override var frameName: String = ""
    override var frameInfoTopRight: List<String> = emptyList()
    override var frameInfoBottomLeft: List<String> = emptyList()
    override var frameInfoBottomRight: List<String> = emptyList()
    var name: String = ""
    var kind: String = ""

    /** The columns, in order. */
    var column: List<TableColumn> = emptyList()

    /** The rows in the order the transform made them; views show [shownRow]. */
    var row: List<TableRow> = emptyList()

    /**
     * The column whose values give the order of the rows in every view of this table (table view, chart, ...), or null
     * to show the rows in the order of [row]. An agl-m2m relation makes one row per source object but cannot sort, so the
     * transform sets the order here. Rows without a value in this column come last (see [shownRow]).
     */
    var sortColumn: Int? = null

    /** When true, [sortColumn] orders the rows from the largest value down; rows without a value still come last. */
    var sortDescending: Boolean = false

    /**
     * The rows in the order to show them: by [sortColumn] (see [rowsSortedBy], rows without a value last) when it is a
     * column of this table, else in the order of [row]. Every view of the table, including charts, shows these rows.
     */
    val shownRow: List<TableRow>
        get() = when (val c = sortColumn) {
            null -> row
            !in column.indices -> row
            else -> rowsSortedBy(c, ascending = !sortDescending, noValueLast = true)
        }

    /** The value of column [col] of [row]; null when the row has no value there. */
    fun value(row: TableRow, col: Int): Any? = row.cell.getOrNull(col)

    /** The value of column [col] of [row] as display text, formatted by [TableCellFormat] for the column's kind. */
    fun text(row: TableRow, col: Int): String = TableCellFormat.text(value(row, col), column.getOrNull(col)?.kind ?: ColumnKind.TEXT)

    /** Finds the cells whose value does not conform to its column's [ColumnKind], and rows with more cells than columns. */
    fun check(): List<TableIssue> = buildList {
        row.forEachIndexed { r, tr ->
            if (tr.cell.size > column.size) add(TableIssue(r, tr.id, column.size, "row has ${tr.cell.size} cells, the table has ${column.size} columns"))
            column.forEachIndexed { c, tc ->
                val v = value(tr, c)
                if (!tc.kind.accepts(v)) add(TableIssue(r, tr.id, c, "value '$v' (${v?.let { it::class.simpleName }}) is not a ${tc.kind} for column '${tc.name}'"))
            }
        }
    }

    /**
     * The rows ordered by the values of column [col] (see [TableCellFormat.compare]); rows with equal values keep their
     * order. Rows without a value come first when [ascending] (last when not), unless [noValueLast]: then they come last
     * either way.
     */
    fun rowsSortedBy(col: Int, ascending: Boolean = true, noValueLast: Boolean = false): List<TableRow> {
        val kind = column.getOrNull(col)?.kind ?: ColumnKind.TEXT
        val cmp = Comparator<TableRow> { a, b -> TableCellFormat.compare(value(a, col), value(b, col), kind) }
        val directed = if (ascending) cmp else cmp.reversed()
        return when {
            noValueLast -> {
                val (withValue, without) = row.partition { value(it, col) != null }
                withValue.sortedWith(directed) + without
            }

            else -> row.sortedWith(directed)
        }
    }
}

/** The kind of the values in a [TableColumn]. Every kind also accepts null, for no value. */
enum class ColumnKind {
    /** a String */
    TEXT,

    /** any number: Long, Int, Double, Float, ... */
    NUMBER,

    /** a whole number: Long, Int, Short or Byte */
    INTEGER,

    /** a calendar date: kotlinx.datetime.LocalDate */
    DATE,

    /** a date and time: kotlinx.datetime.LocalDateTime or kotlin.time.Instant */
    DATETIME,

    /** a Boolean */
    BOOLEAN;

    /** true when [value] is a value of this kind (null always is). */
    fun accepts(value: Any?): Boolean = null == value || when (this) {
        TEXT -> value is String
        NUMBER -> value is Number
        INTEGER -> value is Long || value is Int || value is Short || value is Byte
        DATE -> value is kotlinx.datetime.LocalDate
        DATETIME -> value is kotlinx.datetime.LocalDateTime || TableCellFormat.isInstant(value)
        BOOLEAN -> value is Boolean
    }

    /** NUMBER and INTEGER columns are right aligned. */
    val isNumeric: Boolean get() = this == NUMBER || this == INTEGER
}

/** A column of a [Table]: its [name] (the heading), the [kind] of its values, and an optional [unit] of the values. */
@Serializable
@SerialName("TableColumn")
class TableColumn {
    var name: String = ""
    var kind: ColumnKind = ColumnKind.TEXT

    /** e.g. 'kg'; shown in the heading, not in the cells. */
    var unit: String? = null

    /** The heading text: the name, and the unit in brackets when there is one, e.g. 'Mass [kg]'. */
    val heading: String get() = unit?.takeIf { it.isNotBlank() }?.let { "$name [$it]" } ?: name

    override fun toString(): String = "$name: $kind" + (unit?.let { " [$it]" } ?: "")

    companion object {
        /** A column of [kind] (TEXT by default); a plain string as a column in a transform is a TEXT column. */
        operator fun invoke(name: String, kind: ColumnKind = ColumnKind.TEXT, unit: String? = null) = TableColumn().also {
            it.name = name; it.kind = kind; it.unit = unit
        }
    }
}

/** A row of a [Table]: one value per column. Its [id] is the link back to what the row shows. */
@Serializable
@SerialName("TableRow")
class TableRow : DiagramElement() {
    var cell: List<@Serializable(with = TableCellSerializer::class) Any?> = emptyList()
}

/** A cell of a [Table] (row index, row id and column index) whose value does not fit, and why. */
data class TableIssue(val row: Int, val rowId: String, val column: Int, val message: String)

/**
 * Formats and compares table values, in one place for all tables.
 * Numbers: whole numbers without a decimal point, others as Kotlin prints them; dates as ISO 'yyyy-mm-dd';
 * date-times as 'yyyy-mm-dd hh:mm[:ss]'; null as an empty text.
 */
object TableCellFormat {

    fun text(value: Any?, kind: ColumnKind = ColumnKind.TEXT): String = when (value) {
        null, Unit -> ""
        is String -> value
        is Double -> number(value)
        is Float -> number(value.toDouble())
        is Number -> value.toString()
        is kotlinx.datetime.LocalDate -> value.toString()
        is kotlinx.datetime.LocalDateTime -> value.toString().replace('T', ' ')
        else -> when {
            isInstant(value) -> value.toString().replace('T', ' ')
            else -> value.toString()
        }
    }

    private fun number(d: Double): String = when {
        d.isNaN() || d.isInfinite() -> d.toString()
        d == kotlin.math.floor(d) && kotlin.math.abs(d) < 1e15 -> d.toLong().toString()
        else -> d.toString()
    }

    /**
     * Orders two values of a column of [kind]: no value (null) first, then numbers by value, then other comparable
     * values of the same class (Strings, Booleans, dates), else by their [text].
     */
    fun compare(a: Any?, b: Any?, kind: ColumnKind = ColumnKind.TEXT): Int = when {
        a == null && b == null -> 0
        a == null -> -1
        b == null -> 1
        a is Number && b is Number -> when {
            (a is Long || a is Int) && (b is Long || b is Int) -> a.toLong().compareTo(b.toLong())
            else -> a.toDouble().compareTo(b.toDouble())
        }

        a::class == b::class && a is Comparable<*> -> @Suppress("UNCHECKED_CAST") (a as Comparable<Any>).compareTo(b)
        else -> text(a, kind).compareTo(text(b, kind))
    }

    @OptIn(kotlin.time.ExperimentalTime::class)
    internal fun isInstant(value: Any?): Boolean = value is kotlin.time.Instant
}
