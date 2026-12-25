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

import net.akehurst.kotlinx.utils.ManagedReference
import net.akehurst.kotlinx.utils.ReferenceHolder
import net.akehurst.omg.templates.examples.common.PropTypeB
import net.akehurst.omg.templates.examples.simple.SingleRefAttribute

interface SingleRefRedefSameNameDiffTypeAttribute : SingleRefAttribute {
    /**
     * prop1: PropType [1] { redefines SingleReferenceAttribute.prop1 }
     */
    override val prop1: PropTypeB
    override val prop1Reference: ReferenceHolder<Any, PropTypeB>

    /**
     * prop2: PropType [0..1] { redefines SingleReferenceAttribute.prop1 }
     */
    override val prop2: PropTypeB?
    override val prop2Reference: ReferenceHolder<Any, PropTypeB>
}

data class SingleRefRedefSameNameDiffTypeAttributeRam(val _factory: redefined_PackageFactory, override val _identity: Any): SingleRefRedefSameNameDiffTypeAttribute {
    override val prop1: PropTypeB get() = prop1Reference.resolved ?: error("prop1 not resolved")
    override val prop1Reference: ReferenceHolder<Any, PropTypeB> = ManagedReference<Any, PropTypeB>(null, "SingleRefRedefSameNameDiffTypeAttributeRam.prop1", PropTypeB::class)

    override val prop2: PropTypeB? get() = prop2Reference.resolved
    override val prop2Reference: ReferenceHolder<Any, PropTypeB> = ManagedReference<Any, PropTypeB>(null, "SingleRefRedefSameNameDiffTypeAttributeRam.prop2", PropTypeB::class)

    override fun toString(): String = "SingleRefRedefSameNameDiffTypeAttribute '${_factory.qualifiedIdentity.joinToString(".")}.$_identity'"
}