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

import net.akehurst.omg.diagram.ModelToDiagram
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Elements.Element
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlBrowserGridRules
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlToDiagram
import kotlin.test.Test
import kotlin.test.assertEquals

class test_SysmlBrowserGridRules {

    private fun transform(rules: String): ModelToDiagram.Result {
        val ex = SysmlExamples.vehicles()
        val res = SysmlToDiagram(ex.factory).transform(rules, listOf(ex.root), { (it as Element)._identity.toString() })
        println("m2m issues: ${res.issues}")
        return res
    }

    @Test
    fun browser_view() {
        val res = transform(SysmlBrowserGridRules.browserView)
        assertEquals(1, res.trees.size)
        val t = res.trees[0]
        assertEquals("BrowserView", t.kind)
        val dump = t.allItem.map { "${it.keyword} ${it.label} ${it.child.map { c -> c.label }}" }
        dump.forEach { println(it) }
        assertEquals(listOf("Real", "FuelPort", "Engine", "ElectricEngine", "Wheel", "Person", "Vehicle", "ElectricCar", "myCar : ElectricCar"), t.item.map { it.label })
        val vehicle = t.allItem.first { it.label == "Vehicle" }
        assertEquals(listOf("part def"), vehicle.keyword)
        assertEquals(listOf("mass : Real", "fuelIn : FuelPort", "engine : Engine", "wheels : Wheel", "driver : Person"), vehicle.child.map { it.label })
        assertEquals(listOf("port"), vehicle.child.first { it.label == "fuelIn : FuelPort" }.keyword)
        assertEquals("Vehicle::engine", vehicle.child.first { it.label == "engine : Engine" }.id)
    }

    @Test
    fun grid_view() {
        val res = transform(SysmlBrowserGridRules.gridView)
        assertEquals(1, res.tables.size)
        val t = res.tables[0]
        assertEquals("GridView", t.kind)
        assertEquals(listOf("Owner", "Feature", "Kind", "Type", "Composite"), t.column.map { it.name })
        val rows = t.row.map { it.cell.joinToString("|") }
        rows.forEach { println(it) }
        assertEquals(
            listOf(
                "ElectricCar|frontWheel|part|Wheel|composite",
                "ElectricCar|motor|part|ElectricEngine|composite",
                "Vehicle|driver|part|Person|",
                "Vehicle|engine|part|Engine|composite",
                "Vehicle|fuelIn|port|FuelPort|",
                "Vehicle|mass|attribute|Real|",
                "Vehicle|wheels|part|Wheel|composite",
            ), rows.sorted()
        )
    }
}
