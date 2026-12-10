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

import net.akehurst.language.agl.Agl
import net.akehurst.language.agl.processor.ProcessResultDefault
import net.akehurst.language.agl.processor.contextFromGrammarAndTypesDomain
import net.akehurst.language.agl.simple.SyntaxAnalyserSimple
import net.akehurst.language.api.processor.AsmTransformString
import net.akehurst.language.asmTransform.asm.AsmTransformDomainDefault
import net.akehurst.language.expressions.processor.reflection
import net.akehurst.language.issues.api.LanguageProcessorPhase
import net.akehurst.language.issues.ram.IssueHolder
import net.akehurst.language.objectgraph.api.ObjectMappingPolicy
import net.akehurst.omg.diagram.Diagram
import net.akehurst.omg.sysml.v2_0.agl.types.SysMLTypesDomain
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Elements.Element
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Namespaces.Namespace
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlGeneralViewRules
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlInterconnectionViewRules
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlToDiagram
import net.akehurst.omg.sysml.v2_0.ram.SysML_ModelFactoryRam
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * SysML v2 text, parsed into SysML objects (see sysml-2_0-agl-types test_SysMLText_toOmgObjects), shown in the General
 * and Interconnection views. References are not resolved yet, so types and connection ends are missing from the diagrams.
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
                ProcessResultDefault(SyntaxAnalyserSimple(p.typesDomain, p.transformDomain, trs.qualifiedName, ObjectMappingPolicy.reflection(p.typesDomain, IssueHolder(LanguageProcessorPhase.SYNTAX_ANALYSIS))))
            }
        }
        val pres = Agl.processorFromString(File(dir, "grammar.agl-grm").readText(), config)
        val result = pres.processor!!.process(text, Agl.options { semanticAnalysis { enabled(false) } })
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

    /**
     * What the textual notation implies and the asm-transform does not set: an owned Specialization's 'specific' is its
     * owning Type. (Here only as a test workaround; it belongs with reference resolution.)
     */
    private fun setImpliedSpecifics(e: Element) {
        e.ownedRelationshipOrderedSet.forEach { r ->
            if (r is net.akehurst.omg.sysml.v2_0.api.KerML.Core.Types.Specialization && null == r.specificReference.resolved && e is net.akehurst.omg.sysml.v2_0.api.KerML.Core.Types.Type) {
                net.akehurst.omg.sysml.v2_0.agl.types.SysMLTypesMutation.setReference(r.specificReference as net.akehurst.kotlinx.utils.Reference<Any, net.akehurst.omg.sysml.v2_0.api.KerML.Core.Types.Type>, e) { it as net.akehurst.omg.sysml.v2_0.api.KerML.Core.Types.Type? }
            }
            r.ownedRelatedElementOrderedSet.forEach { setImpliedSpecifics(it) }
        }
    }

    // the views read the types of features and the ends of connections, which need resolved references (not done yet)
    @kotlin.test.Ignore
    @Test
    fun vehicles_general_and_interconnection_views() {
        val root = parse(vehiclesText)
        setImpliedSpecifics(root)
        val vehicles = root.owned().single()
        val toDiagram = SysmlToDiagram(factory)
        val idOf = { e: Any -> (e as Element).let { it.qualifiedName ?: it._identity.toString() } }

        val gv = toDiagram.transform(SysmlGeneralViewRules.transform, listOf(vehicles), idOf)
        println("general view m2m issues: ${gv.issues}")
        gv.diagrams.forEach { println(it.dump()) }
        assertEquals(1, gv.diagrams.size)
        val labels = gv.diagrams[0].allNode.map { it.label }
        assertTrue(listOf("Engine", "Tank", "Vehicle").all { it in labels }, "$labels")

        val vehicle = vehicles.owned().first { it.declaredName == "Vehicle" }
        val iv = toDiagram.transform(SysmlInterconnectionViewRules.transform, listOf(vehicle), idOf)
        println("interconnection view m2m issues: ${iv.issues}")
        iv.diagrams.forEach { println(it.dump()) }
        assertEquals(1, iv.diagrams.size)
        assertEquals(listOf("Vehicle"), iv.diagrams[0].node.map { it.label })
    }
}
