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
import net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Connectors.Connector

/**
 * The `start` and `done` of an action, as the ends of its successions refer to them (SysML 2.0 Part 1, 7.17.4: every
 * action inherits the features `start` and `done` from the library action definition Actions::Action).
 *
 * An Action Flow View draws them as start and done nodes inside the action whose start or done they are: one node of
 * each kind per action, however many successions refer to it. These features are not owned by the action (they come
 * from the library, which need not be loaded), so the diagram ids of the nodes are made from the action's id:
 * '<action id>#start' and '<action id>#done'.
 *
 * A connector end is a start/done end when the feature it refers to (the last feature of a feature chain) is named
 * `start` or `done` and is not owned by the action it is the start or done of: for a chain (`generate.done`) that is
 * the feature before the last, else the type that owns the connector. A feature the action owns itself and calls
 * `start` (e.g. `action start;`) is an ordinary action. When the library is not loaded and the reference is not
 * resolved, the end is a start/done end when the name it refers to is `start` or `done`.
 */
object SysmlStartDone {

    const val START = "start"
    const val DONE = "done"

    /** a connector end that refers to the start or done of [action]; [kind] is [START] or [DONE] */
    class End(val kind: String, val action: Type, val end: Feature)

    /** the start/done that connector end [end] refers to, or null if it refers to something else */
    fun of(end: Feature): End? {
        val connector = end.owningType as? Connector ?: return null
        val rs = end.ownedReferenceSubsetting ?: return null
        val referenced: Feature? = runCatching { rs.referencedFeature }.getOrNull()
        if (null == referenced) {
            // not resolved, e.g. the library is not loaded: go by the name that is referred to
            val name = runCatching { rs.referencedFeatureReference.referenceOrNull?.toString() }.getOrNull()?.substringAfterLast("::")?.substringAfterLast('.')
            val action = connector.owningType
            return if ((name == START || name == DONE) && null != action) End(name, action, end) else null
        }
        val chain = referenced.chainingFeatureList
        val target = chain.lastOrNull() ?: referenced
        val kind = target.name
        if (kind != START && kind != DONE) return null
        val action: Type = (if (chain.size > 1) chain[chain.size - 2] else connector.owningType) ?: return null
        return if (target.owningType === action) null else End(kind, action, end)
    }

    /**
     * The start/done ends that refer to the start or done of [action], the first one of each kind: [START] before
     * [DONE]. They are searched for in the connectors owned by [action] and by the types that own it.
     */
    fun endsOf(action: Type): List<End> {
        val owners = generateSequence(action) { (it as? Feature)?.owningType }.toList()
        val ends = owners
            .flatMap { o -> o.ownedFeatureOrderedSet.filterIsInstance<Connector>() }
            .flatMap { c -> c.connectorEndOrderedSet }
            .mapNotNull { of(it) }
            .filter { it.action === action }
        return listOf(START, DONE).mapNotNull { k -> ends.firstOrNull { it.kind == k } }
    }
}
