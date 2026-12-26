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

package net.akehurst.omg.sysml.v2_0.agl.types

import net.akehurst.language.api.processor.ResolvedReferenceHandling
import net.akehurst.language.agl.Agl
import net.akehurst.language.agl.processor.ProcessResultDefault
import net.akehurst.language.agl.processor.contextFromGrammarAndTypesDomain
import net.akehurst.language.agl.semanticAnalyser.contextFromTypesDomain
import net.akehurst.language.agl.simple.SemanticAnalyserSimple
import net.akehurst.language.agl.simple.SyntaxAnalyserSimple
import net.akehurst.language.agl.simple.contextAsmSimple
import net.akehurst.language.api.processor.CrossReferenceString
import net.akehurst.language.reference.asm.CrossReferenceDomainDefault
import net.akehurst.language.api.processor.AsmTransformString
import net.akehurst.language.asmTransform.asm.AsmTransformDomainDefault
import net.akehurst.language.expressions.processor.reflection
import net.akehurst.language.objectgraph.api.ObjectMappingPolicy
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Elements.Element
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Namespaces.Namespace
import net.akehurst.omg.sysml.v2_0.ram.SysML_ModelFactoryRam
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * SysML v2 text, parsed with AGL's 'SysML/v2.0_2026-04 agl-metamodel' variant (grammar and asm-transform copied into the
 * test resources), gives omg SysML objects: the asm-transform creates them through the bound types of [SysMLTypesDomain],
 * read back by reflection (ObjectMappingPolicy.reflection).
 */
class test_SysMLText_toOmgObjects {

    private companion object {
        fun resource(name: String) = test_SysMLText_toOmgObjects::class.java.getResource("/agl-metamodel/$name")!!.readText()
        val grammarStr by lazy { resource("grammar.agl-grm") }
        val transformStr by lazy { resource("transform.agl-trf") }
        val referencesStr by lazy { resource("references.agl-ref") }
        val kermlReferencesStr by lazy { resource("kerml-references.agl-ref") }
    }

    /** one processor for all the texts of a test (building it is slow); its objects are made by one factory */
    private val processor by lazy { processor() }

    private fun processor(): net.akehurst.language.api.processor.LanguageProcessor<net.akehurst.language.asm.api.Asm, net.akehurst.language.api.semanticAnalyser.SentenceContext> {
        val factory = SysML_ModelFactoryRam("m")
        val types = SysMLTypesDomain(factory).types
        val config = Agl.configuration(Agl.configurationSimple()) {
            typesResolver { ProcessResultDefault(types) }
            transformResolver { p ->
                AsmTransformDomainDefault.fromString(contextFromGrammarAndTypesDomain(p.grammarDomain!!, p.baseTypesDomain), AsmTransformString(transformStr))
            }
            // build Kotlin objects: the analyser's default is AsmStructures only
            syntaxAnalyserResolver { p ->
                val tg = p.targetGrammar!!
                val trs = p.transformDomain.findNamespaceOrNull(tg.namespace.qualifiedName)!!.findOwnedDefinitionOrNull(tg.name)!!
                ProcessResultDefault(SyntaxAnalyserSimple(p.typesDomain, p.transformDomain, trs.qualifiedName, ObjectMappingPolicy.reflection(p.typesDomain)))
            }
            // the SysML references, with the KerML ones merged in (as AGL's own tests of this variant do)
            crossReferenceResolver { p ->
                val ctx = contextFromTypesDomain(p.typesDomain)
                val kerml = CrossReferenceDomainDefault.fromString(ctx, CrossReferenceString(kermlReferencesStr))
                val res = CrossReferenceDomainDefault.fromString(ctx, CrossReferenceString(referencesStr))
                kerml.asm?.let { res.asm?.merge(it) }
                res
            }
            // resolve the names in the Kotlin objects: AGL sets the resolved object of each kotlinx reference
            semanticAnalyserResolver { p ->
                ProcessResultDefault(SemanticAnalyserSimple(p.typesDomain, p.crossReferenceDomain, ObjectMappingPolicy.reflection(p.typesDomain)))
            }
        }
        val pres = Agl.processorFromString(grammarStr, config)
        assertTrue(pres.issues.errors.isEmpty(), pres.issues.toString())
        return pres.processor!!
    }

