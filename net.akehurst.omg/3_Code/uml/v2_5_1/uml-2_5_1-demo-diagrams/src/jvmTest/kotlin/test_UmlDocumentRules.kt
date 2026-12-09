package net.akehurst.omg.uml.v2_5_1.demo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import net.akehurst.omg.diagram.ChartBlock
import net.akehurst.omg.diagram.ChartKind
import net.akehurst.omg.diagram.ColumnKind
import net.akehurst.omg.diagram.Diagram
import net.akehurst.omg.diagram.DiagramBlock
import net.akehurst.omg.diagram.ListBlock
import net.akehurst.omg.diagram.Paragraph
import net.akehurst.omg.diagram.Section
import net.akehurst.omg.diagram.TableBlock
import net.akehurst.omg.diagram.TableOfContents
import net.akehurst.omg.diagram.TextStyle
import net.akehurst.omg.diagram.compose.DocumentDiagramRenderers
import net.akehurst.omg.diagram.compose.DocumentModelView
import net.akehurst.omg.uml.v2_5_1.diagrams.UmlDocumentRules
import net.akehurst.omg.uml.v2_5_1.diagrams.UmlToDiagram
import net.akehurst.omg.uml.v2_5_1.diagrams.compose.UmlShapeRegistry
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class test_UmlDocumentRules {

    private fun document() = DemoDiagrams.read(DemoDiagrams.classDiagram).let { read ->
        UmlToDiagram(read.reader.factory).transform(UmlDocumentRules.transform, listOf(read.element), read.idOf, transformName = UmlDocumentRules.TRANSFORM_NAME)
    }

    @Test
    fun a_package_becomes_a_document() {
        val res = document()
        println("m2m issues: ${res.issues}")
        assertEquals(1, res.documents.size, res.issues.toString())
        val d = res.documents[0]
        assertEquals("Vehicles", d.title)
        assertEquals("1.0", d.property["version"])
        assertTrue(d.block[0] is TableOfContents)

        // an unnumbered introduction with a run linked to the package
        val intro = d.block[1] as Section
        assertEquals(false, intro.numbered)
        val linked = (intro.block[0] as Paragraph).run.single { it.ref != null }
        assertEquals("vehicles", linked.ref)
        assertEquals(setOf(TextStyle.BOLD), linked.style)

        // nested numbered sections: one per class, each with a list of its attributes
        val numbers = d.sectionNumbers().map { (s, n) -> "$n ${s.title}" }
        println(numbers)
        assertEquals(listOf("1 Classes", "1.1 Vehicle", "1.2 Car", "1.3 Bicycle", "1.4 Engine", "1.5 Person"), numbers.take(6))
        assertTrue("2.3 Diagram" in numbers, numbers.toString())
        val vehicle = (d.block[2] as Section).block[0] as Section
        assertEquals("Vehicle", vehicle.id)
        assertEquals("Class Vehicle is abstract and has 2 attributes:", (vehicle.block[0] as Paragraph).text)
        val atts = (vehicle.block[1] as ListBlock).item.map { it.text }
        assertEquals(listOf("wheels : Integer", "colour : Colour"), atts)

        // a typed table, a chart of it and the class diagram
        val table = d.allBlock.filterIsInstance<TableBlock>().single().table
        assertEquals(listOf(ColumnKind.TEXT, ColumnKind.INTEGER, ColumnKind.INTEGER, ColumnKind.BOOLEAN), table.column.map { it.kind })
        val car = table.row.single { it.id == "Car" }
        assertEquals("Car", car.cell[0])
        assertEquals(1L, (car.cell[1] as Number).toLong())
        assertEquals(false, car.cell[3])
        assertEquals(true, table.row.single { it.id == "Vehicle" }.cell[3])
        assertEquals(emptyList(), table.check())
        val chart = d.allBlock.filterIsInstance<ChartBlock>().single()
        assertTrue(chart.table === table)
        assertEquals(ChartKind.BAR, chart.kind)
        assertEquals(listOf(1, 2), chart.valueColumn)
        val diagram = d.allBlock.filterIsInstance<DiagramBlock>().single().diagram as Diagram
        assertTrue(diagram.node.any { it.id == "Car" && it.shape == "Class" }, diagram.node.map { it.id }.toString())
    }

    /** Draws the document off screen into a PNG (build/demo-diagrams/Document.png), with a simple bar chart renderer. */
    @Test
    fun render_document() {
        val d = document().documents.single()
        val out = File(System.getProperty("java.io.tmpdir"), "demo-diagrams").also { it.mkdirs() }
        val colours = listOf(Color(0xFF4E79A7), Color(0xFFF28E2B))
        ImageComposeScene(1000, 2400, Density(1.25f)) {
            MaterialTheme {
                Box(Modifier.fillMaxSize().background(Color.White)) {
                    DocumentModelView(
                        document = d,
                        diagrams = DocumentDiagramRenderers(DocumentDiagramRenderers.graph(UmlShapeRegistry, height = 500.dp)),
                        chart = { c: ChartBlock ->
                            val t = c.table
                            Canvas(Modifier.fillMaxWidth().height(160.dp)) {
                                val values = t.row.map { r -> c.valueColumn.map { (t.value(r, it) as? Number)?.toFloat() ?: 0f } }
                                val max = values.flatten().maxOrNull()?.takeIf { it > 0f } ?: 1f
                                val groupW = size.width / t.row.size
                                val barW = groupW / (c.valueColumn.size + 1)
                                values.forEachIndexed { i, vs ->
                                    vs.forEachIndexed { j, v ->
                                        val h = size.height * v / max
                                        drawRect(colours[j % colours.size], Offset(i * groupW + j * barW, size.height - h), Size(barW * 0.9f, h))
                                    }
                                }
                            }
                        },
                    )
                }
            }
        }.use { scene ->
            var img = scene.render(0)
            for (i in 1..10) { Thread.sleep(100); img = scene.render(i * 100_000_000L) } // the graph layout runs off the UI thread
            val f = File(out, "Document.png")
            f.writeBytes(img.encodeToData(EncodedImageFormat.PNG)!!.bytes)
            println("wrote $f")
        }
    }
}
