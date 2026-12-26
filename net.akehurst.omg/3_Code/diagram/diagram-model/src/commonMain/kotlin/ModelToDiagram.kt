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

import net.akehurst.language.agl.Agl
import net.akehurst.language.agl.syntaxAnalyser.LocationMapDefault
import net.akehurst.language.api.processor.M2mTransformString
import net.akehurst.language.base.api.asPossiblyQualifiedName
import net.akehurst.language.base.api.SimpleName
import net.akehurst.language.expressions.processor.ObjectGraphAccessorMutatorByReflection
import net.akehurst.language.issues.api.LanguageProcessorPhase
import net.akehurst.language.issues.ram.IssueHolder
import net.akehurst.language.m2mTransform.api.DomainReference
import net.akehurst.language.types.api.PropertyName
import net.akehurst.language.types.api.StructuredType
import net.akehurst.language.types.api.TypeInstance
import net.akehurst.language.types.api.TypesDomain
import net.akehurst.language.types.asm.PropertyDeclarationPrimitive
import net.akehurst.language.types.asm.StdLibDefault
import net.akehurst.language.types.builder.typesDomain

/**
 * Runs an agl-m2m transform from the elements of a model (domain 'src' of the transform, named by [sourceDomain])
 * to the generic diagram models, Diagram, Ladder, Tree, Table or Document (domain 'dgm').
 *
 * The diagram models know nothing of the modelling language: the id of a diagram element is the only link back to
 * the model element it shows. The transforms get that id from `diagramId`, a property this class adds to the
 * [elementType] of the source types: the id given by the `idOf` function passed to [transform] (e.g. the XMI id),
 * or else a generated id that is unique within the run.
 *
 * @param sourceTypes the AGL types of the modelling language
 * @param sourceNamespacePrefix the namespaces of [sourceTypes] whose names start with this are also visible in the
 *   'dgm' domain, as the target templates test the types of source elements (e.g. `when { e is Interface -> ... }`)
 * @param elementType qualified name of the namespace, and name, of the type every model element has (e.g. UML's Element)
 * @param sourceDomain the name of the source domain in the transforms, e.g. 'uml'
 */