    private fun process(text: String): Pair<List<Any>, String> {
        val result = processor.process(text, Agl.options { semanticAnalysis { sentenceContext(contextAsmSimple()); resolvedReferenceHandling(ResolvedReferenceHandling.SKIP_RESOLVED_IN_OBJECTS) } })
        return Pair(result.asm?.root ?: emptyList(), result.allIssues.all.joinToString("\n"))
    }

    private fun Element.tree(indent: String = ""): String {
        val self = "$indent${this::class.simpleName} ${declaredName ?: ""}${refs(this)}\n"
        return self + ownedRelationshipOrderedSet.joinToString("") { r ->
            "$indent  -${r::class.simpleName}${refs(r)}\n" + r.ownedRelatedElementOrderedSet.joinToString("") { e -> e.tree("$indent    ") }
        }
    }

    /** the single-valued references set on [obj] (their holders): name = key (resolved or not) */
    private fun refs(obj: Any): String = obj::class.java.methods
        .filter { it.parameterCount == 0 && it.name.startsWith("get") && it.name.endsWith("Reference") && net.akehurst.kotlinx.utils.ReferenceHolder::class.java.isAssignableFrom(it.returnType) }
        .mapNotNull { m ->
            val r = runCatching { m.invoke(obj) as net.akehurst.kotlinx.utils.ReferenceHolder<*, *> }.getOrNull()
            r?.referenceOrNull?.let { k -> "${m.name.removePrefix("get").removeSuffix("Reference").replaceFirstChar { it.lowercase() }}=$k${if (null == r.resolved) "?" else ""}" }
        }.joinToString(prefix = " ", separator = " ").trimEnd()

