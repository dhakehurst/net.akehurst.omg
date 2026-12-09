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
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlStateTransitionViewRules
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlToDiagram
import kotlin.test.Test
import kotlin.test.assertEquals

class test_SysmlStateTransitionViewRules {

    private fun Diagram.dump() = buildString {
        appendLine("$name ($kind)")
        allNode.forEach { n -> appendLine("  node '${n.id}' ${n.shape} ${n.keyword} '${n.label}' children=${n.child.map { it.id }} ports=${n.port.map { it.id }}") }
        edge.forEach { e -> appendLine("  edge '${e.id}' ${e.shape} ${e.sourceId}->${e.targetId} '${e.label}'") }
    }

    private fun stateTransitionView(): Diagram {
        val ex = SysmlExamples.states()
        val res = SysmlToDiagram(ex.factory).transform(SysmlStateTransitionViewRules.transform, listOf(ex.subject), { (it as Element)._identity.toString() })
        println("m2m issues: ${res.issues}")
        res.diagrams.forEach { println(it.dump()) }
        assertEquals(1, res.diagrams.size)
        return res.diagrams[0]
    }

    @Test
    fun state_transition_view() {
        val d = stateTransitionView()
        assertEquals("StateTransitionView", d.kind)
        assertEquals(listOf("LampStates"), d.node.map { it.id })
        val ls = d.node[0]
        assertEquals(listOf("state def"), ls.keyword)
        assertEquals(listOf("entry", "off", "on"), ls.child.map { it.id.substringAfter("::") })
        val byId = d.allNode.associateBy { it.id }
        assertEquals("Initial", byId.getValue("LampStates::entry").shape)
        assertEquals("Usage", byId.getValue("LampStates::off").shape)
        assertEquals(listOf("entry", "dim", "bright"), byId.getValue("LampStates::on").child.map { it.id.substringAfterLast("::") })
        val edges = d.edge.map { e -> "${e.shape} '${e.label}' ${e.sourceId.substringAfter("::")} -> ${e.targetId.substringAfter("::")}" }.sorted()
        assertEquals(
            listOf(
                "Transition '' entry -> off",
                "Transition '' on::entry -> on::dim",
                "Transition 'brighter' on::dim -> on::bright",
                "Transition 'switchOff / beep' on -> off",
                "Transition 'switchOn' off -> on",
            ), edges
        )
    }
}
