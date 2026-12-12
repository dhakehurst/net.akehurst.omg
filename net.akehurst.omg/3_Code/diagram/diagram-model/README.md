# diagram-model

A generic diagram model: nodes (which may contain other nodes and have ports), compartments and edges. It knows
nothing about the modelling language. Each element names the shape that draws it and carries the texts and options
that shape needs.

The module has the group `net.akehurst.omg` and the Kotlin package `net.akehurst.omg.diagram`.

```kotlin
val diagram = Diagram().apply {
    name = "Vehicles"
    node = listOf(
        Node().apply { id = "Car"; shape = "Class"; label = "Car" },
        Node().apply { id = "Engine"; shape = "Class"; label = "Engine" },
    )
    edge = listOf(
        Edge().apply { id = "e1"; shape = "Association"; sourceId = "Car"; targetId = "Engine" }
    )
}
val state = diagram.toCompoundGraphState(UmlShapeRegistry)   // for layout-graph's CompoundGraphLayoutView
```

## Contents

| Type | Use |
|---|---|
| `Diagram` | `name`, `kind`, the top-level `node`s and all `edge`s |
| `Node` | A box-like shape. `child` nodes make it a container; `port` nodes sit on its border; `compartment`s are named lists of texts |
| `Edge` | A line from `sourceId` to `targetId` (node or port ids), with an `EdgeEnd` (`decoration`, `label`) at each end |
| `DiagramElement` | What nodes and edges share: `id`, `shape`, `label`, `keyword` (e.g. stereotypes), `option` (e.g. `abstract`). The `id` is the only link to what is shown: the code that made the diagram maps it back |
| `ShapeRegistry` | Turns a node's `shape` name into Compose content, and an edge's into a line style; `incomingSides` / `outgoingSides` limit where edge ends attach to a node (layout-graph `FlowSide`, e.g. fork/join bars take edges only on their long sides; needs compose inwork-2.4.10 4e399ba or later); `busGroup` draws edges of one group that meet a node on the same side as one tree (layout-graph BUS routing, used when any edge has a group), e.g. UML generalisations in the shared target style |
| `Diagram.showOnly` | Keeps only the nodes with the given ids (and the edges between them); a kept node inside a removed one moves up |
| `Diagram.toCompoundGraphState` | Converts a diagram for the `layout-graph` view: containers become nested graphs, ports become border nodes; fails if a node, port or edge id is used twice |
| `Ladder` | A ladder diagram, e.g. a sequence diagram: `rail`s side by side (e.g. lifelines), `step`s from top to bottom, and `bar`s on rails (e.g. execution specifications) |
| `Rail` | A vertical line with a header shape (a lifeline) |
| `Step` | One row: a message from rail `sourceId` to rail `targetId`, or a fragment over the `covered` rails with `operand`s (each a `guard` and its own steps) |
| `LadderBar` | A bar on rail `railId` from the row of step `startId` to the row of step `finishId` |
| `Ladder.toLadderLayoutState` | Converts a ladder for the `layout-graph` ladder view (`LadderLayoutView`), drawing rails, steps and fragments with a `LadderShapeRegistry` |
| `Tree` / `TreeItem` | A tree, e.g. a model browser: top-level `item`s, each with nested `child` items |
| `Tree.toTreeViewNodes` | Converts a tree to the nodes of the `components` `TreeView`; items are drawn with a `TreeShapeRegistry` (default: keywords and label; `IconTreeShapes` adds a small symbol, a `TreeIcon`, before each item, as `UmlTreeShapes` and `SysmlTreeShapes` do) |
| `Table` / `TableColumn` / `TableRow` | A typed table: `column`s (`name`, `kind`: `ColumnKind` TEXT, NUMBER, INTEGER, DATE, DATETIME or BOOLEAN, optional `unit`) and `row`s, each with one `cell` value per column, kept as the transform made it (String, Long, Double, Boolean, kotlinx-datetime `LocalDate` / `LocalDateTime` or `kotlin.time.Instant`, null for no value). A row's `id` links it back to what it shows |
| `Table.text` / `TableCellFormat` | A cell as display text, formatted in one place (whole numbers without a decimal point, ISO dates, `yyyy-mm-dd hh:mm` date-times, empty for no value) |
| `Table.check` | The cells whose value does not fit the column's kind (and rows with too many cells); `ModelToDiagram` reports them as warnings |
| `Table.rowsSortedBy` | The rows ordered by the typed values of a column (no value first) |
| `TableModelView` | Shows a table with the `components` `TableView`: a header row with a thick line under it, each column as wide as its widest text, NUMBER and INTEGER columns right aligned; click a heading to sort by its values; `onRowClick` gives the clicked row. Colours come from the current `MaterialTheme` (`TableModelDefaults.colors()`: header `surfaceVariant` with `onSurfaceVariant` text, the line under it `outline`, cell borders `outlineVariant`, row text the content colour), so it can be read in light and dark themes; pass `colors` to change them. `lazy = true` composes only the rows on screen and keeps the header in place while the rows scroll (give the table a bounded height; not in a vertically scrolling parent) |
| `Document` | A document made by a transform: `title`, `subtitle`, `property` (e.g. version, author) and `block`s. Holds only structure; `sectionNumbers()` and `sectionOutline()` give what the view needs for numbering and the table of contents |
| `Block` | What document parts share (a `DiagramElement`, so `id` links a block back to what it is about): `Section` (`title`, `numbered`, nested `block`s), `Paragraph` (`run`s of `TextRun`: `text`, `style` set of `TextStyle` PLAIN/BOLD/ITALIC/CODE, `ref` = the id of the element the text is about, `href`), `ListBlock` (`ordered`, `item`s of `ListItem` holding blocks), `TableBlock` (`table`, `caption`), `ChartBlock` (another view of a `table`: `kind` BAR/STACKED_BAR/LINE/PIE/XY, `categoryColumn`, `valueColumn`s (one series each), `caption`; for XY, an x-y (scatter) chart, `categoryColumn` is the x axis and must be a NUMBER, INTEGER, DATE or DATETIME column, and each row is one point; `isCategoryColumnValid` checks it), `DiagramBlock` (`diagram`: any diagram model object, `caption`), `TableOfContents`, `PageBreak` |
| `compose.DocumentModelView` | Shows a document with Compose only (no platform views, so the same content can be drawn off screen to an image, SVG or PDF): numbered headings, styled runs, lists, tables, a table of contents; diagrams through `DocumentDiagramRenderers` (`graph`, `ladder`, `tree`, or your own `DocumentDiagramRenderer`); charts through a `chart` renderer given by the caller (the module has no chart library); `onElementClick` gets the id of a clicked linked run or table row |
| `DiagramTypesDomain` | The AGL types of these classes, so that an agl-m2m transform can create and fill a diagram, table or document (see below) |
| `ModelToDiagram` | Runs an agl-m2m transform from a generated metamodel (its AGL types domain) to diagrams, ladders, trees, tables and documents (`transformName` picks one transform of several). Adds a computed `diagramId` property to the metamodel's root element type (from an `idOf` function, else generated); language subclasses add more computed text properties. Used by `UmlToDiagram` and `SysmlToDiagram` |
| `compose` package | Shapes shared by the language shape registries: `DiagramStyle`, `DiagramText`, `DiagramEdgeSymbols` (arrow heads, triangles, diamonds), `PortSquare` (a port: a small square; its name is the port label, placed by the layout via `ShapeRegistry.portLabelContent`), `diagramNode`, `diagramEdge`, `diagramOutline`, `NameCompartment`, `ListCompartment`, `ChildrenCompartment`, `guillemets` |

