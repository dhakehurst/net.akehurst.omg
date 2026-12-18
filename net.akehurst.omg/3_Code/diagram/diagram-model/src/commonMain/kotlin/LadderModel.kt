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


package net.akehurst.omg.diagram

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * A generic "ladder" diagram, e.g. a sequence diagram: [rail]s side by side (e.g. lifelines), and [step]s drawn from top to bottom
 * across them. Like [Diagram], each element names the shape that draws it.
 */
@Serializable
@SerialName("Ladder")
class Ladder : Framed {

    override var frameKind: String = ""
    override var frameName: String = ""
    override var frameInfoTopRight: List<String> = emptyList()
    override var frameInfoBottomLeft: List<String> = emptyList()
    override var frameInfoBottomRight: List<String> = emptyList()
    /** Shown as the diagram's title. */
    var name: String = ""

    /** The kind of diagram, e.g. 'SequenceDiagram'. */
    var kind: String = ""

    /** The rails (e.g. lifelines), in order from left to right. */
    var rail: List<Rail> = emptyList()

    /** The top level steps, in order from top to bottom. */
    var step: List<Step> = emptyList()

    /** Bars on rails, e.g. UML execution specifications. */
    var bar: List<LadderBar> = emptyList()

    /** Gates on the diagram's frame, where messages enter or leave the diagram. */
    var gate: List<LadderGate> = emptyList()

    /** All steps, including those nested in fragment operands, in order from top to bottom. */
    val allStep: List<Step> get() = step.flatMap { it.allStep }
}

/** A vertical line, with a header (drawn by its shape) at the top. */
@Serializable
@SerialName("Rail")
class Rail : DiagramElement()

/**
 * One row of a ladder. It is either
 * - a message: an arrow from [sourceId] to [targetId] (the same rail for a self message). Each end is a rail, or a
 *   [LadderGate] (on the diagram's frame or on a fragment), or empty: an empty source is a found message, an empty target
 *   a lost message; or
 * - a fragment: a box over the [covered] rails, split into [operand]s that hold their own steps.
 * The [shape] says which, e.g. 'SynchCall', 'Reply' or 'CombinedFragment'.
 */
@Serializable
@SerialName("Step")
class Step : DiagramElement() {
    /** [Rail.id] or [LadderGate.id] the message starts at; empty for a found message. */
    var sourceId: String = ""

    /** [Rail.id] or [LadderGate.id] the message ends at; empty for a lost message. */
    var targetId: String = ""

    /** [Rail.id]s a fragment spans. */
    var covered: List<String> = emptyList()

    /** The parts of a fragment, in order from top to bottom. */
    var operand: List<Operand> = emptyList()

    /** Gates on the edge of a fragment. */
    var gate: List<LadderGate> = emptyList()

    /** True for a found message (no source). */
    val isFound: Boolean get() = operand.isEmpty() && covered.isEmpty() && sourceId.isEmpty()

    /** True for a lost message (no target). */
    val isLost: Boolean get() = operand.isEmpty() && covered.isEmpty() && targetId.isEmpty()

    /** This step and the steps nested in it, in order from top to bottom. */
    val allStep: List<Step> get() = listOf(this) + operand.flatMap { o -> o.step.flatMap { it.allStep } }
}

/** A part of a fragment: an optional guard, and the steps in it. */
@Serializable
@SerialName("Operand")
class Operand {
    var guard: String = ""
    var step: List<Step> = emptyList()
}

/** A bar on rail [railId], from the row of step [startId] to the row of step [finishId]. */
@Serializable
@SerialName("LadderBar")
class LadderBar : DiagramElement() {
    var railId: String = ""
    var startId: String = ""
    var finishId: String = ""
}

/** A point on the edge of the diagram's frame or of a fragment, where a message starts or ends. The label is its name. */
@Serializable
@SerialName("LadderGate")
class LadderGate : DiagramElement()
