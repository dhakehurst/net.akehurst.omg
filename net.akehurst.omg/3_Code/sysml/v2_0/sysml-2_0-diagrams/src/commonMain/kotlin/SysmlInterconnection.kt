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
import net.akehurst.omg.diagram.Node
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.Feature
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.DefinitionAndUsage.Usage
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.Ports.PortUsage

/**
 * What an Interconnection View needs beyond its agl-m2m rules ([SysmlInterconnectionViewRules]):
 * the ports a part or item usage gets from its types, which are drawn on the usage's node. A port of a type may be
 * drawn on the nodes of several usages (e.g. two parts typed by the same definition), so its node id is the path to it
 * from the usage: '<usage node id>.<port name>', as a feature chain like `engine.fuelIn` names it.
 */
object SysmlInterconnection {

    /** the separator between the node id of a usage and the name of a port it gets from its types */
    const val PATH_SEPARATOR = "."

    /**
     * Adds to each node of [diagram] that shows a usage (not a port) the ports of the usage's types that it does not
     * own a port of the same name for. [elementOf] gives the element a node id stands for.
     */
    fun addTypedPorts(diagram: Diagram, elementOf: (String) -> Any?) {
        diagram.node.forEach { addTypedPorts(it, elementOf) }
    }

    private fun addTypedPorts(node: Node, elementOf: (String) -> Any?) {
        node.child.forEach { addTypedPorts(it, elementOf) }
        val usage = elementOf(node.id) as? Usage ?: return
        if (usage is PortUsage) return
        val owned = usage.ownedFeatureOrderedSet.filterIsInstance<PortUsage>().mapNotNull { it.name }.toSet()
        val typed = typedPortsOf(usage).filter { it.name !in owned }
        node.port = node.port + typed.map { p ->
            Node().also { n ->
                n.id = node.id + PATH_SEPARATOR + p.name
                n.label = (p.name ?: "") + SysmlToDiagram.typeText(p)
                n.keyword = listOf(SysmlToDiagram.keywordOf(p))
                n.shape = "Port"
            }
        }
    }

    /** the ports of the types of [usage] (owned or inherited by the type), each name once */
    fun typedPortsOf(usage: Usage): List<PortUsage> {
        val types = runCatching { usage.typeOrderedSet.toList() }.getOrDefault(emptyList())
        return types
            .flatMap { t -> runCatching { t.featureOrderedSet.toList() }.getOrElse { t.ownedFeatureOrderedSet.toList() } }
            .filterIsInstance<PortUsage>()
            .filter { null != it.name }
            .distinctBy { it.name }
    }

    /**
     * The id of the node a connector end referring to [feature] is drawn at. For a feature chain (e.g. `tank.fuelOut`)
     * it is the path along the chain: the id of the first feature, then for each next feature its own id if the
     * previous one owns it, else '.<name>' (a port the previous feature gets from its types); otherwise the id of the
     * feature. [idOf] gives the diagram id of an element.
     */
    fun endIdOf(feature: Feature, idOf: (Any) -> String): String {
        val chain = runCatching { feature.chainingFeatureList.toList() }.getOrDefault(emptyList())
        if (chain.isEmpty()) return idOf(runCatching { feature.featureTarget }.getOrNull() ?: feature)
        var id = idOf(chain[0])
        for (i in 1 until chain.size) {
            val f = chain[i]
            id = if (f.owningType === chain[i - 1]) idOf(f) else id + PATH_SEPARATOR + f.name
        }
        return id
    }
}
