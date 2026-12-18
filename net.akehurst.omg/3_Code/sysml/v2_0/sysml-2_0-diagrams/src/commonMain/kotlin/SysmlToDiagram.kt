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
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Types.Type
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Elements.Element
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.States.StateSubactionMembership
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.States.TransitionUsage
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.Views.ViewUsage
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
 * - `directionText` on Feature: 'in', 'out' or 'inout', or '' if it has no direction (e.g. not a parameter);
 * - `subactionKind` on Element: 'entry', 'do' or 'exit' for the action of a state's subaction membership, else '';
 * - `lifelineId` on Feature: for a message end, the diagram id of the lifeline it is on: the first feature of a feature
 *   chain (e.g. `driver` in `driver.pushPedal`), else the type that owns the feature;
 * - `transitionText` on TransitionUsage: its trigger, guard and effect as in a transition label, e.g. 'switchOn / beep';
 * - `messagesInSequence` on Type: the messages (flows) the type owns, ordered by the successions between their event
 *   occurrences, see [SysmlMessageOrder];
 * - `exposeText`, `filterText`, `commentText` and `metadataText` on ViewUsage: the view's info for the info compartments
 *   of its frame, as lines in the textual notation (e.g. 'expose Vehicles::**', 'filter @Safety'), see [SysmlViewFrame];
 *   `viewFrameName` on ViewUsage: its name and view definition, e.g. 'vehicleStructure : GeneralView'.
 */
class SysmlToDiagram(factory: SysML_ModelFactory) : ModelToDiagram(
    SysMLTypesDomain(factory).types, listOf("KerML", "SysML"), "KerML.Root.Elements" to "Element", "sysml"
) {

    init {
        addTextProperty("KerML.Root.Elements", "Element", "keywordText", "the keyword of the element's metaclass") { e -> keywordOf(e) }
        addTextProperty("KerML.Core.Features", "Feature", "typeText", "' : ' and the names of the feature's types") { e -> typeText(e as Feature) }
        addTextProperty("KerML.Core.Features", "Feature", "typeNames", "the names of the feature's types") { e -> typeNames(e as Feature) }
        addTextProperty("KerML.Root.Elements", "Element", "subactionKind", "'entry', 'do', 'exit' or ''") { e ->
            ((e as Element).owningMembership as? StateSubactionMembership)?.kind?.name?.removeSuffix("_") ?: ""
        }
        addTextProperty("SysML.Systems.States", "TransitionUsage", "transitionText", "trigger [guard] / effect") { e -> transitionText(e as TransitionUsage) }
        addTextProperty("KerML.Core.Features", "Feature", "lifelineId", "the diagram id of the lifeline a message end is on") { e ->
            val f = e as Feature
            val head = f.chainingFeatureList.firstOrNull() ?: f.owningType
            if (null == head) "" else diagramIdOf(head)
        }
        addListProperty("KerML.Core.Types", "Type", "messagesInSequence", "the owned messages, ordered by the successions between their events", "KerML.Kernel.Connectors" to "Connector") { e ->
            SysmlMessageOrder.inSequence(e as Type)
        }
        addTextListProperty("SysML.Systems.Views", "ViewUsage", "exposeText", "the view's exposes, e.g. 'expose Vehicles::**'") { e -> SysmlViewFrame.infoOf(e as ViewUsage).expose }
        addTextListProperty("SysML.Systems.Views", "ViewUsage", "filterText", "the view's filters, e.g. 'filter @Safety'") { e -> SysmlViewFrame.infoOf(e as ViewUsage).filter }
        addTextListProperty("SysML.Systems.Views", "ViewUsage", "commentText", "the view's comments and documentation") { e -> SysmlViewFrame.infoOf(e as ViewUsage).comment }
        addTextListProperty("SysML.Systems.Views", "ViewUsage", "metadataText", "the view's metadata, e.g. '@Approved'") { e -> SysmlViewFrame.infoOf(e as ViewUsage).metadata }
        addTextProperty("SysML.Systems.Views", "ViewUsage", "viewFrameName", "the view's name and view definition") { e -> SysmlViewFrame.frameName(e as ViewUsage) }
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

        /**
         * The label of a transition: 'trigger [guard] / effect'. A trigger is shown by its name, else by the types of its
         * payload; a guard or effect by its name. Missing parts are left out.
         */
        fun transitionText(t: TransitionUsage): String {
            val triggers = t.triggerActionSet.map { a -> a.name ?: runCatching { typeNames(a.payloadParameter) }.getOrDefault("") }.filter { it.isNotEmpty() }
            val guards = t.guardExpressionSet.mapNotNull { it.name }
            val effects = t.effectActionSet.mapNotNull { it.name }
            return listOfNotNull(
                triggers.joinToString(", ").ifEmpty { null },
                guards.joinToString(", ").ifEmpty { null }?.let { "[$it]" },
                effects.joinToString(", ").ifEmpty { null }?.let { "/ $it" },
            ).joinToString(" ")
        }

        fun typeNames(feature: Feature): String = feature.typeOrderedSet.mapNotNull { it.name }.joinToString(", ")
    }
}
