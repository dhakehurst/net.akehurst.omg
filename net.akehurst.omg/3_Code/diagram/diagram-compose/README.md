# diagram-compose

Compose views of the [diagram-model](../diagram-model/README.md) classes: the conversion of diagrams and ladders to the
`layout-graph` views, the tree and table views, the document view, and the shapes shared by the UML and SysML shape
registries. Code that only builds or reads the models does not need this module; use diagram-model alone.

The module has the group `net.akehurst.omg` and the Kotlin package `net.akehurst.omg.diagram.compose` (the model
classes stay in `net.akehurst.omg.diagram`). It depends on (`api`) diagram-model, so it brings the model classes
with it.

```kotlin
val diagram: Diagram = ...                                    // made by hand or by a ModelToDiagram transform
val state = diagram.toCompoundGraphState(UmlShapeRegistry)   // for layout-graph's CompoundGraphLayoutView
```

## Contents

| Type | Use |
|---|---|
| `ShapeRegistry` | Turns a node's `shape` name into Compose content, and an edge's into a line style; `incomingSides` / `outgoingSides` limit where edge ends attach to a node (layout-graph `FlowSide`, e.g. fork/join bars take edges only on their long sides; needs compose inwork-2.4.10 4e399ba or later); `busGroup` draws edges of one group that meet a node on the same side as one tree (layout-graph BUS routing, used when any edge has a group), e.g. UML generalisations in the shared target style |
| `Diagram.toCompoundGraphState` | Converts a diagram for the `layout-graph` view: containers become nested graphs, ports become border nodes; fails if a node, port or edge id is used twice; `frame = true` puts all nodes in an outer container node (`FRAME_NODE_ID`) drawn as the diagram's frame with its heading tab and its info compartments (`FrameNodeView`), so the frame pans and zooms with the diagram; with a `Diagram.frameNodeId` the frame node is that node (same id): its ports are on the frame's border, its children inside the frame with the other top-level nodes, and its own shape is not drawn; a `Diagram.frameRounded` frame is drawn round-cornered with just the name (`FrameNodeView(rounded = true)`) |
| `Ladder.toLadderLayoutState` | Converts a ladder for the `layout-graph` ladder view (`LadderLayoutView`), drawing rails, steps and fragments with a `LadderShapeRegistry`; a message end on a ladder gate meets the frame, one on a fragment gate meets the fragment's edge (on the side nearer the rail at the other end; the gate's name by that end); found messages start left of their rail, lost ones end right of it (`DiagramEdgeSymbols.filledDot` / `arrowToDot` draw the dots in UML); `frame = true` draws the frame with the ladder's heading (needs compose inwork-2.4.10 2880737 or later); the ladder's frame info compartments go in layout-graph's frame information tabs (`addFrameInfo`, needs compose with LadderFrameCorner, branch claude/project-thread-th4iq5 or inwork-2.4.10 once merged) |
| `Tree.toTreeViewNodes` | Converts a tree to the nodes of the `components` `TreeView`; items are drawn with a `TreeShapeRegistry` (default: keywords and label; `IconTreeShapes` adds a small symbol, a `TreeIcon`, before each item, as `UmlTreeShapes` and `SysmlTreeShapes` do) |
| `TableModelView` | Shows a table with the `components` `TableView`: a header row with a thick line under it, each column as wide as its widest text, NUMBER and INTEGER columns right aligned; click a heading to sort by its values; `onRowClick` gives the clicked row. Colours come from the current `MaterialTheme` (`TableModelDefaults.colors()`: header `surfaceVariant` with `onSurfaceVariant` text, the line under it `outline`, cell borders `outlineVariant`, row text the content colour), so it can be read in light and dark themes; pass `colors` to change them. `lazy = true` composes only the rows on screen and keeps the header in place while the rows scroll (give the table a bounded height; not in a vertically scrolling parent) |
| `DiagramFrame` | Draws content in a frame with a heading (a `Framed`'s `frameHeading`, or a string) in a name tab with a cut-off corner at the top left, and the `Framed`'s info compartments (or an `info` map) in tabs at the other corners (`FrameInfoCompartment`, lines on the two inner sides, inner corner cut off); the frame is at least as wide as its tabs; `show = false` or an empty heading draws the content alone. It wraps the content's size, so it suits trees and tables; the pan/zoom graph and ladder views fill their area, so a frame round them would frame the window, not the diagram: for a graph use `toCompoundGraphState(frame = true)`, for a ladder `toLadderLayoutState(frame = true)` |
| `DocumentModelView` | Shows a document with Compose only (no platform views, so the same content can be drawn off screen to an image, SVG or PDF): numbered headings, styled runs, lists, tables, a table of contents; diagrams through `DocumentDiagramRenderers` (`graph`, `ladder`, `tree`, or your own `DocumentDiagramRenderer`); charts through a `chart` renderer given by the caller (the module has no chart library); `onElementClick` gets the id of a clicked linked run or table row; link and code-run colours come from the current `MaterialTheme` (`DocumentModelDefaults.colors()`: links `primary`, code `onSurfaceVariant` on `surfaceVariant`, the box of a missing chart or diagram renderer `outlineVariant`), so it can be read in light and dark themes; pass `colors` to change them; composes the whole document at once (for drawing it in one go, e.g. to an image or a PDF) |
| `LazyDocumentModelView` | The same document view in a `LazyColumn` that composes only the items on screen (one item per section heading and one per other block), for long documents on screen; give it a bounded height. `DocumentLazyItems(document)` cuts the document into items and finds the item of a block or table-row id; `state.scrollToElement(items, id)` scrolls a caller-given `LazyListState` to it (for an outline, a table of contents or search hits). Clicking a `TableOfContents` entry scrolls to its section (`tocNavigates`); takes the same `colors` |
| Shared shapes | Shapes shared by the language shape registries: `DiagramStyle`, `DiagramText`, `DiagramEdgeSymbols` (arrow heads, triangles, diamonds), `PortSquare` (a port: a small square; its name is the port label, placed by the layout via `ShapeRegistry.portLabelContent`), `diagramNode`, `diagramEdge`, `diagramOutline`, `NameCompartment`, `ListCompartment`, `ChildrenCompartment`, `guillemets` |

The UML shapes are in [uml-2_5_1-diagrams](../../uml/v2_5_1/README.md) and the SysML v2 shapes in
[sysml-2_0-diagrams](../../sysml/v2_0/README.md).

It uses `layout-graph` and `components` from [net.akehurst.kotlin.compose](https://github.com/dhakehurst/net.akehurst.kotlin.compose)
and Compose Multiplatform (`ui`, `foundation`, `material3`).
