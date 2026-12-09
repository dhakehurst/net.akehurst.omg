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


package net.akehurst.omg.uml.v2_5_1.diagrams.compose

import net.akehurst.omg.diagram.compose.*

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import net.akehurst.kotlin.compose.layout.graph.GraphLayoutEdgeContent

/**
 * Shapes for UML communication diagrams (UML 2.5.1, 17.9).
 */
object CommunicationDiagram : BehaviorDiagram {

    /** A Lifeline is shown as a rectangle containing 'name : Type'. */
    @Composable
    fun LifelineView(name: String, stroke: Color = DiagramStyle.stroke, fill: Color = DiagramStyle.fill) = Column(
        Modifier.diagramNode().diagramOutline(RectangleShape, stroke, fill).padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        DiagramText(name, stroke = stroke, bold = true)
    }

    /**
     * The messages sent from one lifeline to another: a line with an arrowhead at the receiver, labelled near the
     * receiver with the numbered messages ([messages], one per line). UML draws one line per pair of lifelines and a
     * small arrow beside each message; here each direction has its own line.
     */
    fun MessageLinkEdge(messages: String, stroke: Color = DiagramStyle.stroke): GraphLayoutEdgeContent =
        diagramEdge(end = DiagramEdgeSymbols.openArrow(stroke), endText = messages.split('\n'), stroke = stroke)
}
