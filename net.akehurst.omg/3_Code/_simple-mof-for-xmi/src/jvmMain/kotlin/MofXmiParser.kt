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

package net.akehurst.omg._simple_mof_for_xmi

import net.akehurst.omg._simple_mof_for_xmi.*
import org.w3c.dom.Document
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class MofXmiParser(
    modelName: String,
    instanceRoots: List<String>,
    referencedTypeMapping: Map<String, String>
) {

    companion object {
        fun Element.getXmiId() = this.getAttribute("xmi:id")
        fun Element.getAttributeOrNull(name: String) = this.getAttributeNode(name)?.value

        fun Element.getChildrenByTagName(tagName: String): List<Element> {
            val list = mutableListOf<Element>()
            val childNodes = childNodes
            for (i in 0 until childNodes.length) {
                val node = childNodes.item(i)
                if (node is Element && node.tagName == tagName) {
                    list.add(node)
                }
            }
            return list
        }

        fun Element.getValueByAttributeOrSubElementRef(name: String) =
            getAttributeOrNull(name)
                ?: this.getChildrenByTagName(name)?.let {
                    check(it.size == 1) { "mor than one sub element with name '$name', canot get single value" }
                    it.first().getAttribute("xmi:idref")
                }
    }

    val refHandler = XmiReferenceHandler()
    val model: MofModel = MofModel(modelName, instanceRoots, refHandler)

    init {
        referencedTypeMapping.forEach { (k, v) ->
            ExternalReferenceClass(model, k, v).also {
                refHandler.setRef("OVERRIDE", k, it)
            }
        }
    }

    lateinit var currentFileName: String
    fun hasRef(ref: String):Boolean = refHandler.hasRef(currentFileName, ref)
    fun getRef(ref: String):Any? = refHandler.getRef(currentFileName, ref)
    fun setRef(ref: String, value: Any) {
        refHandler.setRef(currentFileName, ref, value)
    }

    fun parse(file: File): MofModel {
        currentFileName = file.name
        val dbFactory = DocumentBuilderFactory.newInstance()
        val dBuilder = dbFactory.newDocumentBuilder()
        val doc = dBuilder.parse(file)
        doc.documentElement.normalize()

        val rootXmiElement = doc.documentElement
        if (rootXmiElement.tagName != "xmi:XMI") {
            throw IllegalArgumentException("Root element is not xmi:XMI")
        }

        // First pass: Discover all top-level packagedElements (Packages, Classes, Associations)
        // and register them with their IDs.
        val rootPackagedElementNodes = rootXmiElement.childNodes
        for (i in 0 until rootPackagedElementNodes.length) {
            val node = rootPackagedElementNodes.item(i)
            if (node is Element && (node.tagName == "packagedElement" || node.tagName == "uml:Package" || node.tagName == "uml:Model")) {
                // This should be the root "MOF" package
                val rootMofPackage = preParsePackage(node)
                if (rootMofPackage != null) {
                    model.addPackage(currentFileName, null, rootMofPackage)
                    model.subPackages.add(rootMofPackage)
                    // Recursively pre-parse to discover all elements and their IDs
                    discoverElements(node, rootMofPackage)
                }
            }
        }

        // Second pass: Populate details (attributes, operations, generalizations, linking, etc.)
        model.packageList.forEach { pkg ->
            val packageElement = findDomElementById(doc, pkg.xmiId) // Helper to find the original DOM element
            packageElement?.let { populatePackageDetails(it, pkg) }
        }
        model.classList.forEach { cls ->
            val classElement = findDomElementById(doc, cls.xmiId)
            classElement?.let { populateClassDetails(it, cls) }
        }
        model.associationList.forEach { assoc ->
            val assocElement = findDomElementById(doc, assoc.xmiId)
            assocElement?.let { populateAssociationDetails(it, assoc) }
        }

        return model
    }

    private fun findDomElementById(doc: Document, id: String): Element? {
        // This is inefficient for large documents. A map built during a first pass would be better.
        // For now, we iterate.
        val nodeList = doc.getElementsByTagName("*")
        for (i in 0 until nodeList.length) {
            val node = nodeList.item(i)
            if (node is Element && node.getAttribute("xmi:id") == id) {
                return node
            }
        }
        return null
    }

    private fun discoverElements(parentElement: Element, currentMofPackage: MofPackage) {
        val childNodes = parentElement.childNodes
        for (i in 0 until childNodes.length) {
            val node = childNodes.item(i)
            if (node is Element) {
                val xmiId = node.getAttribute("xmi:id")
                if (xmiId.isEmpty()) continue // Skip elements without an ID if they are not meant to be referenced
                when (node.tagName) {
                    "packagedElement" -> packagedElement(node, currentMofPackage)
                    "packageImport" -> packageImport(node, currentMofPackage)
                }
            }
        }
    }

    private fun packagedElement(node: Element, currentMofPackage: MofPackage) {
        val xmiType = node.getAttribute("xmi:type")
        val xmiId = node.getAttribute("xmi:id")
        val name = node.getAttribute("name")
        when (xmiType) {
            "uml:Package" -> {
                if (!hasRef(xmiId)) {
                    val subPackage = MofPackage(model, packageName(name), xmiId)
                    model.addPackage(currentFileName, currentMofPackage, subPackage)
                    discoverElements(node, subPackage) // Recurse
                }
            }

            "uml:Class", "uml:DataType" -> {
                if (!hasRef(xmiId)) {
                    val mofClass = MofClass(model, name, xmiId)
                    mofClass.isAbstract = node.getAttribute("isAbstract") == "true"
                    mofClass.comment = getChildrenByTagName(node, "ownedComment").joinToString("\n") {
                        val annotated = getChildrenByTagName(it, "annotatedElement").firstOrNull()?.let {
                            it.getAttribute("xmi:idref")
                        }
                        if (xmiId == annotated) {
                            it.getAttribute("body")
                        } else {
                            ""
                        }
                    }
                    currentMofPackage.addClass(currentFileName, mofClass)
                    discoverElements(node, currentMofPackage) // Classes can contain nested elements in some UML profiles, but usually not for MOF structure
                }
            }

            "uml:Interface" -> {
                if (!hasRef(xmiId)) {
                    val mof = MofInterface(model, name, xmiId)
                    mof.comment = getChildrenByTagName(node, "ownedComment").joinToString("\n") {
                        val annotated = getChildrenByTagName(it, "annotatedElement").firstOrNull()?.let {
                            it.getAttribute("xmi:idref")
                        }
                        if (xmiId == annotated) {
                            it.getAttribute("body")
                        } else {
                            ""
                        }
                    }
                    currentMofPackage.addInterface(currentFileName, mof)
                    discoverElements(node, currentMofPackage) // Classes can contain nested elements in some UML profiles, but usually not for MOF structure
                }
            }

            "uml:Association" -> {
                if (!hasRef(xmiId)) {
                    val mofAssociation = MofAssociation(model, name.ifEmpty { null }, xmiId, emptyList())
                    mofAssociation.parentPackage = currentMofPackage
                    model.associationList.add(mofAssociation)
                    setRef(xmiId, mofAssociation)
                    currentMofPackage.associations.add(mofAssociation)
                    // Associations have memberEnds and ownedEnds, discover them if needed for ID mapping
                }
            }

            "uml:PrimitiveType" -> {
                if (!hasRef(xmiId)) {
                    val mofClass = MofClass(model, name, xmiId)
                    mofClass.isAbstract = false
                    currentMofPackage.addClass(currentFileName, mofClass)
                }
            }

            "uml:Enumeration" -> {
                if (!hasRef(xmiId)) {
                    val mofEnum = MofEnum(model, name, xmiId)
                    getChildrenByTagName(node, "ownedLiteral").forEach { l ->
                        mofEnum.literals.add(MofEnumLiteral(l.getAttribute("name"), l.getAttribute("xmi:id")))
                    }
                    currentMofPackage.addEnum(currentFileName, mofEnum)
                }
            }

            else -> println("Unknown element type '$xmiType' of packagedElement")
        }
    }

    private fun packageImport(node: Element, currentMofPackage: MofPackage) {
        val xmiType = node.getAttribute("xmi:type")
        val xmiId = node.getAttribute("xmi:id")
        when (xmiType) {
            "uml:PackageImport" -> {
                val importedPackageRef = node.getValueByAttributeOrSubElementRef("importedPackage")
                importedPackageRef?.let { currentMofPackage.packageImportRefs.add(importedPackageRef) }
            }

            else -> println("Unknown element type '$xmiType' of packageImport")
        }

    }

    /**
     * the name of a package as used in the generated Kotlin package and file paths: characters that are not valid in
     * a Kotlin identifier (e.g. the spaces in the Systems Modeling API model name "Systems Modeling API and Services PIM")
     * are replaced by '_'
     */
    private fun packageName(name: String): String = name.replace(Regex("[^A-Za-z0-9_]"), "_")

    private fun preParsePackage(packageElement: Element): MofPackage? {
        val xmiId = packageElement.getAttribute("xmi:id")
        val name = packageElement.getAttribute("name")
        if (xmiId.isNotEmpty() && name.isNotEmpty()) {
            return MofPackage(model, packageName(name), xmiId)
        }
        return null
    }

    private fun populatePackageDetails(packageElement: Element, mofPackage: MofPackage) {
        // Details like imports or merges would be processed here.
        // Child packages, classes, associations are already discovered and linked via parentPackage.
    }

    private fun populateClassDetails(classElement: Element, mofClass: MofClass) {
        val childNodes = classElement.childNodes
        for (i in 0 until childNodes.length) {
            val node = childNodes.item(i)
            if (node !is Element) continue
            when (node.tagName) {
                "generalization" -> {
                    // try attribute
                    val general = node.getAttribute("general")
                    if (general.isNotBlank()) {
                        mofClass.generalizations.add(general)
                    } else {
                        //try child element
                        val gen2 = node.getElementsByTagName("general").item(0) as? Element
                        if (null != gen2) {
                            // try direct ref
                            val v = gen2.getAttribute("xmi:idref")
                            if (v.isNullOrBlank().not()) {
                                mofClass.generalizations.add(v)
                            } else {
                                //try href
                                val href = gen2.getAttribute("href")
                                if (href.isNotBlank()) {
                                    mofClass.generalizations.add(href.substringAfter("#"))
                                }
                            }
                        }
                    }
                }

                "ownedAttribute" -> {
                    val attr = parseProperty(node, mofClass)
                    mofClass.addAttribute(currentFileName, attr)
                }

                "ownedOperation" -> {
                    val op = parseOperation(node, mofClass)
                    mofClass.operations.add(op)
                    // UML puts the derivation of a derived property in a constraint of a query operation
                    getChildrenByTagName(node, "ownedRule").forEach { parseConstraint(it)?.let { c -> mofClass.ownedRule.add(c) } }
                }

                "ownedRule" -> {
                    parseConstraint(node)?.let { mofClass.ownedRule.add(it) }
                }
            }
        }
    }

    private fun populateAssociationDetails(associationElement: Element, mofAssociation: MofAssociation) {
        val memberEnds = mutableListOf<MofProperty>()
        // Process 'ownedEnd' which are full property definitions
        getChildrenByTagName(associationElement, "ownedEnd").forEach { ownedEndElement ->
            // The parent class for an ownedEnd of an association is conceptually the type of the *other* end.
            // This is complex to resolve directly here. For now, parentType on MofProperty for association ends might be null
            // or determined in a later linking step.
            val attr = parseProperty(ownedEndElement, null, mofAssociation.xmiId)
            setRef(attr.xmiId, attr) // Ensure property is also in the global map
            attr.isAssociationOwned = true
            attr.association = mofAssociation
            memberEnds.add(attr)
        }
        // Process 'memberEnd' which are references to properties defined elsewhere (typically on classes)
        associationElement.getAttributeOrNull("memberEnd")?.let {
            it.split(" ").forEach { idRef ->
                val referencedProperty = model.getElementById(idRef) as? MofProperty
                if (referencedProperty != null && !memberEnds.any { it.xmiId == referencedProperty.xmiId }) {
                    // Ensure it's correctly marked with its association
                    referencedProperty.associationXmiId = referencedProperty.associationXmiId ?: mofAssociation.xmiId
                    referencedProperty.association = mofAssociation
                    memberEnds.add(referencedProperty)
                    // Update the original property in the class's attribute list if necessary
                    // val ownerClass = referencedProperty.parentType
                    // ownerClass?.attributes?.replaceAll { if (it.xmiId == updatedRefProperty.xmiId) updatedRefProperty else it }
                } else {
                    // memberEnd already added
                }
            }
        }
        getChildrenByTagName(associationElement, "memberEnd").forEach { memberEndRefElement ->
            val idRef = memberEndRefElement.getAttribute("xmi:idref")
            // Find the MofProperty by idRef. It should already be parsed as an ownedAttribute of a class.
            val referencedProperty = model.getElementById(idRef) as? MofProperty
            if (referencedProperty != null && !memberEnds.any { it.xmiId == referencedProperty.xmiId }) {
                // Ensure it's correctly marked with its association
                referencedProperty.associationXmiId = referencedProperty.associationXmiId ?: mofAssociation.xmiId
                memberEnds.add(referencedProperty)
                // Update the original property in the class's attribute list if necessary
                // val ownerClass = referencedProperty.parentType
                // ownerClass?.attributes?.replaceAll { if (it.xmiId == updatedRefProperty.xmiId) updatedRefProperty else it }
            } else {
                // memberEnd already added
            }
        }
        mofAssociation.memberEnds = memberEnds.distinctBy { it.xmiId }

        // set the parentType of memberEnds if not set
        // ends 'owned' by the association are not navigable - so do not imply a property on the otherEnd class
        memberEnds.forEach { end ->
            val otherEnd = memberEnds.firstOrNull { it.xmiId != end.xmiId }
            end.opposite = otherEnd
            when {
                null == otherEnd -> {
                    error("Error, there must be an 'other' end for an association. end=$end, memberEnds = $memberEnds")
                }

                null == end.parentType -> {
                    val pt = otherEnd.typeXmiId?.let {  model.findTypeById(it) }
                        ?: otherEnd.typeHref?.let {  model.findTypeById(it) }
                    when(pt) {
                        is MofClass -> {
                            end.parentType = pt
                            // a derived association-owned (non-navigable) end has no definition of its own (it is the
                            // inverse of the opposite end) and is not in the api, so it is omitted
                            if (end.isComputed.not()) pt.associationOwnedAttribute.add(end)
                        }
                        null -> error("Error finding class for '${otherEnd.typeXmiId ?: otherEnd.typeHref}', not found.")
                        else -> {
                            // an association-owned (non-navigable) end whose opposite is typed by an interface or an
                            // enumeration (Systems Modeling API: DataVersion::payload : Data, CompositeConstraint::operator
                            // : JoinOperator). The generated code of those types has no association-owned attributes,
                            // so the end is not added to the type.
                            end.parentType = pt
                        }
                    }

                }
                else -> {
                    val otherClass = getRef(otherEnd.typeXmiId!!) as MofClass

                    check(end.parentType == otherClass) { "parentType is wrong" }
                }
            }

        }
    }

    private fun parseProperty(propertyElement: Element, ownerClass: MofClass?, assocXmiId: String? = null): MofProperty {
        val name = propertyElement.getAttribute("name").trim() // e.g. Systems Modeling API " externalDataEnd"
        val xmiId = propertyElement.getAttribute("xmi:id")
        val comment = getChildrenByTagName(propertyElement, "ownedComment").joinToString("\n") {
            val annotated = getChildrenByTagName(it, "annotatedElement").firstOrNull()?.let {
                it.getAttribute("xmi:idref")
            }
            if (xmiId == annotated) {
                it.getAttribute("body")
            } else {
                ""
            }
        }

        var typeXmiId: String? = propertyElement.getAttribute("type")
        var typeHref: String? = null
        val typeNode = getChildrenByTagName(propertyElement, "type").firstOrNull()
        if (typeNode != null) {
            typeXmiId = typeNode.getAttribute("xmi:idref").ifEmpty { null }
            typeHref = typeNode.getAttribute("href").ifEmpty { null }
        }

        var lower = 0
        var upper = 1
        getChildrenByTagName(propertyElement, "lowerValue").firstOrNull()?.let { lv ->
            val valueStr = lv.getAttribute("value")
            lower = valueStr.toIntOrNull() ?: (if (valueStr == "*") -1 else 0) // Should not be * for lower
        }
        getChildrenByTagName(propertyElement, "upperValue").firstOrNull()?.let { uv ->
            val valueStr = uv.getAttribute("value")
            upper = valueStr.toIntOrNull() ?: (if (valueStr == "*") -1 else 1)
        }
        if (upper == -1 && getChildrenByTagName(propertyElement, "lowerValue").isEmpty()) {
            lower = 0 // Default lower to 0 for unbounded collections if not specified
        }

        val aggregationKind = when (propertyElement.getAttribute("aggregation")) {
            "composite" -> MofAggregationKind.composite
            "shared" -> MofAggregationKind.reference
            else -> MofAggregationKind.NONE
        }

        var isUnique = true //default
        propertyElement.getAttribute("isUnique").let {
            if (it.isNotEmpty()) isUnique = it.toBoolean()
        }
        var isOrdered = false //default
        propertyElement.getAttribute("isOrdered").let {
            if (it.isNotEmpty()) isOrdered = it.toBoolean()
        }
        // a property may redefine, and subset, more than one property
        // a reference into another XMI file is an href '<file-url>#<xmi:id>'; keep only the xmi:id,
        // as for generalizations and redefined operations, because properties are matched by xmi:id
        val redefinedRefs = getChildrenByTagName(propertyElement, "redefinedProperty").map {
            it.getAttribute("xmi:idref").ifBlank { it.getAttribute("href").substringAfter("#") }
        }
        val subsettedRefs = getChildrenByTagName(propertyElement, "subsettedProperty").map {
            it.getAttribute("xmi:idref").ifBlank { it.getAttribute("href").substringAfter("#") }
        }
        val prop = MofProperty(
            model,
            nameInXmi = name,
            xmiId = xmiId
        ).also { self ->
            self.typeXmiId = typeXmiId
            self.typeHref = typeHref
            self.comment = comment
            self.lowerBound = lower
            self.upperBound = upper
            self.isDerived = propertyElement.getAttribute("isDerived") == "true"
            self.isDerivedUnion = propertyElement.getAttribute("isDerivedUnion") == "true"
            self.isReadOnly = propertyElement.getAttribute("isReadOnly") == "true" || propertyElement.getAttribute("isLeaf") == "true" // isLeaf implies read-only in some contexts
            self.isUnique = isUnique
            self.isOrdered = isOrdered
            self.aggregation = aggregationKind
            self.associationXmiId = assocXmiId ?: propertyElement.getAttribute("association").ifEmpty { null }
            (self.redefinedPropertyRef as MutableSet).addAll(redefinedRefs)
            (self.subsettedPropertyRef as MutableSet).addAll(subsettedRefs)
            self.defaultValue = getChildrenByTagName(propertyElement, "defaultValue").firstOrNull()?.let { dv ->
                MofDefaultValue(
                    xmiType = dv.getAttribute("xmi:type").substringAfter(':'),
                    value = dv.getAttributeOrNull("value"),
                    instanceRef = dv.getAttributeOrNull("instance")
                        ?: getChildrenByTagName(dv, "instance").firstOrNull()?.getAttribute("xmi:idref")?.ifEmpty { null }
                )
            }
        }
        return prop
    }

    /** an OCL constraint: the body is either an attribute or a child element of the specification */
    private fun parseConstraint(ruleElement: Element): MofConstraint? {
        val spec = getChildrenByTagName(ruleElement, "specification").firstOrNull() ?: return null
        val body = spec.getAttributeOrNull("body")
            ?: getChildrenByTagName(spec, "body").firstOrNull()?.textContent
            ?: return null
        val language = spec.getAttributeOrNull("language")
            ?: getChildrenByTagName(spec, "language").firstOrNull()?.textContent
        val constrained = getChildrenByTagName(ruleElement, "constrainedElement").map { it.getAttribute("xmi:idref") }
        return MofConstraint(ruleElement.getAttribute("name"), language, body, constrained)
    }

    private fun parseOperation(operationElement: Element, ownerClass: MofClass): MofOperation {
        val name = operationElement.getAttribute("name")
        val xmiId = operationElement.getAttribute("xmi:id")
        val params = mutableListOf<MofParameter>()
        var returnParam: MofParameter? = null

        getChildrenByTagName(operationElement, "ownedParameter").forEach { paramElement ->
            val paramName = paramElement.getAttribute("name")
            val paramXmiId = paramElement.getAttribute("xmi:id")
            val direction = paramElement.getAttribute("direction").ifEmpty { "in" }

            // the type is a 'type' attribute (UML) or a 'type' child element
            var paramTypeXmiId: String? = paramElement.getAttribute("type").ifEmpty { null }
            var paramTypeHref: String? = null
            getChildrenByTagName(paramElement, "type").firstOrNull()?.let { typeElem ->
                paramTypeXmiId = typeElem.getAttribute("xmi:idref").ifEmpty { null }
                paramTypeHref = typeElem.getAttribute("href").ifEmpty { null }
            }

            // KerML/SysML mark the result parameter by an empty name instead of direction="return"
            val dir = if (paramElement.getAttribute("direction").isEmpty() && paramName.isBlank()) "return" else direction
            val mofParam = MofParameter(model, paramName, paramXmiId, paramTypeXmiId, paramTypeHref, dir).also { mp ->
                getChildrenByTagName(paramElement, "lowerValue").firstOrNull()?.let { lv ->
                    mp.lowerBound = lv.getAttribute("value").toIntOrNull() ?: 0
                }
                getChildrenByTagName(paramElement, "upperValue").firstOrNull()?.let { uv ->
                    val v = uv.getAttribute("value")
                    mp.upperBound = v.toIntOrNull() ?: (if (v == "*") -1 else 1)
                }
                paramElement.getAttribute("isOrdered").let { if (it.isNotEmpty()) mp.isOrdered = it.toBoolean() }
                paramElement.getAttribute("isUnique").let { if (it.isNotEmpty()) mp.isUnique = it.toBoolean() }
            }
            setRef(paramXmiId, mofParam) // Register param

            if (dir == "return") {
                returnParam = mofParam
            } else {
                params.add(mofParam)
            }
        }

        val op = MofOperation(
            model,
            name = name,
            xmiId = xmiId,
            visibility = operationElement.getAttribute("visibility").ifEmpty { "public" },
            isQuery = operationElement.getAttribute("isQuery") == "true",
            isAbstract = operationElement.getAttribute("isAbstract") == "true",
            parameters = params,
            returnParameter = returnParam
        )
        op.parentType = ownerClass
        // the body: KerML/SysML have a bodyCondition child; UML has a bodyCondition attribute naming an ownedRule
        val bodyRef = operationElement.getAttribute("bodyCondition")
        op.bodyCondition = getChildrenByTagName(operationElement, "bodyCondition").firstOrNull()?.let { parseConstraint(it) }
            ?: getChildrenByTagName(operationElement, "ownedRule").firstOrNull { it.getAttribute("xmi:id") == bodyRef && bodyRef.isNotEmpty() }?.let { parseConstraint(it) }
        getChildrenByTagName(operationElement, "redefinedOperation").forEach { r ->
            r.getAttribute("xmi:idref").ifBlank { r.getAttribute("href").substringAfter("#") }.takeIf { it.isNotBlank() }?.let { op.redefinedOperationRef.add(it) }
        }
        setRef(xmiId, op) // Register op
        return op
    }

    private fun getChildrenByTagName(element: Element, tagName: String): List<Element> {
        val list = mutableListOf<Element>()
        val childNodes = element.childNodes
        for (i in 0 until childNodes.length) {
            val node = childNodes.item(i)
            if (node is Element && node.tagName == tagName) {
                list.add(node)
            }
        }
        return list
    }
}