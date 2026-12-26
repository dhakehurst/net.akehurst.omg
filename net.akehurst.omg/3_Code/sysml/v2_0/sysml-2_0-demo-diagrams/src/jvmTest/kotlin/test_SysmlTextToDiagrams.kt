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

import net.akehurst.language.api.processor.ResolvedReferenceHandling
import net.akehurst.language.agl.semanticAnalyser.contextFromTypesDomain
import net.akehurst.language.agl.simple.SemanticAnalyserSimple
import net.akehurst.language.agl.simple.contextAsmSimple
import net.akehurst.language.api.processor.CrossReferenceString
import net.akehurst.language.reference.asm.CrossReferenceDomainDefault
import net.akehurst.language.agl.Agl
import net.akehurst.language.agl.processor.ProcessResultDefault
import net.akehurst.language.agl.processor.contextFromGrammarAndTypesDomain
import net.akehurst.language.agl.simple.SyntaxAnalyserSimple
import net.akehurst.language.api.processor.AsmTransformString
import net.akehurst.language.asmTransform.asm.AsmTransformDomainDefault
import net.akehurst.language.expressions.processor.reflection
import net.akehurst.language.objectgraph.api.ObjectMappingPolicy
import net.akehurst.omg.diagram.Diagram
import net.akehurst.omg.sysml.v2_0.agl.types.SysMLTypesDomain
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Elements.Element
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Namespaces.Namespace
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlGeneralViewRules
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlInterconnectionViewRules
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlSequenceViewRules
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlStateTransitionViewRules
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlToDiagram
import net.akehurst.omg.sysml.v2_0.ram.SysML_ImpliedRelationships
import net.akehurst.omg.sysml.v2_0.ram.SysML_ModelFactoryRam
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * SysML v2 text, parsed into SysML objects (see sysml-2_0-agl-types test_SysMLText_toOmgObjects), shown in the General,
 * Interconnection and Sequence views. AGL's reference resolver (SysML + KerML references) resolves the names of types and connection ends.
 */
class test_SysmlTextToDiagrams {

    private val factory = SysML_ModelFactoryRam("m")

    private fun parse(text: String): Namespace {
        val dir = File("../sysml-2_0-agl-types/src/jvmTest/resources/agl-metamodel")
        val types = SysMLTypesDomain(factory).types
        val config = Agl.configuration(Agl.configurationSimple()) {
            typesResolver { ProcessResultDefault(types) }
            transformResolver { p ->
                AsmTransformDomainDefault.fromString(contextFromGrammarAndTypesDomain(p.grammarDomain!!, p.baseTypesDomain), AsmTransformString(File(dir, "transform.agl-trf").readText()))
            }
            syntaxAnalyserResolver { p ->
                val tg = p.targetGrammar!!
                val trs = p.transformDomain.findNamespaceOrNull(tg.namespace.qualifiedName)!!.findOwnedDefinitionOrNull(tg.name)!!
                ProcessResultDefault(SyntaxAnalyserSimple(p.typesDomain, p.transformDomain, trs.qualifiedName, ObjectMappingPolicy.reflection(p.typesDomain)))
            }
            crossReferenceResolver { p ->
                val ctx = contextFromTypesDomain(p.typesDomain)
                val kerml = CrossReferenceDomainDefault.fromString(ctx, CrossReferenceString(File(dir, "kerml-references.agl-ref").readText()))
                val res = CrossReferenceDomainDefault.fromString(ctx, CrossReferenceString(File(dir, "references.agl-ref").readText()))
                kerml.asm?.let { res.asm?.merge(it) }
                res
            }
            semanticAnalyserResolver { p ->
                ProcessResultDefault(SemanticAnalyserSimple(p.typesDomain, p.crossReferenceDomain, ObjectMappingPolicy.reflection(p.typesDomain)))
            }
        }
        val pres = Agl.processorFromString(File(dir, "grammar.agl-grm").readText(), config)
        val result = pres.processor!!.process(text, Agl.options { semanticAnalysis { sentenceContext(contextAsmSimple()); resolvedReferenceHandling(ResolvedReferenceHandling.SKIP_RESOLVED_IN_OBJECTS) } })
        return result.asm!!.root.single() as Namespace
    }

    private fun Diagram.dump() = buildString {
        appendLine("$name ($kind)")
        allNode.forEach { n -> appendLine("  node '${n.id}' ${n.shape} ${n.keyword} '${n.label}' children=${n.child.map { it.id }} ports=${n.port.map { it.label }}") }
        edge.forEach { e -> appendLine("  edge '${e.id}' ${e.shape} ${e.sourceId}->${e.targetId} '${e.label}'") }
    }

    private fun Element.owned() = ownedRelationshipOrderedSet.flatMap { it.ownedRelatedElementOrderedSet }

    private val vehiclesText = """
        package Vehicles {
            part def Engine { port fuelIn; }
            part def Tank { port fuelOut; }
            part def Vehicle {
                part engine : Engine;
                part tank : Tank;
                connect tank.fuelOut to engine.fuelIn;
            }
        }
    """.trimIndent()

