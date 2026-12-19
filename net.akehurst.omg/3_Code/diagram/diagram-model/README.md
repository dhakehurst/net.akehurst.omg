# diagram-model

A generic diagram model: nodes (which may contain other nodes and have ports), compartments and edges. It knows
nothing about the modelling language. Each element names the shape that draws it and carries the texts and options
that shape needs. It also has ladders (e.g. sequence diagrams), trees, typed tables and documents, and the AGL types
and `ModelToDiagram` that let an agl-m2m transform make them.

This module has no Compose dependency, so code that only builds or reads these models (e.g. on a server or in a
non-GUI library) can use it alone. The Compose views of the models are in [diagram-compose](../diagram-compose/README.md).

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
```

## Contents

| Type | Use |
|---|---|
| `Framed` | `Diagram`, `Ladder`, `Tree` and `Table` carry a frame heading: `frameKind` and `frameName` (UML 2.5.1 Annex A, e.g. "sd Checkout", "pkg Shopping"; SysML v2.0 view-frame, e.g. "«view» Vehicles : GeneralView"); `frameHeading` joins them; empty means no heading. `frameInfoTopRight`, `frameInfoBottomLeft` and `frameInfoBottomRight` are the lines of the info compartments in the other corners (SysML v2.0 8.2.3.26 `view-frame-info-compartment-tr/-bl/-br`: the view's expose, filter and annotations); empty means none. `frameInfo(FrameCorner)` reads one |
| `Diagram` | `name`, `kind`, the top-level `node`s and all `edge`s; `frameNodeId`, when set, names the top-level node the frame stands for (UML Annex A, e.g. "class Car", "stm Door", "act ProcessOrder"): drawn framed, its ports (ports, entry/exit points, activity parameter nodes) are on the frame and its children inside; `frameRounded` draws the frame as a round-cornered rectangle with only `frameName` at its upper left, no tab (UML activity frame, UMLDI `isActivityFrame`); `frameLabel` is the text the frame shows |
| `Node` | A box-like shape. `child` nodes make it a container; `port` nodes sit on its border; `compartment`s are named lists of texts |
| `Edge` | A line from `sourceId` to `targetId` (node or port ids), with an `EdgeEnd` (`decoration`, `label`) at each end. An edge made without an `id` gets `<sourceId>-<label>-><targetId>` (or `<sourceId>-><targetId>` without a label), so a transform that knows only the ends and the link name need not invent one |
| `Diagram.duplicateIds` | The ids that more than one node, port or edge has (e.g. two id-less edges with the same ends and label); `ModelToDiagram` reports them as errors, they are not merged |
| `DiagramElement` | What nodes and edges share: `id`, `shape`, `label`, `keyword` (e.g. stereotypes), `option` (e.g. `abstract`). The `id` is the only link to what is shown: the code that made the diagram maps it back |
| `Diagram.showOnly` | Keeps only the nodes with the given ids (and the edges between them); a kept node inside a removed one moves up; `frameNodeId` is cleared when its node is removed |
| `Ladder` | A ladder diagram, e.g. a sequence diagram: `rail`s side by side (e.g. lifelines), `step`s from top to bottom, `bar`s on rails (e.g. execution specifications) and `gate`s on its frame |
| `Rail` | A vertical line with a header shape (a lifeline) |
| `Step` | One row: a message from `sourceId` to `targetId` (each a rail or a gate; empty for a found message's source or a lost message's target), or a fragment over the `covered` rails with `operand`s (each a `guard` and its own steps) and `gate`s on its edge |
| `LadderGate` | A gate (point on the frame of the ladder or of a fragment) where a message starts or ends; its label is the gate's name. |
| `LadderBar` | A bar on rail `railId` from the row of step `startId` to the row of step `finishId` |
| `Tree` / `TreeItem` | A tree, e.g. a model browser: top-level `item`s, each with nested `child` items |
| `Table` / `TableColumn` / `TableRow` | A typed table: `column`s (`name`, `kind`: `ColumnKind` TEXT, NUMBER, INTEGER, DATE, DATETIME or BOOLEAN, optional `unit`) and `row`s, each with one `cell` value per column, kept as the transform made it (String, Long, Double, Boolean, kotlinx-datetime `LocalDate` / `LocalDateTime` or `kotlin.time.Instant`, null for no value). A row's `id` links it back to what it shows |
| `Table.text` / `TableCellFormat` | A cell as display text, formatted in one place (whole numbers without a decimal point, ISO dates, `yyyy-mm-dd hh:mm` date-times, empty for no value) |
| `Table.check` | The cells whose value does not fit the column's kind (and rows with too many cells); `ModelToDiagram` reports them as warnings |
| `Table.rowsSortedBy` | The rows ordered by the typed values of a column (no value first, or last with `noValueLast`) |
| `Table.sortColumn` / `sortDescending` / `shownRow` | The order of the rows in every view of the table (table view, chart, lazy or paged views): set `sortColumn` (and `sortDescending`) and the views show `shownRow`, the rows sorted by that column with rows without a value last; null shows `row` as made |
| `Document` | A document made by a transform: `title`, `subtitle`, `property` (e.g. version, author) and `block`s. Holds only structure; `sectionNumbers()` and `sectionOutline()` give what the view needs for numbering and the table of contents, both in the shown order |
| `sortSections` / `Section.sortKey` / `shownBlock` | `Document.sortSections` and `Section.sortSections` (default false) show the holder's sub-sections ordered by their `sortKey` (as text, no key last), then `title`; other blocks keep their order before the sections. Views, numbering, the outline and `allBlock` follow `shownBlock` |
| `Block` | What document parts share (a `DiagramElement`, so `id` links a block back to what it is about): `Section` (`title`, `numbered`, nested `block`s), `Paragraph` (`run`s of `TextRun`: `text`, `style` set of `TextStyle` PLAIN/BOLD/ITALIC/CODE, `ref` = the id of the element the text is about, `href`), `ListBlock` (`ordered`, `item`s of `ListItem` holding blocks), `TableBlock` (`table`, `caption`), `ChartBlock` (another view of a `table`: `kind` BAR/STACKED_BAR/LINE/PIE/XY, `categoryColumn`, `valueColumn`s (one series each), `caption`; for XY, an x-y (scatter) chart, `categoryColumn` is the x axis and must be a NUMBER, INTEGER, DATE or DATETIME column, and each row is one point; `isCategoryColumnValid` checks it), `DiagramBlock` (`diagram`: any diagram model object, `caption`), `TableOfContents`, `PageBreak` |
| `DiagramTypesDomain` | The AGL types of these classes, so that an agl-m2m transform can create and fill a diagram, table or document (see below) |
| `ModelToDiagram` | Runs an agl-m2m transform from a generated metamodel (its AGL types domain) to diagrams, ladders, trees, tables and documents (`transformName` picks one transform of several). Adds a computed `diagramId` property to the metamodel's root element type (from an `idOf` function, else generated); language subclasses add more computed text properties. Used by `UmlToDiagram` and `SysmlToDiagram` |

The classes are simple and mutable so that an agl-m2m transform can build them. The UML shapes are in
[uml-2_5_1-diagrams](../../uml/v2_5_1/README.md) and the SysML v2 shapes in [sysml-2_0-diagrams](../../sysml/v2_0/README.md); the UML diagram demo shows a complete transform from a UML
model to a diagram. What a tree or a table shows is decided entirely by the transform that makes it, e.g. a
containment tree or a table of attributes.

It uses only `kotlinx-datetime`, `kotlinx-serialization-json` and `agl-processor` from [net.akehurst.language](https://github.com/dhakehurst/net.akehurst.language).

## Sending models to another machine (serialisation)

The model classes (`Document` and every `Block`, `Table`, `Tree`, `Diagram`, `Ladder` and their parts) are
kotlinx-serialization `@Serializable`, so a document, table or diagram made on a server (e.g. by an agl-m2m
transform) can be sent as it is to a client on another machine (e.g. a browser app over RPC). Use
`DiagramModelJson`, which registers the polymorphic types:

```kotlin
val json = DiagramModelJson.default
val text = json.encodeToString(Document.serializer(), document)
val copy = json.decodeFromString(Document.serializer(), text)
```

- Blocks are polymorphic over `Block`, with a `"type"` field holding the class name (e.g. `"Section"`).
- Each table cell keeps its type (`{"t":"Long","v":"42"}`), so `Table.check`, `rowsSortedBy` and charts work the
  same after a round trip. Cell types: String, Long, Int, Short, Byte, Double, Float, Boolean, `LocalDate`,
  `LocalDateTime`, `kotlin.time.Instant`, Unit and null; any other value fails with an error that names its class.
- `DiagramBlock.diagram` may hold a `Diagram`, `Ladder`, `Tree` or `Table`. Other diagram objects (and other
  `Block` kinds) are registered by the caller:
  `DiagramModelJson.json(SerializersModule { polymorphic(Any::class) { subclass(MyDiagram.serializer()) } })`.
  An object of a class that is not registered fails with an error that names the class.
- Nothing in the model points to the transform's source model: the element `id` (and `TextRun.ref`) is the link
  back on either side. Derived values (`allNode`, `Paragraph.text`, section numbers, ...) are not sent; they are
  computed again on the receiving side.
- The `Json` ignores unknown keys (an older client can read a newer server's output) and leaves out default values.

## Typed tables and documents in a transform

In an agl-m2m transform a plain string is a TEXT column, a ListBlock item and a paragraph run; other columns, runs and
dates are made with constructors. Enum values are given by name (or as `'INTEGER'.toEnum<ColumnKind>()`).

A relation makes one row or section per source object but cannot sort, so the order is given in the model: `sortColumn`
(and `sortDescending`) on a `Table`, and `sortKey` on each section with `sortSections == true` on the holder.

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
    sortColumn == 1
    sortDescending == true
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
        Section { title == 'Classes'  sortSections == true  block == d_sections },  // each with sortKey == c.name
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
