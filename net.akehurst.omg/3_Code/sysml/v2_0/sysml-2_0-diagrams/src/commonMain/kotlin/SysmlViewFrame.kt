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


package net.akehurst.omg.sysml.v2_0.diagrams

import net.akehurst.omg.diagram.FrameCorner
import net.akehurst.omg.diagram.Framed
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Features.Feature
import net.akehurst.omg.sysml.v2_0.api.KerML.Core.Types.FeatureMembership
import net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Expressions.FeatureChainExpression
import net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Expressions.FeatureReferenceExpression
import net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Expressions.LiteralBoolean
import net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Expressions.LiteralInfinity
import net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Expressions.LiteralInteger
import net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Expressions.LiteralRational
import net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Expressions.LiteralString
import net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Expressions.MetadataAccessExpression
import net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Expressions.NullExpression
import net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Expressions.OperatorExpression
import net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Functions.Expression
import net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Metadata.MetadataFeature
import net.akehurst.omg.sysml.v2_0.api.KerML.Kernel.Packages.ElementFilterMembership
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Annotations.AnnotatingElement
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Annotations.Comment
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Annotations.Documentation
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Annotations.TextualRepresentation
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Elements.Element
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.Views.MembershipExpose
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.Views.NamespaceExpose
import net.akehurst.omg.sysml.v2_0.api.SysML.Systems.Views.ViewUsage

