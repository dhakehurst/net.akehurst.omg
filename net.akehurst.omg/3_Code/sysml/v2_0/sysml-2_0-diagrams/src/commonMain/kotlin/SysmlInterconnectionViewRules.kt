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
 * The agl-m2m transform from a SysML v2 definition or usage (the subject) to a [net.akehurst.omg.diagram.Diagram]
 * drawn as an Interconnection View (SysML 2.0, 8.2.3.11 and 8.2.3.12, view definition InterconnectionView in 9.2.20):
 * - the subject is a container node; the parts and items it owns are nodes inside it, holding the parts and items
 *   they own in turn; the ports each of these owns are drawn on its border;
 * - a part or item usage also shows, on its border, the ports it gets from its types (definitions), with ids
 *   '<usage node id>.<port name>' (added by [SysmlInterconnection] after the transform, as a port of a definition may be
 *   drawn on several usages);
 * - the connectors owned by the subject or by any node inside it are edges between the features they connect:
 *   connections, interfaces, bindings and flows. An end given by a feature chain (e.g. `tank.fuelOut`) is drawn at
 *   the node the chain leads to: the port `fuelOut` on the node of `tank` (`sourcePathId`/`targetPathId`).
 * Other features a node inherits (parts, items) are not shown.
 * The shape names are those known by [net.akehurst.omg.sysml.v2_0.diagrams.compose.SysmlShapeRegistry].
 */
object SysmlInterconnectionViewRules {

    val transform = """
        namespace net.akehurst.omg.sysml.diagrams
        transform SysmlToInterconnectionView(sysml: SysML, dgm: Diagram) {
            import-types KerML.Root.Elements
            import-types KerML.Root.Namespaces
            import-types KerML.Core.Types
            import-types KerML.Core.Features
            import-types KerML.Kernel.Connectors
            import-types SysML.Systems.DefinitionAndUsage
            import-types SysML.Systems.Items
            import-types SysML.Systems.Parts
            import-types SysML.Systems.Ports
            import-types SysML.Systems.Connections
            import-types SysML.Systems.Interfaces
            import-types SysML.Systems.Flows
            import-types net.akehurst.omg.diagram

            top relation SubjectToDiagram {
                pivot n: String
                domain sysml s: Type { name == n }
                domain dgm d: Diagram { name == n  kind == 'InterconnectionView'  frameKind == '«view»'  frameName == n + ' : InterconnectionView'  node == d_nodes  edge == d_edges }
                where {
                    relate all FeatureToNode {
                        sysml := List(s)
                        dgm := d_nodes
                    }
                    // the connectors owned by the subject and by the parts and items inside it, at any depth
                    relate all ConnectorToEdge {
                        sysml := List(s)
                            .transitiveClosure({it -> it.ownedFeature.filter({it -> (it is ItemUsage) and ((it is ConnectorAsUsage) == false)})})
                            .map({it -> it.ownedFeature.filter({it -> it is Connector})})
                            .flatten
                        dgm := d_edges
                    }
                }
            }

            relation FeatureToNode {
                pivot en: String
                domain sysml e: Type { diagramId == en }
                domain dgm n: Node {
                    id == en
                    label == (when {
                        e is Feature -> (when { e.name is String -> e.name  else -> '' }) + e.typeText
                        else -> (when { e.name is String -> e.name  else -> '' })
                    })
                    keyword == (when {
                        (e is Definition) or (e is Usage) -> List(e.keywordText)
                        else -> List()
                    })
                    shape == (when {
                        e is PortUsage -> 'Port'
                        e is Definition -> 'Definition'
                        else -> 'Usage'
                    })
                    child == n_children
                    port == n_ports
                }
                where {
                    relate all FeatureToNode {
                        sysml := e.ownedFeature.filter({it -> (it is ItemUsage) and ((it is ConnectorAsUsage) == false)})
                        dgm := n_children
                    }
                    relate all FeatureToNode {
                        sysml := e.ownedFeature.filter({it -> it is PortUsage})
                        dgm := n_ports
                    }
                }
            }

            relation ConnectorToEdge {
                domain sysml c: Connector { }
                domain dgm e: Edge {
                    id == c.diagramId
                    shape == (when {
                        c is BindingConnectorAsUsage -> 'Binding'
                        c is FlowUsage -> 'Flow'
                        c is InterfaceUsage -> 'Interface'
                        c is ConnectionUsage -> 'Connection'
                        else -> 'Connector'
                    })
                    sourceId == c.sourcePathId
                    targetId == c.targetPathId
                    label == (when { c.name is String -> c.name  else -> '' })
                }
            }
        }
    """.trimIndent()
}
