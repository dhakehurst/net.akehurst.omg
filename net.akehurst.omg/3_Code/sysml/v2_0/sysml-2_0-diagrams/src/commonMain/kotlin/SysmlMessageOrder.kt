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
import net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Connectors.Succession
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.Flows.FlowUsage
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.Items.ItemUsage

/**
 * The order of the messages of a Sequence View (SysML 2.0 Part 1, 8.2.3.15 / 7.13 occurrences): the messages (flows)
 * a subject owns, ordered by the successions between the event occurrences at their ends.
 *
 * A message is placed at the event occurrence at its source end (where it is sent; the ends of a message, whether
 * parameters of a `message` or flow ends of a `flow`, are found by [SysmlMessageEnds]). The time order comes from a graph
 * of event occurrences:
 * - each message orders its source event before its target event (a message is sent before it is received);
 * - each succession orders its source end before its target end, e.g. `then` between the event occurrences of a
 *   lifeline, or `first a then b` between messages (a message end stands for its source event).
 * Message a comes before message b when b's source event can be reached from a's.
 *
 * The successions looked at are those owned by the subject, by its lifelines, and by the types of its lifelines and
 * all their supertypes (so inherited successions count).
 * An event is identified by its lifeline and its feature: `vehicle.receivePedal` in a message end is the same event as
 * `receivePedal` in a succession owned by `vehicle` (or by its type).
 *
 * Messages are listed in owned order, except that each message is preceded by the messages that must come before it.
 * Messages that the graph does not order, or that are on a cycle, keep their owned order.
 */
object SysmlMessageOrder {

    /** the messages (flows) owned by [subject], in owned order */
    fun messagesOf(subject: Type): List<Connector> = subject.ownedFeatureOrderedSet.filterIsInstance<FlowUsage>()

    /** the lifelines of [subject]: the items (parts, ...) it owns that are not connectors */
    fun lifelinesOf(subject: Type): List<Feature> = subject.ownedFeatureOrderedSet.filter { it is ItemUsage && it !is Connector }

    /** the messages owned by [subject], in the order the successions between their event occurrences give */
    fun inSequence(subject: Type): List<Connector> {
        val messages = messagesOf(subject)
        if (messages.size < 2) return messages
        val graph = Graph(messages)
        messages.forEach { m ->
            SysmlMessageEnds.targetOf(m)?.let { graph.edge(graph.sendOf(m), Point(it.lifeline, it.event)) }
        }
        subject.ownedFeatureOrderedSet.filterIsInstance<Succession>().forEach { graph.succession(it, null) }
        lifelinesOf(subject).forEach { l ->
            // the lifeline, its types and all their supertypes (inherited successions too)
            val owners = (listOf<Type>(l) + l.allSupertypes()).distinct()
            owners.forEach { o -> o.ownedFeatureOrderedSet.filterIsInstance<Succession>().forEach { graph.succession(it, l) } }
        }
        return graph.order()
    }

    /** an event occurrence: [feature] on [lifeline] (or, for a message with no source end, the message itself) */
    private class Point(val lifeline: Any?, val feature: Any) {
        override fun equals(other: Any?) = other is Point && other.lifeline === lifeline && other.feature === feature
        override fun hashCode() = (lifeline?.hashCode() ?: 0) * 31 + feature.hashCode()
    }

    private class Graph(val messages: List<Connector>) {
        private val next = mutableMapOf<Point, MutableSet<Point>>()

        fun edge(from: Point, to: Point) {
            next.getOrPut(from) { mutableSetOf() }.add(to)
        }

        /** the event at which message [m] is sent: the event at its source end, see [SysmlMessageEnds] */
        fun sendOf(m: Connector): Point = SysmlMessageEnds.sourceOf(m)?.let { Point(it.lifeline, it.event) } ?: Point(null, m)

        /**
         * the event a connector end refers to: for a message, the event it is sent at; for a feature chain
         * (`vehicle.receivePedal`) its last feature on the lifeline that starts it; else the feature on [context]
         * (the lifeline that owns the succession), or on the type that owns the feature
         */
        fun point(f: Feature, context: Feature?): Point {
            val chain = f.chainingFeatureList
            val message = messages.firstOrNull { it === f }
            return when {
                null != message -> sendOf(message)
                chain.size > 1 -> Point(chain.first(), chain.last())
                else -> Point(context ?: f.owningType, f)
            }
        }

        fun succession(s: Succession, context: Feature?) {
            val from = s.sourceFeature ?: return
            s.targetFeatureOrderedSet.forEach { to -> edge(point(from, context), point(to, context)) }
        }

        /** the events reachable from [p], not counting [p] unless it is on a cycle */
        private fun reachable(p: Point): Set<Point> {
            val seen = mutableSetOf<Point>()
            val todo = ArrayDeque(next[p].orEmpty())
            while (todo.isNotEmpty()) {
                val q = todo.removeFirst()
                if (seen.add(q)) todo.addAll(next[q].orEmpty())
            }
            return seen
        }

        fun order(): List<Connector> {
            val send = messages.associateWith { sendOf(it) }
            val reach = messages.associateWith { reachable(send[it]!!) }
            // a before b: b's send event is reachable from a's, and not the other way round (that would be a cycle)
            fun before(a: Connector, b: Connector): Boolean {
                val ab = reach[a]!!.contains(send[b]!!)
                val ba = reach[b]!!.contains(send[a]!!)
                return ab && !ba
            }
            val result = mutableListOf<Connector>()
            val placing = mutableSetOf<Connector>()
            fun place(m: Connector) {
                if (result.any { it === m } || placing.any { it === m }) return
                placing.add(m)
                messages.filter { o -> o !== m && before(o, m) }.forEach { place(it) }
                result.add(m)
            }
            messages.forEach { place(it) }
            return result
        }
    }
}
