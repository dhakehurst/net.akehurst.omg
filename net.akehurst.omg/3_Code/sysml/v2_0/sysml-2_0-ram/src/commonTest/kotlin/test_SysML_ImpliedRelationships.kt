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
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.ReferenceSubsetting
import net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Connectors.Succession
import net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Packages.Package
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Namespaces.Membership
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.Actions.ActionDefinition
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.Actions.ActionUsage
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.States.StateDefinition
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.States.StateSubactionKind
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.States.StateUsage
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.States.TransitionUsage
import net.akehurst.omg.sysml.v2_0.api.SysML_ModelBuilder
import net.akehurst.omg.sysml.v2_0.ram.SysML_ImpliedRelationships
import net.akehurst.omg.sysml.v2_0.ram.SysML_ModelFactoryRam
import kotlin.test.*

/**
 * SysML_ImpliedRelationships adds the relationships the spec implies but the textual notation does not write.
 *
 *   package P { state def M { state a; state b; transition t first a then b; } }
 * built as the textual notation gives it (each end Feature with isEnd, as a parser sets it for the members of an EndFeatureMembership): the source of t is a Membership of a, the succession of t has an empty
 * source end (EmptySourceEnd) and a target end with a ReferenceSubsetting to b.
 */
class test_SysML_ImpliedRelationships {

    private class Model(val p: Package, val a: StateUsage, val b: StateUsage, val t: TransitionUsage, val succession: Succession)

