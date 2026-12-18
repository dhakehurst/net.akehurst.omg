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


package net.akehurst.omg.sysml.v2_0.demo

import net.akehurst.omg.diagram.Diagram
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Elements.Element
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlActionFlowViewRules
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlToDiagram
import kotlin.test.Test
import kotlin.test.assertEquals

class test_SysmlActionFlowViewRules {

    private fun Diagram.dump() = buildString {
        appendLine("$name ($kind)")
        allNode.forEach { n -> appendLine("  node '${n.id}' ${n.shape} ${n.keyword} '${n.label}' children=${n.child.map { it.id }} ports=${n.port.map { it.id }}") }
        edge.forEach { e -> appendLine("  edge '${e.id}' ${e.shape} ${e.sourceId}->${e.targetId} '${e.label}'") }
    }

    private fun actionFlowView(): Diagram {
        val ex = SysmlExamples.actionFlow()
        val res = SysmlToDiagram(ex.factory).transform(SysmlActionFlowViewRules.transform, listOf(ex.subject), { (it as Element)._identity.toString() })
        println("m2m issues: ${res.issues}")
        res.diagrams.forEach { println(it.dump()) }
        assertEquals(1, res.diagrams.size)
        return res.diagrams[0]
    }

    @Test
    fun action_flow_view() {
        val d = actionFlowView()
        assertEquals("ActionFlowView", d.kind)
        assertEquals(listOf("ProvidePower"), d.node.map { it.id })
        val pp = d.node[0]
        assertEquals(listOf("action def"), pp.keyword)
        assertEquals(listOf("in fuel : Fuel", "out torque : Torque"), pp.port.map { it.label })
        assertEquals(listOf("ProvidePower#start", "generate", "split", "amplify", "monitor", "distribute", "ProvidePower#done"), pp.child.map { it.id.substringAfter("::") })
        val byId = d.allNode.associateBy { it.id }
        assertEquals("ForkJoin", byId.getValue("ProvidePower::split").shape)
        assertEquals(listOf("action"), byId.getValue("ProvidePower::generate").keyword)
        assertEquals(listOf("in fuel : Fuel", "out power : Power"), byId.getValue("ProvidePower::generate").port.map { it.label })
        assertEquals("Parameter", byId.getValue("ProvidePower::generate::power").shape)
        assertEquals("Start", byId.getValue("ProvidePower#start").shape)
        assertEquals("Done", byId.getValue("ProvidePower#done").shape)
        assertEquals("", byId.getValue("ProvidePower#start").label)
        // the start and done of a nested action are inside it
        assertEquals(listOf("ProvidePower::monitor#start", "ProvidePower::monitor::check", "ProvidePower::monitor#done"), byId.getValue("ProvidePower::monitor").child.map { it.id })
        // the library stand-in's start and done are not drawn themselves
        assertEquals(false, byId.containsKey("Actions::Action::start"))
        val edges = d.edge.map { e -> "${e.shape} '${e.label}' ${e.sourceId.substringAfter("::")} -> ${e.targetId.substringAfter("::")}" }.sorted()
        assertEquals(
            listOf(
                "Flow 'fuelIn' fuel -> generate::fuel",
                "Flow 'powerFlow' generate::power -> amplify::power",
                "Flow 'torqueFlow' amplify::torque -> distribute::torque",
                "Succession '' ProvidePower#start -> generate",
                "Succession '' amplify -> distribute",
                "Succession '' distribute -> ProvidePower#done",
                "Succession '' generate -> split",
                "Succession '' monitor -> ProvidePower#done",
                "Succession '' monitor#start -> monitor::check",
                "Succession '' monitor::check -> monitor#done",
                "Succession '' split -> amplify",
                "Succession '' split -> monitor",
            ), edges
        )
    }
}
