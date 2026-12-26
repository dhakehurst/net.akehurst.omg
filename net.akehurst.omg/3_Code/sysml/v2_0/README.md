# SysML 2.0

Kotlin Multiplatform SysML 2.0, generated from `specs/sysml_patched.xmi`, a patched copy of the OMG XMI
`specs/SysML_2-0_ptc-25-02-15.xmi`.

SysML 2.0 extends KerML, so the SysML modules are generated from three XMI files together: the UML primitive types,
the patched KerML XMI and the patched SysML XMI. The KerML metaclasses are generated again inside the SysML packages
(`net.akehurst.omg.sysml.v2_0.api.KerML...`); the SysML modules do not use the [KerML modules](../../kerml/v1_0/README.md).

## Modules

All modules have the group `net.akehurst.omg`. The Kotlin package is `net.akehurst.omg.sysml.v2_0`.

| Module | Contents |
|---|---|
| `sysml-2_0-api` | Generated: one interface per metaclass, in `api.KerML.<Package>` and `api.SysML.<Package>` (e.g. `api.SysML.Systems.Parts.PartDefinition`), `SysML_ModelFactory`, `SysML_ModelBuilder`, `SysML_ModelResolver`, `SysML_ModelAsString`, `SysML_ModelReflective` (by-name API, see the [UML README](../../uml/v2_5_1/README.md#building-a-model-by-name)), and the derivations of derived properties |
| `sysml-2_0-ram` | Generated: in-memory classes that implement the api, created by `SysML_ModelFactoryRam` |
| `sysml-2_0-agl-types` | Generated: `SysMLTypesDomain`, the AGL types of SysML (KerML included), bound to the ram classes, so that AGL expressions and agl-m2m transforms can read, create and set SysML objects. Package `agl.types` |
| `sysml-2_0-diagrams` | SysML v2 diagrams: the agl-m2m transform from SysML to the generic [diagram model](../../diagram/diagram-model/README.md) (`SysmlToDiagram`, `SysmlGeneralViewRules`, `SysmlInterconnectionViewRules`, `SysmlActionFlowViewRules`, `SysmlStateTransitionViewRules`, `SysmlSequenceViewRules`, `SysmlBrowserGridRules`; package `net.akehurst.omg.sysml.v2_0.diagrams`) and the Compose shapes that draw them, built on [diagram-compose](../../diagram/diagram-compose/README.md) (`SysmlShapeRegistry`; package `...diagrams.compose`). So far the General (gv), Interconnection (iv), Action Flow (afv), State Transition (stv), Sequence (sv), Browser (bv) and Grid (grv) Views, i.e. all standard views except Geometry; also `SysmlTreeShapes` (tree symbols) and `SysmlLadderShapeRegistry` (sequence) |
| `sysml-2_0-demo-diagrams` | Demo (not published): examples built in code (`SysmlExamples`): vehicles shown as a General View, a vehicle's parts, ports and connectors shown as an Interconnection View, an action with parameters, a fork, start and done, successions and flows shown as an Action Flow View, lamp states with a nested state shown as a State Transition View, three parts exchanging messages shown as a Sequence View, and the vehicles package as a Browser View (tree) and a Grid View (table) (`SysmlDemoApp`, JVM `main`) |

The builder and `asString` have root functions for `Package` and `LibraryPackage`.

## Building a model in code

As in KerML, ownership is held by relationships and names are set as `declaredName`; `owner`, `ownedMember`, `name`
and the other derived properties are computed when they are read.

The specific end of an owned specialization need not be set: a `FeatureTyping`, `Subclassification`, `Subsetting` or
`Redefinition` (also `Conjugation`, `Disjoining`, `FeatureInverting`, `TypeFeaturing`) in the `ownedRelationship` of a
type, with no `typedFeature`, `subclassifier`, `subsettingFeature`, `redefiningFeature` (`specific`, ...) set, has
that type as its specific end, as in the textual notation (`part engine : Engine;`). A value that is set is kept.

```kotlin
val factory = SysML_ModelFactoryRam("myModel")
val root = SysML_ModelBuilder.Package(factory, "RootPackage") {
    declaredName("Root Package")
    ownedRelationshipOrderedSet {
        OwningMembership("SubPackageMembership") {
            ownedRelatedElementOrderedSet {
                Package("SubPackage") { declaredName("Sub Package") }
            }
        }
    }
}
println(SysML_ModelAsString.Package_asString(root))
```

## Implied relationships

Some relationships are implied by the spec but are not written in the textual notation (the OMG Pilot Implementation
adds them as implicit relationships). `SysML_ImpliedRelationships.addTo(roots)` (`sysml-2_0-ram`, package
`net.akehurst.omg.sysml.v2_0.ram`) adds them to the given elements and everything they own. Call it once names are
resolved (e.g. after AGL's semantic analysis); calling it again adds nothing that is already there. So far:

- `TransitionUsage` (`checkTransitionUsageSuccessionSourceSpecialization`): the first end of the transition's
  succession (the empty source end of `transition t first a then b`) gets a `ReferenceSubsetting` to the transition's
  `source`, so the succession relates `a` and `b` and `TransitionUsage.target` is `b`. The end must be an end Feature
  (`isEnd`), as the parser sets it for a member of an `EndFeatureMembership`.
- A succession owned as a feature (`entry; then a;`, `then a2;` in an action body): its empty first end gets a
  `ReferenceSubsetting` to the nearest occurrence usage owned before it by the same type, skipping non-occurrence
  usages and transitions (the textual notation's "lexically previous" source, SysML 2.0 Part 1, 7.17.4). Lexical order
  is the owner's `ownedRelationship` order. Not done for an end that already has a `ReferenceSubsetting` or is a feature
  chain. (This is a rule of the textual notation, not a `check` constraint.)

## AGL types

`SysMLTypesDomain().types` is an AGL types domain with a namespace per metamodel package. Properties are named as in
the XMI and resolve across namespaces (e.g. `PartUsage` has `declaredName` from KerML `Element`). Objects can be
constructed and set by name:

```kotlin
val defs = SysMLTypesDomain().types.namespace.flatMap { it.ownedTypes }
val partUsage = defs.first { it.name.value == "PartUsage" } as DataType
val obj = partUsage.constructors.first { it.parameters.size == 1 }.execution!!.invoke(listOf("_p1"))!!
val declaredName = partUsage.type().allResolvedProperty.entries.first { it.key.value == "declaredName" }.value.original
declaredName.mutator!!.invoke(obj, "engine")
```

## The patched XMI

The OMG XMI does not set the aggregation of composite properties, and some of its OCL has errors or is missing. Every
change made in `sysml_patched.xmi` is listed in [specs/ocl-fixes.md](specs/ocl-fixes.md).
[spec-problems.md](../../spec-problems.md) summarises the problems.

## Diagrams

```kotlin
val result = SysmlToDiagram(factory).transform(SysmlGeneralViewRules.transform, listOf(rootPackage))
val state = result.diagrams.first().toCompoundGraphState(SysmlShapeRegistry)   // for CompoundGraphLayoutView
```

The General View shows the definitions, usages and packages owned by the given packages (ports are shown on their
owner), with specialization, subsetting, redefinition, composite and reference features, and dependencies as edges.
Each element's keyword comes from its metaclass (`part def`, `part`, `attribute def`, ...) and a feature's label adds
its types (`engine : Engine`). The diagram ids come from `idOf` when given (e.g. an element id), else they are
generated. Subsetting is drawn with a hollow triangle (as subclassification) and redefinition with a hollow triangle
and a bar, as in SysML 2.0 Part 1, 8.2.3. Ports are small rounded squares with their name outside.

The Interconnection View (`SysmlInterconnectionViewRules`, given a definition or usage) draws the subject as a
container holding the parts and items it owns, at any depth, with their ports on their borders. Connections,
interfaces, bindings (`=`) and flows (filled arrow) owned inside it are edges between the connected features; an end
given by a feature chain such as `tank.fuelOut` is drawn at the node the chain leads to. A part or item usage also shows
the ports it gets from its types (e.g. `engine : Engine` shows Engine's `fuelIn`), with the path id
'<usage id>.fuelIn', so a connection `connect tank.fuelOut to engine.fuelIn` is drawn between them
(`SysmlInterconnection`, added after the transform through `ModelToDiagram.completeDiagram`). Other inherited features
(parts, items) are not shown.

The Action Flow View (`SysmlActionFlowViewRules`, given an action definition or usage) draws the subject as a
container holding the actions it owns, at any depth, with the parameters (features with a direction) on the borders,
labelled e.g. `in fuel : Fuel`. Fork and join nodes are bars, decision and merge nodes diamonds. Successions are
dashed lines with an open arrow, flows solid lines with a filled arrow, succession flows dashed with a filled arrow.
The `start` and `done` of an action (features every action inherits from the library's `Actions::Action`) are drawn
inside it as a start node (filled circle) and a done node (bull's eye), once each per action, when its successions refer
to them (`first start then generate;`, `then done;`); see `SysmlStartDone`. Their diagram ids are `<action id>#start`
and `<action id>#done`. The library need not be loaded: an unresolved reference to `start` or `done` counts too.

The State Transition View (`SysmlStateTransitionViewRules`, given a state definition or usage) draws the subject as a
container holding the states it owns, at any depth. Each entry action (`entry; then off;`) is an initial node (a
filled circle). Transitions go from source to target with the label `trigger [guard] / effect`; triggers, guards and
effects are shown by name (a trigger without a name by the types of its `payloadParameter`, which is only found when the
payload has direction `in`, as `ParameterMembership` requires). Successions owned by the subject or its states
(`SuccessionAsUsage` or KerML `Succession`, e.g. `entry; then off;`) are unlabelled transitions; from text, call
`SysML_ImpliedRelationships.addTo` first so that their empty source end refers to the entry action.

The Sequence View (`SysmlSequenceViewRules`, given e.g. a part definition) makes a ladder: the parts it owns are
lifelines, and the flows (messages) it owns are steps from the lifeline of the source end to that of the target end
(`SysmlMessageEnds`: the first feature of the end's chain, e.g. `driver` in `driver.pushPedal`). The ends of
`message m from a.x to b.y` are its two parameters, which reference the chains `a.x` and `b.y`; the ends of
`flow f from a.x to b.y` are flow ends that reference `a` and `b` and own features that redefine `x` and `y`; both are
drawn from lifeline `a` to lifeline `b`. Messages are ordered by time
(`SysmlMessageOrder`): a message comes after the event at its source end and before the event at its target end, and
the successions owned by the subject, its lifelines, their types and all supertypes (`then` between event occurrences, `first a then b`
between messages) order their ends. Messages these do not order, or that are on a cycle, keep their owned order.

The Browser View (`SysmlBrowserGridRules.browserView`) makes a tree of a package's members, and of the members of
each member that is a namespace, each with its keyword. The Grid View (`SysmlBrowserGridRules.gridView`) makes a
table with one row per feature owned by a type in the package: owner, feature, kind, types and whether it is
composite. As for any tree or table, the transform decides what is shown; these are a starting point.

Every view is drawn in a view-frame (SysML 2.0, 8.2.3.26 framed-view): the heading `«view» name : ViewDefinition` in
the top left tab and, if the diagram is shown for a SysML view (`ViewUsage`), its info compartments in the other
corners (`SysmlViewFrame`): `diagram.showView(view)` sets the heading from the view (a view without a view definition
keeps the rules' one, e.g. GeneralView) and writes the view's exposes (`expose Vehicles::*::**`), filters
(`filter not @Hidden`; common expressions only), comments and documentation (`doc /* ... */`) and metadata
(`@Approved`) as in the textual notation. SysML does not say which corner holds what; by default expose and filter go
top right, comments bottom left and metadata bottom right (`SysmlViewFrame.Placement`). In an agl-m2m transform the
same texts are the ViewUsage properties `exposeText`, `filterText`, `commentText`, `metadataText` and `viewFrameName`.
The Sequence View draws them in layout-graph's ladder frame tabs (`LadderLayoutState.addFrameInfo`).

## Tests

```sh
./gradlew --max-workers=1 :sysml-2_0-ram:jvmTest :sysml-2_0-agl-types:jvmTest
./gradlew :sysml-2_0-demo-diagrams:jvmTest
```

The SysML modules are the largest; `--max-workers=1` keeps the Kotlin daemon from running out of memory.
`test_SysMLText_toOmgObjects` (JVM, `sysml-2_0-agl-types`) parses SysML v2 text with AGL's `SysML/v2.0_2026-04`
`agl-metamodel` grammar and asm-transform (copied into `src/jvmTest/resources/agl-metamodel`, from AGL
4.2.4.10-inwork d4384cef) into SysML objects, through `SysMLTypesDomain` and `ObjectMappingPolicy.reflection` (the
syntax analyser's default makes AsmStructures). AGL's reference resolver, with the SysML and KerML `references.agl-ref` of that variant (also copied), sets the resolved object of the kotlinx Reference a name was given to; a stored 'ref' property is read by AGL as its kotlinx ReferenceHolder (single-valued) or its References (collection). The test uses `resolvedReferenceHandling(SKIP_RESOLVED_IN_OBJECTS)`, so references that the ram has already re-keyed to their target's identity are not looked up again (within one run AGL never looks up again a reference it resolved in that run, whatever the setting). Without the model libraries, names of library elements stay unresolved.
With `-Psysml.valid.dir=<AGL>/language-repository/languages/SysML/v2.0_2026-04/valid` it also runs every file there
and prints what fails.

`test_SysML_NoDerivationCycles` (JVM) reads every property of every class, and fails if a derivation calls itself without end (for example a derivation that uses the property it redefines).
