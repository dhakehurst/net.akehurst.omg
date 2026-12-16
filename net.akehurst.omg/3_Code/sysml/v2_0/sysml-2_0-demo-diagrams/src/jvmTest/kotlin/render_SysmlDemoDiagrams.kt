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


package net.akehurst.omg.sysml.v2_0.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import net.akehurst.kotlin.compose.layout.graph.CompoundGraphLayoutView
import net.akehurst.kotlin.compose.layout.graph.GraphLayoutViewState
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue
import net.akehurst.kotlin.compose.components.tree.TreeView
import net.akehurst.omg.diagram.compose.DiagramFrame
import net.akehurst.omg.diagram.compose.TableModelView
import net.akehurst.kotlin.compose.layout.ladder.LadderLayoutView

/** Writes each example view as a PNG to `<java.io.tmpdir>/sysml-demo-diagrams`. */
class render_SysmlDemoDiagrams {

    @Test
    fun render_general_view() = render(SysmlDemoView.generalView(SysmlExamples.vehicles()))

    @Test
    fun render_interconnection_view() = render(SysmlDemoView.interconnectionView(SysmlExamples.interconnection()))

    @Test
    fun render_action_flow_view() = render(SysmlDemoView.actionFlowView(SysmlExamples.actionFlow()))

    @Test
    fun render_state_transition_view() = render(SysmlDemoView.stateTransitionView(SysmlExamples.states()))

    @Test
    fun render_sequence_view() = render(SysmlDemoView.sequenceView(SysmlExamples.sequence()))

    @Test
    fun render_browser_view() = render(SysmlDemoView.browserView(SysmlExamples.vehicles()))

    @Test
    fun render_grid_view() = render(SysmlDemoView.gridView(SysmlExamples.vehicles()))

    private fun render(view: SysmlDemoView) {
        val out = File(System.getProperty("java.io.tmpdir"), "sysml-demo-diagrams").also { it.mkdirs() }
        assertTrue(view.isMade, view.problems.joinToString())
        ImageComposeScene(3200, 1400, Density(1f)) {
            MaterialTheme { Box(Modifier.fillMaxSize().background(Color.White)) { // white, not transparent, so the PNG reads on dark viewers
                view.graph?.let { CompoundGraphLayoutView(state = it, viewState = GraphLayoutViewState(), updateView = { _, _ -> }) }
                view.tree?.let { DiagramFrame(view.heading) { TreeView(stateHolder = it) } }
                view.table?.let { DiagramFrame(view.heading) { TableModelView(table = it) } }
                view.ladder?.let { LadderLayoutView(state = it, viewState = GraphLayoutViewState(), updateView = { _, _ -> }) }
            }
        } }.use { scene ->
            var img = scene.render(0)
            for (i in 1..10) { Thread.sleep(100); img = scene.render(i * 100_000_000L) } // the graph layout runs off the UI thread
            val f = File(out, view.title.replace(' ', '_') + ".png")
            f.writeBytes(img.encodeToData(EncodedImageFormat.PNG)!!.bytes)
            println("wrote $f")
        }
    }
}
