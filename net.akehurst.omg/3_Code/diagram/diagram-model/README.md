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
| `ShapeRegistry` | Turns a node's `shape` name into Compose content, and an edge's into a line style; `incomingSides` / `outgoingSides` limit where edge ends attach to a node (layout-graph `FlowSide`, e.g. fork/join bars take edges only on their long sides; needs compose inwork-2.4.10 4e399ba or later) |
| `Diagram.showOnly` | Keeps only the nodes with the given ids (and the edges between them); a kept node inside a removed one moves up |
| `Diagram.toCompoundGraphState` | Converts a diagram for the `layout-graph` view: containers become nested graphs, ports become border nodes; fails if a node, port or edge id is used twice |
| `Ladder` | A ladder diagram, e.g. a sequence diagram: `rail`s side by side (e.g. lifelines), `step`s from top to bottom, and `bar`s on rails (e.g. execution specifications) |
| `Rail` | A vertical line with a header shape (a lifeline) |
| `Step` | One row: a message from rail `sourceId` to rail `targetId`, or a fragment over the `covered` rails with `operand`s (each a `guard` and its own steps) |
| `LadderBar` | A bar on rail `railId` from the row of step `startId` to the row of step `finishId` |
| `Ladder.toLadderLayoutState` | Converts a ladder for the `layout-graph` ladder view (`LadderLayoutView`), drawing rails, steps and fragments with a `LadderShapeRegistry` |
| `Tree` / `TreeItem` | A tree, e.g. a model browser: top-level `item`s, each with nested `child` items |
| `Tree.toTreeViewNodes` | Converts a tree to the nodes of the `components` `TreeView`; items are drawn with a `TreeShapeRegistry` (default: keywords and label; `IconTreeShapes` adds a small symbol, a `TreeIcon`, before each item, as `UmlTreeShapes` and `SysmlTreeShapes` do) |
| `Table` / `TableRow` | A table: `column` headings and `row`s, each with one `cell` text per column |
| `TableModelView` | Shows a table with the `components` `TableView`: a grey header row with a thick line under it, each column as wide as its widest text |
| `DiagramTypesDomain` | The AGL types of these classes, so that an agl-m2m transform can create and fill a diagram |
| `ModelToDiagram` | Runs an agl-m2m transform from a generated metamodel (its AGL types domain) to diagrams, ladders, trees and tables. Adds a computed `diagramId` property to the metamodel's root element type (from an `idOf` function, else generated); language subclasses add more computed text properties. Used by `UmlToDiagram` and `SysmlToDiagram` |
| `compose` package | Shapes shared by the language shape registries: `DiagramStyle`, `DiagramText`, `DiagramEdgeSymbols` (arrow heads, triangles, diamonds), `PortSquare` (a port: a small square; its name is the port label, placed by the layout via `ShapeRegistry.portLabelContent`), `diagramNode`, `diagramEdge`, `diagramOutline`, `NameCompartment`, `ListCompartment`, `ChildrenCompartment`, `guillemets` |

The classes are simple and mutable so that an agl-m2m transform can build them. The UML shapes are in
[uml-2_5_1-diagrams](../../uml/v2_5_1/README.md) and the SysML v2 shapes in [sysml-2_0-diagrams](../../sysml/v2_0/README.md); the UML diagram demo shows a complete transform from a UML
model to a diagram. What a tree or a table shows is decided entirely by the transform that makes it, e.g. a
containment tree or a table of attributes.

It uses `layout-graph` and `components` from [net.akehurst.kotlin.compose](https://github.com/dhakehurst/net.akehurst.kotlin.compose)
and `agl-processor` from [net.akehurst.language](https://github.com/dhakehurst/net.akehurst.language).
