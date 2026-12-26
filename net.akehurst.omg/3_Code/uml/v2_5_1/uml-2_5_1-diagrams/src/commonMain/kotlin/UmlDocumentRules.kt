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
 * An example agl-m2m transform from a UML Package to a generic [net.akehurst.omg.diagram.Document]: a table of
 * contents, an unnumbered introduction with a run linked to the package, a section per class (a paragraph and a
 * list of its attributes), a typed table of the classes (name, numbers of attributes and operations, abstract),
 * a bar chart of that table, and the class diagram of the package.
 *
 * The transform extends [UmlDiagramRules]' transform, so it can use its `PackageToDiagram` relation for the
 * diagram; run it with `transformName = TRANSFORM_NAME`.
 */
object UmlDocumentRules {

    const val TRANSFORM_NAME = "UmlToDocument"

    private val documentTransform = """
        transform UmlToDocument(uml: UML, dgm: Diagram) : UmlToDiagram {
            import-types UML.CommonStructure
            import-types UML.Packages
            import-types UML.Classification
            import-types UML.SimpleClassifiers
            import-types UML.StructuredClassifiers
            import-types net.akehurst.omg.diagram

            top relation PackageToDocument {
                pivot n: String
                domain uml p: Package { name == n  packagedElement == p_els }
                domain dgm d: Document {
                    title == n
                    subtitle == 'A description of the package'
                    property == Map(Pair('version', '1.0'), Pair('source', 'UML model'))
                    block == [
                        TableOfContents { },
                        Section {
                            title == 'Introduction'
                            numbered == false
                            block == [
                                Paragraph {
                                    run == List(
                                        'This document describes the classes of package ',
                                        TextRun(text := n) { ref := p.diagramId  style := Set(TextStyle.BOLD) },
                                        '.'
                                    )
                                }
                            ]
                        },
                        Section { title == 'Classes'  block == d_classes },
                        Section {
                            title == 'Summary'
                            block == [
                                Section { title == 'Features'  block == [ TableBlock { table == d_table  caption == 'The features of each class' } ] },
                                Section { title == 'Chart'  block == [ ChartBlock { table == d_table  kind == 'BAR'  categoryColumn == 0  valueColumn == List(1, 2)  caption == 'Attributes and operations of each class' } ] },
                                Section { title == 'Diagram'  block == [ DiagramBlock { diagram == d_diagram  caption == 'The classes of the package' } ] }
                            ]
                        }
                    ]
                }
                where {
                    relate all ClassToSection { uml := p_els.map({it -> it}).filter({it -> it is Class}) dgm := d_classes }
                    relate PackageToFeatureTable { uml := p  dgm := d_table }
                    relate PackageToDiagram { uml := p  dgm := d_diagram }
                }
            }

            relation ClassToSection {
                domain uml c: Class { ownedAttribute == c_atts }
                domain dgm s: Section {
                    id == c.diagramId
                    title == c.name
                    block == [
                        Paragraph {
                            run == List(
                                'Class ',
                                TextRun(text := (when { c.name is String -> c.name  else -> '' })) { ref := c.diagramId  style := Set(TextStyle.BOLD) },
                                (when { c.isAbstract == true -> ' is abstract and'  else -> '' }),
                                ((' has ' + c.ownedAttribute.size) + ' attributes:')
                            )
                        },
                        ListBlock { ordered == false  item == s_atts }
                    ]
                }
                where {
                    relate all PropertyToItem { uml := c_atts.map({it -> it}) dgm := s_atts }
                }
            }

            relation PropertyToItem {
                domain uml a: Property { }
                domain dgm i: ListItem {
                    block == [
                        Paragraph {
                            run == List(
                                TextRun(text := (when { a.name is String -> a.name  else -> '' })) { ref := a.diagramId  style := Set(TextStyle.CODE) },
                                (when { a.type is Type -> ' : ' + a.type.name  else -> '' })
                            )
                        }
                    ]
                }
            }

            relation PackageToFeatureTable {
                domain uml p: Package { packagedElement == p_els }
                domain dgm t: Table {
                    name == p.name
                    kind == 'Features'
                    column == List(
                        'Class',
                        TableColumn(name := 'Attributes', kind := ColumnKind.INTEGER) {},
                        TableColumn(name := 'Operations', kind := ColumnKind.INTEGER) {},
                        TableColumn(name := 'Abstract', kind := ColumnKind.BOOLEAN) {}
                    )
                    row == t_rows
                }
                where {
                    relate all ClassToRow { uml := p_els.map({it -> it}).filter({it -> it is Class}) dgm := t_rows }
                }
            }

            relation ClassToRow {
                domain uml c: Class { }
                domain dgm r: TableRow {
                    id == c.diagramId
                    cell == List(c.name, c.ownedAttribute.size, c.ownedOperation.size, c.isAbstract == true)
                }
            }
        }
    """.trimIndent()

    /** [UmlDiagramRules.transform] and the document transform, in one namespace */
    val transform: String = UmlDiagramRules.transform + "\n\n" + documentTransform.prependIndent("    ")
}
