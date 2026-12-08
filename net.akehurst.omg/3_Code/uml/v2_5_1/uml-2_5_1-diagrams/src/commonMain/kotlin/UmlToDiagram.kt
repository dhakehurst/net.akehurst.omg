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


package net.akehurst.omg.uml.v2_5_1.diagrams

import net.akehurst.language.agl.Agl
import net.akehurst.language.agl.syntaxAnalyser.LocationMapDefault
import net.akehurst.language.api.processor.M2mTransformString
import net.akehurst.language.expressions.processor.ObjectGraphAccessorMutatorByReflection
import net.akehurst.language.issues.api.LanguageProcessorPhase
import net.akehurst.language.issues.ram.IssueHolder
import net.akehurst.language.m2mTransform.api.DomainReference
import net.akehurst.language.types.api.TypeInstance
import net.akehurst.language.types.api.TypesDomain
import net.akehurst.language.objectgraph.api.TypedObject
import net.akehurst.language.types.api.PropertyName
import net.akehurst.language.base.api.SimpleName
import net.akehurst.language.types.api.StructuredType
import net.akehurst.language.types.asm.PropertyDeclarationPrimitive
import net.akehurst.language.types.asm.StdLibDefault
import net.akehurst.language.types.builder.typesDomain
import net.akehurst.omg.diagram.Diagram
import net.akehurst.omg.diagram.DiagramTypesDomain
import net.akehurst.omg.diagram.Ladder
import net.akehurst.omg.diagram.Table
import net.akehurst.omg.diagram.Tree
import net.akehurst.omg.uml.v2_5_1.agl.types.UMLTypesDomain
import net.akehurst.omg.uml.v2_5_1.api.UML_ModelFactory
import net.akehurst.omg.uml.v2_5_1.api.UML.Classification.Operation
import net.akehurst.omg.uml.v2_5_1.api.UML.Classification.ParameterDirectionKind
import net.akehurst.omg.uml.v2_5_1.api.UML.CommonStructure.VisibilityKind
import net.akehurst.omg.uml.v2_5_1.api.UML.CommonStructure.MultiplicityElement
import net.akehurst.omg.uml.v2_5_1.api.UML.CommonStructure.NamedElement

/**
 * Runs an agl-m2m transform from UML model elements (domain 'uml') to the generic diagram models, Diagram, Ladder, Tree or Table (domain 'dgm').
 *
 * The diagram models know nothing of UML: the id of a diagram element is the only link back to the model element it
 * shows. The transforms get that id from `diagramId`, a property this class adds to every UML Element: the id given by
 * the `idOf` function passed to [transform] (e.g. the XMI id), or else a generated id that is unique within the run.
 */
class UmlToDiagram(factory: UML_ModelFactory) {

    class Result(val diagrams: List<Diagram>, val ladders: List<Ladder>, val trees: List<Tree>, val tables: List<Table>, val issues: IssueHolder)

    val umlTypes: TypesDomain = UMLTypesDomain(factory).types.also { addDiagramProperties(it) }

    /** the ids of the current [transform] */
    private var ids: DiagramIds = DiagramIds { null }

    /**
     * The 'dgm' side also needs the UML types, because the target templates contain type tests of UML elements
     * (e.g. `when { e is Interface -> ... }`) and agl resolves them in the domain of the template.
     * The diagram namespace comes first so that simple names like 'Node' resolve to the diagram type.
     */
    val diagramTypes: TypesDomain = typesDomain("Diagram", true) {}.also { td ->
        DiagramTypesDomain.types.namespace.filter { it.qualifiedName.value == DiagramTypesDomain.NAMESPACE }.forEach { td.addNamespace(it) }
        umlTypes.namespace.filter { it.qualifiedName.value.startsWith("UML") }.forEach { td.addNamespace(it) }
        td.resolveImports()
    }

    /**
     * Runs [transform] on the [source] elements.
     * [idOf] gives the id of a model element (e.g. its XMI id), or null to have one generated.
     * When [showOnly] is given, each diagram keeps only the nodes with those ids (see [Diagram.showOnly]).
     */
    fun transform(transform: String, source: List<Any>, idOf: (Any) -> String? = { null }, showOnly: Set<String>? = null): Result {
        ids = DiagramIds(idOf)
        val issues = IssueHolder(LanguageProcessorPhase.INTERPRET)
        val umlOg = UmlObjectGraph(umlTypes, issues)
        val dgmOg = UmlObjectGraph(diagramTypes, issues)
        val res = Agl.transform(
            M2mTransformString(transform),
            mapOf(UML to umlTypes, DGM to diagramTypes),
            mapOf(umlTypes.name to umlOg, diagramTypes.name to dgmOg),
            mapOf(UML to source.map { umlOg.toTypedObject(it, StdLibDefault.AnyType) }),
            emptyMap(),
            DGM
        )
        issues.addAllFrom(res.issues)
        val diagrams = res.targets.mapNotNull { it.self as? Diagram }
        diagrams.forEach { d ->
            showOnly?.let { d.showOnly(it) }
            // a diagram shows only the edges between its own nodes (e.g. not a profile's metaclass references from the profile itself)
            val nodeIds = d.allNode.map { it.id }.toSet()
            val (shown, notShown) = d.edge.partition { it.sourceId in nodeIds && it.targetId in nodeIds }
            notShown.forEach { e ->
                val missing = listOf(e.sourceId, e.targetId).filter { it !in nodeIds }.joinToString { "'$it'" }
                issues.info(null, "Diagram '${d.name}': edge '${e.id}' (${e.shape}) is not shown, its end $missing is not on the diagram")
            }
            d.edge = shown
        }
        return Result(
            diagrams,
            res.targets.mapNotNull { it.self as? Ladder },
            res.targets.mapNotNull { it.self as? Tree },
            res.targets.mapNotNull { it.self as? Table },
            issues
        )
    }

