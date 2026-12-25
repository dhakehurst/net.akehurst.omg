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

package net.akehurst.omg.templates.examples.simple

import net.akehurst.kotlinx.collections.ListExt.mutable
import net.akehurst.kotlinx.utils.ReferenceImmutable
import net.akehurst.omg.templates.examples.common.PropType
import net.akehurst.omg.templates.examples.examples_ModelFactoryRam
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class test_DerivedUnionRefAttribute {

    @Test
    fun derived_reference_computation() {
        val factory = examples_ModelFactoryRam("TestModelFactory")
        val obj = factory.simple.DerivedUnionRefAttribute_construct( "dr1")
        assertNotNull(obj)

        // initially null
        assertNull(obj.derivedRef)

        val p1 = factory.common.PropType_construct("r1")
        val mref = ReferenceImmutable<Any, PropType>(p1._identity, p1)
        obj.refsReference.mutable.add(mref)

        assertEquals(p1, obj.derivedRef)

        // derivedRef is computed (read-only): adding another ref does not change it, removing the first does
        val p2 = factory.common.PropType_construct("r2")
        val mref2 = ReferenceImmutable<Any, PropType>(p2._identity, p2)
        obj.refsReference.mutable.add(mref2)
        assertEquals(p1, obj.derivedRef)
        obj.refsReference.mutable.remove(mref)
        assertEquals(p2, obj.derivedRef)
        assertEquals(p2._identity, obj.derivedRefReference.reference)
    }
}