/**
 * The view-frame of a SysML v2 view (SysML 2.0, 8.2.3.26 framed-view): the heading `«view» name : ViewDefinition` and the
 * info compartments (`view-frame-info-contents = Expose? ElementFilterMember? AnnotatingElement*`) in the frame's other
 * corners. Each piece of info is written as in the textual notation, e.g. `expose Vehicles::**`,
 * `filter @Safety`, `doc /* The vehicle's parts. */`, `@Approved`.
 *
 * SysML does not say which corner holds what; [Placement] chooses it, by default the expose and filter top right,
 * comments and documentation bottom left, metadata bottom right.
 */
object SysmlViewFrame {

    /** Which corner each kind of info goes in. */
    data class Placement(
        val expose: FrameCorner = FrameCorner.TOP_RIGHT,
        val filter: FrameCorner = FrameCorner.TOP_RIGHT,
        /** Comments, documentation and textual representations. */
        val comment: FrameCorner = FrameCorner.BOTTOM_LEFT,
        /** Metadata features, e.g. `@Approved`. */
        val metadata: FrameCorner = FrameCorner.BOTTOM_RIGHT,
    )

    /** The info of a view, as lines of text in the textual notation. */
    data class Info(
        val expose: List<String>,
        val filter: List<String>,
        val comment: List<String>,
        val metadata: List<String>,
    ) {
        /** The lines in [corner] when placed by [placement], in the order expose, filter, comments, metadata. */
        fun linesIn(corner: FrameCorner, placement: Placement = Placement()): List<String> =
            listOf(placement.expose to expose, placement.filter to filter, placement.comment to comment, placement.metadata to metadata)
                .filter { it.first == corner }
                .flatMap { it.second }
    }

    /**
     * The heading name of [view]'s frame: its name and the name of its view definition; [definition] when it has none
     * (if not null).
     */
    fun frameName(view: ViewUsage, definition: String? = null): String {
        val def = runCatching { view.viewDefinition }.getOrNull()?.let { it.name ?: it.qualifiedName } ?: definition
        return listOfNotNull(view.name ?: "", def).joinToString(" : ")
    }

    /** The info of [view]: its exposes, filters and owned annotating elements, in the order it owns them. */
    fun infoOf(view: ViewUsage): Info {
        val rels = view.ownedRelationshipOrderedSet.toList()
        val expose = rels.mapNotNull { r ->
            when (r) {
                is MembershipExpose -> "expose " + nameOf(r.importedMembership.memberElement) + (if (r.isRecursive == true) "::**" else "")
                is NamespaceExpose -> "expose " + nameOf(r.importedNamespace) + (if (r.isRecursive == true) "::*::**" else "::*")
                else -> null
            }
        }
        val filter = rels.filterIsInstance<ElementFilterMembership>().map { "filter " + expressionText(it.condition) }
        val annotating = rels.flatMap { it.ownedRelatedElementOrderedSet.toList() }.filterIsInstance<AnnotatingElement>()
        val comment = annotating.filter { it !is MetadataFeature }.flatMap { annotatingText(it) }
        val metadata = annotating.filterIsInstance<MetadataFeature>().map { metadataText(it) }
        return Info(expose, filter, comment, metadata)
    }

    /**
     * Shows [view] on this frame: the heading `«view» name : ViewDefinition` and the info compartments, placed by
     * [placement]. A view without a view definition keeps the one already in the heading (e.g. the 'GeneralView' put
     * there by the rules that made the diagram). Returns this frame.
     */
    fun <F : Framed> F.showView(view: ViewUsage, placement: Placement = Placement()): F {
        val info = infoOf(view)
        val currentDefinition = frameName.substringAfter(" : ", "").ifEmpty { null }
        frameKind = "«view»"
        frameName = frameName(view, currentDefinition)
        frameInfoTopRight = info.linesIn(FrameCorner.TOP_RIGHT, placement)
        frameInfoBottomLeft = info.linesIn(FrameCorner.BOTTOM_LEFT, placement)
        frameInfoBottomRight = info.linesIn(FrameCorner.BOTTOM_RIGHT, placement)
        return this
    }

    /** A comment, documentation or textual representation as in the textual notation, one entry per line of its body. */
    fun annotatingText(e: AnnotatingElement): List<String> {
        val (prefix, body) = when (e) {
            is Documentation -> listOfNotNull("doc", e.declaredName).joinToString(" ") to e.body
            is Comment -> (e.declaredName?.let { "comment $it" } ?: "") to e.body
            is TextualRepresentation -> listOfNotNull("rep", e.declaredName, "language \"${e.language}\"").joinToString(" ") to e.body
            else -> (e.declaredName ?: "") to ""
        }
        val lines = body.trim().lines().map { it.trim() }.filter { it.isNotEmpty() }
        return when {
            lines.isEmpty() -> listOf(prefix).filter { it.isNotEmpty() }
            lines.size == 1 -> listOf(listOf(prefix, "/* ${lines[0]} */").filter { it.isNotEmpty() }.joinToString(" "))
            else -> listOf(listOf(prefix, "/* ${lines.first()}").filter { it.isNotEmpty() }.joinToString(" ")) +
                lines.drop(1).dropLast(1).map { " * $it" } + " * ${lines.last()} */"
        }
    }

    /** A metadata feature in its short form, `@Type`, or `@name : Type` when it is named. */
    fun metadataText(m: MetadataFeature): String {
        val type = m.ownedTypingOrderedSet.firstOrNull()?.let { nameOf(it.type) } ?: m.metaclass?.let { nameOf(it) } ?: ""
        return "@" + listOfNotNull(m.declaredName, type.ifEmpty { null }).joinToString(" : ")
    }

    /**
     * An expression as in the textual notation, for the common cases: literals, feature references, metadata access,
     * feature chains and operator expressions (with their operands, or the types they test, such as `@Safety` or
     * `istype PartUsage`). An expression it cannot write is shown by its name, else as `…`.
     */
    fun expressionText(e: Expression): String = when (e) {
        is LiteralString -> "\"${e.value ?: ""}\""
        is LiteralBoolean -> e.value.toString()
        is LiteralInteger -> e.value.toString()
        is LiteralRational -> e.value.toString()
        is LiteralInfinity -> "*"
        is NullExpression -> "null"
        is MetadataAccessExpression -> nameOf(e.referencedElement) + ".metadata"
        is FeatureReferenceExpression -> nameOf(e.referent)
        is FeatureChainExpression -> operandTexts(e).firstOrNull().orEmpty() + "." + nameOf(e.targetFeature)
        is OperatorExpression -> operatorText(e.operator ?: "", operandTexts(e))
        else -> e.name ?: "…"
    }

    private fun operatorText(op: String, operands: List<String>): String = when {
        operands.isEmpty() -> op
        // a classification test without an explicit operand tests the element being filtered, e.g. '@Safety'
        operands.size == 1 && op in classificationOperators -> "$op ${operands[0]}".replace("@ ", "@")
        operands.size == 1 -> if (op.all { it.isLetter() }) "$op ${operands[0]}" else "$op${operands[0]}"
        op == "if" && operands.size == 3 -> "if ${operands[0]} ? ${operands[1]} else ${operands[2]}"
        op == "[" && operands.size == 2 -> "${operands[0]}[${operands[1]}]"
        else -> operands.joinToString(" $op ") { if (' ' in it && !it.startsWith("@")) "($it)" else it }
    }

    private val classificationOperators = setOf("@", "@@", "istype", "hastype", "as", "meta")

    /**
     * The operands of an operator expression, in order: each owned input feature written as the expression it owns
     * or is bound to, else as the name of its type (a type reference, as in `@Safety`). An implicit `self` operand is
     * left out.
     */
    private fun operandTexts(e: Expression): List<String> =
        e.ownedRelationshipOrderedSet.filterIsInstance<FeatureMembership>().mapNotNull { m ->
            val f = m.ownedMemberFeature
            when {
                f is Expression -> expressionText(f).takeUnless { f is FeatureReferenceExpression && nameOf(f.referent) == "self" }
                null != f.valuation -> f.valuation?.value?.let { expressionText(it) }
                f.ownedTypingOrderedSet.isNotEmpty() -> nameOf(f.ownedTypingOrderedSet.first().type)
                else -> null
            }
        }.filter { it != "self" }

    private fun nameOf(e: Element): String = runCatching { e.qualifiedName }.getOrNull() ?: e.name ?: e.declaredName ?: ""
}
