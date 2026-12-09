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
}