    private fun model(): Model {
        val factory = SysML_ModelFactoryRam("TestFactoryRam")
        val p = SysML_ModelBuilder.Package(factory, "P") {
            declaredName("P")
            ownedRelationshipOrderedSet {
                OwningMembership("mM") {
                    ownedRelatedElementOrderedSet {
                        StateDefinition("M") {
                            declaredName("M")
                            ownedRelationshipOrderedSet {
                                FeatureMembership("fmA") { ownedRelatedElementOrderedSet { StateUsage("M::a") { declaredName("a") } } }
                                FeatureMembership("fmB") { ownedRelatedElementOrderedSet { StateUsage("M::b") { declaredName("b") } } }
                                FeatureMembership("fmT") {
                                    ownedRelatedElementOrderedSet {
                                        TransitionUsage("M::t") {
                                            declaredName("t")
                                            ownedRelationshipOrderedSet {
                                                Membership("t.source") { }
                                                OwningMembership("t.mSuccession") {
                                                    ownedRelatedElementOrderedSet {
                                                        Succession("t.succession") {
                                                            ownedRelationshipOrderedSet {
                                                                EndFeatureMembership("t.succession.efm1") { ownedRelatedElementOrderedSet { ReferenceUsage("t.succession.end1") { isEnd(true) } } }
                                                                EndFeatureMembership("t.succession.efm2") {
                                                                    ownedRelatedElementOrderedSet {
                                                                        ReferenceUsage("t.succession.end2") {
                                                                            isEnd(true)
                                                                            ownedRelationshipOrderedSet { ReferenceSubsetting("t.succession.end2::>b") { } }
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
            }
        }
        val m = p.ownedElementOrderedSet.filterIsInstance<StateDefinition>().single()
        val (a, b) = m.ownedElementOrderedSet.filterIsInstance<StateUsage>().filter { it !is TransitionUsage }
        val t = m.ownedElementOrderedSet.filterIsInstance<TransitionUsage>().single()
        val succession = t.ownedElementOrderedSet.filterIsInstance<Succession>().single()
        // the names, as resolved by a parser
        (t.ownedRelationshipOrderedSet.first() as Membership).memberElementReference.mutable.set("a", a)
        (succession.connectorEndOrderedSet.last().ownedReferenceSubsetting as ReferenceSubsetting).referencedFeatureReference.mutable.set("b", b)
        return Model(p, a, b, t, succession)
    }

    @Test
    fun transition_without_implied_source_has_no_target() {
        val m = model()
        assertSame(m.a, m.t.source)
        assertNull(m.succession.connectorEndOrderedSet.first().ownedReferenceSubsetting)
        assertEquals(listOf<Any>(m.b), m.succession.relatedFeatureList)
        assertFails { m.t.target }
    }

    @Test
    fun transition_succession_source() {
        val m = model()
        SysML_ImpliedRelationships.addTo(listOf(m.p))
        val end1 = m.succession.connectorEndOrderedSet.first()
        val rs = end1.ownedReferenceSubsetting
        assertNotNull(rs)
        assertSame(m.a, rs.referencedFeature)
        assertSame(end1, rs.referencingFeature)
        assertEquals(listOf<Any>(m.a, m.b), m.succession.relatedFeatureList)
        assertSame(m.a, m.succession.sourceFeature)
        assertSame(m.a, m.t.source)
        assertSame(m.b, m.t.target)
    }

    @Test
    fun adding_again_adds_nothing() {
        val m = model()
        SysML_ImpliedRelationships.addTo(listOf(m.p))
        SysML_ImpliedRelationships.addTo(listOf(m.p))
        assertEquals(1, m.succession.connectorEndOrderedSet.first().ownedRelationshipOrderedSet.size)
    }

    /**
     *   package Q { state def M { entry; then a; state a; } }
     * as the textual notation gives it: `then a;` is a succession owned (FeatureMembership) by M, its first end empty,
     * its second end with a ReferenceSubsetting to a.
     */
    private class EntryModel(val q: Package, val entry: ActionUsage, val a: StateUsage, val succession: Succession)

    private fun entryModel(): EntryModel {
        val factory = SysML_ModelFactoryRam("TestFactoryRam")
        val q = SysML_ModelBuilder.Package(factory, "Q") {
            declaredName("Q")
            ownedRelationshipOrderedSet {
                OwningMembership("mM") {
                    ownedRelatedElementOrderedSet {
                        StateDefinition("M") {
                            declaredName("M")
                            ownedRelationshipOrderedSet {
                                StateSubactionMembership("ssmEntry") {
                                    kind(StateSubactionKind.entry)
                                    ownedRelatedElementOrderedSet { ActionUsage("M::entry") { } }
                                }
                                FeatureMembership("fmThen") {
                                    ownedRelatedElementOrderedSet {
                                        Succession("M::then") {
                                            ownedRelationshipOrderedSet {
                                                EndFeatureMembership("then.efm1") { ownedRelatedElementOrderedSet { ReferenceUsage("then.end1") { isEnd(true) } } }
                                                EndFeatureMembership("then.efm2") {
                                                    ownedRelatedElementOrderedSet {
                                                        ReferenceUsage("then.end2") {
                                                            isEnd(true)
                                                            ownedRelationshipOrderedSet { ReferenceSubsetting("then.end2::>a") { } }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                FeatureMembership("fmA") { ownedRelatedElementOrderedSet { StateUsage("M::a") { declaredName("a") } } }
                            }
                        }
                    }
                }
            }
        }
        val m = q.ownedElementOrderedSet.filterIsInstance<StateDefinition>().single()
        val entry = m.ownedElementOrderedSet.filterIsInstance<ActionUsage>().first { it !is StateUsage }
        val a = m.ownedElementOrderedSet.filterIsInstance<StateUsage>().single()
        val succession = m.ownedElementOrderedSet.filterIsInstance<Succession>().single()
        (succession.connectorEndOrderedSet.last().ownedReferenceSubsetting as ReferenceSubsetting).referencedFeatureReference.mutable.set("a", a)
        return EntryModel(q, entry, a, succession)
    }

    @Test
    fun entry_succession_without_implied_source() {
        val m = entryModel()
        assertEquals(listOf<Any>(m.a), m.succession.relatedFeatureList)
    }

    @Test
    fun entry_succession_source_is_entry_action() {
        val m = entryModel()
        SysML_ImpliedRelationships.addTo(listOf(m.q))
        val rs = m.succession.connectorEndOrderedSet.first().ownedReferenceSubsetting
        assertNotNull(rs)
        assertSame(m.entry, rs.referencedFeature)
        assertEquals(listOf<Any>(m.entry, m.a), m.succession.relatedFeatureList)
        assertSame(m.entry, m.succession.sourceFeature)
        assertEquals(listOf<Any>(m.a), m.succession.targetFeatureOrderedSet.toList())
        SysML_ImpliedRelationships.addTo(listOf(m.q))
        assertEquals(1, m.succession.connectorEndOrderedSet.first().ownedRelationshipOrderedSet.size)
    }

    /**
     *   action def A { action a1; attribute x; then a2; action a2; }
     * the source of `then a2;` is a1: the attribute usage x is not an occurrence usage, so it is skipped.
     */
    @Test
    fun succession_source_skips_non_occurrence_usages() {
        val factory = SysML_ModelFactoryRam("TestFactoryRam")
        val pkg = SysML_ModelBuilder.Package(factory, "R") {
            declaredName("R")
            ownedRelationshipOrderedSet {
                OwningMembership("mA") {
                    ownedRelatedElementOrderedSet {
                        ActionDefinition("A") {
                            declaredName("A")
                            ownedRelationshipOrderedSet {
                                FeatureMembership("fmA1") { ownedRelatedElementOrderedSet { ActionUsage("A::a1") { declaredName("a1") } } }
                                FeatureMembership("fmX") { ownedRelatedElementOrderedSet { AttributeUsage("A::x") { declaredName("x") } } }
                                FeatureMembership("fmThen") {
                                    ownedRelatedElementOrderedSet {
                                        SuccessionAsUsage("A::then") {
                                            ownedRelationshipOrderedSet {
                                                EndFeatureMembership("then.efm1") { ownedRelatedElementOrderedSet { ReferenceUsage("then.end1") { isEnd(true) } } }
                                                EndFeatureMembership("then.efm2") {
                                                    ownedRelatedElementOrderedSet {
                                                        ReferenceUsage("then.end2") {
                                                            isEnd(true)
                                                            ownedRelationshipOrderedSet { ReferenceSubsetting("then.end2::>a2") { } }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                FeatureMembership("fmA2") { ownedRelatedElementOrderedSet { ActionUsage("A::a2") { declaredName("a2") } } }
                            }
                        }
                    }
                }
            }
        }
        val ad = pkg.ownedElementOrderedSet.filterIsInstance<ActionDefinition>().single()
        val actions = ad.ownedElementOrderedSet.filterIsInstance<ActionUsage>()
        val a1 = actions.first { it.name == "a1" }
        val a2 = actions.first { it.name == "a2" }
        val succession = ad.ownedElementOrderedSet.filterIsInstance<Succession>().single()
        (succession.connectorEndOrderedSet.last().ownedReferenceSubsetting as ReferenceSubsetting).referencedFeatureReference.mutable.set("a2", a2)
        SysML_ImpliedRelationships.addTo(listOf(pkg))
        assertSame(a1, succession.sourceFeature)
        assertEquals(listOf<Any>(a2), succession.targetFeatureOrderedSet.toList())
    }
}
