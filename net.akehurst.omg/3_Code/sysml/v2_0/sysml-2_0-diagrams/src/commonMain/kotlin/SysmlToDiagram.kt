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


package net.akehurst.omg.sysml.v2_0.diagrams

import net.akehurst.omg.diagram.ModelToDiagram
import net.akehurst.omg.sysml.v2_0.agl.types.SysMLTypesDomain
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.Feature
import net.akehurst.omg.sysml.v2_0.api.SysML_ModelFactory

/**
 * Runs an agl-m2m transform from SysML v2 model elements (domain 'sysml') to the generic diagram models
 * (domain 'dgm'), see [ModelToDiagram].
 *
 * Besides `diagramId`, the SysML types get these properties for the transforms to use:
 * - `keywordText` on Element: the keyword of its metaclass as in the textual notation, e.g. 'part def', 'part',
 *   'attribute', 'port def', 'enum def';
 * - `typeText` on Feature: ' : ' followed by the names of its types, or '' if it has none;
 * - `typeNames` on Feature: the names of its types, separated by ', ', or '' if it has none;
 * - `directionText` on Feature: 'in', 'out' or 'inout', or '' if it has no direction (e.g. not a parameter).
 */
class SysmlToDiagram(factory: SysML_ModelFactory) : ModelToDiagram(
    SysMLTypesDomain(factory).types, listOf("KerML", "SysML"), "KerML.Root.Elements" to "Element", "sysml"
) {

    init {
        addTextProperty("KerML.Root.Elements", "Element", "keywordText", "the keyword of the element's metaclass") { e -> keywordOf(e) }
        addTextProperty("KerML.Core.Features", "Feature", "typeText", "' : ' and the names of the feature's types") { e -> typeText(e as Feature) }
        addTextProperty("KerML.Core.Features", "Feature", "typeNames", "the names of the feature's types") { e -> typeNames(e as Feature) }
        addTextProperty("KerML.Core.Features", "Feature", "directionText", "the feature's direction: 'in', 'out', 'inout' or ''") { e -> (e as Feature).direction?.name?.removeSuffix("_") ?: "" }
    }

    companion object {
        /**
         * The keyword of a metaclass: its name in words, with 'Definition' as 'def' and without 'Usage',
         * e.g. PartDefinition -> 'part def', UseCaseUsage -> 'use case', EnumerationDefinition -> 'enum def'.
         */
        fun keywordOf(element: Any): String {
            val name = element::class.simpleName.orEmpty().removeSuffix("Ram").removeSuffix("_")
            val words = name.replace(Regex("([a-z])([A-Z])"), "$1 $2").lowercase().split(' ')
            return words
                .map { if (it == "definition") "def" else if (it == "enumeration") "enum" else it }
                .filter { it != "usage" }
                .joinToString(" ")
        }

        fun typeText(feature: Feature): String {
            val types = typeNames(feature)
            return if (types.isEmpty()) "" else " : $types"
        }

        fun typeNames(feature: Feature): String = feature.typeOrderedSet.mapNotNull { it.name }.joinToString(", ")
    }
}
