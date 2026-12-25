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

package net.akehurst.omg.templates.examples.redefined

import net.akehurst.kotlinx.utils.HierarchicalReferenceStoreExt.resolve
import net.akehurst.kotlinx.utils.ReferenceExt.mutable
import net.akehurst.kotlinx.utils.cast
import net.akehurst.omg.templates.examples.Examples_ModelBuilder.Example
import net.akehurst.omg.templates.examples.Examples_ModelAsString
import net.akehurst.omg.templates.examples.examples_ModelFactoryRam
import kotlin.test.*

class test_SingleRefRedefDiffNameSameTypeAttribute {

    @Test
    fun factory() {
        val factory = examples_ModelFactoryRam("TestModelFactory")
        val obj = factory.redefined.SingleRefRedefDiffNameSameTypeAttribute_construct("obj")
        assertNotNull(obj)
        try {
            obj.redefinesProp1
            fail("Exception expected")
        } catch (e: IllegalStateException) {
            assertEquals("prop1 not resolved", e.message)
        }
        assertNull(obj.redefinesProp2)
    }

    @Test
    fun property_by_value_and_reference() {
        val factory = examples_ModelFactoryRam("TestModelFactory")
        val obj = factory.redefined.SingleRefRedefDiffNameSameTypeAttribute_construct("obj")

        val p1 = factory.common.PropType_construct("p1")
        val p2 = factory.common.PropType_construct("p2")

        obj.redefinesProp1Reference.mutable.set(p1._identity, p1)
        assertEquals(p1, obj.redefinesProp1)

        obj.redefinesProp2Reference.mutable.set(p2._identity, p2)
        assertEquals(p2, obj.redefinesProp2)

        // by reference id and resolve
        val obj2 = factory.redefined.SingleRefRedefDiffNameSameTypeAttribute_construct("obj2")
        val pv1 = factory.common.PropType_construct("rv1")
        obj2.redefinesProp1Reference.mutable.reference = "rv1"
        factory.resolve(obj2.redefinesProp1Reference)
        assertEquals(pv1, obj2.redefinesProp1)
    }

    @Test
    fun builder() {
        val factory = examples_ModelFactoryRam("TestModelFactory")
        val actual = Example(factory, "Test") {
            content {
                PropType("p1")
                PropType("p2")
                SingleRefRedefDiffNameSameTypeAttribute("obj") {
                    redefinesProp1("p1")
                    redefinesProp2("p2")
                }
            }
        }

        assertNotNull(actual)
        assertEquals(3, actual.contentList.size)
        val inst = actual.contentList[2].cast<SingleRefRedefDiffNameSameTypeAttribute>()
        assertEquals("p1", inst.redefinesProp1._identity)
        assertEquals("p2", inst.redefinesProp2?._identity)
    }

    @Test
    fun identity_stability_and_uniqueness() {
        val factory = examples_ModelFactoryRam("TestModelFactory")
        val a = factory.redefined.SingleRefRedefDiffNameSameTypeAttribute_construct("a")
        val b = factory.redefined.SingleRefRedefDiffNameSameTypeAttribute_construct("b")
        assertNotNull(a._identity)
        assertNotNull(b._identity)
        assertNotEquals(a._identity, b._identity)
    }

    @Test
    fun asString() {
        val factory = examples_ModelFactoryRam("TestModelFactory")
        val model = Example(factory, "Test") {
            content {
                PropType("p1")
                SingleRefRedefDiffNameSameTypeAttribute("obj") {
                    redefinesProp1("p1")
                }
            }
        }

        val actual = Examples_ModelAsString.Example_asString(model)
        val expected = """
            Examples 'TestModelFactory.common.Test'
              content = List [
                PropType 'TestModelFactory.common.p1'
                SingleRefRedefDiffNameSameTypeAttributeRam 'TestModelFactory.redefined.obj'
                  prop1 PropType 'TestModelFactory.common.p1'
              ]
        """.trimIndent()

        assertEquals(expected, actual)
    }
}

