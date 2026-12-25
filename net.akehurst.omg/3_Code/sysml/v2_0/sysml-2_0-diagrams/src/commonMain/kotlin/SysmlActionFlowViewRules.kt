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
 * The agl-m2m transform from a SysML v2 action definition or action usage (the subject) to a
 * [net.akehurst.omg.diagram.Diagram] drawn as an Action Flow View (SysML 2.0 Part 1, 8.2.3.17, view definition
 * ActionFlowView in 9.2.20):
 * - the subject is a container node; the actions it owns are nodes inside it, holding the actions they own in turn;
 *   fork and join nodes are bars, decision and merge nodes are diamonds;
 * - the parameters (features with a direction) of the subject and of each action are drawn on its border, labelled
 *   with direction, name and types;
 * - the successions and flows owned by the subject or by any action inside it are edges: a succession is a dashed
 *   line with an open arrow, a flow a solid line with a filled arrow, a succession flow a dashed line with a filled
 *   arrow. An end given by a feature chain (e.g. `generate.power`) is drawn at the last feature of the chain.
 * - the `start` and `done` of an action (features it inherits from the library, see [SysmlStartDone]) are drawn
 *   inside it as a start node (a filled circle) and a done node (a bull's eye), once each, when its successions
 *   refer to them, e.g. `first start then generate;` or `then done;`.
 * Only owned features are shown, besides `start` and `done`.
 * The shape names are those known by [net.akehurst.omg.sysml.v2_0.diagrams.compose.SysmlShapeRegistry].
 */
object SysmlActionFlowViewRules {

    val transform = """
        namespace net.akehurst.omg.sysml.diagrams
        transform SysmlToActionFlowView(sysml: SysML, dgm: Diagram) {
            import-types KerML.Root.Elements
            import-types KerML.Root.Namespaces
            import-types KerML.Core.Types
            import-types KerML.Core.Features
            import-types KerML.Kernel.Connectors
            import-types SysML.Systems.DefinitionAndUsage
            import-types SysML.Systems.Actions
            import-types SysML.Systems.Connections
            import-types SysML.Systems.Flows
            import-types net.akehurst.omg.diagram

            top relation SubjectToDiagram {
                pivot n: String
                domain sysml s: Type { name == n }
                domain dgm d: Diagram { name == n  kind == 'ActionFlowView'  frameKind == '«view»'  frameName == n + ' : ActionFlowView'  node == d_nodes  edge == d_edges }
                where {
                    relate all ActionToNode {
                        sysml := List(s)
                        dgm := d_nodes
                    }
                    // the successions and flows owned by the subject and by the actions inside it, at any depth
                    relate all ConnectorToEdge {
                        sysml := List(s)
                            .transitiveClosure({it -> it.ownedFeature.filter({it -> (it is ActionUsage) and ((it is Connector) == false)})})
                            .map({it -> it.ownedFeature.filter({it -> it is Connector})})
                            .flatten
                        dgm := d_edges
                    }
                }
            }

            relation ActionToNode {
                pivot en: String
                domain sysml e: Type { flowNodeId == en }
                domain dgm n: Node {
                    id == en
                    label == (when {
                        (e.startDoneKind == '') == false -> ''
                        e is ControlNode -> ''
                        e is Feature -> (when { e.name is String -> e.name  else -> '' }) + e.typeText
                        else -> (when { e.name is String -> e.name  else -> '' })
                    })
                    keyword == (when {
                        (e.startDoneKind == '') == false -> List()
                        e is ControlNode -> List()
                        (e is Definition) or (e is Usage) -> List(e.keywordText)
                        else -> List()
                    })
                    shape == (when {
                        e.startDoneKind == 'start' -> 'Start'
                        e.startDoneKind == 'done' -> 'Done'
                        (e is ForkNode) or (e is JoinNode) -> 'ForkJoin'
                        (e is DecisionNode) or (e is MergeNode) -> 'DecisionMerge'
                        e is Definition -> 'Definition'
                        else -> 'Usage'
                    })
                    child == n_children
                    port == n_ports
                }
                where {
                    relate all ActionToNode {
                        sysml := e.flowNodes
                        dgm := n_children
                    }
                    relate all ParameterToPort {
                        sysml := e.ownedFeature.filter({it -> (it.directionText == '') == false})
                        dgm := n_ports
                    }
                }
            }

            relation ParameterToPort {
                pivot pn: String
                domain sysml p: Feature { diagramId == pn }
                domain dgm n: Node {
                    id == pn
                    label == ((p.directionText + ' ') + (when { p.name is String -> p.name  else -> '' })) + p.typeText
                    shape == 'Parameter'
                }
            }

            relation ConnectorToEdge {
                domain sysml c: Connector { }
                domain dgm e: Edge {
                    id == c.diagramId
                    shape == (when {
                        c is SuccessionFlowUsage -> 'SuccessionFlow'
                        c is FlowUsage -> 'Flow'
                        c is SuccessionAsUsage -> 'Succession'
                        else -> 'Connector'
                    })
                    sourceId == c.sourceEndId
                    targetId == c.targetEndId
                    label == (when { c.name is String -> c.name  else -> '' })
                }
            }
        }
    """.trimIndent()
}
