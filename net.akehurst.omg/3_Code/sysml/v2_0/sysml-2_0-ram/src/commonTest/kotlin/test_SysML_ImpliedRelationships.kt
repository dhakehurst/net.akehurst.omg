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
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.States.StateDefinition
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
}
