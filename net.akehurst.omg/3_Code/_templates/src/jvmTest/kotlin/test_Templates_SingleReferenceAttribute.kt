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

package net.akehurst.omg.templates

import net.akehurst.omg._simple_mof_for_xmi.ExternalReferenceClass
import net.akehurst.omg._simple_mof_for_xmi.MofAggregationKind
import net.akehurst.omg._simple_mof_for_xmi.MofClass
import net.akehurst.omg._simple_mof_for_xmi.MofModel
import net.akehurst.omg._simple_mof_for_xmi.MofPackage
import net.akehurst.omg._simple_mof_for_xmi.MofProperty
import org.junit.jupiter.api.Test

class test_Templates_SingleReferenceAttribute : test_TemplatesAbstract() {

    companion object {
        val xmiFile = "test"
        val model = MofModel("Test", listOf(), refHandler).also { mdl ->
            val rootPkg = MofPackage(mdl, "Root", "Root").also {
                mdl.addPackage(xmiFile, null, it)
            }
            val cls = MofClass(mdl, "TestClass", "TestClass").also {
                rootPkg.addClass(xmiFile, it)
                it.comment = "A test class"
            }
            mdl.refHandler.setRef("EXTERNAL", "ExtClass", ExternalReferenceClass(mdl, "ExtClass", "ExtClass"))
            val prop1 = MofProperty(mdl, "prop1", "prop1").also {
                it.typeXmiId = "ExtClass"
                it.lowerBound = 1
                it.upperBound = 1
                it.aggregation = MofAggregationKind.reference
                cls.addAttribute(xmiFile, it)
            }
            val prop2 = MofProperty(mdl, "prop2", "prop2").also {
                it.typeXmiId = "ExtClass"
                it.lowerBound = 0
                it.upperBound = 1
                it.aggregation = MofAggregationKind.reference
                cls.addAttribute(xmiFile, it)
            }
        }
    }

    @Test
    fun api_empty() {
        val out = generate("api/EnumsAndInterfaces.agl-fmt", MofModel("Test", listOf(), refHandler))
        assertNoSourceFiles(out)
    }

    @Test
    fun api_populated() {
        val out = generate("api/EnumsAndInterfaces.agl-fmt", model)
        assertContains(
            out, "api/Root/Root_Types.kt",
            "package test.api.Root",
            """
            /**
            * xmi:id="TestClass"
            * A test class
            """,
            """
            interface TestClass {
            val _factory: HierarchicalFactory
            val _identity: Any
            """,
            """
            * TestClass.prop1: ExtClass [1..1] {reference unique }
            */
            val prop1: ExtClass
            val prop1Reference: ReferenceHolder<Any,ExtClass>
            """,
            """
            * TestClass.prop2: ExtClass [0..1] {reference unique }
            */
            val prop2: ExtClass?
            val prop2Reference: ReferenceHolder<Any,ExtClass>
            """
        )
    }

    @Test
    fun asString_populated() {
        val out = generate("api/AsString.agl-fmt", model)
        assertContains(
            out, "api/Root/Root_PackageAsString.kt",
            $$"""
            self.prop1?.let{ sb.appendLine("${indentInc}prop1 $it") }
            self.prop2?.let{ sb.appendLine("${indentInc}prop2 $it") }
            """
        )
    }

    @Test
    fun builder_populated() {
        val out = generate("api/Builder.agl-fmt", model)
        // the builder sets only composite attributes; references are set after building (by the resolver)
        assertContains(
            out, "api/Root/Root_PackageBuilder.kt",
            """
            class TestClass_Builder(
            val factory: Test_ModelFactory,
            val objectIdentity: Any
            ) : Builder<TestClass> {
            """,
            "override fun build(): TestClass = factory.Root.TestClass_construct(objectIdentity).also { self ->"
        )
    }

    @Test
    fun ram_populated() {
        val out = generate("ram/ClassesRam.agl-fmt", model)
        assertContains(
            out, "ram/Root/TestClass_Ram.kt",
            "private var _prop1Reference: ManagedReference<Any, ExtClass_NN>? = null",
            """
            override val prop1Reference: ReferenceHolder<Any, ExtClass_NN> get() = (_prop1Reference ?: ManagedReference<Any, ExtClass_NN>(
            null, "TestClass.prop1", _k_prop1,
            """,
            "override val prop1: ExtClass_NN get() = _prop1Reference?.resolved ?: error(",
            """
            override val prop2Reference: ReferenceHolder<Any, ExtClass_NN> get() = (_prop2Reference ?: ManagedReference<Any, ExtClass_NN>(
            null, "TestClass.prop2", _k_prop2,
            """,
            "override val prop2: ExtClass_NN? get() = _prop2Reference?.resolved"
        )
    }
}
