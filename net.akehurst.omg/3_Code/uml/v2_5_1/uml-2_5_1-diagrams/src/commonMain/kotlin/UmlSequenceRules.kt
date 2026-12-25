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
 * The agl-m2m transform from a UML Interaction to a generic [net.akehurst.omg.diagram.Ladder] (a sequence diagram).
 *
 * Lifelines become rails. The interaction's fragments, in order, become the steps: each message becomes one step
 * (made from the fragment that sends it, or that receives it when it is not sent from a lifeline), each combined
 * fragment a step with operands holding their own steps. Formal gates become the ladder's gates and a combined
 * fragment's gates the gates of its step; a message end on a gate names the gate. A found message has no source
 * and a lost message no target (empty ids).
 * Execution specifications become bars from the step that starts them to the step that finishes them.
 * Steps are identified by the message (or fragment) name, so names must be unique within the interaction.
 *
 * See [UmlDiagramRules] for notes on the expression language.
 */
object UmlSequenceRules {

    val transform = """
        namespace net.akehurst.omg.uml.diagrams
        transform UmlToLadder(uml: UML, dgm: Diagram) {
            import-types UML.CommonStructure
            import-types UML.Interactions
            import-types net.akehurst.omg.diagram

            top relation InteractionToLadder {
                pivot n: String
                domain uml i: Interaction { name == n  lifeline == i_ls  fragment == i_fs }
                domain dgm l: Ladder { name == n  kind == 'SequenceDiagram'  frameKind == 'sd'  frameName == n  rail == l_rails  step == l_steps  bar == l_bars  gate == l_gates }
                where {
                    relate all LifelineToRail { uml := i_ls.map({it -> it}) dgm := l_rails }
                    relate all FragmentToStep {
                        uml := i_fs.map({it -> it}).filter({it -> when {
                            it is CombinedFragment -> true
                            it is MessageOccurrenceSpecification -> (when {
                                it.message.sendEvent == it -> true
                                it.message.sendEvent is MessageOccurrenceSpecification -> false
                                else -> it.message.receiveEvent == it
                            })
                            else -> false
                        }})
                        dgm := l_steps
                    }
                    relate all GateToGate { uml := i.formalGate.map({it -> it}) dgm := l_gates }
                    relate all ExecutionToBar {
                        uml := i_fs.map({it -> it}).filter({it -> it is ExecutionSpecification})
                        dgm := l_bars
                    }
                }
            }

            relation LifelineToRail {
                pivot lid: String
                domain uml ll: Lifeline { diagramId == lid }
                domain dgm r: Rail {
                    id == lid
                    shape == 'Lifeline'
                    label == (when { ll.name is String -> ll.name  else -> '' }) + (when { ll.represents.type is Type -> ' : ' + (when { ll.represents.type.name is String -> ll.represents.type.name  else -> '' })  else -> '' })
                }
            }

            relation FragmentToStep {
                domain uml f: InteractionFragment { }
                domain dgm s: Step {
                    id == (when {
                        f is MessageOccurrenceSpecification -> f.message.diagramId
                        else -> f.diagramId
                    })
                    label == (when {
                        f is MessageOccurrenceSpecification -> (when { f.message.name is String -> f.message.name  else -> '' })
                        f is CombinedFragment -> '' + f.interactionOperator
                        else -> ''
                    })
                    shape == (when {
                        f is CombinedFragment -> 'CombinedFragment'
                        f is MessageOccurrenceSpecification -> (when {
                            f.message.messageSort == MessageSort.synchCall -> 'SynchCall'
                            f.message.messageSort == MessageSort.asynchCall -> 'AsynchCall'
                            f.message.messageSort == MessageSort.asynchSignal -> 'AsynchSignal'
                            f.message.messageSort == MessageSort.reply -> 'Reply'
                            f.message.messageSort == MessageSort.createMessage -> 'CreateMessage'
                            f.message.messageSort == MessageSort.deleteMessage -> 'DeleteMessage'
                            else -> 'SynchCall'
                        })
                        else -> ''
                    })
                    sourceId == (when {
                        f is MessageOccurrenceSpecification -> (when {
                            f.message.sendEvent is MessageOccurrenceSpecification -> f.message.sendEvent.covered.diagramId
                            f.message.sendEvent is Gate -> f.message.sendEvent.diagramId
                            else -> ''
                        })
                        else -> ''
                    })
                    targetId == (when {
                        f is MessageOccurrenceSpecification -> (when {
                            f.message.receiveEvent is MessageOccurrenceSpecification -> f.message.receiveEvent.covered.diagramId
                            f.message.receiveEvent is Gate -> f.message.receiveEvent.diagramId
                            else -> ''
                        })
                        else -> ''
                    })
                    covered == (when {
                        f is CombinedFragment -> f.covered.map({it -> it.diagramId})
                        else -> List()
                    })
                    operand == s_ops
                    gate == s_gates
                }
                where {
                    relate all OperandToOperand {
                        uml := (when { f is CombinedFragment -> f.operand.map({it -> it})  else -> List() })
                        dgm := s_ops
                    }
                    relate all GateToGate {
                        uml := (when { f is CombinedFragment -> f.cfragmentGate.map({it -> it})  else -> List() })
                        dgm := s_gates
                    }
                }
            }

            relation GateToGate {
                pivot gid: String
                domain uml g: Gate { diagramId == gid }
                domain dgm dg: LadderGate {
                    id == gid
                    shape == 'Gate'
                    label == (when { g.name is String -> g.name  else -> '' })
                }
            }

            relation OperandToOperand {
                domain uml o: InteractionOperand { }
                domain dgm op: Operand {
                    guard == (when { o.guard.specification is LiteralString -> o.guard.specification.value  else -> '' })
                    step == op_steps
                }
                where {
                    relate all FragmentToStep {
                        uml := o.fragment.map({it -> it}).filter({it -> when {
                            it is CombinedFragment -> true
                            it is MessageOccurrenceSpecification -> (when {
                                it.message.sendEvent == it -> true
                                it.message.sendEvent is MessageOccurrenceSpecification -> false
                                else -> it.message.receiveEvent == it
                            })
                            else -> false
                        }})
                        dgm := op_steps
                    }
                }
            }

            relation ExecutionToBar {
                pivot en: String
                domain uml e: ExecutionSpecification { diagramId == en }
                domain dgm b: LadderBar {
                    id == en
                    shape == 'ExecutionSpecification'
                    railId == e.covered.map({it -> it.diagramId}).first
                    startId == (when { e.start is MessageOccurrenceSpecification -> e.start.message.diagramId  else -> '' })
                    finishId == (when { e.finish is MessageOccurrenceSpecification -> e.finish.message.diagramId  else -> '' })
                }
            }
        }
    """.trimIndent()
}
