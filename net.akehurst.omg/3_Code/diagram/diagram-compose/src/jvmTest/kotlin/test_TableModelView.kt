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

import net.akehurst.omg.diagram.ColumnKind
import net.akehurst.omg.diagram.Table
import net.akehurst.omg.diagram.TableColumn
import net.akehurst.omg.diagram.TableRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Draws [TableModelView] off screen: its colours come from the `MaterialTheme` (light and dark), and a lazy table
 * composes only the rows on screen under a header that stays in place.
 * The images are written to <tmpdir>/table-model-view/.
 */
class test_TableModelView {

    private val out = File(System.getProperty("java.io.tmpdir"), "table-model-view").also { it.mkdirs() }

    private fun table(rows: Int) = Table().also { t ->
        t.name = "Books"
        t.column = listOf(
            TableColumn().also { it.name = "Title" },
            TableColumn().also { it.name = "Pages"; it.kind = ColumnKind.INTEGER },
            TableColumn().also { it.name = "Weight"; it.kind = ColumnKind.NUMBER; it.unit = "kg" },
        )
        t.row = (0 until rows).map { i ->
            TableRow().also { r -> r.id = "b$i"; r.cell = listOf("Book number $i", 100L + i, 0.5 + i / 10.0) }
        }
    }

    private fun Image.bitmap(): Bitmap = Bitmap.makeFromImage(this)
    private fun Bitmap.color(x: Int, y: Int) = Color(getColor(x, y))
    private fun Image.save(name: String) = File(out, name).writeBytes(encodeToData(EncodedImageFormat.PNG)!!.bytes)

    private fun distance(a: Color, b: Color) = max(abs(a.red - b.red), max(abs(a.green - b.green), abs(a.blue - b.blue)))

    /** WCAG contrast ratio of two colours. */
    private fun contrast(a: Color, b: Color): Float {
        val la = a.luminance() + 0.05f
        val lb = b.luminance() + 0.05f
        return max(la, lb) / min(la, lb)
    }

    private fun renderInTheme(scheme: ColorScheme, name: String) {
        val t = table(5)
        ImageComposeScene(400, 200, Density(1f)) {
            MaterialTheme(colorScheme = scheme) {
                Surface(Modifier.fillMaxSize()) {
                    TableModelView(t)
                }
            }
        }.use { scene ->
            val img = scene.render()
            img.save("$name.png")
            val bmp = img.bitmap()
            // header: a pixel inside the first header cell, right of its text
            val headerBg = bmp.color(3, 3)
            assertEquals(scheme.surfaceVariant.toArgb(), headerBg.toArgb(), "$name: header background is surfaceVariant")
            // the cell border at the left edge of a body row
            assertEquals(scheme.outlineVariant.toArgb(), bmp.color(0, 40).toArgb(), "$name: cell borders are outlineVariant")
            // the heading text: the pixel of the header row most unlike its background
            val headerHeight = (3 until bmp.height).first { y -> bmp.color(3, y).toArgb() != headerBg.toArgb() }
            var text = headerBg
            for (y in 2 until headerHeight - 3) for (x in 2 until 40) { // inside the first heading cell
                val c = bmp.color(x, y)
                if (distance(c, headerBg) > distance(text, headerBg)) text = c
            }
            assertTrue(distance(text, scheme.onSurfaceVariant) < 0.1f, "$name: heading text $text is onSurfaceVariant ${scheme.onSurfaceVariant}")
            assertTrue(contrast(text, headerBg) > 4.5f, "$name: heading text can be read on the header (contrast ${contrast(text, headerBg)})")
            // the line under the header
            val line = (headerHeight until bmp.height).map { y -> bmp.color(bmp.width / 4, y) }
            assertTrue(line.any { it.toArgb() == scheme.outline.toArgb() }, "$name: the line under the header is outline")
        }
    }

    @Test
    fun colours_from_a_light_theme() = renderInTheme(lightColorScheme(), "light")

    @Test
    fun colours_from_a_dark_theme() = renderInTheme(darkColorScheme(), "dark")

    @Test
    fun colours_can_be_given() {
        val t = table(3)
        ImageComposeScene(400, 120, Density(1f)) {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(Modifier.fillMaxSize()) {
                    TableModelView(t, colors = TableModelDefaults.colors(headerBackground = Color(0xFF203040), bodyBackground = Color(0xFF102030)))
                }
            }
        }.use { scene ->
            val img = scene.render()
            img.save("given.png")
            val bmp = img.bitmap()
            assertEquals(Color(0xFF203040).toArgb(), bmp.color(3, 3).toArgb())
            assertEquals(Color(0xFF102030).toArgb(), bmp.color(3, 40).toArgb())
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun a_lazy_table_composes_only_the_rows_on_screen_and_keeps_its_header() {
        val rows = 10_000
        val t = table(rows)
        val composed = mutableSetOf<String>()
        ImageComposeScene(400, 300, Density(1f)) {
            MaterialTheme(colorScheme = lightColorScheme()) {
                Surface(Modifier.fillMaxSize()) {
                    TableModelView(t, modifier = Modifier.fillMaxSize(), lazy = true) { r, _, text ->
                        composed.add(r.id)
                        Text(text)
                    }
                }
            }
        }.use { scene ->
            scene.render(0)
            assertTrue(composed.size in 1..50, "only the rows on screen are composed, not ${composed.size} of $rows")
            assertTrue("b0" in composed)
            // scroll the rows: the header stays at the top
            // (mouse wheel scrolling is animated, so frames are rendered at later and later times)
            var time = 0L
            scene.sendPointerEvent(PointerEventType.Move, Offset(100f, 150f))
            repeat(20) {
                scene.sendPointerEvent(PointerEventType.Scroll, Offset(100f, 150f), scrollDelta = Offset(0f, 10f))
                repeat(10) { time += 16_000_000L; scene.render(time) }
            }
            val img = scene.render(time + 1_000_000_000L)
            img.save("lazy-scrolled.png")
            val bmp = img.bitmap()
            assertEquals(lightColorScheme().surfaceVariant.toArgb(), bmp.color(3, 3).toArgb(), "the header stays at the top")
            assertTrue(composed.any { it.removePrefix("b").toInt() > 50 }, "scrolling composes later rows: $composed")
            assertTrue(composed.size < 1000, "still not every row: ${composed.size}")
        }
    }

    @Test
    fun the_rows_are_shown_in_the_order_of_the_tables_sort_column() {
        for (lazy in listOf(false, true)) {
            val t = table(4).also {
                it.row[2].cell = listOf("no pages", null, 1.0)
                it.sortColumn = 1
                it.sortDescending = true
            }
            val order = mutableListOf<String>()
            ImageComposeScene(400, 300, Density(1f)) {
                MaterialTheme {
                    TableModelView(t, modifier = if (lazy) Modifier.fillMaxSize() else Modifier, lazy = lazy) { r, c, text ->
                        if (c == 0) order.add(r.id)
                        Text(text)
                    }
                }
            }.use { it.render() }
            assertEquals(listOf("b3", "b1", "b0", "b2"), order.distinct(), "lazy=$lazy: by pages, largest first, no value last")
        }
    }

    @Test
    fun a_table_that_is_not_lazy_composes_every_row() {
        val t = table(200)
        val composed = mutableSetOf<String>()
        ImageComposeScene(400, 300, Density(1f)) {
            MaterialTheme {
                TableModelView(t) { r, _, text -> composed.add(r.id); Text(text) }
            }
        }.use { it.render() }
        assertEquals(200, composed.size)
    }
}
