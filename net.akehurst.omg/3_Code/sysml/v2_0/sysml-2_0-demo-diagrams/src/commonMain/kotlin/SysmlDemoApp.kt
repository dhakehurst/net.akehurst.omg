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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlInterconnectionViewRules
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlToDiagram
import net.akehurst.omg.sysml.v2_0.diagrams.compose.SysmlShapeRegistry

/** A view of an example, for layout-graph's CompoundGraphLayoutView, or the problems that stopped it being made. */
class SysmlDemoView(val title: String, val graph: GraphLayoutCompoundGraphState?, val problems: List<String>) {
    companion object {
        /** the General View of the example's root package */
        fun generalView(example: SysmlExamples.Example) = view(example.title, example, SysmlGeneralViewRules.transform, example.root)

        /** the Interconnection View of the example's subject */
        fun interconnectionView(example: SysmlExamples.Example) = view(example.title, example, SysmlInterconnectionViewRules.transform, example.subject)

        private fun view(title: String, example: SysmlExamples.Example, transform: String, source: Element): SysmlDemoView {
            val res = SysmlToDiagram(example.factory).transform(transform, listOf(source), { (it as Element)._identity.toString() })
            val d = res.diagrams.firstOrNull()
            return SysmlDemoView(title, d?.toCompoundGraphState(SysmlShapeRegistry), res.issues.errors.map { it.toString() })
        }

        /** a view of each example */
        fun all(): List<SysmlDemoView> = listOf(
            generalView(SysmlExamples.vehicles()),
            interconnectionView(SysmlExamples.interconnection()),
        )
    }
}

@Composable
fun SysmlDemoApp() {
    val views = remember { SysmlDemoView.all() }
    var selected by remember { mutableStateOf(0) }
    val view = views[selected]
    var viewState by remember { mutableStateOf(GraphLayoutViewState()) }
    Column(Modifier.fillMaxSize().padding(8.dp)) {
        Row {
            views.forEachIndexed { i, v ->
                TextButton(onClick = { selected = i; viewState = GraphLayoutViewState() }) {
                    Text(v.title, style = if (i == selected) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium)
                }
            }
        }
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
