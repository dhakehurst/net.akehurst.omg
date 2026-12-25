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
 * agl-m2m transforms from a SysML v2 Package to the generic tree and table models, for the Browser View and the
 * Grid View (SysML 2.0, 8.2.3, view definitions BrowserView and GridView in 9.2.20). As for any tree or table, what
 * is shown is decided by the transform; these show the membership tree and a table of features.
 */
object SysmlBrowserGridRules {

    /**
     * Browser View: the members of the package, and of each member that is a namespace, at any depth. Each item
     * has the keyword of its metaclass (e.g. «part def») and, for a feature, its types in the label. The item shape
     * ('Package', 'Definition', 'Usage', 'Port', 'Attribute', 'Action', 'Relationship' or 'Element') picks its symbol
     * in [net.akehurst.omg.sysml.v2_0.diagrams.compose.SysmlTreeShapes].
     */
    val browserView = """
        namespace net.akehurst.omg.sysml.trees
        transform SysmlToBrowserView(sysml: SysML, dgm: Diagram) {
            import-types KerML.Root.Elements
            import-types KerML.Root.Namespaces
            import-types KerML.Core.Features
            import-types KerML.Kernel.Packages
            import-types SysML.Systems.DefinitionAndUsage
            import-types SysML.Systems.Attributes
            import-types SysML.Systems.Ports
            import-types SysML.Systems.Actions
            import-types net.akehurst.omg.diagram

            top relation PackageToTree {
                pivot n: String
                domain sysml p: Package { name == n  ownedMember == p_els }
                domain dgm t: Tree { name == n  kind == 'BrowserView'  frameKind == '«view»'  frameName == n + ' : BrowserView'  item == t_items }
                where {
                    relate all ElementToItem { sysml := p_els.map({it -> it}) dgm := t_items }
                }
            }

            relation ElementToItem {
                domain sysml e: Element { }
                domain dgm i: TreeItem {
                    id == e.diagramId
                    label == (when {
                        e is Feature -> (when { e.name is String -> e.name  else -> '' }) + e.typeText
                        else -> (when { e.name is String -> e.name  else -> '' })
                    })
                    shape == (when {
                        e is Package -> 'Package'
                        e is PortUsage -> 'Port'
                        e is AttributeUsage -> 'Attribute'
                        e is ActionUsage -> 'Action'
                        e is Definition -> 'Definition'
                        e is Usage -> 'Usage'
                        e is Relationship -> 'Relationship'
                        else -> 'Element'
                    })
                    keyword == List(e.keywordText)
                    child == i_children
                }
                where {
                    relate all ElementToItem {
                        sysml := (when {
                            e is Namespace -> e.ownedMember.map({it -> it})
                            else -> List()
                        })
                        dgm := i_children
                    }
                }
            }
        }
    """.trimIndent()

    /**
     * Grid View: one row for each feature owned by a type (definition or usage) in the package, at any depth:
     * its owner, name, keyword, types and whether it is composite.
     */
    val gridView = """
        namespace net.akehurst.omg.sysml.tables
        transform SysmlToGridView(sysml: SysML, dgm: Diagram) {
            import-types KerML.Root.Elements
            import-types KerML.Root.Namespaces
            import-types KerML.Core.Types
            import-types KerML.Core.Features
            import-types KerML.Kernel.Packages
            import-types net.akehurst.omg.diagram

            top relation PackageToTable {
                pivot n: String
                domain sysml p: Package { name == n }
                domain dgm t: Table {
                    name == n
                    kind == 'GridView'
                    frameKind == '«view»'
                    frameName == n + ' : GridView'
                    column == List('Owner', 'Feature', 'Kind', 'Type', 'Composite')
                    row == t_rows
                }
                where {
                    relate all FeatureToRow {
                        sysml := p.ownedMember.map({it -> it})
                            .transitiveClosure({it -> when {
                                it is Namespace -> it.ownedMember.map({it -> it})
                                else -> List()
                            }})
                            .filter({it -> when { it is Feature -> it.owningType is Type  else -> false }})
                        dgm := t_rows
                    }
                }
            }

            relation FeatureToRow {
                domain sysml f: Feature { }
                domain dgm r: TableRow {
                    id == f.diagramId
                    cell == List(
                        f.owningType.name,
                        f.name,
                        f.keywordText,
                        f.typeNames,
                        (when { f.isComposite == true -> 'composite'  else -> '' })
                    )
                }
            }
        }
    """.trimIndent()
}