open class ModelToDiagram(
    val sourceTypes: TypesDomain,
    sourceNamespacePrefix: List<String>,
    elementType: Pair<String, String>,
    sourceDomain: String
) {

    class Result(
        val diagrams: List<Diagram>,
        val ladders: List<Ladder>,
        val trees: List<Tree>,
        val tables: List<Table>,
        val issues: IssueHolder,
        val documents: List<Document> = emptyList()
    )

    private val src = DomainReference(sourceDomain)

    /** the ids of the current [transform] */
    private var ids: DiagramIds = DiagramIds { null }

    /**
     * The diagram namespace comes first so that simple names like 'Node' resolve to the diagram type.
     */
    val diagramTypes: TypesDomain = typesDomain("Diagram", true) {}.also { td ->
        DiagramTypesDomain.types.namespace.filter { it.qualifiedName.value == DiagramTypesDomain.NAMESPACE }.forEach { td.addNamespace(it) }
        sourceTypes.namespace.filter { ns -> sourceNamespacePrefix.any { ns.qualifiedName.value.startsWith(it) } }.forEach { td.addNamespace(it) }
        td.resolveImports()
    }

    init {
        addTextProperty(elementType.first, elementType.second, DIAGRAM_ID, "the id of the element in a diagram") { e -> ids[e] }
    }

    /** The diagram id of [element] in the current [transform] (as its `diagramId` property gives it). */
    protected fun diagramIdOf(element: Any): String = ids[element]

    /** The model element that has diagram id [id] in the current [transform], if it has been given one. */
    protected fun elementOfDiagramId(id: String): Any? = ids.elementOf(id)

    /**
     * Called by [transform] for each diagram the transform made, before [showOnly] is applied and edges whose ends
     * are not on the diagram are removed; a subclass may add what the transform cannot make (e.g. nodes whose id
     * depends on where they are drawn). Does nothing by default.
     */
    protected open fun completeDiagram(diagram: Diagram) {}

    /**
     * Adds a String property, computed by [accessor], to a type of the source model, for the transforms to use.
     */
    protected fun addTextProperty(namespace: String, type: String, property: String, description: String, accessor: (Any) -> String) =
        addComputedProperty(namespace, type, property, description, StdLibDefault.String, accessor)

    /**
     * Adds a List-of-String property, computed by [accessor], to a type of the source model, for the transforms to use
     * (e.g. the lines of a compartment).
     */
    protected fun addTextListProperty(namespace: String, type: String, property: String, description: String, accessor: (Any) -> List<String>) =
        addComputedProperty(namespace, type, property, description, StdLibDefault.List.type(listOf(StdLibDefault.String.asTypeArgument)), accessor)

    /**
     * Adds a List property, computed by [accessor], to a type of the source model, for the transforms to use; its
     * elements are of the source type [elementType] (qualified name of the namespace, and name), e.g. the messages of
     * an interaction in the order they occur.
     */
    protected fun addListProperty(namespace: String, type: String, property: String, description: String, elementType: Pair<String, String>, accessor: (Any) -> List<Any>) {
        val et = sourceStructuredType(elementType.first, elementType.second)
        addComputedProperty(namespace, type, property, description, StdLibDefault.List.type(listOf(et.type().asTypeArgument)), accessor)
    }

    private fun sourceStructuredType(namespace: String, type: String): StructuredType {
        val ns = sourceTypes.namespace.firstOrNull { it.qualifiedName.value == namespace } ?: error("No namespace '$namespace' in the source types")
        return ns.findOwnedTypeOrNull(SimpleName(type)) as? StructuredType ?: error("No structured type '$type' in '$namespace'")
    }

    private fun addComputedProperty(namespace: String, type: String, property: String, description: String, propertyType: TypeInstance, accessor: (Any) -> Any) {
        val t = sourceStructuredType(namespace, type)
        val prop = t.appendPropertyPrimitive(PropertyName(property), propertyType, description)
        (prop as PropertyDeclarationPrimitive).accessor = accessor
    }

    /**
     * Runs [transform] on the [source] elements.
     * [idOf] gives the id of a model element (e.g. its XMI id), or null to have one generated.
     * When [showOnly] is given, each diagram keeps only the nodes with those ids (see [Diagram.showOnly]).
     * Edges whose ends are not on a diagram are not shown, and reported as info issues.
     * Ids that more than one element of a diagram has (see [Diagram.duplicateIds]), e.g. two edges made without an id
     * with the same ends and label, are reported as errors.
     * Table cells whose value does not fit their column's kind (see [Table.check]), in tables made directly or inside
     * documents, are reported as warnings.
     * [transformName] chooses the transform to run when the text holds more than one.
     */
    fun transform(transform: String, source: List<Any>, idOf: (Any) -> String? = { null }, showOnly: Set<String>? = null, transformName: String? = null): Result {
        ids = DiagramIds(idOf)
        val issues = IssueHolder(LanguageProcessorPhase.INTERPRET)
        val srcOg = ObjectGraphAccessorMutatorByReflection(sourceTypes, issues, LocationMapDefault())
        val dgmOg = ObjectGraphAccessorMutatorByReflection(diagramTypes, issues, LocationMapDefault())
        val res = Agl.transform(
            M2mTransformString(transform),
            mapOf(src to sourceTypes, DGM to diagramTypes),
            mapOf(sourceTypes.name to srcOg, diagramTypes.name to dgmOg),
            mapOf(src to source.map { srcOg.toTypedObject(it, StdLibDefault.AnyType) }),
            emptyMap(),
            DGM,
            transformName?.asPossiblyQualifiedName
        )
        issues.addAllFrom(res.issues)
        val diagrams = res.targets.mapNotNull { it.self as? Diagram }
        diagrams.forEach { d ->
            completeDiagram(d)
            showOnly?.let { d.showOnly(it) }
            val nodeIds = d.allNode.map { it.id }.toSet()
            val (shown, notShown) = d.edgesWithEnds(nodeIds)
            val shownIds = nodeIds + shown.map { it.id }
            notShown.forEach { e ->
                val missing = listOf(e.sourceId, e.targetId).filter { it !in shownIds }.joinToString { "'$it'" }
                issues.info(null, null, "Diagram '${d.name}': edge '${e.id}' (${e.shape}) is not shown, its end $missing is not on the diagram")
            }
            d.edge = shown
        }
        val documents = res.targets.mapNotNull { it.self as? Document }
        val allDiagrams = diagrams + documents.flatMap { d -> d.allBlock.mapNotNull { (it as? DiagramBlock)?.diagram as? Diagram } }
        allDiagrams.distinct().forEach { d ->
            d.duplicateIds().forEach { (id, n) -> issues.error(null, null, "Diagram '${d.name}': $n elements have the id '$id'") }
        }
        val tables = res.targets.mapNotNull { it.self as? Table }
        val allTables = tables + documents.flatMap { d -> d.allBlock.mapNotNull { (it as? TableBlock)?.table } }
        allTables.distinct().forEach { t ->
            t.check().forEach { i -> issues.warn(null, null, "Table '${t.name}': row ${i.row} '${i.rowId}', column ${i.column}: ${i.message}") }
        }
        return Result(
            diagrams,
            res.targets.mapNotNull { it.self as? Ladder },
            res.targets.mapNotNull { it.self as? Tree },
            tables,
            issues,
            documents
        )
    }

    /** model element -> id; an element without an id from idOf gets a generated one, the same each time it is asked */
    private class DiagramIds(val idOf: (Any) -> String?) {
        private class Key(val obj: Any) {
            override fun equals(other: Any?) = other is Key && other.obj === obj
            override fun hashCode() = obj.hashCode()
        }

        private val ids = mutableMapOf<Key, String>()
        private val elements = mutableMapOf<String, Any>()
        operator fun get(element: Any): String = ids.getOrPut(Key(element)) {
            (idOf(element) ?: "_${ids.size + 1}").also { elements.getOrPut(it) { element } }
        }

        fun elementOf(id: String): Any? = elements[id]
    }

    companion object {
        /** the property of model elements that gives their id in a diagram */
        const val DIAGRAM_ID = "diagramId"
        val DGM = DomainReference("dgm")
    }
}
