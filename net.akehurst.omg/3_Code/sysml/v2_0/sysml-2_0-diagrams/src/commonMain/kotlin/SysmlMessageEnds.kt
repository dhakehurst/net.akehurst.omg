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

import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.Feature
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Types.Type
import net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Behaviors.ParameterMembership
import net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Connectors.Connector

/**
 * The source and target ends of a message (a flow) in a Sequence View: the lifeline each end is on and the event
 * occurrence it is at (SysML 2.0 Part 1, 8.4.12.2 Flow Usages, textual notation 8.2.2.16).
 *
 * The ends are found in one of two ways:
 * - a flow (`flow f from src.src_out to tgt.tgt_in`) has two connector ends (FlowEnds). Each end references `src`
 *   (or, for a longer path, a feature chain prefix such as `a.b`) and owns a feature that redefines `src_out`;
 *   an end built in code may instead reference the whole feature chain `src.src_out`;
 * - a message (`message m from evt1 to evt2`) has no connector ends. Its ends are its first two parameters (owned
 *   through ParameterMemberships), event occurrence usages that reference `evt1` and `evt2`, usually feature chains
 *   such as `ground.sent`.
 *
 * From the feature an end references, and the feature the end's own feature redefines (a FlowEnd), if any:
 * - a feature chain is on the lifeline of its first feature, at its last feature (or at the redefined feature);
 * - else, with a redefined feature, the referenced feature is the lifeline and the redefined feature is the event;
 * - else the referenced feature is the event. It is on its own lifeline when it is one of the lifelines (owned by the
 *   type that owns the message), else on the type that owns it.
 */
object SysmlMessageEnds {

    /** a message end: at [event] on [lifeline] (null when it cannot be found) */
    class End(val lifeline: Type?, val event: Feature)

    /** the source end of message [m], or null if it has none */
    fun sourceOf(m: Connector): End? = endOf(m, 0)

    /** the (first) target end of message [m], or null if it has none */
    fun targetOf(m: Connector): End? = endOf(m, 1)

    private fun endOf(m: Connector, index: Int): End? {
        val connectorEnds = runCatching { m.connectorEndOrderedSet.toList() }.getOrDefault(emptyList())
        return if (connectorEnds.isNotEmpty()) {
            val end = connectorEnds.elementAtOrNull(index) ?: return null
            val referenced = referencedOf(end) ?: relatedOf(m, index) ?: return null
            endAt(m, referenced, redefinedByFlowFeatureOf(end))
        } else {
            val parameter = parametersOf(m).elementAtOrNull(index) ?: return null
            val referenced = referencedOf(parameter) ?: return null
            endAt(m, referenced, null)
        }
    }

    private fun endAt(m: Connector, referenced: Feature, redefined: Feature?): End {
        val chain = runCatching { referenced.chainingFeatureList.toList() }.getOrDefault(emptyList())
        return when {
            chain.isNotEmpty() -> End(chain.first(), redefined ?: chain.last())
            null != redefined -> End(referenced, redefined)
            else -> {
                val owner = referenced.owningType
                val lifeline = if (null != owner && owner === m.owningType) referenced else owner
                End(lifeline, referenced)
            }
        }
    }

    /** the parameters [m] owns through ParameterMemberships, in order */
    private fun parametersOf(m: Connector): List<Feature> =
        m.ownedRelationshipOrderedSet.filterIsInstance<ParameterMembership>().mapNotNull { pm ->
            runCatching { pm.ownedMemberParameter }.getOrNull() ?: pm.ownedRelatedElementOrderedSet.firstOrNull() as? Feature
        }

    /** the feature [f] references through its owned reference subsetting */
    private fun referencedOf(f: Feature): Feature? = runCatching { f.ownedReferenceSubsetting?.referencedFeature }.getOrNull()

    /** the connector's related feature for end [index] */
    private fun relatedOf(m: Connector, index: Int): Feature? = runCatching {
        if (0 == index) m.sourceFeature else m.targetFeatureOrderedSet.firstOrNull()
    }.getOrNull()

    /**
     * The feature that the feature owned by FlowEnd [end] redefines (`src_out` in `from src.src_out`), or null.
     * Of several redefinitions (e.g. an added one of Transfers::Transfer::source::sourceOutput), the last is taken.
     */
    private fun redefinedByFlowFeatureOf(end: Feature): Feature? = runCatching {
        end.ownedFeatureOrderedSet.firstNotNullOfOrNull { f ->
            f.ownedRedefinitionSet.mapNotNull { r -> runCatching { r.redefinedFeature }.getOrNull() }.lastOrNull()
        }
    }.getOrNull()
}
