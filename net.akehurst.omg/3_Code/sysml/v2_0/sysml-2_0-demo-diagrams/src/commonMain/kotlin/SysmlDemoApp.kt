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
import net.akehurst.kotlin.compose.components.tree.TreeView
import net.akehurst.omg.diagram.compose.DiagramFrame
import net.akehurst.kotlin.compose.components.tree.TreeViewNode
import net.akehurst.kotlin.compose.components.tree.TreeViewStateHolder
import net.akehurst.omg.diagram.Framed
import net.akehurst.omg.diagram.Table
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlViewFrame.showView
import net.akehurst.omg.diagram.compose.TableModelView
import net.akehurst.omg.diagram.compose.toCompoundGraphState
import net.akehurst.omg.diagram.compose.toTreeViewNodes
import net.akehurst.omg.diagram.compose.toLadderLayoutState
import net.akehurst.kotlin.compose.layout.ladder.LadderLayoutState
import net.akehurst.kotlin.compose.layout.ladder.LadderLayoutView
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlSequenceViewRules
import net.akehurst.omg.sysml.v2_0.diagrams.compose.SysmlLadderShapeRegistry
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlActionFlowViewRules
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlBrowserGridRules
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlStateTransitionViewRules
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Elements.Element
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlGeneralViewRules
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlInterconnectionViewRules
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlToDiagram
import net.akehurst.omg.sysml.v2_0.diagrams.compose.SysmlShapeRegistry
import net.akehurst.omg.sysml.v2_0.diagrams.compose.SysmlTreeShapes

/**
 * A view of an example: a graph for layout-graph's CompoundGraphLayoutView, a tree for the components TreeView or
 * a table for TableModelView; or the problems that stopped it being made.
 */
class SysmlDemoView(
    val title: String,
    val graph: GraphLayoutCompoundGraphState? = null,
    val problems: List<String> = emptyList(),
    val tree: TreeViewStateHolder? = null,
    val table: Table? = null,
    val ladder: LadderLayoutState? = null,
    /** The frame heading of the view (e.g. "«view» Vehicles : GeneralView"), drawn round trees and tables. */
    val heading: String = "",
    /** The frame (heading and info compartments) drawn round trees and tables; null to draw [heading] alone. */
    val framed: Framed? = null,
) {
    val isMade: Boolean get() = null != graph || null != tree || null != table || null != ladder

    companion object {
        /** the General View of the example's root package */
        fun generalView(example: SysmlExamples.Example) = view(example.title, example, SysmlGeneralViewRules.transform, example.root)

        /** the Interconnection View of the example's subject */
        fun interconnectionView(example: SysmlExamples.Example) = view(example.title, example, SysmlInterconnectionViewRules.transform, example.subject)

        /** the Action Flow View of the example's subject */
        fun actionFlowView(example: SysmlExamples.Example) = view(example.title, example, SysmlActionFlowViewRules.transform, example.subject)

        /** the State Transition View of the example's subject */
        fun stateTransitionView(example: SysmlExamples.Example) = view(example.title, example, SysmlStateTransitionViewRules.transform, example.subject)

        /** the Sequence View of the example's subject */
        fun sequenceView(example: SysmlExamples.Example): SysmlDemoView {
            val res = SysmlToDiagram(example.factory).transform(SysmlSequenceViewRules.transform, listOf(example.subject), { (it as Element)._identity.toString() })
            return when (val l = res.ladders.firstOrNull()) {
                null -> SysmlDemoView(example.title, problems = res.issues.errors.map { it.toString() })
                else -> {
                    example.view?.let { l.showView(it) }
                    SysmlDemoView(example.title, ladder = l.toLadderLayoutState(SysmlLadderShapeRegistry, frame = true), heading = l.frameHeading)
                }
            }
        }

        /** the Browser View (membership tree) of the example's root package */
        fun browserView(example: SysmlExamples.Example): SysmlDemoView {
            val res = SysmlToDiagram(example.factory).transform(SysmlBrowserGridRules.browserView, listOf(example.root), { (it as Element)._identity.toString() })
            return when (val t = res.trees.firstOrNull()) {
                null -> SysmlDemoView("Browser View", problems = res.issues.errors.map { it.toString() })
                else -> SysmlDemoView("Browser View", tree = TreeViewStateHolder().also { h ->
                    val nodes = t.toTreeViewNodes(SysmlTreeShapes)
                    nodes.forEach { expand(it) }
                    h.updateItems(nodes)
                }, heading = t.frameHeading, framed = t.also { f -> example.view?.let { f.showView(it) } })
            }
        }

        /** the Grid View (table of features) of the example's root package */
        fun gridView(example: SysmlExamples.Example): SysmlDemoView {
            val res = SysmlToDiagram(example.factory).transform(SysmlBrowserGridRules.gridView, listOf(example.root), { (it as Element)._identity.toString() })
            return when (val t = res.tables.firstOrNull()) {
                null -> SysmlDemoView("Grid View", problems = res.issues.errors.map { it.toString() })
                else -> SysmlDemoView("Grid View", table = t, heading = t.frameHeading, framed = t.also { f -> example.view?.let { f.showView(it) } })
            }
        }

        /** the demo tree starts fully open */
        private fun expand(node: TreeViewNode) {
            node.expanded = node.hasChildren
            node.children.value.forEach { expand(it) }
        }

        private fun view(title: String, example: SysmlExamples.Example, transform: String, source: Element): SysmlDemoView {
            val res = SysmlToDiagram(example.factory).transform(transform, listOf(source), { (it as Element)._identity.toString() })
            val d = res.diagrams.firstOrNull()?.also { d -> example.view?.let { d.showView(it) } }
            return SysmlDemoView(title, graph = d?.toCompoundGraphState(SysmlShapeRegistry, frame = true), heading = d?.frameHeading ?: "", problems = res.issues.errors.map { it.toString() })
        }

        /** a view of each example */
        fun all(): List<SysmlDemoView> = listOf(
            generalView(SysmlExamples.vehicles()),
            interconnectionView(SysmlExamples.interconnection()),
            actionFlowView(SysmlExamples.actionFlow()),
            stateTransitionView(SysmlExamples.states()),
            sequenceView(SysmlExamples.sequence()),
            browserView(SysmlExamples.vehicles()),
            gridView(SysmlExamples.vehicles()),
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
        val g = view.graph
        when {
            null != view.tree -> FramedView(view, Modifier.fillMaxSize()) { TreeView(stateHolder = view.tree, modifier = Modifier.fillMaxSize()) }
            null != view.table -> FramedView(view, Modifier.fillMaxSize()) { TableModelView(table = view.table, modifier = Modifier.fillMaxSize(), lazy = true) }
            null != view.ladder -> LadderLayoutView(
                state = view.ladder,
                viewState = viewState,
                updateView = { offset: Offset, zoom: Float -> viewState = GraphLayoutViewState(zoom = zoom, offset = offset) },
                modifier = Modifier.fillMaxSize()
            )
            null == g -> view.problems.forEach { Text(it) }
            else -> CompoundGraphLayoutView(
                state = g,
                viewState = viewState,
                updateView = { offset: Offset, zoom: Float -> viewState = GraphLayoutViewState(zoom = zoom, offset = offset) },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/** Draws [content] in the frame of [view]: its [SysmlDemoView.framed] (heading and info compartments), else its heading. */
@Composable
fun FramedView(view: SysmlDemoView, modifier: Modifier = Modifier, content: @Composable () -> Unit) = when (val f = view.framed) {
    null -> DiagramFrame(view.heading, modifier, content = content)
    else -> DiagramFrame(f, modifier, content = content)
}
