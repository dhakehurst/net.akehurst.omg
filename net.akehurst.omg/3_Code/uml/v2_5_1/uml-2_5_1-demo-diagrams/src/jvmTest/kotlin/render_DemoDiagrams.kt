package net.akehurst.omg.uml.v2_5_1.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import net.akehurst.kotlin.compose.components.tree.TreeView
import net.akehurst.omg.diagram.compose.DiagramFrame
import net.akehurst.kotlin.compose.layout.graph.CompoundGraphLayoutView
import net.akehurst.kotlin.compose.layout.graph.GraphLayoutViewState
import net.akehurst.kotlin.compose.layout.ladder.LadderLayoutView
import net.akehurst.omg.diagram.compose.TableModelView
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/** Renders each demo diagram to a PNG (in build/demo-diagrams), to look at the result without a window. */
class render_DemoDiagrams {

    @Test
    fun render_all() {
        val out = File(System.getProperty("java.io.tmpdir"), "demo-diagrams").also { it.mkdirs() }
        DemoDiagrams.examples.forEach { ex ->
            val shown = DemoDiagramView.make(ex)
            assertTrue(shown.isMade, "${ex.title}: ${shown.problems}")
            ImageComposeScene(1600, 1500, Density(1.25f)) {
                MaterialTheme { Box(Modifier.fillMaxSize().background(Color.White)) { // white, not transparent, so the PNG reads on dark viewers
                    shown.graph?.let { CompoundGraphLayoutView(state = it, viewState = GraphLayoutViewState(), updateView = { _, _ -> }) }
                    shown.ladder?.let { LadderLayoutView(state = it, viewState = GraphLayoutViewState(), updateView = { _, _ -> }) }
                    shown.tree?.let { DiagramFrame(shown.heading) { TreeView(stateHolder = it) } }
                    shown.table?.let { DiagramFrame(shown.heading) { TableModelView(table = it) } }
                }
            } }.use { scene ->
                // a few frames, so that measuring, layout and the drawing of the laid out graph all happen
                var img = scene.render(0)
                for (i in 1..10) { Thread.sleep(100); img = scene.render(i * 100_000_000L) } // the graph layout runs off the UI thread
                val f = File(out, ex.title.replace(' ', '_') + ".png")
                f.writeBytes(img.encodeToData(EncodedImageFormat.PNG)!!.bytes)
                println("wrote $f")
            }
        }
    }
}
