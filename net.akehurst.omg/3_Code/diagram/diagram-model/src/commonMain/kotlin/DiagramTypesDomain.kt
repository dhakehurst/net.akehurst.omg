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
import net.akehurst.language.objectgraph.api.TypedObject
import net.akehurst.language.types.builder.typesDomain

/**
 * The agl types of the generic diagram model, bound to the Kotlin classes in DiagramModel.kt,
 * so that agl expressions and agl-m2m transforms can read, create and set them.
 */
object DiagramTypesDomain {
    // The mutators accept any value: an m2m expression that finds nothing gives Unit, which becomes "" or an empty list.

    const val NAMESPACE = "net.akehurst.omg.diagram"

    /** an enum value, or the name of one (agl enum types here are not bound to the Kotlin enums, so values arrive as names) */
    private inline fun <reified E : Enum<E>> toEnum(v: Any?): E? = when (v) {
        is E -> v
        is String -> enumValues<E>().firstOrNull { it.name == v }
        else -> null
    }

    private fun toColumn(c: Any?): TableColumn? = when (c) {
        is TableColumn -> c
        is String -> TableColumn(c)
        else -> null
    }

    private fun toRun(r: Any?): TextRun? = when (r) {
        is TextRun -> r
        is String -> TextRun().also { it.text = r }
        else -> null
    }

    /** blocks; a plain String is a plain paragraph */
    private fun blocks(v: Any?): List<Block> = (v as? Collection<*>)?.mapNotNull { b ->
        when (b) {
            is Block -> b
            is String -> Paragraph().also { it.text = b }
            else -> null
        }
    } ?: emptyList()

    private fun int(v: Any?): Int = (v as Number).toInt()

    /** the plain value of an agl TypedObject (agl's Map(Pair(..)) gives its keys and values still typed) */
    private fun plain(v: Any?): Any? = if (v is TypedObject) v.self else v

