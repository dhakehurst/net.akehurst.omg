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
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Types.Type
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlMessageOrder
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlSequenceViewRules
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlToDiagram
import kotlin.test.Test
import kotlin.test.assertEquals

class test_SysmlSequenceViewRules {

    @Test
    fun sequence_view() {
        val ex = SysmlExamples.sequence()
        val res = SysmlToDiagram(ex.factory).transform(SysmlSequenceViewRules.transform, listOf(ex.subject), { (it as Element)._identity.toString() })
        println("m2m issues: ${res.issues}")
        assertEquals(1, res.ladders.size)
        val l = res.ladders[0]
        assertEquals("SequenceView", l.kind)
        assertEquals(listOf("driver : Driver", "vehicle : Vehicle", "engine : Engine"), l.rail.map { it.label })
        assertEquals(listOf("part"), l.rail[0].keyword)
        assertEquals(
            listOf(
                "Message accelerate Driving::driver -> Driving::vehicle",
                "Message ignite Driving::vehicle -> Driving::engine",
                "Message speed Driving::vehicle -> Driving::driver",
            ), l.step.map { "${it.shape} ${it.label} ${it.sourceId} -> ${it.targetId}" }
        )
    }

    private fun messageOrder(ex: SysmlExamples.Example): List<String?> {
        val res = SysmlToDiagram(ex.factory).transform(SysmlSequenceViewRules.transform, listOf(ex.subject), { (it as Element)._identity.toString() })
        return res.ladders.single().step.map { it.label }
    }

    @Test
    fun no_successions_keeps_owned_order() {
        assertEquals(listOf("accelerate", "speed", "ignite"), messageOrder(SysmlExamples.sequence(vehicleSuccessions = false)))
    }

    @Test
    fun succession_between_messages() {
        // first ignite then accelerate;
        val ex = SysmlExamples.sequence(vehicleSuccessions = false, messageSuccessions = listOf("ignite" to "accelerate"))
        assertEquals(listOf("ignite", "accelerate", "speed"), messageOrder(ex))
    }

    @Test
    fun cycle_between_messages_and_events() {
        // first speed then ignite; but the vehicle's receivePedal then startEngine then showSpeed sends ignite before
        // speed: a cycle, so those two keep their owned order; accelerate still comes first
        val ex = SysmlExamples.sequence(vehicleSuccessions = true, messageSuccessions = listOf("speed" to "ignite"))
        assertEquals(listOf("accelerate", "speed", "ignite"), messageOrder(ex))
    }

    @Test
    fun cycle_still_orders_others() {
        // first ignite then accelerate; but the vehicle's events put accelerate before ignite: a cycle,
        // whose messages keep their owned order; speed still comes after ignite
        val ex = SysmlExamples.sequence(vehicleSuccessions = true, messageSuccessions = listOf("ignite" to "accelerate"))
        assertEquals(listOf("accelerate", "ignite", "speed"), messageOrder(ex))
    }

    @Test
    fun inherited_successions() {
        // part def Vehicle :> Machine; Machine owns the events and the `then`s
        val ex = SysmlExamples.sequence(vehicleEventsInSupertype = true)
        assertEquals(listOf("accelerate", "ignite", "speed"), messageOrder(ex))
        assertEquals(listOf("accelerate", "speed", "ignite"), messageOrder(SysmlExamples.sequence(vehicleSuccessions = false, vehicleEventsInSupertype = true)))
    }

    @Test
    fun messages_in_sequence_direct() {
        val ex = SysmlExamples.sequence()
        val order = SysmlMessageOrder.inSequence(ex.subject as Type).map { it.name }
        assertEquals(listOf("accelerate", "ignite", "speed"), order)
    }
}