    @Test
    fun vehicles() {
        val text = """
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
        val (roots, issues) = process(text)
        println(issues)
        assertEquals(1, roots.size, issues)
        val root = roots[0] as Namespace
        println(root.tree())

        fun Element.owned() = ownedRelationshipOrderedSet.flatMap { it.ownedRelatedElementOrderedSet }
        val vehicles = root.owned().single()
        assertEquals("Vehicles", vehicles.declaredName)
        val defs = vehicles.owned()
        assertEquals(listOf("Engine", "Tank", "Vehicle"), defs.map { it.declaredName })
        assertTrue(defs.all { it is net.akehurst.omg.sysml.v2_0.api.SysML.Systems.Parts.PartDefinition })
        assertEquals(listOf("fuelIn"), defs[0].owned().map { it.declaredName })
        assertEquals(listOf("fuelOut"), defs[1].owned().map { it.declaredName })
        val vehicleFeatures = defs[2].owned()
        assertEquals(listOf("engine", "tank", null), vehicleFeatures.map { it.declaredName })
        // the type of a part is a name; AGL's reference resolver sets the resolved object of its reference
        // (the ram may then re-key the reference to the object's identity, e.g. when it keeps opposite ends in step)
        val engineTyping = vehicleFeatures[0].ownedRelationshipOrderedSet.single() as net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.FeatureTyping
        kotlin.test.assertSame<Any?>(defs[0], engineTyping.typeReference.resolved)
        kotlin.test.assertSame<Any?>(defs[0], engineTyping.type)
        val connection = vehicleFeatures[2] as net.akehurst.omg.sysml.v2_0.api.SysML.Systems.Connections.ConnectionUsage
        // the transform gives no identity ('_identity'), SysMLTypesDomain gives each object a new one ('_genN')
        val ends = connection.ownedRelationshipOrderedSet.flatMap { it.ownedRelatedElementOrderedSet }
        assertEquals(2, ends.size)
        // the chained features resolve to the features they name
        fun chainTargets(end: Element) = end.ownedRelationshipOrderedSet.single().ownedRelatedElementOrderedSet.single()
            .ownedRelationshipOrderedSet.map { (it as net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.FeatureChaining).chainingFeatureReference.resolved }
        assertEquals<List<Any?>>(listOf(vehicleFeatures[1], defs[1].owned()[0]), chainTargets(ends[0]))
        assertEquals<List<Any?>>(listOf(vehicleFeatures[0], defs[0].owned()[0]), chainTargets(ends[1]))
    }

    /**
     * 'port p : ~PD;': ConjugatedPortTyping.conjugatedPortDefinition redefines FeatureTyping.type (a redefinition of a KerML
     * property, referenced from the SysML XMI by href), so type, general and conjugatedPortDefinition are one slot.
     * Likewise PortConjugation.originalPortDefinition redefines Conjugation.originalType.
     */
    @Test
    fun conjugated_port_typing() {
        val text = """
            package T {
                port def PD;
                part def X { port p : ~PD; }
            }
        """.trimIndent()
        val (roots, issues) = process(text)
        // (the warnings are about the SysML library, which is not loaded)
        assertTrue(issues.lines().none { it.contains("kind=ERROR") }, issues)
        val root = roots.single() as Namespace
        fun Element.owned() = ownedRelationshipOrderedSet.flatMap { it.ownedRelatedElementOrderedSet }
        val t = root.owned().single()
        val pd = t.owned().first { it.declaredName == "PD" } as net.akehurst.omg.sysml.v2_0.api.SysML.Systems.Ports.PortDefinition
        val x = t.owned().first { it.declaredName == "X" }
        val p = x.owned().single() as net.akehurst.omg.sysml.v2_0.api.SysML.Systems.Ports.PortUsage
        val typing = p.ownedRelationshipOrderedSet.filterIsInstance<net.akehurst.omg.sysml.v2_0.api.SysML.Systems.Ports.ConjugatedPortTyping>().single()
        kotlin.test.assertSame<Any?>(pd.conjugatedPortDefinition, typing.conjugatedPortDefinition)
        kotlin.test.assertSame<Any?>(typing.conjugatedPortDefinition, typing.type)
        kotlin.test.assertSame<Any?>(typing.conjugatedPortDefinition, typing.general)
        kotlin.test.assertSame<Any?>(pd.conjugatedPortDefinition, p.typeOrderedSet.single())
        kotlin.test.assertSame<Any?>(pd, pd.conjugatedPortDefinition!!.ownedPortConjugator.originalPortDefinition)
        kotlin.test.assertSame<Any?>(pd, pd.conjugatedPortDefinition!!.ownedPortConjugator.originalType)
    }

    /**
     * `entry; then a;` and `transition ... accept Go then b;` in a state definition: after
     * SysML_ImpliedRelationships.addTo, the succession from the entry action goes from the entry action to a, and the
     * succession of the transition from a to b. Prints the payload parameter of the trigger (its direction must be 'in',
     * validateParameterMembershipParameterDirection; else the AcceptActionUsage has no payloadParameter).
     */
    @Test
    fun state_entry_succession_and_accept() {
        val text = """
            package S {
                attribute def Go;
                state def M {
                    entry; then a;
                    state a;
                    state b;
                    transition a_to_b first a accept Go then b;
                }
            }
        """.trimIndent()
        val (roots, issues) = process(text)
        assertTrue(issues.lines().none { it.contains("kind=ERROR") }, issues)
        val root = roots.single() as Namespace
        net.akehurst.omg.sysml.v2_0.ram.SysML_ImpliedRelationships.addTo(listOf(root))
        println(root.tree())
        fun Element.owned() = ownedRelationshipOrderedSet.flatMap { it.ownedRelatedElementOrderedSet }
        val m = root.owned().single().owned().first { it.declaredName == "M" } as net.akehurst.omg.sysml.v2_0.api.SysML.Systems.States.StateDefinition
        val features = m.owned()
        val entry = features[0] as net.akehurst.omg.sysml.v2_0.api.SysML.Systems.Actions.ActionUsage
        val then = features[1] as net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Connectors.Succession
        val a = features.first { it.declaredName == "a" }
        val b = features.first { it.declaredName == "b" }
        val transition = features.filterIsInstance<net.akehurst.omg.sysml.v2_0.api.SysML.Systems.States.TransitionUsage>().single()
        println("entry succession: ${then::class.simpleName}")
        kotlin.test.assertSame<Any?>(entry, then.sourceFeature)
        assertEquals<List<Any?>>(listOf(a), then.targetFeatureOrderedSet.toList())
        kotlin.test.assertSame<Any?>(a, transition.source)
        kotlin.test.assertSame<Any?>(b, transition.target)
        val accept = transition.triggerActionSet.single()
        val payload = accept.ownedRelationshipOrderedSet.filterIsInstance<net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Behaviors.ParameterMembership>().single().ownedMemberParameter
        assertEquals(listOf<String?>("Go"), payload.typeOrderedSet.map { it.name })
        println("payload direction: ${payload.direction}, payloadParameter: ${runCatching { accept.payloadParameter }.getOrElse { it.toString() }}")
    }

    /**
     * Every valid SysML file of AGL's language repository (directory given by system property 'sysml.valid.dir', else skipped):
     * counts the files that throw, and the issues.
     */
    @Test
    fun valid_files() {
        val dir = System.getProperty("sysml.valid.dir")?.let { java.io.File(it) } ?: return
        // with references resolved a file can take a minute (AGL 0d1a95cf): 'sysml.valid.limit' runs only the first n files
        val limit = System.getProperty("sysml.valid.limit")?.toIntOrNull() ?: Int.MAX_VALUE
        val files = dir.walk().filter { it.isFile && it.extension == "sysml" }.sortedBy { it.path }.take(limit).toList()
        val thrown = mutableMapOf<String, String>()
        val issueCounts = mutableMapOf<String, Int>()
        val examples = mutableMapOf<String, String>()
        var ok = 0
        // 'sysml.valid.issues.dir': each file's issues are written to <dir>/<file name>.txt (to compare runs)
        val issuesDir = System.getProperty("sysml.valid.issues.dir")?.let { java.io.File(it).also { d -> d.mkdirs() } }
        // the processor is built on its first use: build it first, so the file times do not include it
        val s0 = System.currentTimeMillis()
        process("package P;")
        System.err.println("processor set-up: ${System.currentTimeMillis() - s0} ms")
        val start = System.currentTimeMillis()
        for ((i, f) in files.withIndex()) {
            try {
                val t0 = System.currentTimeMillis()
                val (roots, issues) = process(f.readText())
                System.err.println("[${i + 1}/${files.size}] ${System.currentTimeMillis() - t0} ms ${f.relativeTo(dir)}")
                if (roots.size == 1) ok++
                issuesDir?.let { java.io.File(it, f.name + ".txt").writeText(issues) }
                issues.lines().filter { it.contains("ERROR") || it.contains("WARNING") }.forEach { l ->
                    val key = l.substringAfter("message=").replace(Regex("'[^']*'"), "'_'").take(110)
                    issueCounts[key] = (issueCounts[key] ?: 0) + 1
                    examples.getOrPut(key) { "${f.relativeTo(dir)}: ${l.substringAfter("message=").take(300)}" }
                }
            } catch (t: Throwable) {
                val at = t.stackTrace.firstOrNull { it.fileName == "SysMLTypesDomain.kt" }?.let { "SysMLTypesDomain.kt:${it.lineNumber}" }
                    ?: t.stackTrace.take(3).joinToString(" < ") { "${it.fileName}:${it.lineNumber}" }
                thrown[f.relativeTo(dir).path] = "${t::class.simpleName}: ${t.message?.substringBefore(" (")?.take(160)} AT $at"
            }
        }
        println("files: ${files.size}, one root: $ok, thrown: ${thrown.size}, time: ${(System.currentTimeMillis() - start) / 1000} s")
        thrown.entries.groupBy { it.value }.entries.sortedByDescending { it.value.size }.forEach { (k, v) -> println("THROWN ${v.size}x $k   e.g. ${v.first().key}") }
        issueCounts.entries.sortedByDescending { it.value }.take(40).forEach { (k, n) -> println("ISSUE ${n}x $k\n      e.g. ${examples[k]}") }
    }
}
