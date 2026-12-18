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


package net.akehurst.omg.diagram.compose

import net.akehurst.omg.diagram.Diagram
import net.akehurst.omg.diagram.FrameCorner
import net.akehurst.omg.diagram.Ladder
import net.akehurst.omg.diagram.LadderBar
import net.akehurst.omg.diagram.Operand
import net.akehurst.omg.diagram.Rail
import net.akehurst.omg.diagram.Step
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextAlign
import net.akehurst.kotlin.compose.layout.graph.EdgeContentPosition
import net.akehurst.kotlin.compose.layout.graph.GraphLayoutEdgeContent
import net.akehurst.kotlin.compose.layout.graph.GraphLayoutEdgeText
import net.akehurst.kotlin.compose.layout.ladder.LadderRungEnd
import net.akehurst.kotlin.compose.layout.ladder.LadderFrameCorner
import net.akehurst.kotlin.compose.layout.ladder.LadderSide
import net.akehurst.kotlin.compose.layout.ladder.LadderBarEnd
import net.akehurst.kotlin.compose.layout.ladder.LadderBarStart
import net.akehurst.kotlin.compose.layout.ladder.LadderEvent
import net.akehurst.kotlin.compose.layout.ladder.LadderGroup
import net.akehurst.kotlin.compose.layout.ladder.LadderGroupPart
import net.akehurst.kotlin.compose.layout.ladder.LadderLayoutState
import net.akehurst.kotlin.compose.layout.ladder.LadderModel
import net.akehurst.kotlin.compose.layout.ladder.LadderRail
import net.akehurst.kotlin.compose.layout.ladder.LadderRung

/**
 * Draws the elements of a [Ladder] by their shape names, like [ShapeRegistry] does for a [Diagram].
 */
interface LadderShapeRegistry {
    /** The header at the top of a rail. */
    fun railHeader(rail: Rail): @Composable () -> Unit

    /** How a message step is drawn. */
    fun stepContent(step: Step): GraphLayoutEdgeContent

    /** The label in the tab of a fragment step. */
    fun fragmentLabel(step: Step): @Composable () -> Unit

    /** The label of an operand of a fragment, or null for none. */
    fun operandLabel(operand: Operand): (@Composable () -> Unit)?
}

/** The id given to the [index]th operand of fragment [step] (operands have no id of their own). */
fun operandId(step: Step, index: Int) = "${step.id}#$index"

/**
 * Converts this ladder for the ladder view of layout-graph (LadderLayoutView).
 * A step with operands becomes a group; any other step a rung. A bar starts after the step [LadderBar.startId]
 * and ends after the step [LadderBar.finishId].
 * With [frame] true and a [Ladder.frameHeading], the view draws the diagram's frame with the heading in its tab, and the
 * ladder's frame info compartments ([net.akehurst.omg.diagram.Framed.frameInfo]) in tabs at the other corners.
 *
 * A message end on a gate of the ladder ends on the frame, on the side nearer the rail at the message's other end;
 * one on a gate of a fragment ends on that side of the fragment. The gate's name is drawn by that end.
 * A found message starts at a point left of its rail, a lost message ends at a point right of its rail
 * (the shapes draw the dots, see [Step.isFound] / [Step.isLost]).
 */
fun Ladder.toLadderLayoutState(shapes: LadderShapeRegistry, stateId: String = name, frame: Boolean = false): LadderLayoutState {
    val railIndex = rail.mapIndexed { i, r -> r.id to i }.toMap()
    val frameGates = gate.associateBy { it.id }
    val fragmentOfGate = allStep.flatMap { s -> s.gate.map { it.id to s } }.toMap()
    val gateLabel = (gate + allStep.flatMap { it.gate }).associate { it.id to it.label }

    /** LEFT when [railId] is in the left half of [rails] (of the ladder, or of a fragment; the middle one counts as left). */
    fun sideOf(railId: String, rails: List<String>): LadderSide =
        if (rails.indexOf(railId) * 2 < rails.size) LadderSide.LEFT else LadderSide.RIGHT

    fun end(id: String, otherRail: String, isSource: Boolean): LadderRungEnd = when {
        id in railIndex -> LadderRungEnd.Rail(id)
        id in frameGates -> LadderRungEnd.Frame(sideOf(otherRail, rail.map { it.id }))
        id in fragmentOfGate -> fragmentOfGate.getValue(id).let { f -> LadderRungEnd.Group(f.id, sideOf(otherRail, f.covered)) }
        id.isEmpty() -> LadderRungEnd.Free(if (isSource) LadderSide.LEFT else LadderSide.RIGHT)
        else -> LadderRungEnd.Rail(id) // unknown: reported by the layout's validation
    }

    val barsStartingAfter = bar.groupBy { it.startId }
    val barsEndingAfter = bar.groupBy { it.finishId }

    fun events(steps: List<Step>): List<LadderEvent> = steps.flatMap { s ->
        val e: LadderEvent = when {
            s.operand.isNotEmpty() || s.covered.isNotEmpty() -> LadderGroup(
                id = s.id,
                rails = s.covered,
                parts = s.operand.mapIndexed { i, o -> LadderGroupPart(operandId(s, i), events(o.step)) }
            )

            else -> LadderRung(s.id, end(s.sourceId, s.targetId, true), end(s.targetId, s.sourceId, false))
        }
        listOf(e) +
                barsEndingAfter[s.id].orEmpty().map { LadderBarEnd(it.id) } +
                barsStartingAfter[s.id].orEmpty().map { LadderBarStart(it.id, it.railId) }
    }

    val state = LadderLayoutState(stateId, LadderModel(rail.map { LadderRail(it.id) }, events(step)))
    rail.forEach { state.addRailHeader(it.id, shapes.railHeader(it)) }
    if (frame && frameHeading.isNotEmpty()) {
        val heading = frameHeading
        state.addFrameLabel { DiagramText(heading, bold = true) }
        listOf(
            FrameCorner.TOP_RIGHT to LadderFrameCorner.TOP_RIGHT,
            FrameCorner.BOTTOM_LEFT to LadderFrameCorner.BOTTOM_LEFT,
            FrameCorner.BOTTOM_RIGHT to LadderFrameCorner.BOTTOM_RIGHT,
        ).forEach { (c, lc) ->
            val lines = frameInfo(c)
            if (lines.isNotEmpty()) state.addFrameInfo(lc) { DiagramText(lines.joinToString("\n"), textAlign = TextAlign.Start) }
        }
    }
    allStep.forEach { s ->
        when {
            s.operand.isNotEmpty() || s.covered.isNotEmpty() -> {
                state.addGroupLabel(s.id, shapes.fragmentLabel(s))
                s.operand.forEachIndexed { i, o -> shapes.operandLabel(o)?.let { state.addGroupPartLabel(operandId(s, i), it) } }
            }

            else -> {
                val content = shapes.stepContent(s)
                val gateTexts = listOfNotNull(
                    gateLabel[s.sourceId]?.takeIf { it.isNotEmpty() }?.let { GraphLayoutEdgeText(EdgeContentPosition.START) { DiagramText(it) } },
                    gateLabel[s.targetId]?.takeIf { it.isNotEmpty() }?.let { GraphLayoutEdgeText(EdgeContentPosition.END) { DiagramText(it) } },
                )
                state.addRungContent(s.id, content.copy(texts = content.texts + gateTexts))
            }
        }
    }
    return state
}
