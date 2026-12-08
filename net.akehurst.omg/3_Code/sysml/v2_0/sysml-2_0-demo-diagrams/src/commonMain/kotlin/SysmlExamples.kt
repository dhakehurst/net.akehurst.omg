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
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Classifiers.Subclassification
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.FeatureTyping
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.Redefinition
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.Subsetting
import net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Packages.Package
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Elements.Element
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Elements.Relationship
import net.akehurst.omg.sysml.v2_0.api.SysML_ModelBuilder
import net.akehurst.omg.sysml.v2_0.api.SysML_ModelFactory
import net.akehurst.omg.sysml.v2_0.ram.SysML_ModelFactoryRam

/**
 * Example SysML v2 models, built in code. As in the textual notation:
 * ```
 * package Vehicles {
 *     attribute def Real;
 *     port def FuelPort;
 *     part def Engine;
 *     part def ElectricEngine :> Engine;
 *     part def Wheel;
 *     part def Person;
 *     abstract part def Vehicle {
 *         attribute mass : Real;
 *         port fuelIn : FuelPort;
 *         part engine : Engine;
 *         part wheels : Wheel;
 *         ref part driver : Person;
 *     }
 *     part def ElectricCar :> Vehicle {
 *         part motor : ElectricEngine :>> engine;
 *         part frontWheel : Wheel :> wheels;
 *     }
 *     part myCar : ElectricCar;
 * }
 * ```
 * The builder does not set references, so each specialization's id says what it refers to
 * ('Sub:>Super' for a subclassification, 'feature:Type' for a typing, 'feature:>subsetted', 'feature:>>redefined'),
 * and [resolveReferences] sets them from the ids. Each element's id is its qualified name.
 */
object SysmlExamples {

    class Example(val title: String, val factory: SysML_ModelFactory, val root: Package)

