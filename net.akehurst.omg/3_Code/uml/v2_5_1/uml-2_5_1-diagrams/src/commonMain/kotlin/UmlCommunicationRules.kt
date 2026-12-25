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


package net.akehurst.omg.uml.v2_5_1.diagrams

/**
 * The agl-m2m transform from a UML Interaction to a generic [net.akehurst.omg.diagram.Diagram] drawn as a
 * communication diagram (UML 2.5.1, 17.9).
 *
 * Lifelines become nodes. The messages from one lifeline to another become one edge, from the sender to the receiver,
 * labelled with the numbered messages ('1: name', numbered in the order they are sent, see `communicationText`).
 * UML draws one line per pair of lifelines with a small arrow beside each message; here each direction is its own
 * line with an arrowhead. Messages whose ends are not on lifelines (gates, lost and found messages) are not shown.
 *
 * See [UmlDiagramRules] for notes on the expression language.
 */
object UmlCommunicationRules {

    val transform = """
        namespace net.akehurst.omg.uml.diagrams
        transform UmlToCommunication(uml: UML, dgm: Diagram) {
            import-types UML.CommonStructure
            import-types UML.Interactions
            import-types net.akehurst.omg.diagram

            top relation InteractionToDiagram {
                pivot n: String
                domain uml i: Interaction { name == n  lifeline == i_ls  message == i_ms }
                domain dgm d: Diagram { name == n  kind == 'CommunicationDiagram'  frameKind == 'sd'  frameName == n  node == d_nodes  edge == d_edges }
                where {
                    relate all LifelineToNode { uml := i_ls.map({it -> it}) dgm := d_nodes }
                    relate all MessagesToEdge {
                        uml := i_ms.map({it -> it}).filter({it -> (it.communicationText == '') == false})
                        dgm := d_edges
                    }
                }
            }

            relation LifelineToNode {
                pivot lid: String
                domain uml ll: Lifeline { diagramId == lid }
                domain dgm n: Node {
                    id == lid
                    shape == 'Lifeline'
                    label == (when { ll.name is String -> ll.name  else -> '' }) + (when { ll.represents.type is Type -> ' : ' + (when { ll.represents.type.name is String -> ll.represents.type.name  else -> '' })  else -> '' })
                }
            }

            relation MessagesToEdge {
                domain uml m: Message { }
                domain dgm e: Edge {
                    id == m.diagramId
                    shape == 'MessageLink'
                    label == m.communicationText
                    sourceId == (when { m.sendEvent is MessageOccurrenceSpecification -> m.sendEvent.covered.diagramId  else -> '' })
                    targetId == (when { m.receiveEvent is MessageOccurrenceSpecification -> m.receiveEvent.covered.diagramId  else -> '' })
                }
            }
        }
    """.trimIndent()
}
