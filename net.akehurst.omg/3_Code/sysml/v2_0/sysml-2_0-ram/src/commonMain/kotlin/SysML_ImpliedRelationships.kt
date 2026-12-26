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

package net.akehurst.omg.sysml.v2_0.ram

import net.akehurst.kotlinx.collections.OrderedSetExt.mutable
import net.akehurst.kotlinx.utils.ReferenceExt.mutable
import net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Connectors.Succession
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.Feature
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Elements.Element
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.Occurrences.OccurrenceUsage
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.Actions.ActionUsage
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.States.TransitionUsage
import net.akehurst.omg.sysml.v2_0.api.SysML_ModelFactory

/**
 * Adds the relationships that the SysML spec implies but that the textual notation does not write
 * (as the Pilot Implementation adds its implicit relationships).
 * Call it once the names in the model are resolved (e.g. after AGL's semantic analysis): the implied
 * relationships are made from resolved elements. Calling it again adds nothing that is already there.
 *
 * Implied relationships added:
 * - TransitionUsage (checkTransitionUsageSuccessionSourceSpecialization): the first connectorEnd of the
 *   transition's succession (an EmptySourceEnd in the textual notation) gets a ReferenceSubsetting whose
 *   referencedFeature is the source of the transition, so that the succession relates source and target.
 * - Succession owned as a feature, e.g. a TargetSuccession `then a;` or `entry; then a;` (SysML 2.0 Part 1, 7.17.4 and
 *   8.2.2.17.8, 8.2.2.18.1): its first connectorEnd, an empty source end in the textual notation, gets a
 *   ReferenceSubsetting to the source the textual notation gives it, "the nearest occurrence lexically previous to the
 *   then, skipping over any intervening non-occurrence usages (and conditional successions)". Lexical order is the order
 *   of the owner's ownedRelationship. This is a rule of the textual notation, not a semantic (check) constraint.
 */
object SysML_ImpliedRelationships {

    /** adds the implied relationships to [roots] and every element they own, directly or indirectly */
    fun addTo(roots: Iterable<Element>) {
        roots.forEach { addToTree(it) }
    }

    private fun addToTree(element: Element) {
        addTo(element)
        element.ownedRelationshipOrderedSet.forEach { r ->
            addTo(r)
            r.ownedRelatedElementOrderedSet.forEach { addToTree(it) }
        }
    }

    private fun addTo(element: Element) {
        when (element) {
            is TransitionUsage -> transitionSuccessionSource(element)
            is Succession -> successionSourceFromPrevious(element)
        }
    }

    /**
     * checkTransitionUsageSuccessionSourceSpecialization: succession.sourceFeature = source, i.e. the first connectorEnd
     * of the succession has a ReferenceSubsetting to the source of the TransitionUsage.
     * (Not for a transition without a source or a succession, nor if the end already has a ReferenceSubsetting.)
     */
    private fun transitionSuccessionSource(transition: TransitionUsage) {
        // source, as TransitionUsage::source (sourceFeature().featureTarget), without failing when there is none
        val source = transition.sourceFeature()?.featureTarget as? ActionUsage ?: return
        val succession = transition.ownedMemberOrderedSet.filterIsInstance<Succession>().firstOrNull() ?: return
        val end = succession.connectorEndOrderedSet.firstOrNull() ?: return
        if (null != end.ownedReferenceSubsetting) return
        addReferenceSubsetting(end, source)
    }

    /**
     * The empty source end of a succession owned as a feature (not that of a TransitionUsage, see
     * [transitionSuccessionSource]) refers to the nearest occurrence usage owned before the succession by the same
     * type, skipping successions and conditional successions (TransitionUsages).
     * (Not if the first end already has a ReferenceSubsetting or is a feature chain, nor if there is no such occurrence.)
     */
    private fun successionSourceFromPrevious(succession: Succession) {
        val owner = succession.owningType ?: return
        if (owner is TransitionUsage) return
        val end = succession.connectorEndOrderedSet.firstOrNull() ?: return
        if (null != end.ownedReferenceSubsetting || end.chainingFeatureList.isNotEmpty()) return
        val membership = succession.owningMembership ?: return
        val before = owner.ownedRelationshipOrderedSet.takeWhile { it !== membership }
        val source = before.asReversed()
            .flatMap { it.ownedRelatedElementOrderedSet.toList().asReversed() }
            .firstOrNull { it is OccurrenceUsage && it !is TransitionUsage } as? Feature
            ?: return
        addReferenceSubsetting(end, source)
    }

    private fun addReferenceSubsetting(end: Feature, source: Feature) {
        val factory = end._factory.rootFactory as SysML_ModelFactory
        val rs = factory.KerML.Core.Features.ReferenceSubsetting_construct("${end._identity}#referenceSubsetting")
        end.ownedRelationshipOrderedSet.mutable.add(rs)
        rs.referencedFeatureReference.mutable.set(source._identity, source)
    }
}