    fun vehicles(): Example {
        val factory = SysML_ModelFactoryRam("vehicles")
        val p = SysML_ModelBuilder.Package(factory, "Vehicles") {
            declaredName("Vehicles")
            ownedRelationshipOrderedSet {
                OwningMembership("m.Real") { ownedRelatedElementOrderedSet { AttributeDefinition("Real") { declaredName("Real") } } }
                OwningMembership("m.FuelPort") { ownedRelatedElementOrderedSet { PortDefinition("FuelPort") { declaredName("FuelPort") } } }
                OwningMembership("m.Engine") { ownedRelatedElementOrderedSet { PartDefinition("Engine") { declaredName("Engine") } } }
                OwningMembership("m.ElectricEngine") {
                    ownedRelatedElementOrderedSet {
                        PartDefinition("ElectricEngine") {
                            declaredName("ElectricEngine")
                            ownedRelationshipOrderedSet { Subclassification("ElectricEngine:>Engine") { } }
                        }
                    }
                }
                OwningMembership("m.Wheel") { ownedRelatedElementOrderedSet { PartDefinition("Wheel") { declaredName("Wheel") } } }
                OwningMembership("m.Person") { ownedRelatedElementOrderedSet { PartDefinition("Person") { declaredName("Person") } } }
                OwningMembership("m.Vehicle") {
                    ownedRelatedElementOrderedSet {
                        PartDefinition("Vehicle") {
                            declaredName("Vehicle")
                            isAbstract(true)
                            ownedRelationshipOrderedSet {
                                FeatureMembership("fm.Vehicle.mass") {
                                    ownedRelatedElementOrderedSet {
                                        AttributeUsage("Vehicle::mass") {
                                            declaredName("mass")
                                            ownedRelationshipOrderedSet { FeatureTyping("Vehicle::mass:Real") { } }
                                        }
                                    }
                                }
                                FeatureMembership("fm.Vehicle.fuelIn") {
                                    ownedRelatedElementOrderedSet {
                                        PortUsage("Vehicle::fuelIn") {
                                            declaredName("fuelIn")
                                            ownedRelationshipOrderedSet { FeatureTyping("Vehicle::fuelIn:FuelPort") { } }
                                        }
                                    }
                                }
                                FeatureMembership("fm.Vehicle.engine") {
                                    ownedRelatedElementOrderedSet {
                                        PartUsage("Vehicle::engine") {
                                            declaredName("engine")
                                            isComposite(true)
                                            ownedRelationshipOrderedSet { FeatureTyping("Vehicle::engine:Engine") { } }
                                        }
                                    }
                                }
                                FeatureMembership("fm.Vehicle.wheels") {
                                    ownedRelatedElementOrderedSet {
                                        PartUsage("Vehicle::wheels") {
                                            declaredName("wheels")
                                            isComposite(true)
                                            ownedRelationshipOrderedSet { FeatureTyping("Vehicle::wheels:Wheel") { } }
                                        }
                                    }
                                }
                                FeatureMembership("fm.Vehicle.driver") {
                                    ownedRelatedElementOrderedSet {
                                        PartUsage("Vehicle::driver") {
                                            declaredName("driver")
                                            isComposite(false)
                                            ownedRelationshipOrderedSet { FeatureTyping("Vehicle::driver:Person") { } }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                OwningMembership("m.ElectricCar") {
                    ownedRelatedElementOrderedSet {
                        PartDefinition("ElectricCar") {
                            declaredName("ElectricCar")
                            ownedRelationshipOrderedSet {
                                Subclassification("ElectricCar:>Vehicle") { }
                                FeatureMembership("fm.ElectricCar.motor") {
                                    ownedRelatedElementOrderedSet {
                                        PartUsage("ElectricCar::motor") {
                                            declaredName("motor")
                                            isComposite(true)
                                            ownedRelationshipOrderedSet {
                                                FeatureTyping("ElectricCar::motor:ElectricEngine") { }
                                                Redefinition("ElectricCar::motor:>>Vehicle::engine") { }
                                            }
                                        }
                                    }
                                }
                                FeatureMembership("fm.ElectricCar.frontWheel") {
                                    ownedRelatedElementOrderedSet {
                                        PartUsage("ElectricCar::frontWheel") {
                                            declaredName("frontWheel")
                                            isComposite(true)
                                            ownedRelationshipOrderedSet {
                                                FeatureTyping("ElectricCar::frontWheel:Wheel") { }
                                                Subsetting("ElectricCar::frontWheel:>Vehicle::wheels") { }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                OwningMembership("m.myCar") {
                    ownedRelatedElementOrderedSet {
                        PartUsage("myCar") {
                            declaredName("myCar")
                            ownedRelationshipOrderedSet { FeatureTyping("myCar:ElectricCar") { } }
                        }
                    }
                }
            }
        }
        resolveReferences(p)
        return Example("General View", factory, p)
    }

    val examples: List<() -> Example> = listOf(::vehicles)

    /** all elements owned (through relationships) by [root], and [root] */
    fun allElements(root: Element): List<Element> {
        val result = mutableListOf<Element>()
        fun walk(e: Element) {
            result.add(e)
            e.ownedRelationshipOrderedSet.forEach { walk(it) }
            if (e is Relationship) e.ownedRelatedElementOrderedSet.forEach { walk(it) }
        }
        walk(root)
        return result
    }

    /** sets the references of the specializations from their ids, see [SysmlExamples] */
    fun resolveReferences(root: Element) {
        val all = allElements(root)
        val byId = all.associateBy { it._identity.toString() }
        fun el(id: String) = byId[id] ?: error("No element with id '$id'")
        all.forEach { r ->
            val id = r._identity.toString()
            when (r) {
                is Subclassification -> {
                    val (sub, sup) = id.split(":>")
                    r.subclassifierReference.mutable.set(sub, el(sub) as net.akehurst.omg.sysml.v2_0.api.KerML.Core.Classifiers.Classifier)
                    r.superclassifierReference.mutable.set(sup, el(sup) as net.akehurst.omg.sysml.v2_0.api.KerML.Core.Classifiers.Classifier)
                }

                is Redefinition -> {
                    val (f, g) = id.split(":>>")
                    r.redefiningFeatureReference.mutable.set(f, el(f) as net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.Feature)
                    r.redefinedFeatureReference.mutable.set(g, el(g) as net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.Feature)
                }

                is Subsetting -> {
                    val (f, g) = id.split(":>")
                    r.subsettingFeatureReference.mutable.set(f, el(f) as net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.Feature)
                    r.subsettedFeatureReference.mutable.set(g, el(g) as net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.Feature)
                }

                is FeatureTyping -> {
                    val i = id.lastIndexOf(':')
                    val f = id.substring(0, i)
                    val t = id.substring(i + 1)
                    r.typedFeatureReference.mutable.set(f, el(f) as net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.Feature)
                    r.typeReference.mutable.set(t, el(t) as net.akehurst.omg.sysml.v2_0.api.KerML.Core.Types.Type)
                }
            }
        }
    }
}
