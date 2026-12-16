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

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The small symbols drawn before tree items, echoing the diagram shapes. */
enum class TreeIcon {
    /** a package: a folder */
    FOLDER,
    /** a classifier or definition: a rectangle with a name compartment line */
    BOX,
    /** a usage or instance: a rounded rectangle */
    ROUNDED_BOX,
    /** a port: a small square on a line */
    PORT,
    /** an attribute or other structural feature: a small hollow circle */
    FEATURE,
    /** an operation or behaviour: a small filled circle */
    OPERATION,
    /** a relationship: an arrow */
    RELATIONSHIP,
    /** anything else: a dot */
    OTHER
}

/** Draws [icon] in a square of side [size]. */
@Composable
fun TreeIconView(icon: TreeIcon, size: Dp = 14.dp, stroke: Color = DiagramStyle.stroke) =
    Canvas(Modifier.size(size)) { drawTreeIcon(icon, stroke) }

private val folderFill = Color(0xFFF3DFA2)
private val boxFill = Color(0xFFCFE2F3)
private val roundedFill = Color(0xFFD9EAD3)

private fun DrawScope.drawTreeIcon(icon: TreeIcon, stroke: Color) {
    val w = size.width
    val h = size.height
    val line = Stroke(width = 1.2.dp.toPx())
    when (icon) {
        TreeIcon.FOLDER -> {
            val p = Path().apply {
                moveTo(w * 0.05f, h * 0.25f); lineTo(w * 0.4f, h * 0.25f); lineTo(w * 0.48f, h * 0.38f)
                lineTo(w * 0.95f, h * 0.38f); lineTo(w * 0.95f, h * 0.85f); lineTo(w * 0.05f, h * 0.85f); close()
            }
            drawPath(p, folderFill)
            drawPath(p, stroke, style = line)
        }

        TreeIcon.BOX -> {
            val tl = Offset(w * 0.1f, h * 0.2f)
            val sz = Size(w * 0.8f, h * 0.65f)
            drawRect(boxFill, tl, sz)
            drawRect(stroke, tl, sz, style = line)
            drawLine(stroke, Offset(w * 0.1f, h * 0.42f), Offset(w * 0.9f, h * 0.42f), strokeWidth = line.width)
        }

        TreeIcon.ROUNDED_BOX -> {
            val tl = Offset(w * 0.1f, h * 0.2f)
            val sz = Size(w * 0.8f, h * 0.65f)
            val r = CornerRadius(w * 0.2f)
            drawRoundRect(roundedFill, tl, sz, r)
            drawRoundRect(stroke, tl, sz, r, style = line)
        }

        TreeIcon.PORT -> {
            drawLine(stroke, Offset(w * 0.05f, h * 0.5f), Offset(w * 0.95f, h * 0.5f), strokeWidth = line.width)
            val tl = Offset(w * 0.3f, h * 0.3f)
            val sz = Size(w * 0.4f, h * 0.4f)
            drawRect(Color.White, tl, sz)
            drawRect(stroke, tl, sz, style = line)
        }

        TreeIcon.FEATURE -> drawCircle(stroke, radius = w * 0.22f, style = line)
        TreeIcon.OPERATION -> drawCircle(stroke, radius = w * 0.22f)
        TreeIcon.RELATIONSHIP -> {
            drawLine(stroke, Offset(w * 0.1f, h * 0.5f), Offset(w * 0.85f, h * 0.5f), strokeWidth = line.width)
            drawLine(stroke, Offset(w * 0.6f, h * 0.3f), Offset(w * 0.88f, h * 0.5f), strokeWidth = line.width)
            drawLine(stroke, Offset(w * 0.6f, h * 0.7f), Offset(w * 0.88f, h * 0.5f), strokeWidth = line.width)
        }

        TreeIcon.OTHER -> drawCircle(stroke, radius = w * 0.1f)
    }
}