    // the views read the types of features and the ends of connections, which need the resolved references
    @Test
    fun vehicles_general_view() {
        val root = parse(vehiclesText)
        val vehicles = root.owned().single()
        val toDiagram = SysmlToDiagram(factory)
        val idOf = { e: Any -> (e as Element).let { it.qualifiedName ?: it._identity.toString() } }

        val gv = toDiagram.transform(SysmlGeneralViewRules.transform, listOf(vehicles), idOf)
        println("general view m2m issues: ${gv.issues}")
        gv.diagrams.forEach { println(it.dump()) }
        assertEquals(1, gv.diagrams.size)
        val labels = gv.diagrams[0].allNode.map { it.label }
        assertTrue(listOf("Engine", "Tank", "Vehicle").all { it in labels }, "$labels")
        // the types of the parts are resolved
        assertTrue(listOf("engine : Engine", "tank : Tank").all { it in labels }, "$labels")
    }

    // the connection ends ('tank.fuelOut') are ReferenceSubsettings whose referencedFeature is the owned feature chain (AGL 8aad4274);
    // the ports come from the parts' types, so they are drawn with path ids and the connection is drawn between them
    @Test
    fun vehicles_interconnection_view() {
        val root = parse(vehiclesText)
        val vehicles = root.owned().single()
        val toDiagram = SysmlToDiagram(factory)
        val idOf = { e: Any -> (e as Element).let { it.qualifiedName ?: it._identity.toString() } }
        val vehicle = vehicles.owned().first { it.declaredName == "Vehicle" }
        val iv = toDiagram.transform(SysmlInterconnectionViewRules.transform, listOf(vehicle), idOf)
        println("interconnection view m2m issues: ${iv.issues}")
        iv.diagrams.forEach { println(it.dump()) }
        assertEquals(1, iv.diagrams.size)
        val d = iv.diagrams[0]
        assertEquals(listOf("Vehicle"), d.node.map { it.label })
        val ports = d.allNode.filter { it.shape == "Port" }.map { it.id }.toSet()
        assertEquals(setOf("Vehicles::Vehicle::engine.fuelIn", "Vehicles::Vehicle::tank.fuelOut"), ports)
        assertEquals(listOf("Vehicles::Vehicle::tank.fuelOut" to "Vehicles::Vehicle::engine.fuelIn"), d.edge.map { it.sourceId to it.targetId })
    }

    // messages are owned out of time order; computer's succession puts 'command' (received first) before 'reply'
    private fun sequenceText(keyword: String) = """
        package P {
            part def S {
                part ground { event occurrence sent; event occurrence ack; }
                part computer { event occurrence received; event occurrence replied; first received then replied; }
                $keyword reply from computer.replied to ground.ack;
                $keyword command from ground.sent to computer.received;
            }
        }
    """.trimIndent()

    private fun sequenceSteps(keyword: String): List<String> {
        val root = parse(sequenceText(keyword))
        val p = root.owned().single()
        val s = p.owned().single { it.declaredName == "S" }
        val res = SysmlToDiagram(factory).transform(SysmlSequenceViewRules.transform, listOf(s), { e: Any -> (e as Element).let { it.qualifiedName ?: it._identity.toString() } })
        println("sequence view m2m issues: ${res.issues}")
        assertTrue(res.issues.errors.isEmpty(), "${res.issues}")
        val l = res.ladders.single()
        assertEquals(listOf("P::S::ground", "P::S::computer"), l.rail.map { it.id })
        return l.step.map { "${it.label} ${it.sourceId} -> ${it.targetId}" }
    }

    // a message's ends are parameters (ParameterMemberships) that reference the feature chains 'ground.sent', ...
    @Test
    fun message_sequence_view() {
        assertEquals(
            listOf("command P::S::ground -> P::S::computer", "reply P::S::computer -> P::S::ground"),
            sequenceSteps("message")
        )
    }

    // a flow's ends are FlowEnds that reference the part ('ground') and own a feature that redefines the event ('sent')
    @Test
    fun flow_sequence_view() {
        assertEquals(
            listOf("command P::S::ground -> P::S::computer", "reply P::S::computer -> P::S::ground"),
            sequenceSteps("flow")
        )
    }

    /**
     * `entry; then a;` gives a line from the entry node to a, once SysML_ImpliedRelationships has given the empty source
     * end of the succession the entry action; the transition goes from a to b.
     * (The label of the transition is 'Go' only if the text transform gives the payload parameter of `accept Go`
     * direction 'in', as ParameterMembership requires; until then it is ''.)
     */
    @Test
    fun states_state_transition_view() {
        val root = parse("""
            package S {
                attribute def Go;
                state def M {
                    entry; then a;
                    state a;
                    state b;
                    transition a_to_b first a accept Go then b;
                }
            }
        """.trimIndent())
        SysML_ImpliedRelationships.addTo(listOf(root))
        val m = root.owned().single().owned().first { it.declaredName == "M" }
        val idOf = { e: Any -> (e as Element).let { it.qualifiedName ?: it._identity.toString() } }
        val stv = SysmlToDiagram(factory).transform(SysmlStateTransitionViewRules.transform, listOf(m), idOf)
        println("state transition view m2m issues: ${stv.issues}")
        stv.diagrams.forEach { println(it.dump()) }
        assertEquals(1, stv.diagrams.size)
        val d = stv.diagrams[0]
        val entry = d.allNode.single { it.shape == "Initial" }.id
        assertEquals(
            listOf(entry to "S::M::a", "S::M::a" to "S::M::b"),
            d.edge.map { it.sourceId to it.targetId }
        )
    }
}
