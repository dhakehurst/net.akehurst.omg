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

import net.akehurst.kotlinx.utils.ReferenceExt.mutable
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.FeatureTyping
import net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Packages.Package
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Elements.Element
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.Parts.PartDefinition
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.Parts.PartUsage
import net.akehurst.omg.sysml.v2_0.api.SysML_ModelBuilder
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlBrowserGridRules
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlGeneralViewRules
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlInterconnectionViewRules
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlToDiagram
import net.akehurst.omg.sysml.v2_0.ram.SysML_ModelFactoryRam
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * `package P { part def Engine; part def Vehicle { part engine : Engine; } }` made as a parser makes it: the FeatureTyping
 * is in the ownedRelationship of 'engine' and only its type is set, not its typedFeature (the specific end).
 * The typedFeature is the owning feature, so the views can be made.
 */
class test_SysmlImpliedSpecific {

    private val factory = SysML_ModelFactoryRam("m")

    private fun model(): Package {
        val p = SysML_ModelBuilder.Package(factory, "P") {
            declaredName("P")
            ownedRelationshipOrderedSet {
                OwningMembership("m.Engine") { ownedRelatedElementOrderedSet { PartDefinition("Engine") { declaredName("Engine") } } }
                OwningMembership("m.Vehicle") {
                    ownedRelatedElementOrderedSet {
                        PartDefinition("Vehicle") {
                            declaredName("Vehicle")
                            ownedRelationshipOrderedSet {
                                FeatureMembership("fm.Vehicle.engine") {
                                    ownedRelatedElementOrderedSet {
                                        PartUsage("Vehicle::engine") {
                                            declaredName("engine")
                                            isComposite(true)
                                            ownedRelationshipOrderedSet { FeatureTyping("engine:Engine") { } }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        val engineDef = p.ownedElementOrderedSet.filterIsInstance<PartDefinition>().first { it.declaredName == "Engine" }
        val vehicle = p.ownedElementOrderedSet.filterIsInstance<PartDefinition>().first { it.declaredName == "Vehicle" }
        val engine = vehicle.ownedElementOrderedSet.filterIsInstance<PartUsage>().single()
        (engine.ownedRelationshipOrderedSet.single() as FeatureTyping).typeReference.mutable.set("Engine", engineDef)
        return p
    }

    private val idOf = { e: Any -> (e as Element)._identity.toString() }

    @Test
    fun typedFeature_is_the_owning_feature() {
        val p = model()
        val vehicle = p.ownedElementOrderedSet.filterIsInstance<PartDefinition>().first { it.declaredName == "Vehicle" }
        val engine = vehicle.ownedElementOrderedSet.filterIsInstance<PartUsage>().single()
        val typing = engine.ownedRelationshipOrderedSet.single() as FeatureTyping
        assertSame(engine, typing.typedFeature)
        assertSame(engine, typing.specific)
    }

    @Test
    fun general_view() {
        val res = SysmlToDiagram(factory).transform(SysmlGeneralViewRules.transform, listOf(model()), idOf)
        assertEquals(1, res.diagrams.size, "${res.issues}")
        val labels = res.diagrams[0].allNode.map { it.label }
        assertTrue(listOf("Engine", "Vehicle", "engine : Engine").all { it in labels }, "$labels")
    }

    @Test
    fun interconnection_view() {
        val vehicle = model().ownedElementOrderedSet.filterIsInstance<PartDefinition>().first { it.declaredName == "Vehicle" }
        val res = SysmlToDiagram(factory).transform(SysmlInterconnectionViewRules.transform, listOf(vehicle), idOf)
        assertEquals(1, res.diagrams.size, "${res.issues}")
        assertEquals(listOf("Vehicle"), res.diagrams[0].node.map { it.label })
    }

    @Test
    fun browser_and_grid_views() {
        val p = model()
        val browser = SysmlToDiagram(factory).transform(SysmlBrowserGridRules.browserView, listOf(p), idOf)
        assertEquals(1, browser.trees.size, "${browser.issues}")
        val vehicle = browser.trees[0].allItem.first { it.label == "Vehicle" }
        assertEquals(listOf("engine : Engine"), vehicle.child.map { it.label })
        val grid = SysmlToDiagram(factory).transform(SysmlBrowserGridRules.gridView, listOf(p), idOf)
        assertEquals(1, grid.tables.size, "${grid.issues}")
        assertEquals(listOf("Vehicle|engine|part|Engine|composite"), grid.tables[0].row.map { it.cell.joinToString("|") })
    }
}
