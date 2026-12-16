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

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import net.akehurst.omg.diagram.Document
import net.akehurst.omg.diagram.Paragraph
import net.akehurst.omg.diagram.TextRun
import net.akehurst.omg.diagram.TextStyle
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The link and code colours of [DocumentModelView] and [LazyDocumentModelView] come from the `MaterialTheme`, so a
 * document with a `ref` run, an `href` run and a CODE run can be read in a dark theme.
 * The images are written to <tmpdir>/document-view-colors/.
 */
class test_DocumentModelViewColors {

    private val out = File(System.getProperty("java.io.tmpdir"), "document-view-colors").also { it.mkdirs() }

    private fun run(text: String, init: TextRun.() -> Unit = {}) = TextRun().also { it.text = text; it.init() }
    private fun para(vararg runs: TextRun) = Paragraph().also { it.run = runs.toList() }
    private val refRun = run("WWWWWWWWWW") { ref = "e1" }
    private val hrefRun = run("WWWWWWWWWW") { href = "https://example.org" }
    private val codeRun = run("WWWWWWWWWW") { style = setOf(TextStyle.CODE) }
    private fun document(vararg runs: TextRun) = Document().also { d -> d.block = runs.map { para(it) } }

    private fun Image.bitmap(): Bitmap = Bitmap.makeFromImage(this)
    private fun Image.save(name: String) = File(out, name).writeBytes(encodeToData(EncodedImageFormat.PNG)!!.bytes)
    private fun Bitmap.colors(): Set<Int> = buildSet { for (y in 0 until height) for (x in 0 until width) add(getColor(x, y)) }
    private fun distance(a: Color, b: Color) = max(abs(a.red - b.red), max(abs(a.green - b.green), abs(a.blue - b.blue)))
    private fun Set<Int>.hasNear(c: Color, tolerance: Float = 0.06f) = any { distance(Color(it), c) < tolerance }

    /** WCAG contrast ratio of two colours. */
    private fun contrast(a: Color, b: Color): Float {
        val la = a.luminance() + 0.05f
        val lb = b.luminance() + 0.05f
        return max(la, lb) / min(la, lb)
    }

    /** The colours of the pixels of [content] drawn in a [scheme] Surface, at density 2 so glyphs have solid pixels. */
    private fun render(scheme: ColorScheme, name: String, content: @Composable () -> Unit): Set<Int> =
        ImageComposeScene(500, 300, Density(2f)) {
            MaterialTheme(colorScheme = scheme) { Surface(Modifier.fillMaxSize()) { content() } }
        }.use { scene ->
            val img = scene.render()
            img.save("$name.png")
            img.bitmap().colors()
        }

    private fun checkLink(scheme: ColorScheme, name: String, run: TextRun, lazy: Boolean = false) {
        val colors = render(scheme, name) { if (lazy) LazyDocumentModelView(document(run)) else DocumentModelView(document(run)) }
        assertTrue(colors.hasNear(scheme.primary), "$name: the link is drawn in primary ${scheme.primary}")
        assertFalse(colors.hasNear(Color(0xFF1A4FA0), 0.02f), "$name: no fixed dark blue")
        assertTrue(contrast(scheme.primary, scheme.surface) > 4.5f, "$name: the link can be read on the surface")
    }

    private fun checkCode(scheme: ColorScheme, name: String, lazy: Boolean = false) {
        val colors = render(scheme, name) { if (lazy) LazyDocumentModelView(document(codeRun)) else DocumentModelView(document(codeRun)) }
        assertTrue(scheme.surfaceVariant.toArgb() in colors, "$name: the code background is surfaceVariant")
        assertTrue(colors.hasNear(scheme.onSurfaceVariant), "$name: the code text is onSurfaceVariant")
        assertFalse(Color(0xFFF0F0F0).toArgb() in colors, "$name: no fixed light grey background")
        assertTrue(contrast(scheme.onSurfaceVariant, scheme.surfaceVariant) > 4.5f, "$name: the code can be read")
    }

    @Test
    fun ref_run_in_a_dark_theme() = checkLink(darkColorScheme(), "dark-ref", refRun)

    @Test
    fun href_run_in_a_dark_theme() = checkLink(darkColorScheme(), "dark-href", hrefRun)

    @Test
    fun code_run_in_a_dark_theme() = checkCode(darkColorScheme(), "dark-code")

    @Test
    fun runs_in_a_light_theme() {
        checkLink(lightColorScheme(), "light-ref", refRun)
        checkLink(lightColorScheme(), "light-href", hrefRun)
        checkCode(lightColorScheme(), "light-code")
    }

    @Test
    fun lazy_view_in_a_dark_theme() {
        checkLink(darkColorScheme(), "dark-lazy-ref", refRun, lazy = true)
        checkLink(darkColorScheme(), "dark-lazy-href", hrefRun, lazy = true)
        checkCode(darkColorScheme(), "dark-lazy-code", lazy = true)
    }

    @Test
    fun all_three_runs_in_one_dark_document() {
        val scheme = darkColorScheme()
        val colors = render(scheme, "dark-all") { DocumentModelView(document(refRun, hrefRun, codeRun)) }
        assertTrue(colors.hasNear(scheme.primary), "the links are primary")
        assertTrue(scheme.surfaceVariant.toArgb() in colors, "the code background is surfaceVariant")
        assertFalse(Color(0xFFF0F0F0).toArgb() in colors, "no fixed light grey background")
    }

    @Test
    fun colours_can_be_given() {
        val link = Color(0xFFFFB000)
        val codeBg = Color(0xFF203040)
        val colors = render(darkColorScheme(), "given") {
            DocumentModelView(document(refRun, codeRun), colors = DocumentModelDefaults.colors(link = link, codeBackground = codeBg))
        }
        assertTrue(colors.hasNear(link), "the given link colour")
        assertTrue(codeBg.toArgb() in colors, "the given code background")
    }

    @Test
    fun annotated_string_uses_the_given_colours() {
        val c = DocumentModelColors(link = Color.Red, codeBackground = Color.Blue, codeText = Color.Green, placeholderBorder = Color.Gray)
        val s = runsAnnotatedString(listOf(refRun, hrefRun, codeRun), {}, c)
        val links = s.getLinkAnnotations(0, s.length)
        assertEquals(2, links.size)
        links.forEach { assertEquals(Color.Red, (it.item as LinkAnnotation).styles?.style?.color) }
        val code = s.spanStyles.single { it.start == 20 }.item
        assertEquals(Color.Blue, code.background)
        assertEquals(Color.Green, code.color)
    }
}
