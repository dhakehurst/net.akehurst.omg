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


package net.akehurst.omg.uml.v2_5_1.diagrams

import net.akehurst.omg.diagram.ModelToDiagram
import net.akehurst.omg.uml.v2_5_1.agl.types.UMLTypesDomain
import net.akehurst.omg.uml.v2_5_1.api.UML.Classification.Operation
import net.akehurst.omg.uml.v2_5_1.api.UML.Classification.ParameterDirectionKind
import net.akehurst.omg.uml.v2_5_1.api.UML.CommonStructure.MultiplicityElement
import net.akehurst.omg.uml.v2_5_1.api.UML.CommonStructure.NamedElement
import net.akehurst.omg.uml.v2_5_1.api.UML.CommonStructure.VisibilityKind
import net.akehurst.omg.uml.v2_5_1.api.UML.CommonBehavior.AnyReceiveEvent
import net.akehurst.omg.uml.v2_5_1.api.UML.CommonBehavior.Behavior
import net.akehurst.omg.uml.v2_5_1.api.UML.CommonBehavior.CallEvent
import net.akehurst.omg.uml.v2_5_1.api.UML.CommonBehavior.ChangeEvent
import net.akehurst.omg.uml.v2_5_1.api.UML.CommonBehavior.SignalEvent
import net.akehurst.omg.uml.v2_5_1.api.UML.CommonBehavior.TimeEvent
import net.akehurst.omg.uml.v2_5_1.api.UML.CommonBehavior.Trigger
import net.akehurst.omg.uml.v2_5_1.api.UML.CommonStructure.Constraint
import net.akehurst.omg.uml.v2_5_1.api.UML.Interactions.CombinedFragment
import net.akehurst.omg.uml.v2_5_1.api.UML.Interactions.InteractionFragment
import net.akehurst.omg.uml.v2_5_1.api.UML.Interactions.Lifeline
import net.akehurst.omg.uml.v2_5_1.api.UML.Interactions.Message
import net.akehurst.omg.uml.v2_5_1.api.UML.Interactions.MessageOccurrenceSpecification
import net.akehurst.omg.uml.v2_5_1.api.UML.StateMachines.Pseudostate
import net.akehurst.omg.uml.v2_5_1.api.UML.UseCases.Extend
import net.akehurst.omg.uml.v2_5_1.api.UML.StateMachines.PseudostateKind
import net.akehurst.omg.uml.v2_5_1.api.UML.StateMachines.State
import net.akehurst.omg.uml.v2_5_1.api.UML.StateMachines.Transition
import net.akehurst.omg.uml.v2_5_1.api.UML.StateMachines.TransitionKind
import net.akehurst.omg.uml.v2_5_1.api.UML.Values.Duration
import net.akehurst.omg.uml.v2_5_1.api.UML.Classification.InstanceValue
import net.akehurst.omg.uml.v2_5_1.api.UML.Values.LiteralBoolean
import net.akehurst.omg.uml.v2_5_1.api.UML.Values.LiteralInteger
import net.akehurst.omg.uml.v2_5_1.api.UML.Values.LiteralReal
import net.akehurst.omg.uml.v2_5_1.api.UML.Values.LiteralString
import net.akehurst.omg.uml.v2_5_1.api.UML.Values.LiteralUnlimitedNatural
import net.akehurst.omg.uml.v2_5_1.api.UML.Values.OpaqueExpression
import net.akehurst.omg.uml.v2_5_1.api.UML.Values.TimeExpression
import net.akehurst.omg.uml.v2_5_1.api.UML.Values.ValueSpecification
import net.akehurst.omg.uml.v2_5_1.api.UML_ModelFactory

