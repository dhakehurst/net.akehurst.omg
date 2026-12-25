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

import net.akehurst.kotlinx.utils.ValueExt.mutable
import net.akehurst.kotlinx.utils.cast
import net.akehurst.omg.templates.examples.Examples_ModelBuilder.Example
import net.akehurst.omg.templates.examples.Examples_ModelAsString
import net.akehurst.omg.templates.examples.examples_ModelFactoryRam
import net.akehurst.omg.templates.examples.redefined.SingleCmpRedefSameNameDiffTypeAttribute
import kotlin.test.*

class test_SingleCmpRedefSameNameDiffTypeAttribute {

    @Test
    fun factory() {
        val factory = examples_ModelFactoryRam("TestModelFactory")
        val obj = factory.redefined.SingleCmpRedefSameNameDiffTypeAttribute_construct("obj")
        assertNotNull(obj)
        assertNotNull(obj.prop1)
        assertNull(obj.prop2)
    }

    @Test
    fun property() {
        val factory = examples_ModelFactoryRam("TestModelFactory")
        val obj = factory.redefined.SingleCmpRedefSameNameDiffTypeAttribute_construct("obj")

        val v1 = factory.common.PropTypeB_construct("p1")
        obj.prop1Value.mutable.set(v1)
        assertEquals(v1, obj.prop1)

        val v2 = factory.common.PropTypeB_construct("p2")
        obj.prop2Value.mutable.set(v2)
        assertEquals(v2, obj.prop2)
    }

    @Test
    fun builder() {
        val factory = examples_ModelFactoryRam("TestModelFactory")
        val actual = Example(factory, "Test") {
            content {
                SingleCmpRedefSameNameDiffTypeAttribute("obj") {
                    prop1("p1")
                    prop2("p2")
                }
            }
        }

        assertNotNull(actual)
        assertEquals(1, actual.contentList.size)
        val inst = actual.contentList[0].cast<SingleCmpRedefSameNameDiffTypeAttribute>()
        assertEquals("p1", inst.prop1._identity)
        assertEquals("p2", inst.prop2?._identity)
    }

    @Test
    fun identity_stability_and_uniqueness() {
        val factory = examples_ModelFactoryRam("TestModelFactory")
        val a = factory.redefined.SingleCmpRedefSameNameDiffTypeAttribute_construct("a")
        val b = factory.redefined.SingleCmpRedefSameNameDiffTypeAttribute_construct("b")
        assertNotNull(a._identity)
        assertNotNull(b._identity)
        assertNotEquals(a._identity, b._identity)
    }

    @Test
    fun asString() {
        val factory = examples_ModelFactoryRam("TestModelFactory")
        val obj = factory.redefined.SingleCmpRedefSameNameDiffTypeAttribute_construct("obj")
        val p = factory.common.PropTypeB_construct("as1")
        obj.prop1Value.mutable.set(p)

        val s = Examples_ModelAsString.SingleCmpRedefSameNameDiffTypeAttribute_asString(obj)
        assertTrue(s.contains("prop1"))
        assertTrue(s.contains(p._identity.toString()))
    }
}

