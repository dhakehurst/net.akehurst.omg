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

package net.akehurst.omg.uml.v2_5_1.demo

import net.akehurst.omg.diagram.ModelToDiagram
import net.akehurst.omg.uml.v2_5_1.diagrams.UmlCommunicationRules
import net.akehurst.omg.uml.v2_5_1.diagrams.UmlDiagramRules
import net.akehurst.omg.uml.v2_5_1.diagrams.UmlSequenceRules
import net.akehurst.omg.uml.v2_5_1.diagrams.UmlToDiagram
import net.akehurst.omg.uml.v2_5_1.diagrams.UmlTreeTableRules
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Unnamed elements are drawn with an empty name in their label, and the transforms report no error
 * (labels are not nullable, so they must not be set to the missing name).
 */
class test_UmlUnnamedLabels {

    private val structure = DemoDiagrams.Example("Unnamed structure", "pkg", """${DemoDiagrams.HEAD}
  <uml:Model xmi:id="m" name="Demo">
    <packagedElement xmi:type="uml:Package" xmi:id="pkg" name="Pkg">
      <packagedElement xmi:type="uml:Class" xmi:id="Engine" name="Engine"/>
      <packagedElement xmi:type="uml:Class" xmi:id="Car" name="Car">
        <generalization xmi:type="uml:Generalization" xmi:id="Car.g" general="Vehicle"/>
        <ownedAttribute xmi:type="uml:Port" xmi:id="Car.p" aggregation="composite"/>
        <ownedAttribute xmi:type="uml:Property" xmi:id="Car.e" type="Engine" aggregation="composite"/>
        <ownedConnector xmi:type="uml:Connector" xmi:id="Car.c">
          <end xmi:type="uml:ConnectorEnd" xmi:id="Car.c.e1" role="Car.p"/>
          <end xmi:type="uml:ConnectorEnd" xmi:id="Car.c.e2" role="Car.e"/>
        </ownedConnector>
      </packagedElement>
      <packagedElement xmi:type="uml:Class" xmi:id="Vehicle"/>
      <packagedElement xmi:type="uml:Usage" xmi:id="u" client="Car" supplier="Engine"/>
      <packagedElement xmi:type="uml:InstanceSpecification" xmi:id="i" classifier="Engine"/>
    </packagedElement>
  </uml:Model>
${DemoDiagrams.TAIL}""")

    private val interaction = DemoDiagrams.Example("Unnamed interaction", "sd", view = DemoDiagrams.View.LADDER, xmi = """${DemoDiagrams.HEAD}
  <uml:Model xmi:id="m" name="Demo">
    <packagedElement xmi:type="uml:Package" xmi:id="pkg" name="Pkg">
      <packagedElement xmi:type="uml:Class" xmi:id="Shop" name="Shop"/>
      <packagedElement xmi:type="uml:Collaboration" xmi:id="roles" name="Roles">
        <ownedAttribute xmi:type="uml:Property" xmi:id="roles.shop" type="Shop"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Interaction" xmi:id="sd" name="Sd">
        <lifeline xmi:type="uml:Lifeline" xmi:id="a" name="a"/>
        <lifeline xmi:type="uml:Lifeline" xmi:id="b" represents="roles.shop"/>
        <fragment xmi:type="uml:MessageOccurrenceSpecification" xmi:id="m.s" covered="a" message="msg"/>
        <fragment xmi:type="uml:MessageOccurrenceSpecification" xmi:id="m.r" covered="b" message="msg"/>
        <message xmi:type="uml:Message" xmi:id="msg" messageSort="asynchSignal" sendEvent="m.s" receiveEvent="m.r"/>
      </packagedElement>
    </packagedElement>
  </uml:Model>
${DemoDiagrams.TAIL}""")

    private fun transform(example: DemoDiagrams.Example, rules: String): ModelToDiagram.Result {
        val read = DemoDiagrams.read(example)
        assertTrue(read.issues.isEmpty(), read.issues.toString())
        val res = UmlToDiagram(read.reader.factory).transform(rules, listOf(read.element), read.idOf)
        println("${example.title}: m2m issues ${res.issues}")
        assertTrue(res.issues.errors.isEmpty(), res.issues.toString())
        return res
    }

    // an unnamed class, instance, usage and generalization in a package
    @Test
    fun class_diagram() {
        val d = transform(structure, UmlDiagramRules.transform).diagrams.single()
        val nodes = d.allNode.associate { it.id to it.label }
        assertEquals("", nodes["Vehicle"])
        assertEquals(" : Engine", nodes["i"])
        assertEquals(listOf("" to "Connector", "" to "Generalization", "" to "Usage"), d.edge.map { it.label to it.shape }.sortedBy { it.second })
    }

    // the containment tree of the same package
    @Test
    fun containment_tree() {
        val res = transform(structure, UmlTreeTableRules.containmentTree)
        val labels = res.trees.single().allItem.associate { it.id to it.label }
        assertEquals("", labels["Vehicle"])
        assertEquals(" : Engine", labels["Car.e"])
    }

    // the attribute table of the same package: an unnamed attribute has no value (null) in its name cell
    @Test
    fun attribute_table() {
        val t = transform(structure, UmlTreeTableRules.attributeTable).tables.single()
        val row = t.row.single { it.id == "Car.e" }
        assertEquals(listOf("Car", null, "Engine"), row.cell.take(3))
    }

    // an unnamed port, typed part and connector in a composite structure
    @Test
    fun composite_structure() {
        val ex = DemoDiagrams.Example(structure.title, "Car", structure.xmi)
        val d = transform(ex, UmlDiagramRules.transform).diagrams.single()
        val nodes = d.allNode.associate { it.id to it.label }
        assertEquals("", nodes["Car.p"])
        assertEquals(" : Engine", nodes["Car.e"])
        assertEquals(listOf(""), d.edge.map { it.label })
    }

    // an unnamed message to an unnamed lifeline
    @Test
    fun sequence_diagram() {
        val l = transform(interaction, UmlSequenceRules.transform).ladders.single()
        assertEquals(listOf("a", " : Shop"), l.rail.map { it.label })
        assertEquals(listOf(""), l.step.map { it.label })
    }

    @Test
    fun communication_diagram() {
        val d = transform(interaction, UmlCommunicationRules.transform).diagrams.single()
        assertEquals(setOf("a", " : Shop"), d.allNode.map { it.label }.toSet())
    }
}