/**
 * Runs an agl-m2m transform from UML model elements (domain 'uml') to the generic diagram models (domain 'dgm'),
 * see [ModelToDiagram].
 *
 * Besides `diagramId`, the UML types get these properties for the transforms to use:
 * - `visibilitySymbol` on NamedElement: '+', '-', '#', '~' or '';
 * - `multiplicityText` on MultiplicityElement: e.g. '[0..1]', '[*]', '[2..5]', or '' for 1..1;
 * - `signatureText` on Operation: '(name : Type, ...)' followed by ' : ReturnType' if there is one;
 * - `pseudostateShape` on Pseudostate: the shape name for its kind, e.g. 'Initial', 'Choice', 'ShallowHistory';
 * - `transitionText` on Transition: 'trigger, ... [guard] / effect' (UML 14.2.4.9), and `kindText`: its kind;
 * - `communicationText` on Message: for the first message from one lifeline to another (in the order the messages are
 *   sent), the numbered messages between the two lifelines in that direction, one per line ('1: name'); '' for the others;
 * - `noteText` on Constraint: the text of its note; for the condition of an Extend 'Condition: {...}' and
 *   'extension point: ...' on two lines (UML 18.1.4), else '{specification}';
 * - `internalText` on State (a list): 'entry / b', 'do / b', 'exit / b', the internal transitions and the deferred triggers.
 */
