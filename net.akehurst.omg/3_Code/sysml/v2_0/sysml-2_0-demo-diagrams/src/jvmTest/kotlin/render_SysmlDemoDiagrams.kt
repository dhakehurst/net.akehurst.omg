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

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import net.akehurst.kotlin.compose.layout.graph.CompoundGraphLayoutView
import net.akehurst.kotlin.compose.layout.graph.GraphLayoutViewState
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test
import kotlin.test.assertNotNull

/** Writes each example view as a PNG to `<java.io.tmpdir>/sysml-demo-diagrams`. */
class render_SysmlDemoDiagrams {

    @Test
    fun render_general_view() = render(SysmlDemoView.generalView(SysmlExamples.vehicles()))

    @Test
    fun render_interconnection_view() = render(SysmlDemoView.interconnectionView(SysmlExamples.interconnection()))

    private fun render(view: SysmlDemoView) {
        val out = File(System.getProperty("java.io.tmpdir"), "sysml-demo-diagrams").also { it.mkdirs() }
        val graph = assertNotNull(view.graph, view.problems.joinToString())
        ImageComposeScene(3200, 1400, Density(1f)) {
            MaterialTheme { CompoundGraphLayoutView(state = graph, viewState = GraphLayoutViewState(), updateView = { _, _ -> }) }
        }.use { scene ->
            var img = scene.render(0)
            for (i in 1..10) { Thread.sleep(100); img = scene.render(i * 100_000_000L) } // the graph layout runs off the UI thread
            val f = File(out, view.title.replace(' ', '_') + ".png")
            f.writeBytes(img.encodeToData(EncodedImageFormat.PNG)!!.bytes)
            println("wrote $f")
        }
    }
}
