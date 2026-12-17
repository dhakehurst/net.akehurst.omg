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
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlGeneralViewRules
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlToDiagram
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class test_SysmlGeneralViewRules {

    private fun Diagram.dump() = buildString {
        appendLine("$name ($kind)")
        allNode.forEach { n -> appendLine("  node '${n.id}' ${n.shape} ${n.keyword} '${n.label}' opt=${n.option} comps=${n.compartment.filter { it.item.isNotEmpty() }.map { it.name + it.item }} children=${n.child.map { it.id }} ports=${n.port.map { it.id }}") }
        edge.forEach { e -> appendLine("  edge '${e.id}' ${e.shape} ${e.sourceId}->${e.targetId} '${e.label}'") }
    }

    private fun generalView(): Diagram {
        val ex = SysmlExamples.vehicles()
        val res = SysmlToDiagram(ex.factory).transform(SysmlGeneralViewRules.transform, listOf(ex.root), { (it as Element)._identity.toString() })
        println("m2m issues: ${res.issues}")
        res.diagrams.forEach { println(it.dump()) }
        assertEquals(1, res.diagrams.size)
        return res.diagrams[0]
    }

    @Test
    fun general_view() {
        val d = generalView()
        assertEquals("«view» ${d.name} : GeneralView", d.frameHeading)
        val byLabel = d.allNode.associateBy { it.label }
        assertTrue(listOf("Real", "FuelPort", "Engine", "ElectricEngine", "Wheel", "Person", "Vehicle", "ElectricCar").all { it in byLabel }, "definitions: ${byLabel.keys}")
        assertEquals(listOf("part def"), byLabel.getValue("Vehicle").keyword)
        assertEquals(listOf("abstract"), byLabel.getValue("Vehicle").option)
        assertEquals(listOf("mass : Real"), byLabel.getValue("Vehicle").compartment.first { it.name == "attributes" }.item)
        assertEquals(listOf("fuelIn : FuelPort"), byLabel.getValue("Vehicle").port.map { it.label })
        assertEquals("Usage", byLabel.getValue("engine : Engine").shape)
        assertEquals(listOf("part"), byLabel.getValue("myCar : ElectricCar").keyword)
        assertEquals(listOf("attribute def"), byLabel.getValue("Real").keyword)
        assertEquals("Vehicle::engine", byLabel.getValue("engine : Engine").id)
        val edges = d.edge.map { e -> "${e.shape} ${d.allNode.first { it.id == e.sourceId }.label} -> ${d.allNode.first { it.id == e.targetId }.label}" }.sorted()
        assertEquals(
            listOf(
                "Composition ElectricCar -> frontWheel : Wheel",
                "Composition ElectricCar -> motor : ElectricEngine",
                "Composition Vehicle -> engine : Engine",
                "Composition Vehicle -> wheels : Wheel",
                "Redefinition motor : ElectricEngine -> engine : Engine",
                "Reference Vehicle -> driver : Person",
                "Subclassification ElectricCar -> Vehicle",
                "Subclassification ElectricEngine -> Engine",
                "Subsetting frontWheel : Wheel -> wheels : Wheel",
            ), edges
        )
    }
}