    /**
     * agl's reflection object graph can not create a 'Collection' value (the abstract collection type, which the
     * UML types use for non-unique, unordered properties, i.e. an OCL Bag); until it can, make a List, which keeps duplicates as a Bag must.
     */
    private class UmlObjectGraph(typesDomain: TypesDomain, issues: IssueHolder) :
        ObjectGraphAccessorMutatorByReflection(typesDomain, issues, LocationMapDefault()) {
        override fun createCollection(collectionType: TypeInstance, collection: Iterable<TypedObject>): TypedObject =
            when (collectionType.qualifiedTypeName) {
                StdLibDefault.Collection.qualifiedName -> super.createCollection(StdLibDefault.List.type(collectionType.typeArguments), collection)
                else -> super.createCollection(collectionType, collection)
            }
    }

    /** model element -> id; an element without an id from idOf gets a generated one, the same each time it is asked */
    private class DiagramIds(val idOf: (Any) -> String?) {
        private class Key(val obj: Any) {
            override fun equals(other: Any?) = other is Key && other.obj === obj
            override fun hashCode() = obj.hashCode()
        }

        private val ids = mutableMapOf<Key, String>()
        operator fun get(element: Any): String = ids.getOrPut(Key(element)) { idOf(element) ?: "_${ids.size + 1}" }
    }

    /**
     * Adds properties to the UML types for the transforms to use:
     * - `diagramId` on Element: the id of the element in a diagram;
     * - `visibilitySymbol` on NamedElement: '+', '-', '#', '~' or '';
     * - `multiplicityText` on MultiplicityElement: e.g. '[0..1]', '[*]', '[2..5]', or '' for 1..1;
     * - `signatureText` on Operation: '(name : Type, ...)' followed by ' : ReturnType' if there is one.
     */
    private fun addDiagramProperties(types: TypesDomain) {
        fun add(namespace: String, type: String, property: String, description: String, accessor: (Any) -> Any?) {
            val ns = types.namespace.first { it.qualifiedName.value == namespace }
            val t = ns.findOwnedTypeNamed(SimpleName(type)) as StructuredType
            val prop = t.appendPropertyPrimitive(PropertyName(property), StdLibDefault.String, description)
            (prop as PropertyDeclarationPrimitive).accessor = accessor
        }
        add("UML.CommonStructure", "Element", DIAGRAM_ID, "the id of the element in a diagram") { e -> ids[e] }
        add("UML.CommonStructure", "NamedElement", "visibilitySymbol", "the visibility as a symbol") { e -> visibilitySymbol(e as NamedElement) }
        add("UML.CommonStructure", "MultiplicityElement", "multiplicityText", "the multiplicity as text") { e -> multiplicityText(e as MultiplicityElement) }
        add("UML.Classification", "Operation", "signatureText", "the parameters and return type as text") { e -> signatureText(e as Operation) }
    }

    private fun visibilitySymbol(e: NamedElement): String = when (e.visibility) {
        VisibilityKind.public -> "+"
        VisibilityKind.private -> "-"
        VisibilityKind.protected -> "#"
        VisibilityKind.package_ -> "~"
        null -> ""
    }

    private fun multiplicityText(e: MultiplicityElement): String {
        val lower = e.lower ?: 1L
        val upper = e.upper ?: 1L
        val u = if (upper < 0) "*" else upper.toString()
        return when {
            lower == 1L && upper == 1L -> ""
            lower == 0L && upper < 0 -> "[*]"
            lower == upper -> "[$u]"
            else -> "[$lower..$u]"
        }
    }

    private fun signatureText(op: Operation): String {
        val params = op.ownedParameterOrderedSet.filter { it.direction != ParameterDirectionKind.return_ }
            .joinToString(", ") { p -> p.name.orEmpty() + (p.type?.let { " : ${it.name.orEmpty()}" } ?: "") + multiplicityText(p) }
        val ret = op.ownedParameterOrderedSet.firstOrNull { it.direction == ParameterDirectionKind.return_ }?.type?.name
        return "($params)" + (ret?.let { " : $it" } ?: "")
    }

    companion object {
        /** the property of UML elements that gives their id in a diagram */
        const val DIAGRAM_ID = "diagramId"

        val UML = DomainReference("uml")
        val DGM = DomainReference("dgm")
    }
}