class UmlToDiagram(factory: UML_ModelFactory) : ModelToDiagram(
    UMLTypesDomain(factory).types, listOf("UML"), "UML.CommonStructure" to "Element", "uml"
) {

    init {
        addTextProperty("UML.CommonStructure", "NamedElement", "visibilitySymbol", "the visibility as a symbol") { e -> visibilitySymbol(e as NamedElement) }
        addTextProperty("UML.CommonStructure", "MultiplicityElement", "multiplicityText", "the multiplicity as text") { e -> multiplicityText(e as MultiplicityElement) }
        addTextProperty("UML.Classification", "Operation", "signatureText", "the parameters and return type as text") { e -> signatureText(e as Operation) }
        addTextProperty("UML.StateMachines", "Pseudostate", "pseudostateShape", "the shape name for the kind of pseudostate") { e -> pseudostateShape(e as Pseudostate) }
        addTextProperty("UML.StateMachines", "Transition", "transitionText", "the triggers, guard and effect as text") { e -> transitionText(e as Transition) }
        addTextProperty("UML.StateMachines", "Transition", "kindText", "the kind: 'external', 'internal' or 'local'") { e -> (e as Transition).kind?.name ?: "external" }
        addTextProperty("UML.Interactions", "Message", "communicationText", "the numbered messages from its sender to its receiver lifeline, on the first of them") { e -> communicationText(e as Message) }
        addTextProperty("UML.CommonStructure", "Constraint", "noteText", "the text of the constraint's note") { e -> noteText(e as Constraint) }
        addTextListProperty("UML.StateMachines", "State", "internalText", "the entry, do and exit behaviors, internal transitions and deferred triggers") { e -> internalText(e as State) }
    }

    /** the lifeline that sends ([send] true) or receives a message, if that end is on a lifeline */
    private fun lifelineOf(m: Message, send: Boolean): Lifeline? =
        ((if (send) m.sendEvent else m.receiveEvent) as? MessageOccurrenceSpecification)?.coveredSet?.firstOrNull()

    /** the messages of an interaction in the order they are sent (the order of their send events, operands included) */
    private fun messagesInOrder(m: Message): List<Message> {
        val interaction = m.interaction ?: return listOf(m)
        fun walk(fragments: Collection<InteractionFragment>): List<Message> = fragments.flatMap { f ->
            when (f) {
                is CombinedFragment -> walk(f.operandOrderedSet.flatMap { it.fragmentOrderedSet })
                is MessageOccurrenceSpecification -> f.message?.takeIf { it.sendEvent === f }?.let { listOf(it) } ?: emptyList()
                else -> emptyList()
            }
        }
        return walk(interaction.fragmentOrderedSet)
    }

    private fun communicationText(m: Message): String {
        val from = lifelineOf(m, true) ?: return ""
        val to = lifelineOf(m, false) ?: return ""
        val ordered = messagesInOrder(m)
        val same = ordered.withIndex().filter { (_, x) -> lifelineOf(x, true) === from && lifelineOf(x, false) === to }
        return if (same.firstOrNull()?.value === m) same.joinToString("\n") { (i, x) -> "${i + 1}: ${x.name.orEmpty()}" } else ""
    }

    private fun pseudostateShape(p: Pseudostate): String = when (p.kind) {
        PseudostateKind.initial, null -> "Initial"
        PseudostateKind.deepHistory -> "DeepHistory"
        PseudostateKind.shallowHistory -> "ShallowHistory"
        PseudostateKind.join -> "Join"
        PseudostateKind.fork -> "Fork"
        PseudostateKind.junction -> "Junction"
        PseudostateKind.choice -> "Choice"
        PseudostateKind.entryPoint -> "EntryPoint"
        PseudostateKind.exitPoint -> "ExitPoint"
        PseudostateKind.terminate -> "Terminate"
    }

    private fun valueText(v: ValueSpecification?): String = when (v) {
        null -> ""
        is LiteralString -> v.value.orEmpty()
        is LiteralInteger -> v.value?.toString().orEmpty()
        is LiteralUnlimitedNatural -> v.value?.let { if (it < 0) "*" else it.toString() }.orEmpty()
        is LiteralReal -> v.value?.toString().orEmpty()
        is LiteralBoolean -> v.value?.toString().orEmpty()
        is OpaqueExpression -> v.bodyList.firstOrNull() ?: v.name.orEmpty()
        is TimeExpression -> v.expr?.let { valueText(it) } ?: v.name.orEmpty()
        is Duration -> v.expr?.let { valueText(it) } ?: v.name.orEmpty()
        is InstanceValue -> v.instance?.name.orEmpty()
        else -> v.name.orEmpty()
    }

    private fun constraintText(c: Constraint?): String = c?.let { valueText(it.specification).ifEmpty { it.name.orEmpty() } }.orEmpty()

    private fun noteText(c: Constraint): String = when (val owner = c.owner) {
        is Extend -> "Condition: {${constraintText(c)}}" +
            owner.extensionLocationOrderedSet.mapNotNull { it.name }.takeIf { it.isNotEmpty() }?.let { "\nextension point: ${it.joinToString(", ")}" }.orEmpty()
        else -> "{${constraintText(c)}}"
    }

    private fun triggerText(t: Trigger): String = when (val ev = t.event) {
        is SignalEvent -> ev.signal?.name ?: t.name.orEmpty()
        is CallEvent -> ev.operation?.name ?: t.name.orEmpty()
        is ChangeEvent -> "when " + valueText(ev.changeExpression)
        is TimeEvent -> (if (ev.isRelative == true) "after " else "at ") + valueText(ev.when_)
        is AnyReceiveEvent -> "all"
        else -> t.name ?: ev?.name.orEmpty()
    }

    private fun behaviorText(b: Behavior?): String = b?.name.orEmpty()

    private fun transitionText(t: Transition): String {
        val triggers = t.triggerSet.joinToString(", ") { triggerText(it) }
        val guard = constraintText(t.guard)
        val effect = behaviorText(t.effect)
        return listOfNotNull(
            triggers.ifEmpty { null },
            guard.ifEmpty { null }?.let { "[$it]" },
            effect.ifEmpty { null }?.let { "/ $it" },
        ).joinToString(" ")
    }

    private fun internalText(s: State): List<String> = buildList {
        s.entry?.let { add("entry / ${behaviorText(it)}") }
        s.doActivity?.let { add("do / ${behaviorText(it)}") }
        s.exit?.let { add("exit / ${behaviorText(it)}") }
        s.outgoingSet.filter { it.kind == TransitionKind.internal }.forEach { add(transitionText(it)) }
        s.deferrableTriggerSet.forEach { add(triggerText(it) + " / defer") }
    }

    private fun visibilitySymbol(e: NamedElement): String = when (e.visibility) {
        VisibilityKind.public -> "+"
        VisibilityKind.private -> "-"
        VisibilityKind.protected -> "#"
        VisibilityKind.package_ -> "~"
        null -> ""
    }

    private fun multiplicityText(e: MultiplicityElement): String {
        val lower = e.lower ?: 1L
        val upper = e.upper ?: 1L
        val u = if (upper < 0) "*" else upper.toString()
        return when {
            lower == 1L && upper == 1L -> ""
            lower == 0L && upper < 0 -> "[*]"
            lower == upper -> "[$u]"
            else -> "[$lower..$u]"
        }
    }

    private fun signatureText(op: Operation): String {
        val params = op.ownedParameterOrderedSet.filter { it.direction != ParameterDirectionKind.return_ }
            .joinToString(", ") { p -> p.name.orEmpty() + (p.type?.let { " : ${it.name.orEmpty()}" } ?: "") + multiplicityText(p) }
        val ret = op.ownedParameterOrderedSet.firstOrNull { it.direction == ParameterDirectionKind.return_ }?.type?.name
        return "($params)" + (ret?.let { " : $it" } ?: "")
    }
}
