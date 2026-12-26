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
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.Feature
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.FeatureChaining
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.FeatureTyping
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.ReferenceSubsetting
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.Redefinition
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.Subsetting
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Types.FeatureDirectionKind
import net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Packages.Package
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Namespaces.Membership
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.States.StateSubactionKind
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.States.TransitionFeatureKind
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Elements.Element
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Elements.Relationship
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Elements.Relationship_ContentBuilder
import net.akehurst.omg.sysml.v2_0.api.SysML_ModelBuilder
import net.akehurst.omg.sysml.v2_0.api.SysML_ModelFactory
import net.akehurst.omg.sysml.v2_0.ram.SysML_ImpliedRelationships
import net.akehurst.omg.sysml.v2_0.ram.SysML_ModelFactoryRam
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.Views.NamespaceExpose
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.Views.ViewUsage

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
 * ('Sub:>Super' for a subclassification, 'feature:Type' for a typing, 'feature:>subsetted', 'feature:>>redefined',
 * 'end::=referenced' for a reference subsetting, 'chain#n=feature' for a feature chaining,
 * 'ref-member:owner=>member' for a non-owning membership),
 * and [resolveReferences] sets them from the ids. Each element's id is its qualified name.
 */
object SysmlExamples {

    /**
     * an example model: [root] is its top package, [subject] the element its view shows, and [view], if any, the SysML
     * view whose name, expose, filter and annotations go on the diagram's frame
     */
    class Example(val title: String, val factory: SysML_ModelFactory, val root: Package, val subject: Element = root, val view: ViewUsage? = null)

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
        return Example("General View", factory, p, view = exampleView(factory, p, "vehicleStructure"))
    }

    /**
     * A view of the package [exposed], in a package of its own (so that it is not drawn in its views), e.g. for Vehicles
     * the view shown on the frames of its General, Browser and Grid views. As in the textual notation:
     * ```
     * package VehicleViews {
     *     metadata def Hidden;
     *     metadata def Approved;
     *     view vehicleStructure {
     *         doc /* The vehicle definitions, their features
     *              * and how they specialise each other. */
     *         expose Vehicles::*::**;
     *         filter not @Hidden;
     *         @Approved;
     *     }
     * }
     * ```
     * The view has no view definition, so each diagram keeps its own (e.g. GeneralView) in its heading; [doc] is its
     * documentation.
     */
    private fun exampleView(factory: SysML_ModelFactory, exposed: Package, v: String, doc: String = "The vehicle definitions, their features\nand how they specialise each other."): ViewUsage {
        val pn = exposed.name + "Views"
        val p = SysML_ModelBuilder.Package(factory, pn) {
            declaredName(pn)
            ownedRelationshipOrderedSet {
                OwningMembership("m.Hidden") { ownedRelatedElementOrderedSet { MetadataDefinition("Hidden") { declaredName("Hidden") } } }
                OwningMembership("m.Approved") { ownedRelatedElementOrderedSet { MetadataDefinition("Approved") { declaredName("Approved") } } }
                OwningMembership("m.$v") {
                    ownedRelatedElementOrderedSet {
                        ViewUsage(v) {
                            declaredName(v)
                            ownedRelationshipOrderedSet {
                                OwningMembership("m.$v.doc") {
                                    ownedRelatedElementOrderedSet {
                                        Documentation("$v::doc") { body(doc) }
                                    }
                                }
                                NamespaceExpose("$v::expose") { isRecursive(true) }
                                ElementFilterMembership("$v::filter") {
                                    ownedRelatedElementOrderedSet {
                                        OperatorExpression("$v::filter::not") {
                                            operator("not")
                                            ownedRelationshipOrderedSet {
                                                ParameterMembership("$v::filter::not::pm") {
                                                    ownedRelatedElementOrderedSet {
                                                        Feature("$v::filter::not::x") {
                                                            ownedRelationshipOrderedSet {
                                                                FeatureValue("$v::filter::not::x::value") {
                                                                    ownedRelatedElementOrderedSet {
                                                                        OperatorExpression("$v::filter::@") {
                                                                            operator("@")
                                                                            ownedRelationshipOrderedSet {
                                                                                ParameterMembership("$v::filter::@::pm") {
                                                                                    ownedRelatedElementOrderedSet {
                                                                                        Feature("$v::filter::@::type") {
                                                                                            ownedRelationshipOrderedSet { FeatureTyping("$v::filter::@::type:Hidden") { } }
                                                                                        }
                                                                                    }
                                                                                }
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                OwningMembership("m.$v.approved") {
                                    ownedRelatedElementOrderedSet {
                                        MetadataUsage("$v::approved") {
                                            ownedRelationshipOrderedSet { FeatureTyping("$v::approved:Approved") { } }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        resolveReferences(p)
        val elements = allElements(p)
        elements.filterIsInstance<NamespaceExpose>().forEach { it.importedNamespaceReference.mutable.set(exposed.name!!, exposed) }
        return elements.first { it._identity.toString() == v } as ViewUsage
    }

    /**
     * An example for the Interconnection View. As in the textual notation:
     * ```
     * package Interconnection {
     *     port def FuelPort;
     *     port def ControlPort;
     *     part def Vehicle {
     *         port fuelInlet : FuelPort;
     *         part tank { port fuelIn : FuelPort; port fuelOut : FuelPort; }
     *         part engine { port fuelIn : FuelPort; port ctrl : ControlPort; }
     *         part ecu { port ctrlOut : ControlPort; }
     *         bind fuelInlet = tank.fuelIn;
     *         connection fuelLine connect tank.fuelOut to engine.fuelIn;
     *         interface ctrlBus connect ecu.ctrlOut to engine.ctrl;
     *         flow fuelFlow from tank.fuelOut to engine.fuelIn;
     *     }
     * }
     * ```
     * The parts and ports named in [unnamed] ('ecu', 'ecu::ctrlOut', ...) have no name; their ids stay the same.
     */
    fun interconnection(unnamed: Set<String> = emptySet()): Example {
        val factory = SysML_ModelFactoryRam("interconnection")
        val v = "Vehicle"
        val p = SysML_ModelBuilder.Package(factory, "Interconnection") {
            declaredName("Interconnection")
            ownedRelationshipOrderedSet {
                OwningMembership("m.FuelPort") { ownedRelatedElementOrderedSet { PortDefinition("FuelPort") { declaredName("FuelPort") } } }
                OwningMembership("m.ControlPort") { ownedRelatedElementOrderedSet { PortDefinition("ControlPort") { declaredName("ControlPort") } } }
                OwningMembership("m.Vehicle") {
                    ownedRelatedElementOrderedSet {
                        PartDefinition(v) {
                            declaredName(v)
                            ownedRelationshipOrderedSet {
                                port(v, "fuelInlet", "FuelPort")
                                part(v, "tank") {
                                    port("$v::tank", "fuelIn", "FuelPort")
                                    port("$v::tank", "fuelOut", "FuelPort")
                                }
                                part(v, "engine") {
                                    port("$v::engine", "fuelIn", "FuelPort")
                                    port("$v::engine", "ctrl", "ControlPort")
                                }
                                part(v, "ecu", named = "ecu" !in unnamed) {
                                    port("$v::ecu", "ctrlOut", "ControlPort", named = "ecu::ctrlOut" !in unnamed)
                                }
                                FeatureMembership("fm.$v.bind1") {
                                    ownedRelatedElementOrderedSet {
                                        BindingConnectorAsUsage("$v::bind1") {
                                            ownedRelationshipOrderedSet {
                                                end("$v::bind1", 1, listOf("$v::fuelInlet"))
                                                end("$v::bind1", 2, listOf("$v::tank", "$v::tank::fuelIn"))
                                            }
                                        }
                                    }
                                }
                                FeatureMembership("fm.$v.fuelLine") {
                                    ownedRelatedElementOrderedSet {
                                        ConnectionUsage("$v::fuelLine") {
                                            declaredName("fuelLine")
                                            ownedRelationshipOrderedSet {
                                                end("$v::fuelLine", 1, listOf("$v::tank", "$v::tank::fuelOut"))
                                                end("$v::fuelLine", 2, listOf("$v::engine", "$v::engine::fuelIn"))
                                            }
                                        }
                                    }
                                }
                                FeatureMembership("fm.$v.ctrlBus") {
                                    ownedRelatedElementOrderedSet {
                                        InterfaceUsage("$v::ctrlBus") {
                                            declaredName("ctrlBus")
                                            ownedRelationshipOrderedSet {
                                                end("$v::ctrlBus", 1, listOf("$v::ecu", "$v::ecu::ctrlOut"))
                                                end("$v::ctrlBus", 2, listOf("$v::engine", "$v::engine::ctrl"))
                                            }
                                        }
                                    }
                                }
                                FeatureMembership("fm.$v.fuelFlow") {
                                    ownedRelatedElementOrderedSet {
                                        FlowUsage("$v::fuelFlow") {
                                            declaredName("fuelFlow")
                                            ownedRelationshipOrderedSet {
                                                end("$v::fuelFlow", 1, listOf("$v::tank", "$v::tank::fuelOut"))
                                                end("$v::fuelFlow", 2, listOf("$v::engine", "$v::engine::fuelIn"))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        resolveReferences(p)
        val vehicle = allElements(p).first { it._identity.toString() == v }
        return Example("Interconnection View", factory, p, vehicle)
    }

    /**
     * An example for the Action Flow View. As in the textual notation:
     * ```
     * package ActionFlow {
     *     item def Fuel; item def Power; item def Torque;
     *     action def ProvidePower {
     *         in fuel : Fuel;
     *         out torque : Torque;
     *         action generate { in fuel : Fuel; out power : Power; }
     *         fork split;
     *         action amplify { in power : Power; out torque : Torque; }
     *         action monitor { action check; first start then check; then done; }
     *         action distribute { in torque : Torque; }
     *         first start then generate;
     *         first generate then split;
     *         first split then amplify;
     *         first split then monitor;
     *         first amplify then distribute;
     *         first distribute then done;
     *         first monitor then done;
     *         flow fuelIn from fuel to generate.fuel;
     *         flow powerFlow from generate.power to amplify.power;
     *         flow torqueFlow from amplify.torque to distribute.torque;
     *     }
     * }
     * ```
     * `start` and `done` are features every action inherits from the library action definition Actions::Action. The
     * library is not loaded, so the example has a stand-in for it: a package Actions with `action def Action { action
     * start; action done; }`, which ProvidePower specializes.
     */
    fun actionFlow(): Example {
        val factory = SysML_ModelFactoryRam("actionFlow")
        val a = "ProvidePower"
        val p = SysML_ModelBuilder.Package(factory, "ActionFlow") {
            declaredName("ActionFlow")
            ownedRelationshipOrderedSet {
                // stand-in for the library's Actions::Action and its start and done
                OwningMembership("m.Actions") {
                    ownedRelatedElementOrderedSet {
                        Package("Actions") {
                            declaredName("Actions")
                            ownedRelationshipOrderedSet {
                                OwningMembership("m.Actions::Action") {
                                    ownedRelatedElementOrderedSet {
                                        ActionDefinition("Actions::Action") {
                                            declaredName("Action")
                                            ownedRelationshipOrderedSet {
                                                action("Actions::Action", "start") { }
                                                action("Actions::Action", "done") { }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                listOf("Fuel", "Power", "Torque").forEach { t ->
                    OwningMembership("m.$t") { ownedRelatedElementOrderedSet { ItemDefinition(t) { declaredName(t) } } }
                }
                OwningMembership("m.$a") {
                    ownedRelatedElementOrderedSet {
                        ActionDefinition(a) {
                            declaredName(a)
                            ownedRelationshipOrderedSet {
                                Subclassification("$a:>Actions::Action") { }
                                param(a, "fuel", FeatureDirectionKind.in_, "Fuel")
                                param(a, "torque", FeatureDirectionKind.out, "Torque")
                                action(a, "generate") {
                                    param("$a::generate", "fuel", FeatureDirectionKind.in_, "Fuel")
                                    param("$a::generate", "power", FeatureDirectionKind.out, "Power")
                                }
                                FeatureMembership("fm.$a.split") { ownedRelatedElementOrderedSet { ForkNode("$a::split") { declaredName("split") } } }
                                action(a, "amplify") {
                                    param("$a::amplify", "power", FeatureDirectionKind.in_, "Power")
                                    param("$a::amplify", "torque", FeatureDirectionKind.out, "Torque")
                                }
                                action(a, "monitor") {
                                    action("$a::monitor", "check") { }
                                    then("$a::monitor", "Actions::Action::start", "$a::monitor::check")
                                    then("$a::monitor", "$a::monitor::check", "Actions::Action::done")
                                }
                                action(a, "distribute") {
                                    param("$a::distribute", "torque", FeatureDirectionKind.in_, "Torque")
                                }
                                then(a, "Actions::Action::start", "$a::generate")
                                then(a, "$a::distribute", "Actions::Action::done")
                                then(a, "$a::monitor", "Actions::Action::done")
                                listOf("generate" to "split", "split" to "amplify", "split" to "monitor", "amplify" to "distribute").forEach { (x, y) ->
                                    val id = "$a::$x-then-$y"
                                    FeatureMembership("fm.$id") {
                                        ownedRelatedElementOrderedSet {
                                            SuccessionAsUsage(id) {
                                                ownedRelationshipOrderedSet {
                                                    end(id, 1, listOf("$a::$x"))
                                                    end(id, 2, listOf("$a::$y"))
                                                }
                                            }
                                        }
                                    }
                                }
                                listOf(
                                    Triple("fuelIn", listOf("$a::fuel"), listOf("$a::generate", "$a::generate::fuel")),
                                    Triple("powerFlow", listOf("$a::generate", "$a::generate::power"), listOf("$a::amplify", "$a::amplify::power")),
                                    Triple("torqueFlow", listOf("$a::amplify", "$a::amplify::torque"), listOf("$a::distribute", "$a::distribute::torque")),
                                ).forEach { (name, from, to) ->
                                    FeatureMembership("fm.$a.$name") {
                                        ownedRelatedElementOrderedSet {
                                            FlowUsage("$a::$name") {
                                                declaredName(name)
                                                ownedRelationshipOrderedSet {
                                                    end("$a::$name", 1, from)
                                                    end("$a::$name", 2, to)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        resolveReferences(p)
        val subject = allElements(p).first { it._identity.toString() == a }
        return Example("Action Flow View", factory, p, subject)
    }

    /**
     * An example for the State Transition View. As in the textual notation:
     * ```
     * package States {
     *     state def LampStates {
     *         entry; then off;
     *         state off;
     *         state on {
     *             entry; then dim;
     *             state dim;
     *             state bright;
     *             transition dim_to_bright first dim accept brighter then bright;
     *         }
     *         transition off_to_on first off accept switchOn then on;
     *         transition on_to_off first on accept switchOff do beep then off;
     *     }
     * }
     * ```
     */
    fun states(): Example {
        val factory = SysML_ModelFactoryRam("states")
        val s = "LampStates"
        val p = SysML_ModelBuilder.Package(factory, "States") {
            declaredName("States")
            ownedRelationshipOrderedSet {
                OwningMembership("m.$s") {
                    ownedRelatedElementOrderedSet {
                        StateDefinition(s) {
                            declaredName(s)
                            ownedRelationshipOrderedSet {
                                entryThen(s, "$s::off")
                                state(s, "off") { }
                                state(s, "on") {
                                    entryThen("$s::on", "$s::on::dim")
                                    state("$s::on", "dim") { }
                                    state("$s::on", "bright") { }
                                    transition("$s::on", "dim_to_bright", "$s::on::dim", "$s::on::bright", trigger = "brighter")
                                }
                                transition(s, "off_to_on", "$s::off", "$s::on", trigger = "switchOn")
                                transition(s, "on_to_off", "$s::on", "$s::off", trigger = "switchOff", effect = "beep")
                            }
                        }
                    }
                }
            }
        }
        resolveReferences(p)
        val subject = allElements(p).first { it._identity.toString() == s }
        return Example("State Transition View", factory, p, subject)
    }

    /**
     * An example for the State Transition View with an entry succession and a trigger with a payload. As in the textual
     * notation:
     * ```
     * package S {
     *     attribute def Go;
     *     state def M {
     *         entry; then a;
     *         state a;
     *         state b;
     *         transition a_to_b first a accept Go then b;
     *     }
     * }
     * ```
     * built as the textual notation gives it: `then a` is a SuccessionAsUsage (TargetSuccession; a KerML Succession if
     * [entrySuccessionAsUsage] is false) with an empty source end; the succession of the transition has an empty source
     * end; the trigger is an AcceptActionUsage whose payload parameter (a ReferenceUsage typed by Go, owned through a
     * ParameterMembership) has direction [payloadDirection] (ParameterMembership requires 'in',
     * validateParameterMembershipParameterDirection). The empty source ends are filled by [SysML_ImpliedRelationships].
     */
    fun entryAndAccept(entrySuccessionAsUsage: Boolean = true, payloadDirection: FeatureDirectionKind? = FeatureDirectionKind.in_): Example {
        val factory = SysML_ModelFactoryRam("entryAndAccept")
        val m = "M"
        val p = SysML_ModelBuilder.Package(factory, "S") {
            declaredName("S")
            ownedRelationshipOrderedSet {
                OwningMembership("m.Go") { ownedRelatedElementOrderedSet { AttributeDefinition("Go") { declaredName("Go") } } }
                OwningMembership("m.$m") {
                    ownedRelatedElementOrderedSet {
                        StateDefinition(m) {
                            declaredName(m)
                            ownedRelationshipOrderedSet {
                                StateSubactionMembership("ssm.$m.entry") {
                                    kind(StateSubactionKind.entry)
                                    ownedRelatedElementOrderedSet { ActionUsage("$m::entry") { } }
                                }
                                val then = "$m::entry-then"
                                FeatureMembership("fm.$then") {
                                    ownedRelatedElementOrderedSet {
                                        val ends: Relationship_ContentBuilder.() -> Unit = { emptyEnd(then, 1); end(then, 2, listOf("$m::a")) }
                                        if (entrySuccessionAsUsage) SuccessionAsUsage(then) { ownedRelationshipOrderedSet { ends() } }
                                        else Succession(then) { ownedRelationshipOrderedSet { ends() } }
                                    }
                                }
                                state(m, "a") { }
                                state(m, "b") { }
                                val t = "$m::a_to_b"
                                FeatureMembership("fm.$t") {
                                    ownedRelatedElementOrderedSet {
                                        TransitionUsage(t) {
                                            declaredName("a_to_b")
                                            ownedRelationshipOrderedSet {
                                                Membership("ref-member:$t=>$m::a") { }
                                                TransitionFeatureMembership("tfm.$t.trigger") {
                                                    kind(TransitionFeatureKind.trigger)
                                                    ownedRelatedElementOrderedSet {
                                                        AcceptActionUsage("$t::trigger") {
                                                            ownedRelationshipOrderedSet {
                                                                ParameterMembership("pm.$t::trigger.payload") {
                                                                    ownedRelatedElementOrderedSet {
                                                                        ReferenceUsage("$t::trigger::payload") {
                                                                            if (null != payloadDirection) direction(payloadDirection)
                                                                            ownedRelationshipOrderedSet { FeatureTyping("$t::trigger::payload:Go") { } }
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                                OwningMembership("om.$t.succession") {
                                                    ownedRelatedElementOrderedSet {
                                                        Succession("$t::succession") {
                                                            ownedRelationshipOrderedSet {
                                                                emptyEnd("$t::succession", 1)
                                                                end("$t::succession", 2, listOf("$m::b"))
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        resolveReferences(p)
        SysML_ImpliedRelationships.addTo(listOf(p))
        val subject = allElements(p).first { it._identity.toString() == m }
        return Example("State Transition View (entry, accept)", factory, p, subject)
    }

    /** an empty connector end '[connector]::end[n]' (e.g. the source end of `then a;`) */
    private fun Relationship_ContentBuilder.emptyEnd(connector: String, n: Int) {
        val end = "$connector::end$n"
        EndFeatureMembership("efm.$end") { ownedRelatedElementOrderedSet { ReferenceUsage(end) { isEnd(true) } } }
    }

    /**
     * An example for the Sequence View. As in the textual notation:
     * ```
     * package Sequence {
     *     part def Driver; part def Vehicle; part def Engine;
     *     part def Driving {
     *         part driver : Driver { event occurrence pushPedal; event occurrence seeSpeed; }
     *         part vehicle : Vehicle {
     *             event occurrence receivePedal; then event occurrence startEngine; then event occurrence showSpeed;
     *         }
     *         part engine : Engine { event occurrence start; }
     *         message accelerate from driver.pushPedal to vehicle.receivePedal;
     *         message speed from vehicle.showSpeed to driver.seeSpeed;
     *         message ignite from vehicle.startEngine to engine.start;
     *     }
     * }
     * ```
     * The messages are owned out of time order: the vehicle's successions put 'ignite' before 'speed'.
     * With [vehicleSuccessions] false the vehicle has no `then`s; [messageSuccessions] adds `first a then b;` between
     * messages (by name), owned by Driving. With [vehicleEventsInSupertype] the vehicle's events and `then`s are owned by
     * `part def Machine` instead, which Vehicle specialises (`part def Vehicle :> Machine`), and the messages refer to
     * them through `vehicle`. The messages named in [unnamedMessages] have no name (`message from ... to ...;`); their ids
     * are still 'Driving::<name>'; so do the parts (lifelines) named in [unnamedParts].
     */
    fun sequence(vehicleSuccessions: Boolean = true, messageSuccessions: List<Pair<String, String>> = emptyList(), vehicleEventsInSupertype: Boolean = false, unnamedMessages: Set<String> = emptySet(), unnamedParts: Set<String> = emptySet()): Example {
        val factory = SysML_ModelFactoryRam("sequence")
        val d = "Driving"
        val p = SysML_ModelBuilder.Package(factory, "Sequence") {
            declaredName("Sequence")
            ownedRelationshipOrderedSet {
                // the owner of the vehicle's events: the part usage vehicle, or part def Machine
                val ve = if (vehicleEventsInSupertype) "Machine" else "$d::vehicle"
                listOf("Driver", "Vehicle", "Engine").forEach { t ->
                    OwningMembership("m.$t") {
                        ownedRelatedElementOrderedSet {
                            PartDefinition(t) {
                                declaredName(t)
                                if (vehicleEventsInSupertype && t == "Vehicle") ownedRelationshipOrderedSet { Subclassification("Vehicle:>Machine") { } }
                            }
                        }
                    }
                }
                if (vehicleEventsInSupertype) {
                    OwningMembership("m.Machine") {
                        ownedRelatedElementOrderedSet {
                            PartDefinition("Machine") {
                                declaredName("Machine")
                                ownedRelationshipOrderedSet { vehicleEvents(ve, vehicleSuccessions) }
                            }
                        }
                    }
                }
                OwningMembership("m.$d") {
                    ownedRelatedElementOrderedSet {
                        PartDefinition(d) {
                            declaredName(d)
                            ownedRelationshipOrderedSet {
                                part(d, "driver", "Driver", named = "driver" !in unnamedParts) { event("$d::driver", "pushPedal"); event("$d::driver", "seeSpeed") }
                                part(d, "vehicle", "Vehicle") { if (!vehicleEventsInSupertype) vehicleEvents(ve, vehicleSuccessions) }
                                part(d, "engine", "Engine") { event("$d::engine", "start") }
                                // owned out of time order: the successions put 'speed' after 'ignite'
                                listOf(
                                    Triple("accelerate", "driver" to "pushPedal", "vehicle" to "receivePedal"),
                                    Triple("speed", "vehicle" to "showSpeed", "driver" to "seeSpeed"),
                                    Triple("ignite", "vehicle" to "startEngine", "engine" to "start"),
                                ).forEach { (name, from, to) ->
                                    val m = "$d::$name"
                                    FeatureMembership("fm.$m") {
                                        ownedRelatedElementOrderedSet {
                                            FlowUsage(m) {
                                                if (name !in unnamedMessages) declaredName(name)
                                                ownedRelationshipOrderedSet {
                                                    fun owner(l: String) = if (l == "vehicle") ve else "$d::$l"
                                                    end(m, 1, listOf("$d::${from.first}", "${owner(from.first)}::${from.second}"))
                                                    end(m, 2, listOf("$d::${to.first}", "${owner(to.first)}::${to.second}"))
                                                }
                                            }
                                        }
                                    }
                                }
                                messageSuccessions.forEach { (a, b) -> then(d, "$d::$a", "$d::$b") }
                            }
                        }
                    }
                }
            }
        }
        resolveReferences(p)
        val subject = allElements(p).first { it._identity.toString() == d }
        return Example("Sequence View", factory, p, subject, view = exampleView(factory, p, "driving", "The driver starts and drives the vehicle."))
    }

    /** `event occurrence receivePedal; then event occurrence startEngine; then event occurrence showSpeed;` in [v] */
    private fun Relationship_ContentBuilder.vehicleEvents(v: String, successions: Boolean) {
        event(v, "receivePedal"); event(v, "startEngine"); event(v, "showSpeed")
        if (successions) {
            then(v, "$v::receivePedal", "$v::startEngine")
            then(v, "$v::startEngine", "$v::showSpeed")
        }
    }

    /** an event occurrence usage '[owner]::[name]' */
    private fun Relationship_ContentBuilder.event(owner: String, name: String) {
        FeatureMembership("fm.$owner.$name") {
            ownedRelatedElementOrderedSet { EventOccurrenceUsage("$owner::$name") { declaredName(name) } }
        }
    }

    /** `first [from] then [to];` in [owner]: a succession '[owner]::[from]-then-[to]' between two features (element ids) */
    private fun Relationship_ContentBuilder.then(owner: String, from: String, to: String) {
        val id = "$owner::${from.substringAfterLast("::")}-then-${to.substringAfterLast("::")}"
        FeatureMembership("fm.$id") {
            ownedRelatedElementOrderedSet {
                SuccessionAsUsage(id) {
                    ownedRelationshipOrderedSet {
                        end(id, 1, listOf(from))
                        end(id, 2, listOf(to))
                    }
                }
            }
        }
    }

    /** a state usage '[owner]::[name]' and its owned relationships */
    private fun Relationship_ContentBuilder.state(owner: String, name: String, owned: Relationship_ContentBuilder.() -> Unit) {
        FeatureMembership("fm.$owner.$name") {
            ownedRelatedElementOrderedSet {
                StateUsage("$owner::$name") {
                    declaredName(name)
                    ownedRelationshipOrderedSet { owned() }
                }
            }
        }
    }

    /** `entry; then [first];` in state [owner]: an entry action '[owner]::entry' and a succession from it to [first] */
    private fun Relationship_ContentBuilder.entryThen(owner: String, first: String) {
        StateSubactionMembership("ssm.$owner.entry") {
            kind(StateSubactionKind.entry)
            ownedRelatedElementOrderedSet { ActionUsage("$owner::entry") { } }
        }
        val id = "$owner::entry-then"
        FeatureMembership("fm.$id") {
            ownedRelatedElementOrderedSet {
                SuccessionAsUsage(id) {
                    ownedRelationshipOrderedSet {
                        end(id, 1, listOf("$owner::entry"))
                        end(id, 2, listOf(first))
                    }
                }
            }
        }
    }

    /**
     * `transition [name] first [source] accept [trigger] do [effect] then [target];` in [owner]: the source is a
     * membership, the trigger an accept action, the effect an action and the target the end of an owned succession
     */
    private fun Relationship_ContentBuilder.transition(owner: String, name: String, source: String, target: String, trigger: String? = null, effect: String? = null) {
        val t = "$owner::$name"
        FeatureMembership("fm.$t") {
            ownedRelatedElementOrderedSet {
                TransitionUsage(t) {
                    declaredName(name)
                    ownedRelationshipOrderedSet {
                        Membership("ref-member:$t=>$source") { }
                        if (null != trigger) TransitionFeatureMembership("tfm.$t.trigger") {
                            kind(TransitionFeatureKind.trigger)
                            ownedRelatedElementOrderedSet { AcceptActionUsage("$t::trigger") { declaredName(trigger) } }
                        }
                        if (null != effect) TransitionFeatureMembership("tfm.$t.effect") {
                            kind(TransitionFeatureKind.effect)
                            ownedRelatedElementOrderedSet { ActionUsage("$t::effect") { declaredName(effect) } }
                        }
                        OwningMembership("om.$t.succession") {
                            ownedRelatedElementOrderedSet {
                                SuccessionAsUsage("$t::succession") {
                                    ownedRelationshipOrderedSet {
                                        end("$t::succession", 1, listOf(source))
                                        end("$t::succession", 2, listOf(target))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    /** an action usage '[owner]::[name]' and its owned relationships */
    private fun Relationship_ContentBuilder.action(owner: String, name: String, owned: Relationship_ContentBuilder.() -> Unit) {
        FeatureMembership("fm.$owner.$name") {
            ownedRelatedElementOrderedSet {
                ActionUsage("$owner::$name") {
                    declaredName(name)
                    ownedRelationshipOrderedSet { owned() }
                }
            }
        }
    }

    /** a parameter '[owner]::[name]' with [direction], typed by [type] */
    private fun Relationship_ContentBuilder.param(owner: String, name: String, direction: FeatureDirectionKind, type: String) {
        ParameterMembership("pm.$owner.$name") {
            ownedRelatedElementOrderedSet {
                ReferenceUsage("$owner::$name") {
                    declaredName(name)
                    direction(direction)
                    ownedRelationshipOrderedSet { FeatureTyping("$owner::$name:$type") { } }
                }
            }
        }
    }

    /** a composite part usage '[owner]::[name]', its typing and its owned relationships */
    private fun Relationship_ContentBuilder.part(owner: String, name: String, type: String? = null, named: Boolean = true, owned: Relationship_ContentBuilder.() -> Unit = {}) {
        FeatureMembership("fm.$owner.$name") {
            ownedRelatedElementOrderedSet {
                PartUsage("$owner::$name") {
                    if (named) declaredName(name)
                    isComposite(true)
                    ownedRelationshipOrderedSet {
                        if (null != type) FeatureTyping("$owner::$name:$type") { }
                        owned()
                    }
                }
            }
        }
    }

    /** a port usage '[owner]::[name]' typed by [type] */
    private fun Relationship_ContentBuilder.port(owner: String, name: String, type: String, named: Boolean = true) {
        FeatureMembership("fm.$owner.$name") {
            ownedRelatedElementOrderedSet {
                PortUsage("$owner::$name") {
                    if (named) declaredName(name)
                    ownedRelationshipOrderedSet { FeatureTyping("$owner::$name:$type") { } }
                }
            }
        }
    }

    /**
     * end [n] of connector [connector], referencing the feature [chain] (one element id) or the feature chain
     * through the [chain] element ids (as `a.b` in the textual notation)
     */
    private fun Relationship_ContentBuilder.end(connector: String, n: Int, chain: List<String>) {
        val end = "$connector::end$n"
        val chainId = "$end::chain"
        EndFeatureMembership("efm.$end") {
            ownedRelatedElementOrderedSet {
                ReferenceUsage(end) {
                    isEnd(true)
                    ownedRelationshipOrderedSet {
                        when (chain.size) {
                            1 -> ReferenceSubsetting("$end::=${chain[0]}") { }
                            else -> ReferenceSubsetting("$end::=$chainId") {
                                ownedRelatedElementOrderedSet {
                                    Feature(chainId) {
                                        ownedRelationshipOrderedSet { chain.forEachIndexed { i, f -> FeatureChaining("$chainId#$i=$f") { } } }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val examples: List<() -> Example> = listOf(::vehicles, { interconnection() }, ::actionFlow, ::states, { sequence() })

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

    /**
     * sets the references of the specializations from their ids, see [SysmlExamples].
     * Only the general ends are set: the specific end of an owned specialization (subclassifier, typedFeature,
     * subsettingFeature, redefiningFeature) is its owning type when not set.
     */
    fun resolveReferences(root: Element) {
        val all = allElements(root)
        val byId = all.associateBy { it._identity.toString() }
        fun el(id: String) = byId[id] ?: error("No element with id '$id'")
        all.forEach { r ->
            val id = r._identity.toString()
            if (r is Membership && id.startsWith("ref-member:")) {
                val m = id.substringAfter("=>")
                r.memberElementReference.mutable.set(m, el(m))
            }
            when (r) {
                is Subclassification -> {
                    val (_, sup) = id.split(":>")
                    r.superclassifierReference.mutable.set(sup, el(sup) as net.akehurst.omg.sysml.v2_0.api.KerML.Core.Classifiers.Classifier)
                }

                is ReferenceSubsetting -> {
                    val (_, g) = id.split("::=")
                    r.referencedFeatureReference.mutable.set(g, el(g) as Feature)
                }

                is FeatureChaining -> {
                    val f = id.substringAfter('=')
                    r.chainingFeatureReference.mutable.set(f, el(f) as Feature)
                }

                is Redefinition -> {
                    val (_, g) = id.split(":>>")
                    r.redefinedFeatureReference.mutable.set(g, el(g) as net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.Feature)
                }

                is Subsetting -> {
                    val (_, g) = id.split(":>")
                    r.subsettedFeatureReference.mutable.set(g, el(g) as net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.Feature)
                }

                is FeatureTyping -> {
                    val t = id.substring(id.lastIndexOf(':') + 1)
                    r.typeReference.mutable.set(t, el(t) as net.akehurst.omg.sysml.v2_0.api.KerML.Core.Types.Type)
                }
            }
        }
    }
}
