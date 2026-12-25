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

import net.akehurst.omg.diagram.Diagram

/**
 * The agl-m2m transform from UML model elements to the generic diagram model.
 *
 * A diagram is made from a Package: its packaged elements become nodes, and the relationships found anywhere
 * below it become edges; its frame is 'pkg'. A diagram may also be made from a Classifier (e.g. a structured class,
 * a state machine or an activity): the frame then stands for that classifier (UML 2.5.1 Annex A, e.g. 'class Car',
 * 'stm Door', 'act ProcessOrder'; [net.akehurst.omg.diagram.Diagram.frameNodeId]), its ports, entry and exit points
 * or activity parameter nodes are on the frame's border and its contents inside. An activity's frame may be drawn as a
 * round-cornered activity frame instead, see [isActivityFrame]. The shape of each node and edge is chosen from the type of the UML element;
 * the shape names are those known by [net.akehurst.omg.uml.v2_5_1.diagrams.compose.UmlShapeRegistry].
 *
 * Notes on the agl-m2m expression language as it is now:
 * - a lambda always binds its argument to `it`, whatever name it declares, so all lambdas here use `it`;
 * - transitiveClosure needs a List, so UML Sets are turned into Lists with `.map({it -> it})`;
 * - there is no list concatenation, so each list in the diagram is filled by one `relate all` call
 *   (where two lists are needed, transitiveClosure is used to reach the second list from the first);
 * - `and`/`or` evaluate both sides, so a property of a subtype is guarded with `when { x is T -> ... }`;
 * - an unset Boolean is nothing, so Boolean properties are compared with `== true`.
 */
object UmlDiagramRules {

