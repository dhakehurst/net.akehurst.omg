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
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlInterconnectionViewRules
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlToDiagram
import kotlin.test.Test
import kotlin.test.assertEquals

class test_SysmlInterconnectionViewRules {

    private fun Diagram.dump() = buildString {
        appendLine("$name ($kind)")
        allNode.forEach { n -> appendLine("  node '${n.id}' ${n.shape} ${n.keyword} '${n.label}' children=${n.child.map { it.id }} ports=${n.port.map { it.id }}") }
        edge.forEach { e -> appendLine("  edge '${e.id}' ${e.shape} ${e.sourceId}->${e.targetId} '${e.label}'") }
    }

    private fun interconnectionView(): Diagram {
        val ex = SysmlExamples.interconnection()
        val res = SysmlToDiagram(ex.factory).transform(SysmlInterconnectionViewRules.transform, listOf(ex.subject), { (it as Element)._identity.toString() })
        println("m2m issues: ${res.issues}")
        res.diagrams.forEach { println(it.dump()) }
        assertEquals(1, res.diagrams.size)
        return res.diagrams[0]
    }

    @Test
    fun interconnection_view() {
        val d = interconnectionView()
        assertEquals("InterconnectionView", d.kind)
        assertEquals(listOf("Vehicle"), d.node.map { it.id })
        val vehicle = d.node[0]
        assertEquals("Definition", vehicle.shape)
        assertEquals(listOf("part def"), vehicle.keyword)
        assertEquals(listOf("Vehicle::fuelInlet"), vehicle.port.map { it.id })
        assertEquals(listOf("tank", "engine", "ecu"), vehicle.child.map { it.label })
        val byId = d.allNode.associateBy { it.id }
        assertEquals(listOf("fuelIn : FuelPort", "fuelOut : FuelPort"), byId.getValue("Vehicle::tank").port.map { it.label })
        assertEquals(listOf("part"), byId.getValue("Vehicle::tank").keyword)
        assertEquals("Port", byId.getValue("Vehicle::engine::ctrl").shape)
        val edges = d.edge.map { e -> "${e.shape} '${e.label}' ${e.sourceId} -> ${e.targetId}" }.sorted()
        assertEquals(
            listOf(
                "Binding '' Vehicle::fuelInlet -> Vehicle::tank::fuelIn",
                "Connection 'fuelLine' Vehicle::tank::fuelOut -> Vehicle::engine::fuelIn",
                "Flow 'fuelFlow' Vehicle::tank::fuelOut -> Vehicle::engine::fuelIn",
                "Interface 'ctrlBus' Vehicle::ecu::ctrlOut -> Vehicle::engine::ctrl",
            ), edges
        )
    }
}
