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

package net.akehurst.omg.sysml.v2_0.diagrams.compose

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import net.akehurst.kotlin.compose.layout.graph.GraphLayoutEdgeContent
import net.akehurst.omg.diagram.compose.LadderShapeRegistry
import net.akehurst.omg.diagram.Operand
import net.akehurst.omg.diagram.Rail
import net.akehurst.omg.diagram.Step
import net.akehurst.omg.diagram.compose.*

/**
 * Draws a SysML v2 Sequence View (SysML 2.0 Part 1, 8.2.3.15): each lifeline's header is its part, a rounded
 * rectangle with «keyword» and 'name : type'; a 'Message' step is a solid line with a filled arrow and its name;
 * a 'Succession' step a dashed line with an open arrow.
 */
object SysmlLadderShapeRegistry : LadderShapeRegistry {

    override fun railHeader(rail: Rail): @Composable () -> Unit = {
        Column(Modifier.diagramOutline(RoundedCornerShape(8.dp), DiagramStyle.stroke, DiagramStyle.fill).padding(horizontal = 4.dp)) {
            NameCompartment(rail.label, rail.keyword, DiagramStyle.stroke)
        }
    }

    override fun stepContent(step: Step): GraphLayoutEdgeContent = when (step.shape) {
        "Message" -> diagramEdge(end = DiagramEdgeSymbols.filledArrow(), middleText = listOf(step.label).filter { it.isNotEmpty() })
        "Succession" -> diagramEdge(end = DiagramEdgeSymbols.openArrow(), dashed = true, middleText = listOf(step.label).filter { it.isNotEmpty() })
        else -> diagramEdge(middleText = listOf("unknown shape '${step.shape}'", step.label))
    }

    override fun fragmentLabel(step: Step): @Composable () -> Unit = { Text(step.label) }

    override fun operandLabel(operand: Operand): (@Composable () -> Unit)? = null
}
