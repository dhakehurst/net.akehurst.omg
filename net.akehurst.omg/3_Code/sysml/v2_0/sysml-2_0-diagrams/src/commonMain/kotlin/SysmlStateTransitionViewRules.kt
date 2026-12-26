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
 * The agl-m2m transform from a SysML v2 state definition or state usage (the subject) to a
 * [net.akehurst.omg.diagram.Diagram] drawn as a State Transition View (SysML 2.0 Part 1, 8.2.3.19, view definition
 * StateTransitionView in 9.2.20):
 * - the subject is a container node; the states it owns are nodes inside it, holding the states they own in turn;
 * - the entry action of the subject and of each state is drawn as an initial node (a filled circle);
 * - transitions are edges from their source to their target, labelled 'trigger [guard] / effect'; a succession
 *   owned as a feature (e.g. from the entry action, `entry; then off;`), a SuccessionAsUsage or a KerML Succession, is
 *   an unlabelled transition. The empty source end of such a succession refers to the previous occurrence once
 *   SysML_ImpliedRelationships (sysml-2_0-ram) has been applied.
 * The shape names are those known by [net.akehurst.omg.sysml.v2_0.diagrams.compose.SysmlShapeRegistry].
 */
object SysmlStateTransitionViewRules {

    val transform = """
        namespace net.akehurst.omg.sysml.diagrams
        transform SysmlToStateTransitionView(sysml: SysML, dgm: Diagram) {
            import-types KerML.Root.Elements
            import-types KerML.Root.Namespaces
            import-types KerML.Core.Types
            import-types KerML.Core.Features
            import-types KerML.Kernel.Connectors
            import-types SysML.Systems.DefinitionAndUsage
            import-types SysML.Systems.Actions
            import-types SysML.Systems.States
            import-types SysML.Systems.Connections
            import-types net.akehurst.omg.diagram

            top relation SubjectToDiagram {
                pivot n: String
                domain sysml s: Type { name == n }
                domain dgm d: Diagram { name == n  kind == 'StateTransitionView'  frameKind == '«view»'  frameName == n + ' : StateTransitionView'  node == d_nodes  edge == d_edges }
                where {
                    relate all StateToNode {
                        sysml := List(s)
                        dgm := d_nodes
                    }
                    // the transitions and successions owned by the subject and by the states inside it, at any depth
                    relate all TransitionToEdge {
                        sysml := List(s)
                            .transitiveClosure({it -> it.ownedFeature.filter({it -> it is StateUsage})})
                            .map({it -> it.ownedFeature.filter({it -> (it is TransitionUsage) or (it is Succession)})})
                            .flatten
                        dgm := d_edges
                    }
                }
            }

            relation StateToNode {
                pivot en: String
                domain sysml e: Type { diagramId == en }
                domain dgm n: Node {
                    id == en
                    label == (when {
                        e.subactionKind == 'entry' -> ''
                        else -> (when { e.name is String -> e.name  else -> '' })
                    })
                    keyword == (when {
                        e.subactionKind == 'entry' -> List()
                        e is Definition -> List(e.keywordText)
                        else -> List()
                    })
                    shape == (when {
                        e.subactionKind == 'entry' -> 'Initial'
                        e is Definition -> 'Definition'
                        else -> 'Usage'
                    })
                    child == n_children
                }
                where {
                    relate all StateToNode {
                        sysml := e.ownedFeature.filter({it -> (it is StateUsage) or (it.subactionKind == 'entry')})
                        dgm := n_children
                    }
                }
            }

            relation TransitionToEdge {
                domain sysml t: Feature { }
                domain dgm e: Edge {
                    id == t.diagramId
                    shape == 'Transition'
                    sourceId == (when {
                        t is TransitionUsage -> t.source.diagramId
                        t is Connector -> t.sourceFeature.featureTarget.diagramId
                        else -> ''
                    })
                    targetId == (when {
                        t is TransitionUsage -> t.target.diagramId
                        t is Connector -> t.targetFeature.map({it -> it.featureTarget.diagramId}).first
                        else -> ''
                    })
                    label == (when {
                        t is TransitionUsage -> t.transitionText
                        else -> ''
                    })
                }
            }
        }
    """.trimIndent()
}
