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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp

/**
 * Shapes for UML interaction overview diagrams (UML 2.5.1, 17.10): an activity diagram whose nodes are
 * interactions or interaction uses. The control nodes and flows are those of [ActivityDiagram].
 */
object InteractionOverviewDiagram : BehaviorDiagram {

    /** The name tag at the top left of a frame: a rectangle with its lower right corner cut off. */
    private val tagShape = GenericShape { size, _ ->
        val cut = size.height * 0.5f
        moveTo(0f, 0f)
        lineTo(size.width, 0f)
        lineTo(size.width, size.height - cut)
        lineTo(size.width - cut, size.height)
        lineTo(0f, size.height)
        close()
    }

    /**
     * An InteractionUse (here a CallBehaviorAction that calls an Interaction) is shown as a frame with the operator
     * 'ref' in its tag and the name of the interaction used in the middle (17.4.4).
     */
    @Composable
    fun InteractionUseView(name: String, stroke: Color = DiagramStyle.stroke, fill: Color = DiagramStyle.fill) =
        Column(Modifier.diagramNode().diagramOutline(RectangleShape, stroke, fill)) {
            Box(Modifier.diagramOutline(tagShape, stroke, fill).padding(start = 4.dp, end = 10.dp, top = 1.dp, bottom = 1.dp)) {
                DiagramText("ref", stroke = stroke, bold = true)
            }
            Box(Modifier.align(Alignment.CenterHorizontally).padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 8.dp)) {
                DiagramText(name, stroke = stroke)
            }
        }
}
