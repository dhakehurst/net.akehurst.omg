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
 * The agl-m2m transform from a SysML v2 Package to a [net.akehurst.omg.diagram.Diagram] drawn as a General View
 * (SysML 2.0, 8.2.3.5 and 8.2.3.6, view definition GeneralView in 9.2.20):
 * - definitions and usages are nodes, with their keyword (e.g. «part def»), name and, for a usage, its types;
 *   attributes are listed in an 'attributes' compartment, ports are drawn on the border;
 * - the parts and items owned by a definition or usage are nodes too, joined to their owner by a composition
 *   (or, if not composite, a reference) edge;
 * - subclassification, subsetting, redefinition and dependency are edges;
 * - a nested package is a container node holding its members.
 * The shape names are those known by [net.akehurst.omg.sysml.v2_0.diagrams.compose.SysmlShapeRegistry].
 */
object SysmlGeneralViewRules {

    val transform = """
        namespace net.akehurst.omg.sysml.diagrams
        transform SysmlToGeneralView(sysml: SysML, dgm: Diagram) {
            import-types KerML.Root.Elements
            import-types KerML.Root.Namespaces
            import-types KerML.Root.Dependencies
            import-types KerML.Core.Types
            import-types KerML.Core.Classifiers
            import-types KerML.Core.Features
            import-types KerML.Kernel.Packages
            import-types SysML.Systems.DefinitionAndUsage
            import-types SysML.Systems.Attributes
            import-types SysML.Systems.Items
            import-types SysML.Systems.Parts
            import-types SysML.Systems.Ports
            import-types net.akehurst.omg.diagram

            top relation PackageToDiagram {
                pivot n: String
                domain sysml p: Package { name == n  ownedMember == p_els }
                domain dgm d: Diagram { name == n  kind == 'GeneralView'  frameKind == '«view»'  frameName == n + ' : GeneralView'  node == d_nodes  edge == d_edges }
                where {
                    // the members, and the parts and items they own, at any depth
                    relate all ElementToNode {
                        sysml := p_els.map({it -> it})
                            .filter({it -> (it is Definition) or (it is Usage) or (it is Package)})
                            .filter({it -> (it is PortUsage) == false})
                            .transitiveClosure({it -> when {
                                it is Type -> it.ownedFeature.filter({it -> it is ItemUsage})
                                else -> List()
                            }})
                        dgm := d_nodes
                    }
                    relate all RelationshipToEdge {
                        sysml := p.ownedElement.map({it -> it})
                            .transitiveClosure({it -> it.ownedElement.map({it -> it})})
                            .map({it -> it.ownedRelationship.map({it -> it})})
                            .flatten
                            .filter({it -> (it is Subclassification) or (it is Subsetting) or (it is Dependency) or (when {
                                it is FeatureMembership -> it.ownedMemberFeature is ItemUsage
                                else -> false
                            })})
                        dgm := d_edges
                    }
                }
            }

            relation ElementToNode {
                pivot en: String
                domain sysml e: Element { diagramId == en }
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
                        e is Package -> 'Package'
                        e is PortUsage -> 'Port'
                        e is Definition -> 'Definition'
                        e is Usage -> 'Usage'
                        else -> 'Element'
                    })
                    option == (when {
                        e is Type -> (when { e.isAbstract == true -> List('abstract')  else -> List() })
                        else -> List()
                    })
                    compartment == [
                        Compartment { name == 'attributes'  item == (when {
                            e is Type -> e.ownedFeature.filter({it -> it is AttributeUsage}).map({it -> (when { it.name is String -> it.name  else -> '' }) + it.typeText})
                            else -> List()
                        }) }
                    ]
                    child == n_children
                    port == n_ports
                }
                where {
                    relate all ElementToNode {
                        sysml := (when {
                            e is Package -> e.ownedMember.map({it -> it}).filter({it -> (it is Definition) or (it is Usage) or (it is Package)})
                            else -> List()
                        })
                        dgm := n_children
                    }
                    relate all ElementToNode {
                        sysml := (when {
                            e is Type -> e.ownedFeature.filter({it -> it is PortUsage})
                            else -> List()
                        })
                        dgm := n_ports
                    }
                }
            }

            relation RelationshipToEdge {
                domain sysml r: Relationship { }
                domain dgm e: Edge {
                    id == r.diagramId
                    shape == (when {
                        r is Subclassification -> 'Subclassification'
                        r is Redefinition -> 'Redefinition'
                        r is Subsetting -> 'Subsetting'
                        r is FeatureMembership -> (when { r.ownedMemberFeature.isComposite == true -> 'Composition'  else -> 'Reference' })
                        r is Dependency -> 'Dependency'
                        else -> 'Relationship'
                    })
                    sourceId == (when {
                        r is Subclassification -> r.subclassifier.diagramId
                        r is Redefinition -> r.redefiningFeature.diagramId
                        r is Subsetting -> r.subsettingFeature.diagramId
                        r is FeatureMembership -> r.owningType.diagramId
                        r is Dependency -> r.client.map({it -> it.diagramId}).first
                        else -> ''
                    })
                    targetId == (when {
                        r is Subclassification -> r.superclassifier.diagramId
                        r is Redefinition -> r.redefinedFeature.diagramId
                        r is Subsetting -> r.subsettedFeature.diagramId
                        r is FeatureMembership -> r.ownedMemberFeature.diagramId
                        r is Dependency -> r.supplier.map({it -> it.diagramId}).first
                        else -> ''
                    })
                    label == (when {
                        r is Dependency -> (when { r.name is String -> r.name  else -> '' })
                        else -> ''
                    })
                }
            }
        }
    """.trimIndent()
}