    val transform = """
        namespace net.akehurst.omg.uml.diagrams
        transform UmlToDiagram(uml: UML, dgm: Diagram) {
            import-types UML.CommonStructure
            import-types UML.Packages
            import-types UML.Classification
            import-types UML.SimpleClassifiers
            import-types UML.StructuredClassifiers
            import-types UML.UseCases
            import-types UML.StateMachines
            import-types UML.Interactions
            import-types net.akehurst.omg.diagram

            top relation PackageToDiagram {
                pivot n: String
                domain uml p: Package { name == n  packagedElement == p_els }
                domain dgm d: Diagram { name == n  kind == 'UML'  frameKind == 'pkg'  frameName == n  node == d_nodes  edge == d_edges }
                where {
                    // the packaged elements, and the metaclasses extended by stereotypes (found from the extensions)
                    relate all ElementToNode {
                        uml := p_els.map({it -> it})
                            .transitiveClosure({it -> when {
                                it is Extension -> it.memberEnd.filter({it -> (it is ExtensionEnd) == false}).map({it -> it.type})
                                // the condition note of an extend, beside a use case not drawn inside a subject
                                it is UseCase -> (when { (when { it.subject.isNotEmpty == true -> p_els.contains(it.subject.map({it -> it}).first)  else -> false }) -> List()  else -> it.extend.map({it -> it.condition}).filter({it -> it is Constraint}) })
                                else -> List()
                            }})
                            .filter({it -> (it is Relationship) == false})
                            // a UseCase whose (first) subject is in the diagram is drawn inside that subject
                            .filter({it -> (when { it is UseCase -> (when { it.subject.isNotEmpty == true -> p_els.contains(it.subject.map({it -> it}).first)  else -> false })  else -> false }) == false})
                            .filter({it -> (when { it is EnumerationLiteral -> false  it is InstanceSpecification -> it.classifier.map({it -> it}).first is Association  else -> false }) == false})
                        dgm := d_nodes
                    }
                    relate all RelationshipToEdge {
                        uml := p.ownedElement.map({it -> it})
                            .transitiveClosure({it -> it.ownedElement.map({it -> it})})
                            .filter({it -> (when { it is Constraint -> it.owner is Extend  else -> false }) or (it is Relationship) or (it is ActivityEdge) or (it is Connector) or (when { it is Transition -> (it.kindText == 'internal') == false  else -> false }) or (when { it is EnumerationLiteral -> false  it is InstanceSpecification -> it.classifier.map({it -> it}).first is Association  else -> false })})
                        dgm := d_edges
                    }
                }
            }

            // a diagram of one classifier or behavior: the frame stands for it ('class Car', 'stm Door', 'act ProcessOrder'),
            // so its border elements (ports, entry and exit points, activity parameter nodes) are drawn on the frame
            top relation ClassifierToDiagram {
                pivot n: String
                domain uml c: Classifier { name == n }
                domain dgm d: Diagram {
                    name == n
                    kind == 'UML'
                    frameKind == (when {
                        c is StateMachine -> 'stm'
                        c is Activity -> 'act'
                        c is Interaction -> 'sd'
                        c is Component -> 'cmp'
                        c is UseCase -> 'uc'
                        else -> 'class'
                    })
                    frameName == n
                    frameNodeId == c.diagramId
                    node == d_nodes
                    edge == d_edges
                }
                where {
                    relate all ElementToNode {
                        uml := List(c)
                        dgm := d_nodes
                    }
                    relate all RelationshipToEdge {
                        uml := c.ownedElement.map({it -> it})
                            .transitiveClosure({it -> it.ownedElement.map({it -> it})})
                            .filter({it -> (when { it is Constraint -> it.owner is Extend  else -> false }) or (it is Relationship) or (it is ActivityEdge) or (it is Connector) or (when { it is Transition -> (it.kindText == 'internal') == false  else -> false }) or (when { it is EnumerationLiteral -> false  it is InstanceSpecification -> it.classifier.map({it -> it}).first is Association  else -> false })})
                        dgm := d_edges
                    }
                }
            }

            relation ElementToNode {
                pivot en: String
                domain uml e: NamedElement { diagramId == en }
                domain dgm n: Node {
                    id == en
                    label == (when {
                        e is Port -> (when { e.name is String -> e.name  else -> '' })
                        e is Property -> (when { e.name is String -> e.name  else -> '' }) + (when { e.type is Type -> ' : ' + (when { e.type.name is String -> e.type.name  else -> '' })  else -> '' })
                        e is InstanceSpecification -> (when { e.name is String -> e.name  else -> '' }) + ' : ' + e.classifier.map({it -> (when { it.name is String -> it.name  else -> '' })}).first
                        e is Pin -> (when { e.name is String -> e.name  else -> '' })
                        e is ControlNode -> ''
                        e is Constraint -> e.noteText
                        e is CallBehaviorAction -> (when { e.behavior is Interaction -> (when { e.behavior.name is String -> e.behavior.name  else -> '' })  else -> (when { e.name is String -> e.name  else -> '' }) })
                        e is FinalState -> ''
                        e is Pseudostate -> (when { e.pseudostateShape == 'EntryPoint' -> (when { e.name is String -> e.name  else -> '' })  e.pseudostateShape == 'ExitPoint' -> (when { e.name is String -> e.name  else -> '' })  else -> '' })
                        else -> (when { e.name is String -> e.name  else -> '' })
                    })
                    shape == (when {
                        e is Actor -> 'Actor'
                        e is UseCase -> 'UseCase'
                        e is Constraint -> 'Comment'
                        e is StateMachine -> 'StateMachine'
                        e is Region -> 'Region'
                        e is FinalState -> 'FinalState'
                        e is State -> 'State'
                        e is Pseudostate -> e.pseudostateShape
                        // a classifier that is the subject of UseCases
                        (when { e is Classifier -> e.useCase.isNotEmpty == true  else -> false }) -> 'Subject'
                        (e is Class) and (when { e.owner is NamedElement -> e.owner.name == 'UML'  else -> false }) -> 'Metaclass'
                        e is Stereotype -> 'Stereotype'
                        e is Profile -> 'Profile'
                        e is Model -> 'Model'
                        e is Package -> 'Package'
                        e is Enumeration -> 'Enumeration'
                        e is PrimitiveType -> 'PrimitiveType'
                        e is DataType -> 'DataType'
                        e is Interface -> 'Interface'
                        e is Activity -> 'Activity'
                        e is Device -> 'Device'
                        e is ExecutionEnvironment -> 'ExecutionEnvironment'
                        e is UML.Deployments.Node -> 'Node'
                        e is DeploymentSpecification -> 'DeploymentSpecification'
                        e is Artifact -> 'Artifact'
                        e is Component -> 'Component'
                        e is Collaboration -> 'Collaboration'
                        e is InstanceSpecification -> 'InstanceSpecification'
                        e is Port -> 'Port'
                        e is Property -> 'Part'
                        e is InitialNode -> 'InitialNode'
                        e is ActivityFinalNode -> 'ActivityFinalNode'
                        e is FlowFinalNode -> 'FlowFinalNode'
                        e is DecisionNode -> 'DecisionNode'
                        e is MergeNode -> 'MergeNode'
                        e is ForkNode -> 'ForkNode'
                        e is JoinNode -> 'JoinNode'
                        // an interaction overview: an action that calls an Interaction is an interaction use
                        e is CallBehaviorAction -> (when { e.behavior is Interaction -> 'InteractionUse'  else -> 'CallBehaviorAction' })
                        e is SendSignalAction -> 'SendSignalAction'
                        e is AcceptEventAction -> 'AcceptEventAction'
                        e is Action -> 'Action'
                        e is Pin -> 'Pin'
                        e is ActivityParameterNode -> 'ActivityParameterNode'
                        e is DataStoreNode -> 'DataStoreNode'
                        e is CentralBufferNode -> 'CentralBufferNode'
                        e is ObjectNode -> 'ObjectNode'
                        e is ActivityPartition -> 'ActivityPartition'
                        else -> 'Class'
                    })
                    option == (when {
                        e is Classifier -> (when { e.isAbstract == true -> List('abstract')  else -> List() })
                        e is Port -> (when { e.isBehavior == true -> List('behavior')  else -> List() })
                        e is Property -> (when { e.isComposite == true -> List()  else -> List('reference') })
                        else -> List()
                    })
                    compartment == [
                        Compartment { name == 'attributes'  item == (when {
                            e is Stereotype -> e.ownedAttribute.filter({it -> (it.association is Extension) == false}).map({it -> ((it.visibilitySymbol + (when { it.name is String -> it.name  else -> '' })) + (when { it.type is Type -> ' : ' + (when { it.type.name is String -> it.type.name  else -> '' })  else -> '' })) + it.multiplicityText})
                            e is Class -> e.ownedAttribute.filter({it -> (it is Port) == false}).filter({it -> (it.isComposite == true) == false}).map({it -> ((it.visibilitySymbol + (when { it.name is String -> it.name  else -> '' })) + (when { it.type is Type -> ' : ' + (when { it.type.name is String -> it.type.name  else -> '' })  else -> '' })) + it.multiplicityText})
                            e is DataType -> e.ownedAttribute.map({it -> ((it.visibilitySymbol + (when { it.name is String -> it.name  else -> '' })) + (when { it.type is Type -> ' : ' + (when { it.type.name is String -> it.type.name  else -> '' })  else -> '' })) + it.multiplicityText})
                            e is Interface -> e.ownedAttribute.map({it -> ((it.visibilitySymbol + (when { it.name is String -> it.name  else -> '' })) + (when { it.type is Type -> ' : ' + (when { it.type.name is String -> it.type.name  else -> '' })  else -> '' })) + it.multiplicityText})
                            e is Artifact -> e.ownedAttribute.map({it -> ((it.visibilitySymbol + (when { it.name is String -> it.name  else -> '' })) + (when { it.type is Type -> ' : ' + (when { it.type.name is String -> it.type.name  else -> '' })  else -> '' })) + it.multiplicityText})
                            else -> List()
                        }) },
                        Compartment { name == 'operations'  item == (when {
                            e is Class -> e.ownedOperation.map({it -> (it.visibilitySymbol + (when { it.name is String -> it.name  else -> '' })) + it.signatureText})
                            e is DataType -> e.ownedOperation.map({it -> (it.visibilitySymbol + (when { it.name is String -> it.name  else -> '' })) + it.signatureText})
                            e is Interface -> e.ownedOperation.map({it -> (it.visibilitySymbol + (when { it.name is String -> it.name  else -> '' })) + it.signatureText})
                            else -> List()
                        }) },
                        Compartment { name == 'extension points'  item == (when {
                            e is UseCase -> e.extensionPoint.map({it -> (when { it.name is String -> it.name  else -> '' })})
                            else -> List()
                        }) },
                        Compartment { name == 'internal'  item == (when {
                            e is State -> e.internalText
                            else -> List()
                        }) },
                        Compartment { name == 'literals'  item == (when {
                            e is Enumeration -> e.ownedLiteral.map({it -> (when { it.name is String -> it.name  else -> '' })})
                            else -> List()
                        }) },
                        Compartment { name == 'slots'  item == (when {
                            e is InstanceSpecification -> e.slot.map({it -> (when { it.definingFeature.name is String -> it.definingFeature.name  else -> '' }) + ' = ' + it.value.map({it -> when {
                                it is LiteralString -> '"' + it.value + '"'
                                it is LiteralInteger -> it.value
                                it is LiteralBoolean -> it.value
                                it is LiteralReal -> it.value
                                it is InstanceValue -> (when { it.instance.name is String -> it.instance.name  else -> '' })
                                else -> '?'
                            }}).first})
                            else -> List()
                        }) }
                    ]
                    child == n_children
                    port == n_ports
                }
                where {
                    relate all ElementToNode {
                        uml := (when {
                            e is UseCase -> List()
                            // the vertices of a single region, or the regions when there are more than one
                            e is StateMachine -> (when { e.region.size == 1 -> e.region.map({it -> it}).first.subvertex.map({it -> it})  else -> e.region.map({it -> it}) })
                            e is State -> (when { e.region.size == 1 -> e.region.map({it -> it}).first.subvertex.map({it -> it})  else -> e.region.map({it -> it}) })
                            e is Region -> e.subvertex.map({it -> it})
                            // the UseCases whose first subject is this classifier
                            (when { e is Classifier -> e.useCase.isNotEmpty == true  else -> false }) -> (when { e is Classifier -> e.useCase.map({it -> it}).filter({it -> it.subject.map({it -> it}).first == e})  else -> List() })
                                // with the condition notes of their extends
                                .transitiveClosure({it -> when { it is UseCase -> it.extend.map({it -> it.condition}).filter({it -> it is Constraint})  else -> List() }})
                            e is Package -> e.packagedElement.map({it -> it}).filter({it -> (it is Relationship) == false})
                            e is Activity -> (when {
                                e.partition.isNotEmpty == true -> e.partition.map({it -> it})
                                else -> e.node.map({it -> it}).filter({it -> (it is ActivityParameterNode) == false})
                            })
                            e is ActivityPartition -> e.node.map({it -> it})
                            e is UML.Deployments.Node -> e.nestedNode.map({it -> it})
                            e is Component -> e.packagedElement.map({it -> it}).filter({it -> (it is Relationship) == false})
                            // internal structure is shown only for classes that have connectors
                            e is StructuredClassifier -> (when {
                                e.ownedConnector.isNotEmpty == true -> e.ownedAttribute.filter({it -> (it is Port) == false}).filter({it -> it.isComposite == true})
                                else -> List()
                            })
                            else -> List()
                        })
                        dgm := n_children
                    }
                    relate all ElementToNode {
                        uml := (when {
                            // entry and exit points on the border
                            e is StateMachine -> e.connectionPoint.map({it -> it})
                            e is State -> e.connectionPoint.map({it -> it})
                            // activity parameter nodes straddle the activity's border (an Activity is also an EncapsulatedClassifier)
                            e is Activity -> e.node.map({it -> it}).filter({it -> it is ActivityParameterNode})
                            e is EncapsulatedClassifier -> e.ownedAttribute.filter({it -> it is Port})
                            // input pins then output pins: an input pin leads (via its action) to the output pins
                            e is Action -> List(e).transitiveClosure({it -> when {
                                it is Action -> (when { it.input.isNotEmpty == true -> it.input.map({it -> it})  else -> it.output.map({it -> it}) })
                                it is InputPin -> (when { it.owner is Action -> it.owner.output.map({it -> it})  else -> List() })
                                else -> List()
                            }}).filter({it -> it is Pin})
                            else -> List()
                        })
                        dgm := n_ports
                    }
                }
            }

            relation RelationshipToEdge {
                domain uml r: Element { }
                domain dgm e: Edge {
                    // the line from a note to the element it annotates has its own id: the note has the constraint's id
                    id == (when { r is Constraint -> r.diagramId + '.anchor'  else -> r.diagramId })
                    label == (when {
                        r is Constraint -> ''
                        r is Transition -> r.transitionText
                        r is NamedElement -> (when { r.name is String -> r.name  else -> '' })
                        else -> ''
                    })
                    shape == (when {
                        r is Generalization -> 'Generalization'
                        r is Constraint -> 'Annotation'
                        r is Include -> 'Include'
                        r is Transition -> 'Transition'
                        r is Extend -> 'Extend'
                        r is Extension -> 'Extension'
                        r is CommunicationPath -> 'CommunicationPath'
                        r is Association -> 'Association'
                        r is InstanceSpecification -> 'Link'
                        r is InterfaceRealization -> 'InterfaceRealization'
                        r is ComponentRealization -> 'ComponentRealization'
                        r is Deployment -> 'Deployment'
                        r is Manifestation -> 'Manifestation'
                        r is Realization -> 'Realization'
                        r is Abstraction -> 'Abstraction'
                        r is Usage -> 'Usage'
                        r is Dependency -> 'Dependency'
                        r is PackageImport -> 'PackageImport'
                        r is ElementImport -> 'ElementImport'
                        r is PackageMerge -> 'PackageMerge'
                        r is ProfileApplication -> 'ProfileApplication'
                        r is ControlFlow -> 'ControlFlow'
                        r is ObjectFlow -> 'ObjectFlow'
                        r is Connector -> 'Connector'
                        else -> 'Dependency'
                    })
                    sourceId == (when {
                        r is Generalization -> r.specific.diagramId
                        r is Constraint -> r.diagramId
                        r is Include -> r.includingCase.diagramId
                        r is Extend -> r.extension.diagramId
                        r is Extension -> r.ownedEnd.type.diagramId
                        r is Association -> r.memberEnd.map({it -> it.type.diagramId}).first
                        r is Deployment -> r.supplier.map({it -> it.diagramId}).first
                        r is Dependency -> r.client.map({it -> it.diagramId}).first
                        r is PackageImport -> r.importingNamespace.diagramId
                        r is ElementImport -> r.importingNamespace.diagramId
                        r is PackageMerge -> r.receivingPackage.diagramId
                        r is ProfileApplication -> r.applyingPackage.diagramId
                        r is ActivityEdge -> r.source.diagramId
                        r is Transition -> r.source.diagramId
                        r is Connector -> r.end.map({it -> it.role.diagramId}).first
                        r is InstanceSpecification -> r.slot.map({it -> it.value.map({it -> when { it is InstanceValue -> it.instance.diagramId  else -> '' }}).first}).first
                        else -> ''
                    })
                    targetId == (when {
                        r is Generalization -> r.general.diagramId
                        r is Constraint -> r.owner.diagramId
                        r is Include -> r.addition.diagramId
                        r is Extend -> r.extendedCase.diagramId
                        r is Extension -> r.memberEnd.filter({it -> (it is ExtensionEnd) == false}).map({it -> it.type.diagramId}).first
                        r is Association -> r.memberEnd.map({it -> it.type.diagramId}).last
                        r is Deployment -> r.client.map({it -> it.diagramId}).first
                        r is Dependency -> r.supplier.map({it -> it.diagramId}).first
                        r is PackageImport -> r.importedPackage.diagramId
                        r is ElementImport -> r.importedElement.diagramId
                        r is PackageMerge -> r.mergedPackage.diagramId
                        r is ProfileApplication -> r.appliedProfile.diagramId
                        r is ActivityEdge -> r.target.diagramId
                        r is Transition -> r.target.diagramId
                        r is Connector -> r.end.map({it -> it.role.diagramId}).last
                        r is InstanceSpecification -> r.slot.map({it -> it.value.map({it -> when { it is InstanceValue -> it.instance.diagramId  else -> '' }}).first}).last
                        else -> ''
                    })
                    keyword == (when {
                        r is ActivityEdge -> (when { r.guard is LiteralString -> List(r.guard.value)  else -> List() })
                        else -> List()
                    })
                    option == (when {
                        r is Extension -> (when { r.isRequired == true -> List('required')  else -> List() })
                        r is ProfileApplication -> (when { r.isStrict == true -> List('strict')  else -> List() })
                        else -> List()
                    })
                    sourceEnd == EdgeEnd {
                        decoration == (when {
                            r is Extension -> ''
                            r is Association -> (when {
                                r.memberEnd.map({it -> it}).last.isComposite == true -> 'filledDiamond'
                                else -> ''
                            })
                            else -> ''
                        })
                        label == (when {
                            r is Association -> List(r.memberEnd.map({it -> (when { it.name is String -> it.name  else -> '' })}).first, r.memberEnd.map({it -> it}).first.multiplicityText)
                        r is InstanceSpecification -> List(r.slot.map({it -> (when { it.definingFeature.name is String -> it.definingFeature.name  else -> '' })}).first)
                            else -> List()
                        })
                    }
                    targetEnd == EdgeEnd {
                        decoration == (when {
                            r is Extension -> ''
                            r is Association -> (when {
                                r.memberEnd.map({it -> it}).first.isComposite == true -> 'filledDiamond'
                                r.ownedEnd.map({it -> it}).contains(r.memberEnd.map({it -> it}).last) -> ''
                                else -> 'openArrow'
                            })
                            else -> ''
                        })
                        label == (when {
                            r is Association -> List(r.memberEnd.map({it -> (when { it.name is String -> it.name  else -> '' })}).last, r.memberEnd.map({it -> it}).last.multiplicityText)
                        r is InstanceSpecification -> List(r.slot.map({it -> (when { it.definingFeature.name is String -> it.definingFeature.name  else -> '' })}).last)
                            else -> List()
                        })
                    }
                }
            }
        }
    """.trimIndent()
}

/**
 * UML 2.5.1 Annex B UMLActivityDiagram::isActivityFrame (default false): whether the frame of an activity diagram
 * ('act' frame, made by [UmlDiagramRules] from an Activity) is drawn as a round-cornered rectangle with the activity's
 * name at its upper left, without the diagram kind and without the pentagonal name tab (15.2.4 activity notation).
 * The activity parameter nodes stay on the frame's border. Setting it true on a diagram that is not an activity
 * diagram fails (UMLDI: UMLActivityDiagrams only).
 */
var Diagram.isActivityFrame: Boolean
    get() = frameRounded && frameKind == "act"
    set(value) {
        require(!value || frameKind == "act") { "Diagram '$name': isActivityFrame needs an activity diagram ('act' frame), not '$frameKind'" }
        frameRounded = value
    }
