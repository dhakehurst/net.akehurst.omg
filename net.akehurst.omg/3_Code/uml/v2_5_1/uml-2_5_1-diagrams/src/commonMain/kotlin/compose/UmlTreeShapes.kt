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

package net.akehurst.omg.uml.v2_5_1.diagrams.compose

import net.akehurst.omg.diagram.compose.IconTreeShapes
import net.akehurst.omg.diagram.compose.TreeIcon

/** Containment tree items: a symbol for the item's metaclass (its shape, see UmlTreeTableRules), then keyword and label. */
val UmlTreeShapes = IconTreeShapes { item ->
    when (item.shape) {
        "Model", "Profile", "Package" -> TreeIcon.FOLDER
        "Stereotype", "Enumeration", "PrimitiveType", "DataType", "Interface", "Component", "Class" -> TreeIcon.BOX
        "Activity", "Interaction" -> TreeIcon.BOX
        "InstanceSpecification" -> TreeIcon.ROUNDED_BOX
        "Port" -> TreeIcon.PORT
        "Property", "EnumerationLiteral" -> TreeIcon.FEATURE
        "Operation" -> TreeIcon.OPERATION
        "Association", "Generalization", "InterfaceRealization", "Usage", "Dependency" -> TreeIcon.RELATIONSHIP
        else -> TreeIcon.OTHER
    }
}
