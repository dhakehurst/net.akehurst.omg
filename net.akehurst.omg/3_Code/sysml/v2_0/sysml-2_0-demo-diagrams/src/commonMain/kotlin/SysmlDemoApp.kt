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

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import net.akehurst.kotlin.compose.layout.graph.CompoundGraphLayoutView
import net.akehurst.kotlin.compose.layout.graph.GraphLayoutCompoundGraphState
import net.akehurst.kotlin.compose.layout.graph.GraphLayoutViewState
import net.akehurst.omg.diagram.toCompoundGraphState
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Elements.Element
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlGeneralViewRules
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlToDiagram
import net.akehurst.omg.sysml.v2_0.diagrams.compose.SysmlShapeRegistry

/** The General View of an example, for layout-graph's CompoundGraphLayoutView, or the problems that stopped it being made. */
class SysmlDemoView(val title: String, val graph: GraphLayoutCompoundGraphState?, val problems: List<String>) {
    companion object {
        fun generalView(example: SysmlExamples.Example): SysmlDemoView {
            val res = SysmlToDiagram(example.factory).transform(SysmlGeneralViewRules.transform, listOf(example.root), { (it as Element)._identity.toString() })
            val d = res.diagrams.firstOrNull()
            return SysmlDemoView(example.title, d?.toCompoundGraphState(SysmlShapeRegistry), res.issues.errors.map { it.toString() })
        }
    }
}

@Composable
fun SysmlDemoApp() {
    val view = remember { SysmlDemoView.generalView(SysmlExamples.vehicles()) }
    var viewState by remember { mutableStateOf(GraphLayoutViewState()) }
    Column(Modifier.fillMaxSize().padding(8.dp)) {
        Text(view.title, style = MaterialTheme.typography.titleMedium)
        when (val g = view.graph) {
            null -> view.problems.forEach { Text(it) }
            else -> CompoundGraphLayoutView(
                state = g,
                viewState = viewState,
                updateView = { offset: Offset, zoom: Float -> viewState = GraphLayoutViewState(zoom = zoom, offset = offset) },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
