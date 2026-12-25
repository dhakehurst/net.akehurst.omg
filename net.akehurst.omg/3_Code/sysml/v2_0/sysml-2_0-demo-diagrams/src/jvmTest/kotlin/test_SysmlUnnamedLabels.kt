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

import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Elements.Element
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlActionFlowViewRules
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlInterconnectionViewRules
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlSequenceViewRules
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlToDiagram
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * An unnamed connector, succession or message is drawn with an empty label, and the transform reports no error
 * (the label of an Edge or Step is not nullable, so it must not be set to the missing name).
 */
class test_SysmlUnnamedLabels {

    private fun transform(ex: SysmlExamples.Example, rules: String) =
        SysmlToDiagram(ex.factory).transform(rules, listOf(ex.subject), { (it as Element)._identity.toString() })

    // `bind fuelInlet = tank.fuelIn;` has no name
    @Test
    fun interconnection_view_unnamed_connector() {
        val res = transform(SysmlExamples.interconnection(), SysmlInterconnectionViewRules.transform)
        assertTrue(res.issues.errors.isEmpty(), res.issues.toString())
        val bind = res.diagrams.single().edge.single { it.id == "Vehicle::bind1" }
        assertEquals("", bind.label)
        assertEquals("fuelLine", res.diagrams.single().edge.single { it.id == "Vehicle::fuelLine" }.label)
    }

    // `first generate then split;` etc. have no name
    @Test
    fun action_flow_view_unnamed_succession() {
        val res = transform(SysmlExamples.actionFlow(), SysmlActionFlowViewRules.transform)
        assertTrue(res.issues.errors.isEmpty(), res.issues.toString())
        val edges = res.diagrams.single().edge
        assertTrue(edges.filter { it.shape == "Succession" }.isNotEmpty())
        assertTrue(edges.filter { it.shape == "Succession" }.all { it.label == "" }, edges.map { it.label }.toString())
    }

    // `message from vehicle.startEngine to engine.start;` has no name
    @Test
    fun sequence_view_unnamed_message() {
        val res = transform(SysmlExamples.sequence(unnamedMessages = setOf("ignite")), SysmlSequenceViewRules.transform)
        assertTrue(res.issues.errors.isEmpty(), res.issues.toString())
        assertEquals(listOf("accelerate", "", "speed"), res.ladders.single().step.map { it.label })
    }
}
