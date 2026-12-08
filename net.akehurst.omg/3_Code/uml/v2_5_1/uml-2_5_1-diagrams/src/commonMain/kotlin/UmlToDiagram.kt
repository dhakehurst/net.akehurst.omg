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

import net.akehurst.omg.diagram.ModelToDiagram
import net.akehurst.omg.uml.v2_5_1.agl.types.UMLTypesDomain
import net.akehurst.omg.uml.v2_5_1.api.UML.Classification.Operation
import net.akehurst.omg.uml.v2_5_1.api.UML.Classification.ParameterDirectionKind
import net.akehurst.omg.uml.v2_5_1.api.UML.CommonStructure.MultiplicityElement
import net.akehurst.omg.uml.v2_5_1.api.UML.CommonStructure.NamedElement
import net.akehurst.omg.uml.v2_5_1.api.UML.CommonStructure.VisibilityKind
import net.akehurst.omg.uml.v2_5_1.api.UML_ModelFactory

/**
 * Runs an agl-m2m transform from UML model elements (domain 'uml') to the generic diagram models (domain 'dgm'),
 * see [ModelToDiagram].
 *
 * Besides `diagramId`, the UML types get these properties for the transforms to use:
 * - `visibilitySymbol` on NamedElement: '+', '-', '#', '~' or '';
 * - `multiplicityText` on MultiplicityElement: e.g. '[0..1]', '[*]', '[2..5]', or '' for 1..1;
 * - `signatureText` on Operation: '(name : Type, ...)' followed by ' : ReturnType' if there is one.
 */
class UmlToDiagram(factory: UML_ModelFactory) : ModelToDiagram(
    UMLTypesDomain(factory).types, listOf("UML"), "UML.CommonStructure" to "Element", "uml"
) {

    init {
        addTextProperty("UML.CommonStructure", "NamedElement", "visibilitySymbol", "the visibility as a symbol") { e -> visibilitySymbol(e as NamedElement) }
        addTextProperty("UML.CommonStructure", "MultiplicityElement", "multiplicityText", "the multiplicity as text") { e -> multiplicityText(e as MultiplicityElement) }
        addTextProperty("UML.Classification", "Operation", "signatureText", "the parameters and return type as text") { e -> signatureText(e as Operation) }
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
}
