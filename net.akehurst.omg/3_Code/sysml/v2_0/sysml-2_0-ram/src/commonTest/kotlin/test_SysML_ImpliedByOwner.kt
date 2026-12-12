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

import net.akehurst.kotlinx.utils.ReferenceExt.mutable
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Classifiers.Subclassification
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.FeatureTyping
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.Redefinition
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.Subsetting
import net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Packages.Package
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.Parts.PartDefinition
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.Parts.PartUsage
import net.akehurst.omg.sysml.v2_0.api.SysML_ModelBuilder
import net.akehurst.omg.sysml.v2_0.api.SysML_ModelReflectiveDefault
import net.akehurst.omg.sysml.v2_0.ram.SysML_ModelFactoryRam
import kotlin.test.*

/**
 * The specific end of an owned Specialization (Specialization.specific and the properties that redefine it:
 * FeatureTyping.typedFeature, Subclassification.subclassifier, Subsetting.subsettingFeature, Redefinition.redefiningFeature)
 * is the owning Type when it is not set (KerML: owningType subsets specific and owningRelatedElement).
 *
 *   package P {
 *     part def Engine;
 *     part def Vehicle;
 *     part def Car :> Vehicle { part engine : Engine; part spare :> engine; part engine2 :>> engine; }
 *   }
 * built without setting any specific end.
 */
class test_SysML_ImpliedByOwner {

    private class Model(val p: Package, val engineDef: PartDefinition, val vehicle: PartDefinition, val car: PartDefinition,
                        val engine: PartUsage, val spare: PartUsage, val engine2: PartUsage)

    private fun model(): Model {
        val factory = SysML_ModelFactoryRam("TestFactoryRam")
        val p = SysML_ModelBuilder.Package(factory, "P") {
            declaredName("P")
            ownedRelationshipOrderedSet {
                OwningMembership("mEngine") { ownedRelatedElementOrderedSet { PartDefinition("Engine") { declaredName("Engine") } } }
                OwningMembership("mVehicle") { ownedRelatedElementOrderedSet { PartDefinition("Vehicle") { declaredName("Vehicle") } } }
                OwningMembership("mCar") {
                    ownedRelatedElementOrderedSet {
                        PartDefinition("Car") {
                            declaredName("Car")
                            ownedRelationshipOrderedSet {
                                Subclassification("Car:>Vehicle") { }
                                FeatureMembership("fmEngine") {
                                    ownedRelatedElementOrderedSet {
                                        PartUsage("Car::engine") {
                                            declaredName("engine")
                                            ownedRelationshipOrderedSet { FeatureTyping("engine:Engine") { } }
                                        }
                                    }
                                }
                                FeatureMembership("fmSpare") {
                                    ownedRelatedElementOrderedSet {
                                        PartUsage("Car::spare") {
                                            declaredName("spare")
                                            ownedRelationshipOrderedSet { Subsetting("spare:>engine") { } }
                                        }
                                    }
                                }
                                FeatureMembership("fmEngine2") {
                                    ownedRelatedElementOrderedSet {
                                        PartUsage("Car::engine2") {
                                            declaredName("engine2")
                                            ownedRelationshipOrderedSet { Redefinition("engine2:>>engine") { } }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        val (engineDef, vehicle, car) = p.ownedElementOrderedSet.filterIsInstance<PartDefinition>()
        val (engine, spare, engine2) = car.ownedElementOrderedSet.filterIsInstance<PartUsage>()
        // only the general ends are set, as a parser does
        (car.ownedRelationshipOrderedSet.first() as Subclassification).superclassifierReference.mutable.set("Vehicle", vehicle)
        (engine.ownedRelationshipOrderedSet.single() as FeatureTyping).typeReference.mutable.set("Engine", engineDef)
        (spare.ownedRelationshipOrderedSet.single() as Subsetting).subsettedFeatureReference.mutable.set("engine", engine)
        (engine2.ownedRelationshipOrderedSet.single() as Redefinition).redefinedFeatureReference.mutable.set("engine", engine)
        return Model(p, engineDef, vehicle, car, engine, spare, engine2)
    }

    @Test
    fun featureTyping_typedFeature() {
        val m = model()
        val t = m.engine.ownedRelationshipOrderedSet.single() as FeatureTyping
        assertSame(m.engine, t.typedFeature)
        assertSame(m.engine, t.specific)
        assertSame(m.engine, t.typedFeatureReference.resolved)
        assertSame(m.engine, t.specificReference.resolved)
        assertEquals(listOf<Any>(m.engine), t.sourceOrderedSet.toList())
        assertSame(t, m.engine.ownedTypingOrderedSet.single())
        assertSame(m.engineDef, m.engine.ownedTypingOrderedSet.single().type)
    }

    @Test
    fun subclassification_subclassifier() {
        val m = model()
        val s = m.car.ownedRelationshipOrderedSet.first() as Subclassification
        assertSame(m.car, s.subclassifier)
        assertSame(m.car, s.specific)
        assertSame(s, m.car.ownedSpecializationOrderedSet.single())
        assertSame(m.vehicle, m.car.ownedSpecializationOrderedSet.single().general)
    }

    @Test
    fun subsetting_subsettingFeature() {
        val m = model()
        val s = m.spare.ownedRelationshipOrderedSet.single() as Subsetting
        assertSame(m.spare, s.subsettingFeature)
        assertSame(m.spare, s.specific)
        assertSame(m.engine, m.spare.ownedSubsettingSet.single().subsettedFeature)
    }

    @Test
    fun redefinition_redefiningFeature() {
        val m = model()
        val r = m.engine2.ownedRelationshipOrderedSet.single() as Redefinition
        assertSame(m.engine2, r.redefiningFeature)
        assertSame(m.engine2, r.subsettingFeature)
        assertSame(m.engine2, r.specific)
        assertSame(m.engine, m.engine2.ownedRedefinitionSet.single().redefinedFeature)
    }

    @Test
    fun a_set_value_is_kept() {
        val m = model()
        val t = m.engine.ownedRelationshipOrderedSet.single() as FeatureTyping
        t.typedFeatureReference.mutable.set("Car::spare", m.spare)
        assertSame(m.spare, t.typedFeature)
        assertSame(m.spare, t.specific)
        assertTrue(m.engine.ownedTypingOrderedSet.isEmpty())   // its specific is not engine
    }

    @Test
    fun not_owned_is_not_set() {
        val r = SysML_ModelReflectiveDefault(SysML_ModelFactoryRam("test"))
        val t = r.construct("FeatureTyping", "t") as FeatureTyping
        assertNull(t.typedFeatureReference.resolved)
        assertFailsWith<IllegalStateException> { t.typedFeature }
        assertFailsWith<IllegalStateException> { t.specific }
    }

    @Test
    fun by_name() {
        val factory = SysML_ModelFactoryRam("test")
        val r = SysML_ModelReflectiveDefault(factory)
        val engineDef = r.construct("PartDefinition", "pd_engine")!!
        val engine = r.construct("PartUsage", "pu_engine")!!
        val typing = r.construct("FeatureTyping", "ft")!!
        assertTrue(r.addContained(engine, "ownedRelationship", typing))
        assertTrue(r.setReference(typing, "type", "pd_engine", engineDef))
        assertSame(engine, (typing as FeatureTyping).typedFeature)
        assertSame(engineDef, (engine as PartUsage).ownedTypingOrderedSet.single().type)
    }
}
