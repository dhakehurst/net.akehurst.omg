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

import net.akehurst.language.types.api.DataType
import net.akehurst.language.types.api.InterfaceType
import net.akehurst.language.types.api.PropertyName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class test_SysMLTypesDomain {

    private val types = SysMLTypesDomain().types
    private val defs = types.namespace.flatMap { it.ownedTypes }.filter { it is DataType || it is InterfaceType }

    @Test
    fun all_properties_resolve_across_namespaces() {
        assertTrue(defs.isNotEmpty())
        for (d in defs) {
            // resolves supertypes and property types, which are in other namespaces
            d.type().allResolvedProperty.forEach { it.typeInstance.resolvedDefinition }
        }
        val partUsage = defs.first { it.name.value == "PartUsage" }
        val names = partUsage.type().allResolvedProperty.map { it.name.value }
        // declaredName is owned by KerML Element
        assertTrue("declaredName" in names, "$names")
        assertTrue("partDefinition" in names)
    }

    @Test
    fun construct_and_set_by_name() {
        val partUsage = defs.first { it.name.value == "PartUsage" } as DataType
        val ctor = partUsage.constructors.first { it.parameters.size == 1 }
        val obj = ctor.execution!!.invoke(listOf("_p1"))!!
        val declaredName = partUsage.type().findAllResolvedPropertyOrNull(PropertyName("declaredName"))!!.original
        declaredName.mutator!!.invoke(obj, "engine")
        assertEquals("engine", declaredName.accessor!!.invoke(obj))
    }
    private fun construct(name: String, id: String): Any {
        val dt = defs.first { it.name.value == name } as DataType
        return dt.constructors.first { it.parameters.size == 1 }.execution!!.invoke(listOf(id))!!
    }

    private fun property(name: String, prop: String) =
        defs.first { it.name.value == name }.type().findAllResolvedPropertyOrNull(PropertyName(prop))!!.original

    // as the asm-transform does: the FeatureTyping is put in ownedRelationship of the feature, only its type is set
    @Test
    fun owned_featureTyping_typedFeature_is_the_owning_feature() {
        val engineDef = construct("PartDefinition", "Engine")
        val engine = construct("PartUsage", "engine")
        val typing = construct("FeatureTyping", "engine:Engine")
        property("FeatureTyping", "type").mutator!!.invoke(typing, engineDef)
        property("PartUsage", "ownedRelationship").mutator!!.invoke(engine, listOf(typing))
        // a stored single reference property is read as its holder (AGL reads its resolved object)
        assertEquals<Any?>(engine, (property("FeatureTyping", "typedFeature").accessor!!.invoke(typing) as net.akehurst.kotlinx.utils.ReferenceHolder<*, *>).resolved)
        assertEquals(engine, (typing as net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.FeatureTyping).specific)
    }
}