The classes are simple and mutable so that an agl-m2m transform can build them. The UML shapes are in
[uml-2_5_1-diagrams](../../uml/v2_5_1/README.md) and the SysML v2 shapes in [sysml-2_0-diagrams](../../sysml/v2_0/README.md); the UML diagram demo shows a complete transform from a UML
model to a diagram. What a tree or a table shows is decided entirely by the transform that makes it, e.g. a
containment tree or a table of attributes.

It uses `layout-graph` and `components` from [net.akehurst.kotlin.compose](https://github.com/dhakehurst/net.akehurst.kotlin.compose)
and `agl-processor` from [net.akehurst.language](https://github.com/dhakehurst/net.akehurst.language).

## Typed tables and documents in a transform

In an agl-m2m transform a plain string is a TEXT column, a ListBlock item and a paragraph run; other columns, runs and
dates are made with constructors. Enum values are given by name (or as `'INTEGER'.toEnum<ColumnKind>()`).

```
domain dgm t: Table {
    name == p.name
    column == List(
        'Class',
        TableColumn(name := 'Attributes', kind := 'INTEGER'.toEnum<ColumnKind>()) {},
        TableColumn(name := 'Mass', kind := 'NUMBER'.toEnum<ColumnKind>(), unit := 'kg') {},
        TableColumn(name := 'Due', kind := 'DATE'.toEnum<ColumnKind>()) {}
    )
    row == t_rows
}
...
domain dgm r: TableRow { id == c.diagramId  cell == List(c.name, c.ownedAttribute.size, c.mass, LocalDate(iso := c.due) {}) }
```

```
domain dgm d: Document {
    title == n
    property == Map(Pair('version', '1.0'))
    block == [
        TableOfContents { },
        Section { title == 'Introduction'  numbered == false  block == [
            Paragraph { run == List('Package ', TextRun(text := n) { ref := p.diagramId  style := Set('BOLD') }, '.') }
        ] },
        Section { title == 'Classes'  block == d_sections },
        Section { title == 'Summary'  block == [
            TableBlock { table == d_table  caption == 'Features' },
            ChartBlock { table == d_table  kind == 'BAR'  categoryColumn == 0  valueColumn == List(1, 2) },
            DiagramBlock { diagram == d_diagram }
        ] }
    ]
}
```

Other constructors: `Paragraph(text := '...') {}`, `ListItem(text := '...') {}`, `TextRun(text := '...') {}`,
`LocalDate(year := 2026, month := 12, day := 9) {}`, `LocalDateTime(year, month, day, hour, minute)` or `(iso := '...')`.
A complete example, a UML package to a document with a class diagram, is `UmlDocumentRules` in
[uml-2_5_1-diagrams](../../uml/v2_5_1/README.md), tested (and drawn to a PNG) in uml-2_5_1-demo-diagrams.