    val types = typesDomain("Diagram", true) {
        namespace(NAMESPACE) {
            data("Diagram", implementation = Diagram::class) {
                constructor_ { execution { Diagram() } }
                propertyOfWithBinding<Diagram, Any?>(setOf(CMP, VAR, STR), "name", "String", accessor = { s: Diagram -> s.name }, mutator = { s: Diagram, v: Any? -> s.name = (v as? String) ?: "" })
                propertyOfWithBinding<Diagram, Any?>(setOf(CMP, VAR, STR), "kind", "String", accessor = { s: Diagram -> s.kind }, mutator = { s: Diagram, v: Any? -> s.kind = (v as? String) ?: "" })
                propertyOfWithBinding<Diagram, Any?>(setOf(CMP, VAR, STR), "frameKind", "String", accessor = { s: Diagram -> s.frameKind }, mutator = { s: Diagram, v: Any? -> s.frameKind = (v as? String) ?: "" })
                propertyOfWithBinding<Diagram, Any?>(setOf(CMP, VAR, STR), "frameName", "String", accessor = { s: Diagram -> s.frameName }, mutator = { s: Diagram, v: Any? -> s.frameName = (v as? String) ?: "" })
                propertyOfWithBinding<Diagram, Any?>(setOf(CMP, VAR, STR), "frameInfoTopRight", "List", accessor = { s: Diagram -> s.frameInfoTopRight }, mutator = { s: Diagram, v: Any? -> s.frameInfoTopRight = (v as? Collection<*>)?.filterIsInstance<String>() ?: emptyList() }) { typeArgument("String") }
                propertyOfWithBinding<Diagram, Any?>(setOf(CMP, VAR, STR), "frameInfoBottomLeft", "List", accessor = { s: Diagram -> s.frameInfoBottomLeft }, mutator = { s: Diagram, v: Any? -> s.frameInfoBottomLeft = (v as? Collection<*>)?.filterIsInstance<String>() ?: emptyList() }) { typeArgument("String") }
                propertyOfWithBinding<Diagram, Any?>(setOf(CMP, VAR, STR), "frameInfoBottomRight", "List", accessor = { s: Diagram -> s.frameInfoBottomRight }, mutator = { s: Diagram, v: Any? -> s.frameInfoBottomRight = (v as? Collection<*>)?.filterIsInstance<String>() ?: emptyList() }) { typeArgument("String") }
                propertyOfWithBinding<Diagram, Any?>(setOf(CMP, VAR, STR), "frameNodeId", "String", accessor = { s: Diagram -> s.frameNodeId }, mutator = { s: Diagram, v: Any? -> s.frameNodeId = (v as? String) ?: "" })
                propertyOfWithBinding<Diagram, Any?>(setOf(CMP, VAR, STR), "frameRounded", "Boolean", accessor = { s: Diagram -> s.frameRounded }, mutator = { s: Diagram, v: Any? -> s.frameRounded = (v as? Boolean) ?: false })
                propertyOfWithBinding<Diagram, Any?>(setOf(CMP, VAR, STR), "node", "List", accessor = { s: Diagram -> s.node }, mutator = { s: Diagram, v: Any? -> s.node = (v as? Collection<*>)?.filterIsInstance<Node>() ?: emptyList() }) { typeArgument("Node") }
                propertyOfWithBinding<Diagram, Any?>(setOf(CMP, VAR, STR), "edge", "List", accessor = { s: Diagram -> s.edge }, mutator = { s: Diagram, v: Any? -> s.edge = (v as? Collection<*>)?.filterIsInstance<Edge>() ?: emptyList() }) { typeArgument("Edge") }
            }
            data("DiagramElement", implementation = DiagramElement::class) {
                propertyOfWithBinding<DiagramElement, Any?>(setOf(CMP, VAR, STR), "id", "String", accessor = { s: DiagramElement -> s.id }, mutator = { s: DiagramElement, v: Any? -> s.id = (v as? String) ?: "" })
                propertyOfWithBinding<DiagramElement, Any?>(setOf(CMP, VAR, STR), "shape", "String", accessor = { s: DiagramElement -> s.shape }, mutator = { s: DiagramElement, v: Any? -> s.shape = (v as? String) ?: "" })
                propertyOfWithBinding<DiagramElement, Any?>(setOf(CMP, VAR, STR), "label", "String", accessor = { s: DiagramElement -> s.label }, mutator = { s: DiagramElement, v: Any? -> s.label = (v as? String) ?: "" })
                propertyOfWithBinding<DiagramElement, Any?>(setOf(CMP, VAR, STR), "keyword", "List", accessor = { s: DiagramElement -> s.keyword }, mutator = { s: DiagramElement, v: Any? -> s.keyword = (v as? Collection<*>)?.filterIsInstance<String>() ?: emptyList() }) { typeArgument("String") }
                propertyOfWithBinding<DiagramElement, Any?>(setOf(CMP, VAR, STR), "option", "List", accessor = { s: DiagramElement -> s.option }, mutator = { s: DiagramElement, v: Any? -> s.option = (v as? Collection<*>)?.filterIsInstance<String>() ?: emptyList() }) { typeArgument("String") }
            }
            data("Node", implementation = Node::class) {
                supertypes("DiagramElement")
                constructor_ { execution { Node() } }
                propertyOfWithBinding<Node, Any?>(setOf(CMP, VAR, STR), "compartment", "List", accessor = { s: Node -> s.compartment }, mutator = { s: Node, v: Any? -> s.compartment = (v as? Collection<*>)?.filterIsInstance<Compartment>() ?: emptyList() }) { typeArgument("Compartment") }
                propertyOfWithBinding<Node, Any?>(setOf(CMP, VAR, STR), "child", "List", accessor = { s: Node -> s.child }, mutator = { s: Node, v: Any? -> s.child = (v as? Collection<*>)?.filterIsInstance<Node>() ?: emptyList() }) { typeArgument("Node") }
                propertyOfWithBinding<Node, Any?>(setOf(CMP, VAR, STR), "port", "List", accessor = { s: Node -> s.port }, mutator = { s: Node, v: Any? -> s.port = (v as? Collection<*>)?.filterIsInstance<Node>() ?: emptyList() }) { typeArgument("Node") }
            }
            data("Compartment", implementation = Compartment::class) {
                constructor_ { execution { Compartment() } }
                propertyOfWithBinding<Compartment, Any?>(setOf(CMP, VAR, STR), "name", "String", accessor = { s: Compartment -> s.name }, mutator = { s: Compartment, v: Any? -> s.name = (v as? String) ?: "" })
                propertyOfWithBinding<Compartment, Any?>(setOf(CMP, VAR, STR), "item", "List", accessor = { s: Compartment -> s.item }, mutator = { s: Compartment, v: Any? -> s.item = (v as? Collection<*>)?.filterIsInstance<String>() ?: emptyList() }) { typeArgument("String") }
            }
            data("Edge", implementation = Edge::class) {
                supertypes("DiagramElement")
                constructor_ { execution { Edge() } }
                propertyOfWithBinding<Edge, Any?>(setOf(CMP, VAR, STR), "sourceId", "String", accessor = { s: Edge -> s.sourceId }, mutator = { s: Edge, v: Any? -> s.sourceId = (v as? String) ?: "" })
                propertyOfWithBinding<Edge, Any?>(setOf(CMP, VAR, STR), "targetId", "String", accessor = { s: Edge -> s.targetId }, mutator = { s: Edge, v: Any? -> s.targetId = (v as? String) ?: "" })
                propertyOfWithBinding<Edge, Any?>(setOf(CMP, VAR, STR), "sourceEnd", "EdgeEnd", accessor = { s: Edge -> s.sourceEnd }, mutator = { s: Edge, v: Any? -> if (v is EdgeEnd) s.sourceEnd = v })
                propertyOfWithBinding<Edge, Any?>(setOf(CMP, VAR, STR), "targetEnd", "EdgeEnd", accessor = { s: Edge -> s.targetEnd }, mutator = { s: Edge, v: Any? -> if (v is EdgeEnd) s.targetEnd = v })
            }
            data("EdgeEnd", implementation = EdgeEnd::class) {
                constructor_ { execution { EdgeEnd() } }
                propertyOfWithBinding<EdgeEnd, Any?>(setOf(CMP, VAR, STR), "decoration", "String", accessor = { s: EdgeEnd -> s.decoration }, mutator = { s: EdgeEnd, v: Any? -> s.decoration = (v as? String) ?: "" })
                propertyOfWithBinding<EdgeEnd, Any?>(setOf(CMP, VAR, STR), "label", "List", accessor = { s: EdgeEnd -> s.label }, mutator = { s: EdgeEnd, v: Any? -> s.label = (v as? Collection<*>)?.filterIsInstance<String>() ?: emptyList() }) { typeArgument("String") }
            }
            data("Ladder", implementation = Ladder::class) {
                constructor_ { execution { Ladder() } }
                propertyOfWithBinding<Ladder, Any?>(setOf(CMP, VAR, STR), "name", "String", accessor = { s: Ladder -> s.name }, mutator = { s: Ladder, v: Any? -> s.name = (v as? String) ?: "" })
                propertyOfWithBinding<Ladder, Any?>(setOf(CMP, VAR, STR), "kind", "String", accessor = { s: Ladder -> s.kind }, mutator = { s: Ladder, v: Any? -> s.kind = (v as? String) ?: "" })
                propertyOfWithBinding<Ladder, Any?>(setOf(CMP, VAR, STR), "frameKind", "String", accessor = { s: Ladder -> s.frameKind }, mutator = { s: Ladder, v: Any? -> s.frameKind = (v as? String) ?: "" })
                propertyOfWithBinding<Ladder, Any?>(setOf(CMP, VAR, STR), "frameName", "String", accessor = { s: Ladder -> s.frameName }, mutator = { s: Ladder, v: Any? -> s.frameName = (v as? String) ?: "" })
                propertyOfWithBinding<Ladder, Any?>(setOf(CMP, VAR, STR), "frameInfoTopRight", "List", accessor = { s: Ladder -> s.frameInfoTopRight }, mutator = { s: Ladder, v: Any? -> s.frameInfoTopRight = (v as? Collection<*>)?.filterIsInstance<String>() ?: emptyList() }) { typeArgument("String") }
                propertyOfWithBinding<Ladder, Any?>(setOf(CMP, VAR, STR), "frameInfoBottomLeft", "List", accessor = { s: Ladder -> s.frameInfoBottomLeft }, mutator = { s: Ladder, v: Any? -> s.frameInfoBottomLeft = (v as? Collection<*>)?.filterIsInstance<String>() ?: emptyList() }) { typeArgument("String") }
                propertyOfWithBinding<Ladder, Any?>(setOf(CMP, VAR, STR), "frameInfoBottomRight", "List", accessor = { s: Ladder -> s.frameInfoBottomRight }, mutator = { s: Ladder, v: Any? -> s.frameInfoBottomRight = (v as? Collection<*>)?.filterIsInstance<String>() ?: emptyList() }) { typeArgument("String") }
                propertyOfWithBinding<Ladder, Any?>(setOf(CMP, VAR, STR), "rail", "List", accessor = { s: Ladder -> s.rail }, mutator = { s: Ladder, v: Any? -> s.rail = (v as? Collection<*>)?.filterIsInstance<Rail>() ?: emptyList() }) { typeArgument("Rail") }
                propertyOfWithBinding<Ladder, Any?>(setOf(CMP, VAR, STR), "step", "List", accessor = { s: Ladder -> s.step }, mutator = { s: Ladder, v: Any? -> s.step = (v as? Collection<*>)?.filterIsInstance<Step>() ?: emptyList() }) { typeArgument("Step") }
                propertyOfWithBinding<Ladder, Any?>(setOf(CMP, VAR, STR), "bar", "List", accessor = { s: Ladder -> s.bar }, mutator = { s: Ladder, v: Any? -> s.bar = (v as? Collection<*>)?.filterIsInstance<LadderBar>() ?: emptyList() }) { typeArgument("LadderBar") }
                propertyOfWithBinding<Ladder, Any?>(setOf(CMP, VAR, STR), "gate", "List", accessor = { s: Ladder -> s.gate }, mutator = { s: Ladder, v: Any? -> s.gate = (v as? Collection<*>)?.filterIsInstance<LadderGate>() ?: emptyList() }) { typeArgument("LadderGate") }
            }
            data("Rail", implementation = Rail::class) {
                supertypes("DiagramElement")
                constructor_ { execution { Rail() } }
            }
            data("Step", implementation = Step::class) {
                supertypes("DiagramElement")
                constructor_ { execution { Step() } }
                propertyOfWithBinding<Step, Any?>(setOf(CMP, VAR, STR), "sourceId", "String", accessor = { s: Step -> s.sourceId }, mutator = { s: Step, v: Any? -> s.sourceId = (v as? String) ?: "" })
                propertyOfWithBinding<Step, Any?>(setOf(CMP, VAR, STR), "targetId", "String", accessor = { s: Step -> s.targetId }, mutator = { s: Step, v: Any? -> s.targetId = (v as? String) ?: "" })
                propertyOfWithBinding<Step, Any?>(setOf(CMP, VAR, STR), "covered", "List", accessor = { s: Step -> s.covered }, mutator = { s: Step, v: Any? -> s.covered = (v as? Collection<*>)?.filterIsInstance<String>() ?: emptyList() }) { typeArgument("String") }
                propertyOfWithBinding<Step, Any?>(setOf(CMP, VAR, STR), "operand", "List", accessor = { s: Step -> s.operand }, mutator = { s: Step, v: Any? -> s.operand = (v as? Collection<*>)?.filterIsInstance<Operand>() ?: emptyList() }) { typeArgument("Operand") }
                propertyOfWithBinding<Step, Any?>(setOf(CMP, VAR, STR), "gate", "List", accessor = { s: Step -> s.gate }, mutator = { s: Step, v: Any? -> s.gate = (v as? Collection<*>)?.filterIsInstance<LadderGate>() ?: emptyList() }) { typeArgument("LadderGate") }
            }
            data("Operand", implementation = Operand::class) {
                constructor_ { execution { Operand() } }
                propertyOfWithBinding<Operand, Any?>(setOf(CMP, VAR, STR), "guard", "String", accessor = { s: Operand -> s.guard }, mutator = { s: Operand, v: Any? -> s.guard = (v as? String) ?: "" })
                propertyOfWithBinding<Operand, Any?>(setOf(CMP, VAR, STR), "step", "List", accessor = { s: Operand -> s.step }, mutator = { s: Operand, v: Any? -> s.step = (v as? Collection<*>)?.filterIsInstance<Step>() ?: emptyList() }) { typeArgument("Step") }
            }
            data("LadderGate", implementation = LadderGate::class) {
                supertypes("DiagramElement")
                constructor_ { execution { LadderGate() } }
            }
            data("LadderBar", implementation = LadderBar::class) {
                supertypes("DiagramElement")
                constructor_ { execution { LadderBar() } }
                propertyOfWithBinding<LadderBar, Any?>(setOf(CMP, VAR, STR), "railId", "String", accessor = { s: LadderBar -> s.railId }, mutator = { s: LadderBar, v: Any? -> s.railId = (v as? String) ?: "" })
                propertyOfWithBinding<LadderBar, Any?>(setOf(CMP, VAR, STR), "startId", "String", accessor = { s: LadderBar -> s.startId }, mutator = { s: LadderBar, v: Any? -> s.startId = (v as? String) ?: "" })
                propertyOfWithBinding<LadderBar, Any?>(setOf(CMP, VAR, STR), "finishId", "String", accessor = { s: LadderBar -> s.finishId }, mutator = { s: LadderBar, v: Any? -> s.finishId = (v as? String) ?: "" })
            }
            data("Tree", implementation = Tree::class) {
                constructor_ { execution { Tree() } }
                propertyOfWithBinding<Tree, Any?>(setOf(CMP, VAR, STR), "name", "String", accessor = { s: Tree -> s.name }, mutator = { s: Tree, v: Any? -> s.name = (v as? String) ?: "" })
                propertyOfWithBinding<Tree, Any?>(setOf(CMP, VAR, STR), "kind", "String", accessor = { s: Tree -> s.kind }, mutator = { s: Tree, v: Any? -> s.kind = (v as? String) ?: "" })
                propertyOfWithBinding<Tree, Any?>(setOf(CMP, VAR, STR), "frameKind", "String", accessor = { s: Tree -> s.frameKind }, mutator = { s: Tree, v: Any? -> s.frameKind = (v as? String) ?: "" })
                propertyOfWithBinding<Tree, Any?>(setOf(CMP, VAR, STR), "frameName", "String", accessor = { s: Tree -> s.frameName }, mutator = { s: Tree, v: Any? -> s.frameName = (v as? String) ?: "" })
                propertyOfWithBinding<Tree, Any?>(setOf(CMP, VAR, STR), "frameInfoTopRight", "List", accessor = { s: Tree -> s.frameInfoTopRight }, mutator = { s: Tree, v: Any? -> s.frameInfoTopRight = (v as? Collection<*>)?.filterIsInstance<String>() ?: emptyList() }) { typeArgument("String") }
                propertyOfWithBinding<Tree, Any?>(setOf(CMP, VAR, STR), "frameInfoBottomLeft", "List", accessor = { s: Tree -> s.frameInfoBottomLeft }, mutator = { s: Tree, v: Any? -> s.frameInfoBottomLeft = (v as? Collection<*>)?.filterIsInstance<String>() ?: emptyList() }) { typeArgument("String") }
                propertyOfWithBinding<Tree, Any?>(setOf(CMP, VAR, STR), "frameInfoBottomRight", "List", accessor = { s: Tree -> s.frameInfoBottomRight }, mutator = { s: Tree, v: Any? -> s.frameInfoBottomRight = (v as? Collection<*>)?.filterIsInstance<String>() ?: emptyList() }) { typeArgument("String") }
                propertyOfWithBinding<Tree, Any?>(setOf(CMP, VAR, STR), "item", "List", accessor = { s: Tree -> s.item }, mutator = { s: Tree, v: Any? -> s.item = (v as? Collection<*>)?.filterIsInstance<TreeItem>() ?: emptyList() }) { typeArgument("TreeItem") }
            }
            data("TreeItem", implementation = TreeItem::class) {
                supertypes("DiagramElement")
                constructor_ { execution { TreeItem() } }
                propertyOfWithBinding<TreeItem, Any?>(setOf(CMP, VAR, STR), "child", "List", accessor = { s: TreeItem -> s.child }, mutator = { s: TreeItem, v: Any? -> s.child = (v as? Collection<*>)?.filterIsInstance<TreeItem>() ?: emptyList() }) { typeArgument("TreeItem") }
            }
            data("Table", implementation = Table::class) {
                constructor_ { execution { Table() } }
                propertyOfWithBinding<Table, Any?>(setOf(CMP, VAR, STR), "name", "String", accessor = { s: Table -> s.name }, mutator = { s: Table, v: Any? -> s.name = (v as? String) ?: "" })
                propertyOfWithBinding<Table, Any?>(setOf(CMP, VAR, STR), "kind", "String", accessor = { s: Table -> s.kind }, mutator = { s: Table, v: Any? -> s.kind = (v as? String) ?: "" })
                propertyOfWithBinding<Table, Any?>(setOf(CMP, VAR, STR), "frameKind", "String", accessor = { s: Table -> s.frameKind }, mutator = { s: Table, v: Any? -> s.frameKind = (v as? String) ?: "" })
                propertyOfWithBinding<Table, Any?>(setOf(CMP, VAR, STR), "frameName", "String", accessor = { s: Table -> s.frameName }, mutator = { s: Table, v: Any? -> s.frameName = (v as? String) ?: "" })
                propertyOfWithBinding<Table, Any?>(setOf(CMP, VAR, STR), "frameInfoTopRight", "List", accessor = { s: Table -> s.frameInfoTopRight }, mutator = { s: Table, v: Any? -> s.frameInfoTopRight = (v as? Collection<*>)?.filterIsInstance<String>() ?: emptyList() }) { typeArgument("String") }
                propertyOfWithBinding<Table, Any?>(setOf(CMP, VAR, STR), "frameInfoBottomLeft", "List", accessor = { s: Table -> s.frameInfoBottomLeft }, mutator = { s: Table, v: Any? -> s.frameInfoBottomLeft = (v as? Collection<*>)?.filterIsInstance<String>() ?: emptyList() }) { typeArgument("String") }
                propertyOfWithBinding<Table, Any?>(setOf(CMP, VAR, STR), "frameInfoBottomRight", "List", accessor = { s: Table -> s.frameInfoBottomRight }, mutator = { s: Table, v: Any? -> s.frameInfoBottomRight = (v as? Collection<*>)?.filterIsInstance<String>() ?: emptyList() }) { typeArgument("String") }
                // a plain String is a TEXT column
                propertyOfWithBinding<Table, Any?>(setOf(CMP, VAR, STR), "column", "List", accessor = { s: Table -> s.column }, mutator = { s: Table, v: Any? -> s.column = (v as? Collection<*>)?.mapNotNull { c -> toColumn(c) } ?: emptyList() }) { typeArgument("TableColumn") }
                propertyOfWithBinding<Table, Any?>(setOf(CMP, VAR, STR), "row", "List", accessor = { s: Table -> s.row }, mutator = { s: Table, v: Any? -> s.row = (v as? Collection<*>)?.filterIsInstance<TableRow>() ?: emptyList() }) { typeArgument("TableRow") }
                // the column that orders the rows in every view, e.g. sortColumn == 1  sortDescending == true
                propertyOfWithBinding<Table, Any?>(setOf(CMP, VAR, STR), "sortColumn", "Integer", isNullable = true, accessor = { s: Table -> s.sortColumn?.toLong() }, mutator = { s: Table, v: Any? -> s.sortColumn = (v as? Number)?.toInt() })
                propertyOfWithBinding<Table, Any?>(setOf(CMP, VAR, STR), "sortDescending", "Boolean", accessor = { s: Table -> s.sortDescending }, mutator = { s: Table, v: Any? -> s.sortDescending = (v as? Boolean) ?: false })
            }
            enum("ColumnKind", ColumnKind.entries.map { it.name }, implementation = ColumnKind::class)
            data("TableColumn", implementation = TableColumn::class) {
                constructor_ { execution { TableColumn() } }
                constructor_ {
                    parameter(setOf(), "name", "String")
                    execution { args -> TableColumn(args[0] as? String ?: "") }
                }
                constructor_ {
                    parameter(setOf(), "name", "String")
                    parameter(setOf(), "kind", "ColumnKind")
                    execution { args -> TableColumn(args[0] as? String ?: "", toEnum(args[1]) ?: ColumnKind.TEXT) }
                }
                constructor_ {
                    parameter(setOf(), "name", "String")
                    parameter(setOf(), "kind", "ColumnKind")
                    parameter(setOf(), "unit", "String", true)
                    execution { args -> TableColumn(args[0] as? String ?: "", toEnum(args[1]) ?: ColumnKind.TEXT, args[2] as? String) }
                }
                propertyOfWithBinding<TableColumn, Any?>(setOf(CMP, VAR, STR), "name", "String", accessor = { s: TableColumn -> s.name }, mutator = { s: TableColumn, v: Any? -> s.name = (v as? String) ?: "" })
                // the kind as a ColumnKind, or its name (e.g. 'INTEGER', or 'INTEGER'.toEnum<ColumnKind>())
                propertyOfWithBinding<TableColumn, Any?>(setOf(CMP, VAR, STR), "kind", "ColumnKind", accessor = { s: TableColumn -> s.kind }, mutator = { s: TableColumn, v: Any? -> s.kind = toEnum<ColumnKind>(v) ?: ColumnKind.TEXT })
                propertyOfWithBinding<TableColumn, Any?>(setOf(CMP, VAR, STR), "unit", "String", isNullable = true, accessor = { s: TableColumn -> s.unit }, mutator = { s: TableColumn, v: Any? -> s.unit = v as? String })
            }
            data("TableRow", implementation = TableRow::class) {
                supertypes("DiagramElement")
                constructor_ { execution { TableRow() } }
                // the values are kept as given (no value, Unit, becomes null)
                propertyOfWithBinding<TableRow, Any?>(setOf(CMP, VAR, STR), "cell", "List", accessor = { s: TableRow -> s.cell }, mutator = { s: TableRow, v: Any? -> s.cell = (v as? Collection<*>)?.map { c -> c.takeUnless { it == Unit } } ?: emptyList() }) { typeArgument("Any", nullable = true) }
            }
            // kotlinx-datetime values for DATE and DATETIME cells, e.g. LocalDate(year := 2026, month := 12, day := 9) {}
            data("LocalDate", implementation = LocalDate::class) {
                constructor_ {
                    parameter(setOf(), "year", "Integer")
                    parameter(setOf(), "month", "Integer")
                    parameter(setOf(), "day", "Integer")
                    execution { args -> LocalDate(int(args[0]), int(args[1]), int(args[2])) }
                }
                constructor_ {
                    parameter(setOf(), "iso", "String")
                    execution { args -> LocalDate.parse(args[0] as String) }
                }
            }
            data("LocalDateTime", implementation = LocalDateTime::class) {
                constructor_ {
                    parameter(setOf(), "year", "Integer")
                    parameter(setOf(), "month", "Integer")
                    parameter(setOf(), "day", "Integer")
                    parameter(setOf(), "hour", "Integer")
                    parameter(setOf(), "minute", "Integer")
                    execution { args -> LocalDateTime(int(args[0]), int(args[1]), int(args[2]), int(args[3]), int(args[4])) }
                }
                constructor_ {
                    parameter(setOf(), "iso", "String")
                    execution { args -> LocalDateTime.parse(args[0] as String) }
                }
            }
            // --- Document ---
            data("Document", implementation = Document::class) {
                constructor_ { execution { Document() } }
                propertyOfWithBinding<Document, Any?>(setOf(CMP, VAR, STR), "title", "String", accessor = { s: Document -> s.title }, mutator = { s: Document, v: Any? -> s.title = (v as? String) ?: "" })
                propertyOfWithBinding<Document, Any?>(setOf(CMP, VAR, STR), "subtitle", "String", isNullable = true, accessor = { s: Document -> s.subtitle }, mutator = { s: Document, v: Any? -> s.subtitle = v as? String })
                // e.g. Map(Pair('version', '1.0'), Pair('author', 'me'))
                propertyOfWithBinding<Document, Any?>(setOf(CMP, VAR, STR), "property", "Map", accessor = { s: Document -> s.property }, mutator = { s: Document, v: Any? ->
                    s.property = (v as? Map<*, *>)?.entries?.associate { (k, x) -> TableCellFormat.text(plain(k)) to TableCellFormat.text(plain(x)) } ?: emptyMap()
                }) { typeArgument("String"); typeArgument("String") }
                propertyOfWithBinding<Document, Any?>(setOf(CMP, VAR, STR), "block", "List", accessor = { s: Document -> s.block }, mutator = { s: Document, v: Any? -> s.block = blocks(v) }) { typeArgument("Block") }
                // the top level sections are shown ordered by their sortKey
                propertyOfWithBinding<Document, Any?>(setOf(CMP, VAR, STR), "sortSections", "Boolean", accessor = { s: Document -> s.sortSections }, mutator = { s: Document, v: Any? -> s.sortSections = (v as? Boolean) ?: false })
            }
            data("Block", implementation = Block::class) {
                supertypes("DiagramElement")
            }
            data("Section", implementation = Section::class) {
                supertypes("Block")
                constructor_ { execution { Section() } }
                propertyOfWithBinding<Section, Any?>(setOf(CMP, VAR, STR), "title", "String", accessor = { s: Section -> s.title }, mutator = { s: Section, v: Any? -> s.title = (v as? String) ?: "" })
                propertyOfWithBinding<Section, Any?>(setOf(CMP, VAR, STR), "numbered", "Boolean", accessor = { s: Section -> s.numbered }, mutator = { s: Section, v: Any? -> s.numbered = (v as? Boolean) ?: true })
                propertyOfWithBinding<Section, Any?>(setOf(CMP, VAR, STR), "block", "List", accessor = { s: Section -> s.block }, mutator = { s: Section, v: Any? -> s.block = blocks(v) }) { typeArgument("Block") }
                // where the section goes among its siblings when its holder has sortSections true
                propertyOfWithBinding<Section, Any?>(setOf(CMP, VAR, STR), "sortKey", "String", isNullable = true, accessor = { s: Section -> s.sortKey }, mutator = { s: Section, v: Any? -> s.sortKey = plain(v)?.takeUnless { it == Unit }?.let { TableCellFormat.text(it) } })
                // the sub-sections are shown ordered by their sortKey
                propertyOfWithBinding<Section, Any?>(setOf(CMP, VAR, STR), "sortSections", "Boolean", accessor = { s: Section -> s.sortSections }, mutator = { s: Section, v: Any? -> s.sortSections = (v as? Boolean) ?: false })
            }
            data("Paragraph", implementation = Paragraph::class) {
                supertypes("Block")
                constructor_ { execution { Paragraph() } }
                constructor_ {
                    parameter(setOf(), "text", "String")
                    execution { args -> Paragraph().also { it.text = args[0] as? String ?: "" } }
                }
                // a plain String is a plain run
                propertyOfWithBinding<Paragraph, Any?>(setOf(CMP, VAR, STR), "run", "List", accessor = { s: Paragraph -> s.run }, mutator = { s: Paragraph, v: Any? -> s.run = (v as? Collection<*>)?.mapNotNull { r -> toRun(r) } ?: emptyList() }) { typeArgument("TextRun") }
                // sets the paragraph to one plain run
                propertyOfWithBinding<Paragraph, Any?>(setOf(CMP, VAR, STR), "text", "String", accessor = { s: Paragraph -> s.text }, mutator = { s: Paragraph, v: Any? -> s.text = (v as? String) ?: "" })
            }
            enum("TextStyle", TextStyle.entries.map { it.name }, implementation = TextStyle::class)
            data("TextRun", implementation = TextRun::class) {
                constructor_ { execution { TextRun() } }
                constructor_ {
                    parameter(setOf(), "text", "String")
                    execution { args -> TextRun().also { it.text = args[0] as? String ?: "" } }
                }
                propertyOfWithBinding<TextRun, Any?>(setOf(CMP, VAR, STR), "text", "String", accessor = { s: TextRun -> s.text }, mutator = { s: TextRun, v: Any? -> s.text = (v as? String) ?: "" })
                // TextStyle values or their names, e.g. Set('BOLD', 'ITALIC')
                propertyOfWithBinding<TextRun, Any?>(setOf(CMP, VAR, STR), "style", "Set", accessor = { s: TextRun -> s.style }, mutator = { s: TextRun, v: Any? -> s.style = (v as? Collection<*>)?.mapNotNull { toEnum<TextStyle>(it) }?.toSet() ?: listOfNotNull(toEnum<TextStyle>(v)).toSet() }) { typeArgument("TextStyle") }
                propertyOfWithBinding<TextRun, Any?>(setOf(CMP, VAR, STR), "ref", "String", isNullable = true, accessor = { s: TextRun -> s.ref }, mutator = { s: TextRun, v: Any? -> s.ref = (v as? String)?.takeIf { it.isNotEmpty() } })
                propertyOfWithBinding<TextRun, Any?>(setOf(CMP, VAR, STR), "href", "String", isNullable = true, accessor = { s: TextRun -> s.href }, mutator = { s: TextRun, v: Any? -> s.href = (v as? String)?.takeIf { it.isNotEmpty() } })
            }
            data("ListBlock", implementation = ListBlock::class) {
                supertypes("Block")
                constructor_ { execution { ListBlock() } }
                propertyOfWithBinding<ListBlock, Any?>(setOf(CMP, VAR, STR), "ordered", "Boolean", accessor = { s: ListBlock -> s.ordered }, mutator = { s: ListBlock, v: Any? -> s.ordered = (v as? Boolean) ?: false })
                // a plain String is an item of one plain paragraph
                propertyOfWithBinding<ListBlock, Any?>(setOf(CMP, VAR, STR), "item", "List", accessor = { s: ListBlock -> s.item }, mutator = { s: ListBlock, v: Any? ->
                    s.item = (v as? Collection<*>)?.mapNotNull { i -> when (i) { is ListItem -> i; is String -> ListItem().also { it.text = i }; else -> null } } ?: emptyList()
                }) { typeArgument("ListItem") }
            }
            data("ListItem", implementation = ListItem::class) {
                constructor_ { execution { ListItem() } }
                constructor_ {
                    parameter(setOf(), "text", "String")
                    execution { args -> ListItem().also { it.text = args[0] as? String ?: "" } }
                }
                propertyOfWithBinding<ListItem, Any?>(setOf(CMP, VAR, STR), "block", "List", accessor = { s: ListItem -> s.block }, mutator = { s: ListItem, v: Any? -> s.block = blocks(v) }) { typeArgument("Block") }
                propertyOfWithBinding<ListItem, Any?>(setOf(CMP, VAR, STR), "text", "String", accessor = { s: ListItem -> s.text }, mutator = { s: ListItem, v: Any? -> s.text = (v as? String) ?: "" })
            }
            data("TableBlock", implementation = TableBlock::class) {
                supertypes("Block")
                constructor_ { execution { TableBlock() } }
                propertyOfWithBinding<TableBlock, Any?>(setOf(CMP, VAR, STR), "table", "Table", accessor = { s: TableBlock -> s.table }, mutator = { s: TableBlock, v: Any? -> if (v is Table) s.table = v })
                propertyOfWithBinding<TableBlock, Any?>(setOf(CMP, VAR, STR), "caption", "String", isNullable = true, accessor = { s: TableBlock -> s.caption }, mutator = { s: TableBlock, v: Any? -> s.caption = v as? String })
            }
            enum("ChartKind", ChartKind.entries.map { it.name }, implementation = ChartKind::class)
            data("ChartBlock", implementation = ChartBlock::class) {
                supertypes("Block")
                constructor_ { execution { ChartBlock() } }
                // a reference: the table is usually also shown in a TableBlock
                propertyOfWithBinding<ChartBlock, Any?>(setOf(VAR, STR), "table", "Table", accessor = { s: ChartBlock -> s.table }, mutator = { s: ChartBlock, v: Any? -> if (v is Table) s.table = v })
                propertyOfWithBinding<ChartBlock, Any?>(setOf(CMP, VAR, STR), "kind", "ChartKind", accessor = { s: ChartBlock -> s.kind }, mutator = { s: ChartBlock, v: Any? -> s.kind = toEnum<ChartKind>(v) ?: ChartKind.BAR })
                propertyOfWithBinding<ChartBlock, Any?>(setOf(CMP, VAR, STR), "categoryColumn", "Integer", accessor = { s: ChartBlock -> s.categoryColumn.toLong() }, mutator = { s: ChartBlock, v: Any? -> s.categoryColumn = (v as? Number)?.toInt() ?: 0 })
                propertyOfWithBinding<ChartBlock, Any?>(setOf(CMP, VAR, STR), "valueColumn", "List", accessor = { s: ChartBlock -> s.valueColumn.map { it.toLong() } }, mutator = { s: ChartBlock, v: Any? -> s.valueColumn = (v as? Collection<*>)?.filterIsInstance<Number>()?.map { it.toInt() } ?: emptyList() }) { typeArgument("Integer") }
                propertyOfWithBinding<ChartBlock, Any?>(setOf(CMP, VAR, STR), "caption", "String", isNullable = true, accessor = { s: ChartBlock -> s.caption }, mutator = { s: ChartBlock, v: Any? -> s.caption = v as? String })
            }
            data("DiagramBlock", implementation = DiagramBlock::class) {
                supertypes("Block")
                constructor_ { execution { DiagramBlock() } }
                propertyOfWithBinding<DiagramBlock, Any?>(setOf(CMP, VAR, STR), "diagram", "Any", isNullable = true, accessor = { s: DiagramBlock -> s.diagram }, mutator = { s: DiagramBlock, v: Any? -> s.diagram = v.takeUnless { it == Unit } })
                propertyOfWithBinding<DiagramBlock, Any?>(setOf(CMP, VAR, STR), "caption", "String", isNullable = true, accessor = { s: DiagramBlock -> s.caption }, mutator = { s: DiagramBlock, v: Any? -> s.caption = v as? String })
            }
            data("TableOfContents", implementation = TableOfContents::class) {
                supertypes("Block")
                constructor_ { execution { TableOfContents() } }
            }
            data("PageBreak", implementation = PageBreak::class) {
                supertypes("Block")
                constructor_ { execution { PageBreak() } }
            }
        }
    }
}
