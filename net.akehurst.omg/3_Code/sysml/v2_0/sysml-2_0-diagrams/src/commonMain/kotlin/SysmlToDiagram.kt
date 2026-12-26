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

import net.akehurst.omg.diagram.Diagram
import net.akehurst.omg.diagram.ModelToDiagram
import net.akehurst.omg.sysml.v2_0.agl.types.SysMLTypesDomain
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.Feature
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Types.Type
import net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Connectors.Connector
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Elements.Element
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.States.StateSubactionMembership
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.States.TransitionUsage
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.Views.ViewUsage
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.Actions.ActionUsage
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
 * - `sourceLifelineId` and `targetLifelineId` on Connector: for a message (flow) in a Sequence View, the diagram id of
 *   the lifeline its source or (first) target end is on, e.g. `driver` for `driver.pushPedal`, see [SysmlMessageEnds];
 *   '' if the end or its lifeline cannot be found;
 * - `transitionText` on TransitionUsage: its trigger, guard and effect as in a transition label, e.g. 'switchOn / beep';
 * - `messagesInSequence` on Type: the messages (flows) the type owns, ordered by the successions between their event
 *   occurrences, see [SysmlMessageOrder];
 * - `exposeText`, `filterText`, `commentText` and `metadataText` on ViewUsage: the view's info for the info compartments
 *   of its frame, as lines in the textual notation (e.g. 'expose Vehicles::**', 'filter @Safety'), see [SysmlViewFrame];
 *   `viewFrameName` on ViewUsage: its name and view definition, e.g. 'vehicleStructure : GeneralView';
 * - `flowNodes` on Type: the nodes inside an action in an Action Flow View: the action usages it owns (not the
 *   successions and flows), and before and after them the connector ends that refer to its `start` and `done`,
 *   one of each at most, see [SysmlStartDone];
 * - `flowNodeId` on Element: for such a start/done connector end, the id of the start or done node
 *   ('<action id>#start' or '<action id>#done'), else the element's `diagramId`;
 * - `startDoneKind` on Element: 'start' or 'done' for a start/done connector end, else '';
 * - `sourceEndId` and `targetEndId` on Connector: the `flowNodeId` of the node its source or (first) target end is
 *   drawn at: the start or done node, else the last feature of a feature chain (e.g. `power` in `generate.power`),
 *   else the referred feature;
 * - `sourcePathId` and `targetPathId` on Connector: the id of the node its source or (first) target end is drawn at in an
 *   Interconnection View: for a feature chain the path along it, e.g. '<id of engine>.fuelIn' for a port `fuelIn` that
 *   `engine` gets from its type, see [SysmlInterconnection].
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
        addTextProperty("KerML.Kernel.Connectors", "Connector", "sourceLifelineId", "the diagram id of the lifeline the source end of a message is on") { e ->
            SysmlMessageEnds.sourceOf(e as Connector)?.lifeline?.let { diagramIdOf(it) } ?: ""
        }
        addTextProperty("KerML.Kernel.Connectors", "Connector", "targetLifelineId", "the diagram id of the lifeline the first target end of a message is on") { e ->
            SysmlMessageEnds.targetOf(e as Connector)?.lifeline?.let { diagramIdOf(it) } ?: ""
        }
        addListProperty("KerML.Core.Types", "Type", "messagesInSequence", "the owned messages, ordered by the successions between their events", "KerML.Kernel.Connectors" to "Connector") { e ->
            SysmlMessageOrder.inSequence(e as Type)
        }
        addTextListProperty("SysML.Systems.Views", "ViewUsage", "exposeText", "the view's exposes, e.g. 'expose Vehicles::**'") { e -> SysmlViewFrame.infoOf(e as ViewUsage).expose }
        addTextListProperty("SysML.Systems.Views", "ViewUsage", "filterText", "the view's filters, e.g. 'filter @Safety'") { e -> SysmlViewFrame.infoOf(e as ViewUsage).filter }
        addTextListProperty("SysML.Systems.Views", "ViewUsage", "commentText", "the view's comments and documentation") { e -> SysmlViewFrame.infoOf(e as ViewUsage).comment }
        addTextListProperty("SysML.Systems.Views", "ViewUsage", "metadataText", "the view's metadata, e.g. '@Approved'") { e -> SysmlViewFrame.infoOf(e as ViewUsage).metadata }
        addTextProperty("SysML.Systems.Views", "ViewUsage", "viewFrameName", "the view's name and view definition") { e -> SysmlViewFrame.frameName(e as ViewUsage) }
        addListProperty("KerML.Core.Types", "Type", "flowNodes", "the owned action usages and the start/done ends of an action", "KerML.Root.Elements" to "Element") { e ->
            when {
                e is Feature && null != SysmlStartDone.of(e) -> emptyList<Any>() // a start/done end is drawn as a start/done node
                else -> {
                    val ends = SysmlStartDone.endsOf(e as Type)
                    ends.filter { it.kind == SysmlStartDone.START }.map { it.end } +
                            e.ownedFeatureOrderedSet.filter { it is ActionUsage && it !is Connector } +
                            ends.filter { it.kind == SysmlStartDone.DONE }.map { it.end }
                }
            }
        }
        addTextProperty("KerML.Root.Elements", "Element", "flowNodeId", "the id of the start/done node of a start/done end, else diagramId") { e -> flowNodeIdOf(e) }
        addTextProperty("KerML.Root.Elements", "Element", "startDoneKind", "'start' or 'done' for a start/done connector end, else ''") { e ->
            (e as? Feature)?.let { SysmlStartDone.of(it) }?.kind ?: ""
        }
        addTextProperty("KerML.Kernel.Connectors", "Connector", "sourceEndId", "the flowNodeId of the node the source end is drawn at") { e ->
            val c = e as Connector
            endId(c.connectorEndOrderedSet.elementAtOrNull(0)) { c.sourceFeature }
        }
        addTextProperty("KerML.Kernel.Connectors", "Connector", "targetEndId", "the flowNodeId of the node the first target end is drawn at") { e ->
            val c = e as Connector
            endId(c.connectorEndOrderedSet.elementAtOrNull(1)) { c.targetFeatureOrderedSet.firstOrNull() }
        }
        addTextProperty("KerML.Kernel.Connectors", "Connector", "sourcePathId", "the id of the node the source end is drawn at in an Interconnection View") { e ->
            (e as Connector).sourceFeature?.let { SysmlInterconnection.endIdOf(it) { x -> diagramIdOf(x) } } ?: ""
        }
        addTextProperty("KerML.Kernel.Connectors", "Connector", "targetPathId", "the id of the node the first target end is drawn at in an Interconnection View") { e ->
            (e as Connector).targetFeatureOrderedSet.firstOrNull()?.let { SysmlInterconnection.endIdOf(it) { x -> diagramIdOf(x) } } ?: ""
        }
        addTextProperty("KerML.Core.Features", "Feature", "directionText", "the feature's direction: 'in', 'out', 'inout' or ''") { e -> (e as Feature).direction?.name?.removeSuffix("_") ?: "" }
    }

    /** An Interconnection View also shows the ports that part and item usages get from their types, see [SysmlInterconnection]. */
    override fun completeDiagram(diagram: Diagram) {
        if (diagram.kind == "InterconnectionView") SysmlInterconnection.addTypedPorts(diagram) { id -> elementOfDiagramId(id) }
    }

    private fun flowNodeIdOf(element: Any): String {
        val sd = (element as? Feature)?.let { SysmlStartDone.of(it) }
        return if (null == sd) diagramIdOf(element) else diagramIdOf(sd.action) + "#" + sd.kind
    }

    /** the flowNodeId of the node connector end [end] is drawn at; [related] is the connector's related feature for it */
    private fun endId(end: Feature?, related: () -> Feature?): String {
        val sd = end?.let { SysmlStartDone.of(it) }
        if (null != sd) return diagramIdOf(sd.action) + "#" + sd.kind
        val target = runCatching { related()?.featureTarget }.getOrNull() ?: return ""
        return diagramIdOf(target)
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
