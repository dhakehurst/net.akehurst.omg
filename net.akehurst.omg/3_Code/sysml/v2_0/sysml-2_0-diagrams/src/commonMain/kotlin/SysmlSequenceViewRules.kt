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

package net.akehurst.omg.sysml.v2_0.diagrams

/**
 * The agl-m2m transform from a SysML v2 definition or usage (the subject, e.g. a part definition that holds an
 * interaction) to a generic [net.akehurst.omg.diagram.Ladder], drawn as a Sequence View (SysML 2.0 Part 1, 8.2.3.15,
 * view definition SequenceView in 9.2.20):
 * - the parts (and other items) the subject owns are rails (lifelines), in order;
 * - the flows (messages) the subject owns are steps, from the lifeline of the source end to the lifeline of the
 *   target end (see [SysmlMessageEnds]): the ends of `message m from ground.sent to computer.received` (parameters) and
 *   of `flow f from ground.sent to computer.received` (flow ends) are on `ground` and `computer`;
 * - steps are in the order given by the successions between the event occurrences at the message ends
 *   (`messagesInSequence`, see [SysmlMessageOrder]); messages the successions do not order keep their owned order.
 * The shape names are those known by [net.akehurst.omg.sysml.v2_0.diagrams.compose.SysmlLadderShapeRegistry].
 */
object SysmlSequenceViewRules {

    val transform = """
        namespace net.akehurst.omg.sysml.diagrams
        transform SysmlToSequenceView(sysml: SysML, dgm: Diagram) {
            import-types KerML.Root.Elements
            import-types KerML.Core.Types
            import-types KerML.Core.Features
            import-types KerML.Kernel.Connectors
            import-types SysML.Systems.Items
            import-types SysML.Systems.Connections
            import-types SysML.Systems.Flows
            import-types net.akehurst.omg.diagram

            top relation SubjectToLadder {
                pivot n: String
                domain sysml s: Type { name == n }
                domain dgm l: Ladder { name == n  kind == 'SequenceView'  frameKind == '«view»'  frameName == n + ' : SequenceView'  rail == l_rails  step == l_steps }
                where {
                    relate all LifelineToRail {
                        sysml := s.ownedFeature.filter({it -> (it is ItemUsage) and ((it is Connector) == false)})
                        dgm := l_rails
                    }
                    relate all MessageToStep {
                        sysml := s.messagesInSequence
                        dgm := l_steps
                    }
                }
            }

            relation LifelineToRail {
                pivot lid: String
                domain sysml p: Feature { diagramId == lid }
                domain dgm r: Rail {
                    id == lid
                    shape == 'Lifeline'
                    label == (when { p.name is String -> p.name  else -> '' }) + p.typeText
                    keyword == List(p.keywordText)
                }
            }

            relation MessageToStep {
                domain sysml m: Connector { }
                domain dgm s: Step {
                    id == m.diagramId
                    shape == 'Message'
                    label == (when { m.name is String -> m.name  else -> '' })
                    sourceId == m.sourceLifelineId
                    targetId == m.targetLifelineId
                }
            }
        }
    """.trimIndent()
}
