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

package net.akehurst.omg.sysml.v2_0.demo

import net.akehurst.omg.diagram.DiagramModelJson
import net.akehurst.omg.diagram.Diagram
import net.akehurst.omg.diagram.FrameCorner
import net.akehurst.omg.sysml.v2_0.api.KerML.Root.Elements.Element
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlGeneralViewRules
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlToDiagram
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlViewFrame
import net.akehurst.omg.sysml.v2_0.diagrams.SysmlViewFrame.showView
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The view-frame info compartments (SysML 2.0, 8.2.3.26): expose, filter and annotations of a view on its diagram's frame. */
class test_SysmlViewFrame {

    private val doc = listOf("doc /* The vehicle definitions, their features", " * and how they specialise each other. */")

    @Test
    fun info_of_view() {
        val view = SysmlExamples.vehicles().view!!
        val info = SysmlViewFrame.infoOf(view)
        assertEquals(listOf("expose Vehicles::*::**"), info.expose)
        assertEquals(listOf("filter not @Hidden"), info.filter)
        assertEquals(doc, info.comment)
        assertEquals(listOf("@Approved"), info.metadata)
    }

    @Test
    fun general_view_frame() {
        val ex = SysmlExamples.vehicles()
        val res = SysmlToDiagram(ex.factory).transform(SysmlGeneralViewRules.transform, listOf(ex.root), { (it as Element)._identity.toString() })
        val d = res.diagrams.single().showView(ex.view!!)
        // the view has no view definition: the diagram keeps GeneralView
        assertEquals("«view» vehicleStructure : GeneralView", d.frameHeading)
        assertEquals(listOf("expose Vehicles::*::**", "filter not @Hidden"), d.frameInfoTopRight)
        assertEquals(doc, d.frameInfoBottomLeft)
        assertEquals(listOf("@Approved"), d.frameInfoBottomRight)
        assertTrue(d.hasFrameInfo)

        // other placement: everything bottom left
        val all = SysmlViewFrame.Placement(FrameCorner.BOTTOM_LEFT, FrameCorner.BOTTOM_LEFT, FrameCorner.BOTTOM_LEFT, FrameCorner.BOTTOM_LEFT)
        val d2 = Diagram().showView(ex.view, all)
        assertEquals(emptyList(), d2.frameInfoTopRight)
        assertEquals(listOf("expose Vehicles::*::**", "filter not @Hidden") + doc + "@Approved", d2.frameInfoBottomLeft)
        assertEquals("«view» vehicleStructure", d2.frameHeading)
    }

    @Test
    fun json_keeps_frame_info() {
        val ex = SysmlExamples.vehicles()
        val d = Diagram().showView(ex.view!!)
        val json = DiagramModelJson.json()
        val back = json.decodeFromString(Diagram.serializer(), json.encodeToString(Diagram.serializer(), d))
        assertEquals(d.frameInfoTopRight, back.frameInfoTopRight)
        assertEquals(d.frameInfoBottomLeft, back.frameInfoBottomLeft)
        assertEquals(d.frameInfoBottomRight, back.frameInfoBottomRight)
    }

    // an agl-m2m transform can fill the frame from a view with the ViewUsage properties added by SysmlToDiagram
    @Test
    fun m2m_view_properties() {
        val ex = SysmlExamples.vehicles()
        val transform = """
            namespace test
            transform ViewToFrame(sysml: SysML, dgm: Diagram) {
                import-types SysML.Systems.Views
                import-types net.akehurst.omg.diagram
                top relation ViewToDiagram {
                    pivot n: String
                    domain sysml v: ViewUsage { name == n }
                    domain dgm d: Diagram {
                        name == n
                        frameKind == '«view»'
                        frameName == v.viewFrameName
                        frameInfoTopRight == v.exposeText
                        frameInfoBottomLeft == v.commentText
                        frameInfoBottomRight == v.metadataText
                    }
                }
            }
        """.trimIndent()
        val res = SysmlToDiagram(ex.factory).transform(transform, listOf(ex.view!!), { (it as Element)._identity.toString() })
        println("m2m issues: ${res.issues}")
        val d = res.diagrams.single()
        assertEquals("«view» vehicleStructure", d.frameHeading)
        assertEquals(listOf("expose Vehicles::*::**"), d.frameInfoTopRight)
        assertEquals(doc, d.frameInfoBottomLeft)
        assertEquals(listOf("@Approved"), d.frameInfoBottomRight)
    }
}
