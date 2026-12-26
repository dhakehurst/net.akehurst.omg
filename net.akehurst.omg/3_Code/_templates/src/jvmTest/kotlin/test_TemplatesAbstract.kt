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

package net.akehurst.omg.templates

import net.akehurst.omg._simple_mof_for_xmi.GeneratorFromTemplate
import net.akehurst.omg._simple_mof_for_xmi.MofModel
import net.akehurst.omg._simple_mof_for_xmi.SimpleMof
import net.akehurst.omg._simple_mof_for_xmi.XmiReferenceHandler
import org.slf4j.LoggerFactory
import java.io.File
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Generates from a small model with the real templates (the same parameters as the generate task)
 * and checks the key parts of the output, not whole files.
 */
abstract class test_TemplatesAbstract {

    companion object {

        val refHandler = XmiReferenceHandler()

        val parameters = mapOf(
            "TARGET_PACKAGE" to "test",
            "COPYRIGHT" to "",
            "EXCLUDE_PACKAGE" to listOf<String>()
        )

        fun generate(templateFile: String, model: MofModel): Map<String, String> {
            val logger = LoggerFactory.getLogger(test_TemplatesAbstract::class.java)
            val generator = GeneratorFromTemplate(logger, File(templateFile).readText(), SimpleMof.types)
            return generator.generate(model, parameters)
        }

        private fun String.squash() = lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n")

        fun assertContains(output: Map<String, String>, file: String, vararg expected: String) {
            val text = assertNotNull(output[file], "No file '$file' in ${output.keys}")
            val t = text.squash()
            expected.forEach { e -> assertTrue(t.contains(e.squash()), "Expected '$file' to contain:\n$e\n--- in:\n$text") }
        }

        fun assertNoSourceFiles(output: Map<String, String>) {
            val files = output.filter { (k, v) -> k.endsWith(".kt") && v.isNotBlank() }.keys
            assertTrue(files.isEmpty(), "Expected no generated files, got $files")
        }
    }

}
