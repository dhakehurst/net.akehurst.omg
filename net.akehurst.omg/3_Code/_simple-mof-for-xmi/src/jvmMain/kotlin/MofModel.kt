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

import net.akehurst.kotlinx.collections.transitiveClosure
import net.akehurst.kotlinx.utils.decapitalise
import kotlin.collections.plus
import kotlin.collections.toSet

// Simplified MOF model representation

fun kotlinValidName(name: String): String {
    val keywords = setOf(
        "as", "break", "class", "continue", "do", "else", "false", "for", "fun",
        "if", "in", "interface", "is", "null", "object", "package", "return",
        "super", "this", "throw", "true", "try", "typealias", "typeof", "val",
        "var", "when", "while"
    )
    val problematicKotlinTypes = setOf("Annotation", "Function")
    return when {
        keywords.contains(name) -> name + '_'
        problematicKotlinTypes.contains(name) -> name + '_'
        else -> name
    }
}

// A top-level container for the parsed model
class MofModel(
    val name: String,
    val instanceRootNames: List<String>,
    val refHandler: XmiReferenceHandler
) {
    fun UnknownType(xmiId: String) = ExternalReferenceClass(this, "UNKOWN", "Any /*TODO: <Unknown type for xmiId = $xmiId>*/")

    var generateParameters: Map<String, Any> = mutableMapOf()

    val subPackages: MutableList<MofPackage> = mutableListOf()
    val genSubPackages get() = subPackages.filterNot { pkg -> (this.generateParameters["EXCLUDE_PACKAGE"] as? List<String>)?.let { it.contains(pkg.qualifiedName) } ?: false }

    val packageList = mutableListOf<MofPackage>()
    val enumList = mutableListOf<MofEnum>()
    val interfaceList = mutableListOf<MofInterface>()
    val classList = mutableListOf<MofClass>()
    val associationList = mutableListOf<MofAssociation>()
    val allClasses get() = packageList.flatMap { it.classes }.toSet()

    val validName: String by lazy { kotlinValidName(name) }
    val instanceRootList: List<MofClass> by lazy {
        instanceRootNames.map { n -> allClasses.first { n == it.name } }
    }

    fun findTypeById(id: String): MofType? = when {
        id.startsWith("http://www.omg.org") || id.startsWith("https://www.omg.org") -> {
            refHandler.getRef(null, id) as? MofType
                ?: let {
                    val ref = id.substringAfter("#")
                    refHandler.getRef(null, ref) as? MofType
                }
        }

        else -> refHandler.getRef(null, id) as? MofType
    }

    fun findPropertyById(id: String) = when {
        id.startsWith("http://www.omg.org") || id.startsWith("https://www.omg.org") -> {
            val ref = id.substringAfter("#")
            refHandler.getRef(null, ref) as? MofProperty
        }

        else -> refHandler.getRef(null, id) as? MofProperty
    }

    fun findPackageById(id: String): MofPackage? = refHandler.getRef(null, id) as? MofPackage
    fun getElementById(id: String): Any? = refHandler.getRef(null, id)

    fun getFullPackagePath(pkg: MofPackage?): String {
        if (pkg == null) return ""
        val pathParts = mutableListOf<String>()
        var current: MofPackage? = pkg
        while (current != null) {
            pathParts.add(current.name.lowercase().replace("-", "_"))
            current = current.parentPackage
        }
        return pathParts.reversed().joinToString(".")
    }

    fun isPrimitive(type: MofType): Boolean {
        val primitives = setOf("String", "Boolean", "Real", "Double", "Long", "Integer", "UnlimitedNatural")
        return type is MofEnum || primitives.contains(type.name)
    }

    // --- for the reflective (by-name) API ---
    private val excludedPackages: List<String> get() = (generateParameters["EXCLUDE_PACKAGE"] as? List<String>) ?: emptyList()

    /** classes of the packages that are generated, abstract ones included, most specific first (a class comes before all its supertypes) */
    val reflectiveClassList: List<MofClass>
        get() = classList
            .filter { c -> c.parentPackage?.let { excludedPackages.contains(it.qualifiedName) } != true }
            .sortedWith(compareByDescending<MofClass> { it.allSuperTypes.size }.thenBy { it.name })

    /** the concrete classes of [reflectiveClassList], most specific first */
    val reflectiveConcreteClassList: List<MofClass> get() = reflectiveClassList.filter { it.isAbstract.not() }

    /** enumerations of the packages that are generated */
    val reflectiveEnumList: List<MofEnum>
        get() = enumList.filter { e -> e.parentPackage?.let { excludedPackages.contains(it.qualifiedName) } != true }

    fun addPackage(file: String, parent: MofPackage?, obj: MofPackage) {
        packageList.add(obj)
        refHandler.setRef(file, obj.xmiId, obj)
        parent?.subPackages?.add(obj)
        obj.parentPackage = parent
    }

    override fun hashCode(): Int = name.hashCode()
    override fun equals(other: Any?): Boolean = when {
        other !is MofModel -> false
        name != other.name -> false
        else -> true
    }

    override fun toString(): String = name
}

data class MofPackage(
    val model: MofModel,
    val name: String,
    val xmiId: String,
    var parentPackage: MofPackage? = null // For establishing hierarchy
) {
    var comment: String? = null

    val enums: MutableList<MofEnum> = mutableListOf()
    val interfaces: MutableList<MofInterface> = mutableListOf()
    val classes: MutableList<MofClass> = mutableListOf()
    val subPackages: MutableList<MofPackage> = mutableListOf()
    val associations: MutableList<MofAssociation> = mutableListOf()

    // this is actually useless because the xmi does not correctl include all needed
    val packageImportRefs: MutableList<String> = mutableListOf()

    val validName: String by lazy { kotlinValidName(name) }
    val qualifiedName: String get() = parentPackage?.let { it.qualifiedName + "." + name } ?: name
    val qualifiedPath: String get() = parentPackage?.let { it.qualifiedPath + "/" + name } ?: name

    val genSubPackages get() = subPackages.filterNot { pkg -> (model.generateParameters["EXCLUDE_PACKAGE"] as? List<String>)?.let { it.contains(pkg.qualifiedName) } ?: false }

    val packageImport: Set<MofPackage> by lazy {
        val frmInterfaceSupers = interfaces.flatMap { intf -> intf.superTypes.mapNotNull { it.parentPackage } }.toSet()
        val frmInterfaceAttrs = interfaces.flatMap { intf -> intf.allOwnedAttributes.mapNotNull { attr -> attr.type.parentPackage } }.toSet()
        val frmClsSupers = classes.flatMap { cls -> cls.superTypes.mapNotNull { it.parentPackage } }.toSet()
        val frmClsOwnedAttrs = classes.flatMap { cls -> cls.allOwnedAttributes.mapNotNull { attr -> attr.type.parentPackage } }.toSet()
        val frmAssOwnedAttrs = classes.flatMap { cls -> cls.allAssociationOwnedAttribute.mapNotNull { attr -> attr.type.parentPackage } }.toSet()
        val imports = (frmInterfaceSupers + frmInterfaceAttrs + frmClsSupers + frmClsOwnedAttrs + frmAssOwnedAttrs).toSet() - this
        imports.filterNot { pkg -> (model.generateParameters["EXCLUDE_PACKAGE"] as? List<String>)?.let { it.contains(pkg.qualifiedName) } ?: false }.toSet()
    }

    val packageImportWithSubtypes: Set<MofPackage> by lazy {
        val frmInterfaceSubs = interfaces.flatMap { intf -> intf.allSubTypes.mapNotNull { it.parentPackage } }.toSet()
        val frmClsSubs = classes.flatMap { intf -> intf.allSubTypes.mapNotNull { it.parentPackage } }.toSet()
        val imports = (packageImport + frmInterfaceSubs + frmClsSubs) - this
        imports.filterNot { pkg -> (model.generateParameters["EXCLUDE_PACKAGE"] as? List<String>)?.let { it.contains(pkg.qualifiedName) } ?: false }.toSet()
    }

    val allImport: List<MofPackage>
        get() = when (parentPackage) {
            null -> packageImport.toSet().sortedBy { it.qualifiedName }
            else -> (parentPackage!!.allImport + packageImport).toSet().sortedBy { it.qualifiedName }
        }

    val allImportWithSubtypes: List<MofPackage>
        get() = when (parentPackage) {
            null -> packageImportWithSubtypes.toSet().sortedBy { it.qualifiedName }
            else -> (parentPackage!!.allImportWithSubtypes + packageImportWithSubtypes).toSet().sortedBy { it.qualifiedName }
        }

    // TODO: this just imports all packages, would be better to calulates those needed as above tried to do
//    val allImport: List<MofPackage> by lazy {
//        model.packageList.filterNot { pkg -> (model.generateParameters["EXCLUDE_PACKAGE"] as? List<String>)?.let { it.contains(pkg.qualifiedName) } ?: false }
//    }

    val isEmpty: Boolean get() = enums.isEmpty() && classes.isEmpty()

    fun addEnum(file: String, obj: MofEnum) {
        model.enumList.add(obj)
        model.refHandler.setRef(file, obj.xmiId, obj)
        this.enums.add(obj)
        obj.parentPackage = this
    }

    fun addClass(file: String, obj: MofClass) {
        model.classList.add(obj)
        model.refHandler.setRef(file, obj.xmiId, obj)
        this.classes.add(obj)
        obj.parentPackage = this
    }

    fun addInterface(file: String, obj: MofInterface) {
        model.interfaceList.add(obj)
        model.refHandler.setRef(file, obj.xmiId, obj)
        this.interfaces.add(obj)
        obj.parentPackage = this
    }

    override fun hashCode(): Int = arrayOf(xmiId).contentHashCode()
    override fun equals(other: Any?): Boolean = when {
        other !is MofClass -> false
        xmiId != other.xmiId -> false
        else -> true
    }

    override fun toString(): String = "${parentPackage?.qualifiedName}.$name"
}

interface MofType {
    val model: MofModel
    val name: String
    val xmiId: String
    var parentPackage: MofPackage?

    val ownedAttribute: List<MofProperty>
    val associationOwnedAttribute: Set<MofProperty>
    /** union of ownedAttribute and associationOwnedAttribute */
    val attribute: Set<MofProperty>

    // -- derived --
    val qualifiedName: String
    val validName: String
    val isAbstract: Boolean
    val isPrimitive: Boolean
    /** a type from outside the XMI, given by the generator's referencedTypeMapping (no code is generated for it) */
    val isExternal: Boolean get() = false
    val hasSubtypes: Boolean

    val ownedRedefiningAttribute: List<MofProperty>

    val allOwnedAttributes: Set<MofProperty>
    val allAssociationOwnedAttribute: Set<MofProperty>
    /** union of allOwnedAttributes and allAssociationOwnedAttribute */
    val allAttribute:Set<MofProperty>

    val superTypes: Set<MofType>
    val allSuperTypes: Set<MofType>
    val subTypes: Set<MofType>
    val allSubTypes: Set<MofType>
    val concreteSubclasses: Set<MofClass>

    /**
     * Returns all properties inherited from superclasses plus owned properties, with duplicate resolution.
     * When the same property appears multiple times (e.g., from diamond inheritance), resolves conflicts using
     * type covariance and multiplicity narrowing. Excludes properties that have been redefined.
     * Results are grouped by their defining parent class.
     */
    val allNormalisedOwnedAttribute: List<MofClassAttributeImplInfo>
    val allNormalisedAssociationOwnedAttribute: List<MofClassAttributeImplInfo>
    val allNormalisedAttribute: List<MofClassAttributeImplInfo>

    fun isSubtypeOf(superType: MofType): Boolean
}

class MofEnum(
    override val model: MofModel,
    override val name: String,
    override val xmiId: String,
) : MofType {
    override var parentPackage: MofPackage? = null
    var comment: String? = null
    /** the enumeration literals, in XMI order */
    val literals: MutableList<MofEnumLiteral> = mutableListOf()
    override val ownedAttribute: List<MofProperty> = emptyList()
    override val associationOwnedAttribute: Set<MofProperty> = emptySet()

    // --- derived ---
    override val qualifiedName: String get() = parentPackage?.let { it.qualifiedName + "." + name } ?: name
    override val validName: String by lazy { kotlinValidName(name) }
    override val isAbstract: Boolean = false
    override val isPrimitive: Boolean = true
    override val hasSubtypes: Boolean = false
    override val attribute: Set<MofProperty> = emptySet()
    override val allOwnedAttributes: Set<MofProperty> = emptySet()
    override val allAssociationOwnedAttribute: Set<MofProperty> = emptySet()
    override val allAttribute: Set<MofProperty> = emptySet()
    override val ownedRedefiningAttribute: List<MofProperty> = emptyList()
    override val superTypes: Set<MofType> = emptySet()
    override val allSuperTypes: Set<MofType> = emptySet()
    override val subTypes: Set<MofType> = emptySet()
    override val allSubTypes: Set<MofType> = emptySet()
    override val concreteSubclasses: Set<MofClass> = emptySet()

    override val allNormalisedOwnedAttribute: List<MofClassAttributeImplInfo> = emptyList()
    override val allNormalisedAssociationOwnedAttribute: List<MofClassAttributeImplInfo> = emptyList()

    override val allNormalisedAttribute: List<MofClassAttributeImplInfo> = emptyList()

    override fun isSubtypeOf(superType: MofType): Boolean = false

    override fun hashCode(): Int = xmiId.hashCode()
    override fun equals(other: Any?): Boolean = when {
        other !is MofEnum -> false
        xmiId != other.xmiId -> false
        else -> true
    }

    override fun toString(): String = "${parentPackage?.qualifiedName}.$name"
}

abstract class MofAbstractType() : MofType {

    override var parentPackage: MofPackage? = null
    var comment: String? = null
    val generalizations: MutableList<String> = mutableListOf() // Stores xmi:idref of general classes
    override val ownedAttribute: MutableList<MofProperty> = mutableListOf()
    val operations: MutableList<MofOperation> = mutableListOf()
    /** constraints owned by this type or by its operations (e.g. OCL derivations) */
    val ownedRule: MutableList<MofConstraint> = mutableListOf()

    // --- derived ---
    override val validName: String by lazy { kotlinValidName(name) }
    override val isPrimitive: Boolean by lazy { model.isPrimitive(this) }
    override val qualifiedName: String get() = parentPackage?.let { it.qualifiedName + "." + name } ?: name

    override val superTypes: Set<MofType>
        get() = generalizations.map {
            model.findTypeById(it) ?: error("Type '${it}' not found")
        }.toSet()
    override val allSuperTypes: Set<MofType> by lazy { superTypes.transitiveClosure { it.superTypes }.toSet() }
    override val subTypes: Set<MofType> by lazy {
        model.allClasses.filter { it.superTypes.contains(this) }.toSet()
    }

    override val allSubTypes: Set<MofType> by lazy {
        model.allClasses.filter { it.allSuperTypes.contains(this) }.toSet()
    }

    override val hasSubtypes: Boolean get() = subTypes.isNotEmpty()

    override val attribute: Set<MofProperty> by lazy { (ownedAttribute + associationOwnedAttribute).toSet() }

    override val allOwnedAttributes get() = (allSuperTypes.flatMap { it.ownedAttribute } + ownedAttribute).toSet()
    override val ownedRedefiningAttribute get() = ownedAttribute.filter { it.isRedefining }
    val allRedefiningAttribute by lazy { (allSuperTypes.flatMap { it.ownedRedefiningAttribute } + ownedRedefiningAttribute).toSet() }

    /**
     * The inherited stored properties that an owned derived property of this type redefines under another name
     * (e.g. KerML Connector::sourceFeature redefines Relationship::source): for this type they are derived too.
     */
    val ownedRedefinedByDerived: List<MofRedefinedByDerived> by lazy {
        val ownedNames = ownedAttribute.map { it.nameInXmi }.toSet()
        ownedAttribute.filter { it.isComputed }.flatMap { d ->
            d.allRedefinedProperty.filter { r -> r.isComputed.not() && r.nameInXmi != d.nameInXmi && r.nameInXmi !in ownedNames }
                .map { r -> MofRedefinedByDerived(this, r, d) }
        }.distinctBy { it.redefined.nameInXmi }
    }

    override val allNormalisedOwnedAttribute: List<MofClassAttributeImplInfo> by lazy {
        // 2. Recursively get the normalized properties from all superclasses
        val inheritedProperties = superTypes.flatMap { st -> st.allNormalisedOwnedAttribute.flatMap { c -> c.attributes.map { r -> r.attribute } } }.toSet()
        val allCandidateProperties = ownedAttribute + inheritedProperties
        // 4. Get ALL redefined targets from EVERY candidate property
        val redefinedTargets = allCandidateProperties.flatMap { it.redefinedProperty }.toSet()
        // 5. Filter out any property that was a target of redefinition
        val survivingProperties = allCandidateProperties.filter { it !in redefinedTargets }.toSet()

        val deduplicatedProperties = linkedMapOf<String, MofProperty>()
        for (prop in survivingProperties) {
            val key = prop.validName
            val existing = deduplicatedProperties[key]
            if (existing == null) {
                deduplicatedProperties[key] = prop
            } else {
                // --- COLLISION RESOLUTION ---
                // 1. Identity: They are literally the exact same property inherited from a common ancestor.
                if (existing == prop) {
                    continue
                }

                // 2. Type Narrowing (Covariance):
                // If they have different types, we MUST pick the subtype.
                // e.g., If existing is 'Element' and prop is 'Activity', we must keep 'Activity'.
                if (prop.parentType!!.isSubtypeOf(existing.parentType!!)) {
                    deduplicatedProperties[key] = prop
                } else if (existing.parentType!!.isSubtypeOf(prop.parentType!!)) {
                    // Keep the 'existing' one, it is already the narrower type
                    continue
                }
                // 3. Multiplicity Narrowing:
                // If types are identical, but one restricts the multiplicity (e.g., [0..*] vs [0..1]),
                // pick the scalar [0..1] version, as a scalar can conceptually satisfy a collection
                // contract in your generated getters/setters.
                else if (prop.upperBound == 1 && existing.upperBound != 1) {
                    deduplicatedProperties[key] = prop
                } else if (existing.upperBound == 1 && prop.upperBound != 1) {
                    continue
                }
                // 4. Irresolvable Conflict (Fallback)
                // They have the same name, but completely incompatible types (e.g., String vs Int).
                // This means the source UML is fundamentally broken/ill-formed.
                else {
                    throw IllegalStateException(
                        "Irresolvable property collision in flat implementation. " +
                                "Property '${prop.name}' has conflicting types: '${existing.parentType!!.name}' and '${prop.parentType!!.name}'."
                    )
                }
            }
        }
        val normalized = deduplicatedProperties.values
        val grps = normalized.groupBy { it.parentType!! }
        grps.map { (cls, props) ->
            val attrs = props.map { p ->
                val brdgs = p.requiredBridgingProperty(normalized).map { Pair(p, it) }
                MofRedefinedAttributeImplInfo(p, brdgs)
            }
            MofClassAttributeImplInfo(cls, attrs)
        }
    }

    val bridgingOwnedAttributes: Set<MofAttributeBridging> by lazy {
        val byName = mutableMapOf<String, MofAttributeBridging>()
        allNormalisedOwnedAttribute.forEach { (cls, props) ->
            props.forEach { p ->
                p.bridges.forEach { (n, o) ->
                    if (byName.containsKey(o.validName)) {
                        byName[o.validName]!!.redefinedBy.add(n)
                    } else {
                        byName[o.validName] = MofAttributeBridging(o).also {
                            it.redefinedBy.add(n)
                        }
                    }
                }
            }
        }
        byName.values.toSet()
    }

    val allNormalisedAttributeFlat: Set<MofProperty> by lazy {
        allNormalisedOwnedAttribute.flatMap { c -> c.attributes.map { r -> r.attribute } }.toSet()
    }

    override val associationOwnedAttribute: MutableSet<MofProperty> = mutableSetOf()

    override val allAssociationOwnedAttribute by lazy {
        (allSuperTypes.flatMap { it.associationOwnedAttribute } + associationOwnedAttribute).toSet()
    }

    override val allNormalisedAssociationOwnedAttribute: List<MofClassAttributeImplInfo> by lazy {
        // 2. Recursively get the normalized properties from all superclasses
        val inheritedProperties = superTypes.flatMap { st -> st.allNormalisedAssociationOwnedAttribute.flatMap { c -> c.attributes.map { r -> r.attribute } } }.toSet()
        val allCandidateProperties = associationOwnedAttribute + inheritedProperties
        // 4. Get ALL redefined targets from EVERY candidate property
        val redefinedTargets = allCandidateProperties.flatMap { it.redefinedProperty }.toSet()
        // 5. Filter out any property that was a target of redefinition
        val survivingProperties = allCandidateProperties.filter { it !in redefinedTargets }.toSet()

        val deduplicatedProperties = linkedMapOf<String, MofProperty>()
        for (prop in survivingProperties) {
            val key = prop.validName
            val existing = deduplicatedProperties[key]
            if (existing == null) {
                deduplicatedProperties[key] = prop
            } else {
                // --- COLLISION RESOLUTION ---
                // 1. Identity: They are literally the exact same property inherited from a common ancestor.
                if (existing == prop) {
                    continue
                }

                // 2. Type Narrowing (Covariance):
                // If they have different types, we MUST pick the subtype.
                // e.g., If existing is 'Element' and prop is 'Activity', we must keep 'Activity'.
                if (prop.parentType!!.isSubtypeOf(existing.parentType!!)) {
                    deduplicatedProperties[key] = prop
                } else if (existing.parentType!!.isSubtypeOf(prop.parentType!!)) {
                    // Keep the 'existing' one, it is already the narrower type
                    continue
                }
                // 3. Multiplicity Narrowing:
                // If types are identical, but one restricts the multiplicity (e.g., [0..*] vs [0..1]),
                // pick the scalar [0..1] version, as a scalar can conceptually satisfy a collection
                // contract in your generated getters/setters.
                else if (prop.upperBound == 1 && existing.upperBound != 1) {
                    deduplicatedProperties[key] = prop
                } else if (existing.upperBound == 1 && prop.upperBound != 1) {
                    continue
                }
                // 4. Irresolvable Conflict (Fallback)
                // They have the same name, but completely incompatible types (e.g., String vs Int).
                // This means the source UML is fundamentally broken/ill-formed.
                else {
                    throw IllegalStateException(
                        "Irresolvable property collision in flat implementation. " +
                                "Property '${prop.name}' has conflicting types: '${existing.parentType!!.name}' and '${prop.parentType!!.name}'."
                    )
                }
            }
        }
        val normalized = deduplicatedProperties.values
        val grps = normalized.groupBy { it.parentType!! }
        grps.map { (cls, props) ->
            val attrs = props.map { p ->
                val brdgs = p.requiredBridgingProperty(normalized).map { Pair(p, it) }
                MofRedefinedAttributeImplInfo(p, brdgs)
            }
            MofClassAttributeImplInfo(cls, attrs)
        }
    }

    val bridgingAssociationOwnedAttributes: Set<MofAttributeBridging> by lazy {
        val byName = mutableMapOf<String, MofAttributeBridging>()
        allNormalisedAssociationOwnedAttribute.forEach { (cls, props) ->
            props.forEach { p ->
                p.bridges.forEach { (n, o) ->
                    if (byName.containsKey(o.validName)) {
                        byName[o.validName]!!.redefinedBy.add(n)
                    } else {
                        byName[o.validName] = MofAttributeBridging(o).also {
                            it.redefinedBy.add(n)
                        }
                    }
                }
            }
        }
        byName.values.toSet()
    }

    override val allAttribute: Set<MofProperty> by lazy { allOwnedAttributes + allAssociationOwnedAttribute }

    /**
     * For each derived union implemented by this type, the implemented properties that subset it
     * (directly, or through a property they redefine). The union is computed from them.
     */
    val unionImpls: List<MofUnionImpl> by lazy {
        val all = allNormalisedAttribute.flatMap { c -> c.attributes.map { r -> r.attribute } }
        all.filter { it.isDerivedUnion }.map { u ->
            val targets = setOf(u) + u.allRedefinedProperty
            val subsetters = all.filter { a ->
                a != u && (setOf(a) + a.allRedefinedProperty).any { x -> x.subsettedProperty.any { it in targets } }
            }
            MofUnionImpl(u, subsetters)
        }
    }

    override val allNormalisedAttribute: List<MofClassAttributeImplInfo> by lazy {
        // 2. Recursively get the normalized properties from all superclasses
        val inheritedProperties = superTypes.flatMap { st -> st.allNormalisedAttribute.flatMap { c -> c.attributes.map { r -> r.attribute } } }.toSet()
        val allCandidateProperties = attribute + inheritedProperties
        // 4. Get ALL redefined targets from EVERY candidate property
        val redefinedTargets = allCandidateProperties.flatMap { it.redefinedProperty }.toSet()
        // 5. Filter out any property that was a target of redefinition
        val survivingProperties = allCandidateProperties.filter { it !in redefinedTargets }.toSet()

        val deduplicatedProperties = linkedMapOf<String, MofProperty>()
        for (prop in survivingProperties) {
            val key = prop.validName
            val existing = deduplicatedProperties[key]
            if (existing == null) {
                deduplicatedProperties[key] = prop
            } else {
                // --- COLLISION RESOLUTION ---
                // 1. Identity: They are literally the exact same property inherited from a common ancestor.
                if (existing == prop) {
                    continue
                }

                // 2. Type Narrowing (Covariance):
                // If they have different types, we MUST pick the subtype.
                // e.g., If existing is 'Element' and prop is 'Activity', we must keep 'Activity'.
                if (prop.parentType!!.isSubtypeOf(existing.parentType!!)) {
                    deduplicatedProperties[key] = prop
                } else if (existing.parentType!!.isSubtypeOf(prop.parentType!!)) {
                    // Keep the 'existing' one, it is already the narrower type
                    continue
                }
                // 3. Multiplicity Narrowing:
                // If types are identical, but one restricts the multiplicity (e.g., [0..*] vs [0..1]),
                // pick the scalar [0..1] version, as a scalar can conceptually satisfy a collection
                // contract in your generated getters/setters.
                else if (prop.upperBound == 1 && existing.upperBound != 1) {
                    deduplicatedProperties[key] = prop
                } else if (existing.upperBound == 1 && prop.upperBound != 1) {
                    continue
                }
                // 4. Irresolvable Conflict (Fallback)
                // They have the same name, but completely incompatible types (e.g., String vs Int).
                // This means the source UML is fundamentally broken/ill-formed.
                else {
                    throw IllegalStateException(
                        "Irresolvable property collision in flat implementation. " +
                                "Property '${prop.name}' has conflicting types: '${existing.parentType!!.name}' and '${prop.parentType!!.name}'."
                    )
                }
            }
        }
        val normalized = deduplicatedProperties.values
        val grps = normalized.groupBy { it.parentType!! }
        grps.map { (cls, props) ->
            val attrs = props.map { p ->
                val brdgs = p.requiredBridgingProperty(normalized).map { Pair(p, it) }
                MofRedefinedAttributeImplInfo(p, brdgs)
            }
            MofClassAttributeImplInfo(cls, attrs)
        }
    }
    val bridgingAttributes: Set<MofAttributeBridging> by lazy {
        val byName = mutableMapOf<String, MofAttributeBridging>()
        allNormalisedAttribute.forEach { (cls, props) ->
            props.forEach { p ->
                p.bridges.forEach { (n, o) ->
                    if (byName.containsKey(o.validName)) {
                        byName[o.validName]!!.redefinedBy.add(n)
                    } else {
                        byName[o.validName] = MofAttributeBridging(o).also {
                            it.redefinedBy.add(n)
                        }
                    }
                }
            }
        }
        byName.values.toSet()
    }


    /**
     * Checks if 'self' inherits from 'superType' in the metamodel.
     */
    override fun isSubtypeOf(superType: MofType): Boolean {
        if (this == superType) return true

        // Recursively check if any of the superclasses match
        return this.superTypes.any { it.isSubtypeOf(superType) }
    }
}

class MofInterface(
    override val model: MofModel,
    override val name: String,
    override val xmiId: String,
) : MofAbstractType() {

    override val isAbstract: Boolean = true
    override val isPrimitive: Boolean by lazy { model.isPrimitive(this) }

    override val concreteSubclasses: Set<MofClass> by lazy { model.classList.filter { !it.isAbstract && it.allSuperTypes.contains(this) }.toSet() }

}

open class MofClass(
    override val model: MofModel,
    override val name: String,
    override val xmiId: String,
) : MofAbstractType() {

    override var isAbstract: Boolean = false
    val allCompositeAttribute: List<MofProperty> by lazy { allNormalisedAttributeFlat.filter { it.isComposite } }
    val allReferenceAttribute: List<MofProperty> by lazy { allNormalisedAttributeFlat.filter { it.isReference } }
    /** composite attributes that hold stored values, i.e. not derived-only (derived unions are stored) */
    val allStoredCompositeAttribute: List<MofProperty> by lazy { allCompositeAttribute.filter { it.isComputed.not() } }
    /** reference attributes that hold stored values, i.e. not derived-only (derived unions are stored) */
    val allStoredReferenceAttribute: List<MofProperty> by lazy { allReferenceAttribute.filter { it.isComputed.not() } }
    /** composite attributes that are not derived at all (neither derived-only nor derived union) */
    val allNotDerivedCompositeAttribute: List<MofProperty> by lazy { allCompositeAttribute.filter { it.isComputed.not() } }
    /** reference attributes that are not derived at all (neither derived-only nor derived union) */
    val allNotDerivedReferenceAttribute: List<MofProperty> by lazy { allReferenceAttribute.filter { it.isComputed.not() } }
    override val concreteSubclasses: Set<MofClass> by lazy {
        ((if (isAbstract) mutableListOf() else mutableListOf(this)) +
                model.classList.filter { !it.isAbstract && it.allSuperTypes.contains(this) }).toSet()
    }

    /**
     * For the reflective (by-name) API: the features of this class (inherited ones included, derived ones too), by their names in the metamodel.
     * The properties are the ones the builder uses (after redefinition). A redefined property's name, if it differs,
     * is also given, for the redefining property.
     */
    val reflectiveFeatures: List<MofReflectiveFeature> by lazy {
        val normalized = allNormalisedAttributeFlat.toList()
        val byName = linkedMapOf<String, MofProperty>()
        normalized.forEach { p -> byName.putIfAbsent(p.name, p) }
        normalized.forEach { p -> p.allRedefinedProperty.forEach { r -> byName.putIfAbsent(r.name, p) } }
        byName.map { (n, p) -> MofReflectiveFeature(n, p) }
    }

    /** all supertypes, most specific first (a class comes before all its supertypes) */
    val allSuperTypesMostSpecificFirst: List<MofType> by lazy {
        allSuperTypes.sortedWith(compareByDescending<MofType> { it.allSuperTypes.size }.thenBy { it.name })
    }

    fun addAttribute(file: String, attr: MofProperty) {
        model.refHandler.setRef(file, attr.xmiId, attr)
        this.ownedAttribute.add(attr)
        attr.parentType = this
    }

    override fun hashCode(): Int = xmiId.hashCode()
    override fun equals(other: Any?): Boolean = when {
        other !is MofClass -> false
        xmiId != other.xmiId -> false
        else -> true
    }

    override fun toString(): String = "${parentPackage?.qualifiedName}.$name"
}

class ExternalReferenceClass(
    model: MofModel,
    href: String,
    name: String
) : MofClass(model, name, href) {

    override val isExternal: Boolean get() = true

    override fun hashCode(): Int = xmiId.hashCode()
    override fun equals(other: Any?): Boolean = when {
        other !is ExternalReferenceClass -> false
        xmiId != other.xmiId -> false
        else -> true
    }

    override fun toString(): String = "ExternalRef($xmiId)"
}

class MofProperty(
    val model: MofModel,
    val nameInXmi: String,
    val xmiId: String,
) {
    var parentType: MofType? = null
    var comment: String? = null
    var typeXmiId: String? = null // For internal references like _MOF-Reflection-Element
    var typeHref: String? = null // For external references like PrimitiveTypes.xmi#String
    var lowerBound: Int = 0
    var upperBound: Int = 1 // -1 for unbounded (*)
    var isDerived: Boolean = false
    var isDerivedUnion: Boolean = false
    var isReadOnly: Boolean = false
    var isOrdered: Boolean = false
    var isUnique: Boolean = true
    var isAssociationOwned: Boolean = false
    var aggregation: MofAggregationKind = MofAggregationKind.NONE
    var associationXmiId: String? = null // To link with MofAssociation
    val redefinedPropertyRef: Set<String> = mutableSetOf()
    val subsettedPropertyRef: Set<String> = mutableSetOf()
    var opposite: MofProperty? = null
    var association: MofAssociation? = null
    /** the 'defaultValue' of the property in the XMI, if it has one */
    var defaultValue: MofDefaultValue? = null

    // --- derived ---
    val name: String
        get() = when {
            isAssociationOwned -> (association!!.name ?: association!!.xmiId) + "_" + nameInXmi.ifBlank { type.name.decapitalise }
            else -> nameInXmi.ifBlank { type.name.decapitalise }
        }
    val attrName by lazy {
        when {
            (1 == upperBound) -> name
            else -> when {
                (false == isUnique) and (false == isOrdered) -> name + "Bag"
                (true == isUnique) and (false == isOrdered) -> name + "Set"
                (false == isUnique) and (true == isOrdered) -> name + "List"
                (true == isUnique) and (true == isOrdered) -> name + "OrderedSet"
                else -> "ERROR(normalising property name of '$qualifiedName')"
            }
        }
    }
    val validName by lazy { kotlinValidName(attrName) }
    val qualifiedName: String get() = parentType?.let { it.qualifiedName + "." + name } ?: name
    val type: MofType by lazy {
        typeXmiId?.let { model.findTypeById(it) }
            ?: typeHref?.let { model.findTypeById(it) }
            ?: model.UnknownType(xmiId)
    }
    val colTypeName by lazy {
        when {
            isSingle -> "ERROR: '$qualifiedName' is not a collection type"

            else -> when {
                (false == isUnique) and (false == isOrdered) -> "Bag"
                (true == isUnique) and (false == isOrdered) -> "Set"
                (false == isUnique) and (true == isOrdered) -> "List"
                (true == isUnique) and (true == isOrdered) -> "OrderedSet"
                else -> "ERROR: getting collection type name for '$qualifiedName'"
            }
        }
    }
    val colTypeNameLower by lazy {
        when {
            isSingle -> "ERROR: '$qualifiedName' is not a collection type"

            else -> when {
                (false == isUnique) and (false == isOrdered) -> "bag"
                (true == isUnique) and (false == isOrdered) -> "set"
                (false == isUnique) and (true == isOrdered) -> "list"
                (true == isUnique) and (true == isOrdered) -> "orderedSet"
                else -> "ERROR: getting collection type name for '$qualifiedName'"
            }
        }
    }
    val validTypeName by lazy {
        when {
            isSingle -> when {
                isOptional -> type.validName + "?"
                else -> type.validName
            }

            else -> "$colTypeName<${type.validName}>"
        }
    }
    val validTypeNameNotNullable by lazy {
        when {
            isSingle -> type.validName
            else -> "$colTypeName<${type.validName}>"
        }
    }

    /** the name of the type as in the metamodel, e.g. 'UnlimitedNatural' for a primitive type that is mapped to Long */
    val typeNameInXmi: String
        get() = when (val t = type) {
            is ExternalReferenceClass -> when {
                t.xmiId == "UNKOWN" -> "Any"
                else -> t.xmiId.substringAfterLast('#').substringAfterLast('/')
            }
            else -> t.name
        }

    /**
     * the Kotlin expression for the default value of a stored, single-valued property of a primitive or enumeration type,
     * e.g. 'false', '0L', or the fully qualified enumeration literal; null if the property has no (usable) default.
     * A literal with no 'value' attribute has the XMI default value of its type (false, 0, 0.0, "").
     * Defaults given by an expression (OpaqueExpression) are not used.
     */
    val defaultValueCode: String? by lazy {
        val dv = defaultValue
        when {
            null == dv || isDerived || isDerivedUnion || !isSingle -> null
            else -> when (val t = type) {
                is MofEnum -> {
                    val litId = dv.instanceRef
                    val lit = t.literals.firstOrNull { it.xmiId == litId || it.name == dv.value }
                    when {
                        null == lit || "InstanceValue" != dv.xmiType && null == dv.value -> null
                        else -> {
                            val tp = model.generateParameters["TARGET_PACKAGE"] as? String
                            val pkg = t.parentPackage?.qualifiedName
                            if (null == tp || null == pkg) null else "$tp.api.$pkg.${t.validName}.${lit.validName}"
                        }
                    }
                }

                else -> when {
                    dv.xmiType !in setOf("LiteralBoolean", "LiteralInteger", "LiteralReal", "LiteralString", "LiteralUnlimitedNatural") -> null
                    else -> when (typeNameInXmi) {
                        "Boolean" -> when (dv.value?.trim()) {
                            null, "", "false" -> "false"
                            "true" -> "true"
                            else -> null
                        }

                        "Integer", "UnlimitedNatural" -> when (val v = dv.value?.trim()) {
                            null, "" -> "0L"
                            "*" -> if (isUnlimitedNatural) "-1L" else null
                            else -> v.toLongOrNull()?.let { "${it}L" }
                        }

                        "Real" -> when (val v = dv.value?.trim()) {
                            null, "" -> "0.0"
                            else -> v.toDoubleOrNull()?.toString()
                        }

                        "String" -> "\"" + (dv.value ?: "").replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$") + "\""
                        else -> null
                    }
                }
            }
        }
    }
    val hasDefaultValue: Boolean get() = null != defaultValueCode

    /** the type is UnlimitedNatural, whose value '*' is -1 */
    val isUnlimitedNatural: Boolean get() = "UnlimitedNatural" == typeNameInXmi

    val isOptional: Boolean get() = 0 == lowerBound && isSingle // possibly empty collections are not treated as optional, just maybe empty
    val isSingle: Boolean get() = 1 == upperBound
    val isCollection: Boolean get() = -1 == upperBound || 1 < upperBound
    val isComposite get() = aggregation == MofAggregationKind.composite || type.isPrimitive
    val isReference get() = isComposite.not() && type !is MofEnum
    val isOverride
        get() = parentType?.allSuperTypes?.any { sc ->
            sc.allOwnedAttributes.any { it.validName == this.validName }
        } ?: false
    val hasOpposite: Boolean get() = opposite != null
    val isNameRedefined get() = allRedefinedProperty.any { it.name != this.name }
    val isTypeRedefined get() = allRedefinedProperty.any { it.type != this.type }
    val isValidNameRedefined get() = allRedefinedProperty.any { it.validName != this.validName }
    val isGenTypeRedefined get() = isTypeRedefined || isValidNameRedefined.not()


    //val isRedefined by lazy { parentType!!.allRedefiningAttribute.contains(this) }
    val isRedefining get() = redefinedPropertyRef.isNotEmpty()

    // all redefinedProperties, that are owned by this class (or supertypes)
    // some situations can have a redefinition of something not owned
    val redefinedProperty by lazy {
        parentType!!.allOwnedAttributes.filter { redefinedPropertyRef.contains(it.xmiId) }
    }

    val allRedefinedProperty: Set<MofProperty> by lazy {
        val byNormName = linkedMapOf<String, MofProperty>()
        val visited = mutableSetOf<String>()
        val queue = redefinedProperty.toMutableList()
        var index = 0

        while (index < queue.size) {
            val prop = queue[index++]
            if (!visited.add(prop.xmiId)) continue

            byNormName.putIfAbsent(prop.validName, prop)
            queue.addAll(prop.redefinedProperty)
        }

        byNormName.values.toSet()
    }

    // due to codgen names of properties, and redefining changing names
    // a redefined property may need to implement bridging properties
    fun requiredBridgingProperty(normalized: Collection<MofProperty>): List<MofProperty> {
        return allRedefinedProperty
            .filter {
                // bridge redefined things with a different name
                it.validName != this.validName &&
                        // if not in the set of implemented/normalized properties
                        normalized.contains(it).not()
            }
    }

    /** derived, but not a derived union: computed by a derivation, has no stored value */
    val isDerivedOnly: Boolean get() = isDerived && isDerivedUnion.not()

    /** derived or derived union: has no stored value */
    val isComputed: Boolean get() = isDerived || isDerivedUnion

    /**
     * stored, but a type below its owner has a derived property that redefines it (under this or another name):
     * as an AGL property it is 'val', because AGL does not allow a derived ('drv') property to redefine a 'var' (W6)
     */
    val isRedefinedAsDerived: Boolean by lazy {
        isComputed.not() && (parentType?.allSubTypes ?: emptySet()).any { st ->
            st.ownedAttribute.any { d -> d.isComputed && this in d.allRedefinedProperty }
        }
    }

    /**
     * The OCL expression that derives this property, if the XMI has one.
     * KerML/SysML: a constraint on the owning class named 'derive...' with body '<name> = <expr>'.
     * UML: a constraint on an operation, constraining this property, with body 'result = <expr>'.
     */
    /** the constraint that derives this property and the expression part of its body */
    private val derivation: Pair<MofConstraint, String>? by lazy {
        val rules = (parentType as? MofAbstractType)?.ownedRule ?: emptyList()
        val byProperty = rules.filter { it.constrainedElement.contains(xmiId) }.firstNotNullOfOrNull { r ->
            Regex("^\\s*result\\s*=\\s*(.*)$", RegexOption.DOT_MATCHES_ALL).find(r.body)?.groupValues?.get(1)?.let { Pair(r, it) }
        }
        (byProperty ?: rules
            .filter { it.name.startsWith("derive") }
            .firstNotNullOfOrNull { r -> Regex("^\\s*${Regex.escape(nameInXmi)}\\s*=\\s*(.*)$", RegexOption.DOT_MATCHES_ALL).find(r.body)?.groupValues?.get(1)?.let { Pair(r, it) } })
            ?.let { (r, e) -> Pair(r, e.trim()) }
    }

    val derivationOcl: String? get() = derivation?.second

    /**
     * Documentation of the derivation: the original OCL constraint, exactly as in the XMI (name, language and body),
     * and why it was not translated. Made safe for a Kotlin block comment.
     */
    val derivationDoc: String
        get() {
            val d = derivation ?: return "No OCL derivation in the source XMI."
            val (rule, _) = d
            val lines = mutableListOf("OCL constraint '${rule.name}'${rule.language?.let { " ($it)" } ?: ""}:")
            lines.add("<pre>")
            lines.addAll(rule.body.trimEnd().lines())
            lines.add("</pre>")
            derivationTranslation.second?.let { lines.add("Not translated: $it.") }
            return lines.joinToString("\n * ") { it.replace("*/", "* /").replace("/*", "/ *") }
        }

    /** Kotlin code translated from [derivationOcl], or the reason it could not be translated */
    private val derivationTranslation: Pair<String?, String?> by lazy {
        derivationOcl?.let { OclToKotlin(model).translateOrReason(this, it) } ?: Pair(null, "no OCL")
    }

    /** Kotlin code computing this property from 'self', translated from [derivationOcl]; null if it could not be translated */
    val derivationKotlin: String? get() = derivationTranslation.first

    /** properties that this property subsets and that hold stored values */
    val storedSubsettedProperty: Set<MofProperty> get() = subsettedProperty.filter { it.isComputed.not() }.toSet()
    val isSubsettingStored: Boolean get() = storedSubsettedProperty.isNotEmpty()
    /** properties that subset this property and that hold stored values */
    val storedSubsettingProperty: Set<MofProperty> get() = subsettingProperty.filter { it.isComputed.not() }.toSet()
    val isSubsettedStored: Boolean get() = storedSubsettingProperty.isNotEmpty()
    /** the opposite end holds stored values, so it must be kept in step */
    val hasStoredOpposite: Boolean get() = opposite?.isComputed == false

    /** the properties that this property subsets, directly or through the properties it subsets or redefines (itself not included) */
    val allSubsettedProperty: Set<MofProperty> by lazy {
        val result = linkedSetOf<MofProperty>()
        val queue = (subsettedProperty + redefinedProperty).toMutableList()
        while (queue.isNotEmpty()) {
            val p = queue.removeAt(0)
            if (result.add(p)) queue.addAll(p.subsettedProperty + p.redefinedProperty)
        }
        result
    }

    /**
     * For a stored single reference: the derived properties, of the class that owns this property, that give its value
     * from the owner of the object while it is not set.
     * They are the single derived properties (with a translated derivation) that subset this property (or a property it
     * redefines) and also subset another property, the end that holds the owner of the object (the opposite of a composite end),
     * and whose derivation does not read this property.
     * E.g. KerML Specialization.owningType subsets Specialization.specific and Relationship.owningRelatedElement,
     * so 'specific' (and 'typedFeature', 'subclassifier', ... that redefine it) is the owning Type when not set.
     */
    val impliedByOwner: List<MofProperty> by lazy {
        val pt = parentType as? MofAbstractType
        when {
            null == pt || isComputed || isSingle.not() || isReference.not() -> emptyList()
            else -> {
                val targets = setOf(this) + allRedefinedProperty
                pt.allNormalisedAttributeFlat.filter { d ->
                    d != this && d.isDerivedOnly && d.isSingle && null != d.derivationKotlin &&
                            d.allSubsettedProperty.any { it in targets } &&
                            d.allSubsettedProperty.any { it !in targets && it.opposite?.isComposite == true } &&
                            // a derivation that reads this property (e.g. Annotation.owningAnnotatedElement reads annotatedElement) would call itself
                            targets.none { t -> Regex("\\b${Regex.escape(t.nameInXmi)}\\b").containsMatchIn(d.derivationOcl ?: "") }
                }.sortedByDescending { if (it.type.isSubtypeOf(this.type)) 1 else 0 }
            }
        }
    }
    val isImpliedByOwner: Boolean get() = impliedByOwner.isNotEmpty()

    /** Kotlin expression (in the ram class) for the value implied by the owner, see [impliedByOwner]; null if none */
    val impliedByOwnerCode: String
        get() = impliedByOwner.joinToString(" ?: ") { d ->
            when {
                d.type.isSubtypeOf(this.type) -> d.validName
                else -> "(${d.validName} as? ${type.validName}_NN)"
            }
        }

    val isSubsetting get() = subsettedPropertyRef.isNotEmpty()

    /** properties that this property subsets */
    val subsettedProperty: Set<MofProperty> by lazy {
        subsettedPropertyRef.map {
            model.findPropertyById(it) ?: error("Cannot find subsettedPropertyRef '$it' in '$qualifiedName'")
        }.toSet()
    }

    val isSubsetted get() = subsettingProperty.isNotEmpty()

    /** properties that subset this property */
    val subsettingProperty: Set<MofProperty> by lazy {
        parentType!!.allOwnedAttributes.filter { it.subsettedProperty.contains(this) }.toSet() +
                parentType!!.allAssociationOwnedAttribute.filter { it.subsettedProperty.contains(this) }.toSet()
    }

    fun validSubset(other: MofProperty): Boolean {
        if(parentType!!.allAttribute.contains(other).not()) return false
        if (this.type.isSubtypeOf(other.type).not()) return false
        return true
    }

    fun invalidSubset(other: MofProperty): Boolean = validSubset(other).not()


    override fun hashCode(): Int = xmiId.hashCode()
    override fun equals(other: Any?): Boolean = when {
        other !is MofProperty -> false
        xmiId != other.xmiId -> false
        else -> true
    }

    override fun toString(): String = "${parentType?.parentPackage?.qualifiedName}.${parentType?.name}.$name"
}

data class MofClassAttributeImplInfo(
    val defClass: MofType,
    val attributes: List<MofRedefinedAttributeImplInfo>
)

data class MofRedefinedAttributeImplInfo(
    val attribute: MofProperty,
    val bridges: List<Pair<MofProperty, MofProperty>>,
)

data class MofAttributeBridging(
    val original: MofProperty
) {
    val redefinedBy = mutableListOf<MofProperty>()
}

class MofOperation(
    val model: MofModel,
    val name: String,
    val xmiId: String,
    val visibility: String = "public",
    val isQuery: Boolean = false,
    val isAbstract: Boolean = false,
    val parameters: MutableList<MofParameter> = mutableListOf(),
    val returnParameter: MofParameter? = null
) {
    // Helper to get the parent class
    var parentType: MofClass? = null

    /** the OCL body condition, if any */
    var bodyCondition: MofConstraint? = null
    val redefinedOperationRef: MutableSet<String> = mutableSetOf()

    // --- derived ---
    /**
     * A parameterless operation must not have the JVM name of a property getter (e.g. getName() and property 'name'),
     * so such an operation gets a trailing '_'.
     */
    val validName: String by lazy {
        val n = kotlinValidName(name)
        val getterNames = model.allClasses.flatMap { it.attribute }.map { p ->
            val v = p.validName
            if (v.startsWith("is") && v.length > 2 && v[2].isUpperCase()) v else "get" + v.replaceFirstChar { it.uppercase() }
        }.toSet()
        if (parameters.isEmpty() && n in getterNames) "${n}_" else n
    }

    /** the OCL expression of the body: the body condition without a leading 'result =' */
    val bodyOcl: String? by lazy {
        bodyCondition?.body?.let { b -> Regex("^\\s*result\\s*=\\s*(.*)$", RegexOption.DOT_MATCHES_ALL).find(b)?.groupValues?.get(1) ?: b }?.trim()
    }

    /**
     * Every spec operation is generated, so that OCL can call it: with its translated body, or as a TODO
     * (no body in the XMI, abstract, or not translatable); subclasses that give a body override it.
     */
    val isGenerated: Boolean get() = true

    /** the operation of a supertype that this one overrides in Kotlin, if any */
    val overridden: MofOperation? by lazy {
        parentType?.allSuperTypes?.firstNotNullOfOrNull { st -> (st as? MofAbstractType)?.operations?.firstOrNull { it.isGenerated && it.signature == signature } }
    }

    /**
     * The collection kind of the result. Kotlin needs an override to return a subtype, so when the XMI gives a
     * kind that is not a subtype of the overridden one (e.g. Set for OrderedSet), the overridden kind is used.
     */
    val resultColTypeName: String by lazy {
        val own = returnParameter?.colTypeName ?: "Bag"
        val sup = overridden?.resultColTypeName
        // a Bag is neither a Set nor a List, so a Bag result can only override a Bag result
        val subtypeOf = mapOf(
            "OrderedSet" to setOf("OrderedSet", "Set"), "Set" to setOf("Set"),
            "List" to setOf("List"), "Bag" to setOf("Bag")
        )
        if (null == sup || subtypeOf[own]!!.contains(sup)) own else sup
    }

    /** Kotlin needs an override to keep a non-null result non-null, so the result is optional only if the overridden one is */
    val resultOptional: Boolean by lazy { (returnParameter?.isOptional ?: false) && (overridden?.resultOptional ?: true) }

    val returnTypeName: String
        get() = returnParameter?.let { r ->
            val t = r.type?.validName ?: "Any"
            when {
                r.isCollection -> "$resultColTypeName<$t>"
                resultOptional -> "$t?"
                else -> t
            }
        } ?: "Unit"

    /** Kotlin parameter list, e.g. 'name: String?, other: Element' */
    val parameterDecl: String get() = parameters.mapIndexed { i, p -> "${p.kotlinName(i)}: ${p.validTypeName}" }.joinToString(", ")

    /** signature used to decide on Kotlin 'override': name and parameter types */
    val signature: String get() = "$validName(${parameters.joinToString(",") { it.validTypeName }})"

    /** true when a supertype declares an operation with the same Kotlin signature */
    val isOverride: Boolean by lazy {
        parentType?.allSuperTypes?.any { st -> (st as? MofAbstractType)?.operations?.any { it.isGenerated && it.signature == signature } ?: false } ?: false
    }

    private val translation: Pair<String?, String?> by lazy {
        when {
            true == bodyCondition?.isKotlin -> Pair(bodyCondition!!.body.trim(), null)
            true != bodyCondition?.isOcl -> Pair(null, "the body is not OCL")
            else -> bodyOcl?.let { OclToKotlin(model).translateOperationOrReason(this, it) } ?: Pair(null, "no OCL body")
        }
    }

    /** the Kotlin body: translated from the OCL, or a TODO */
    val bodyKotlin: String get() = translation.first ?: "TODO(\"Operation '${parentType?.qualifiedName}.$name' is not implemented\")"

    /** documentation: the original OCL body condition and why it was not translated; safe for a Kotlin block comment */
    val bodyDoc: String
        get() {
            val c = bodyCondition
            val lines = when {
                null == c -> mutableListOf("No OCL body in the source XMI.")
                c.isKotlin -> mutableListOf("Kotlin body condition '${c.name}' (added in the patched XMI, as OCL cannot express it):", "<pre>") + c.body.trimEnd().lines() + "</pre>"
                else -> mutableListOf("OCL body condition '${c.name}'${c.language?.let { " ($it)" } ?: ""}:", "<pre>") + c.body.trimEnd().lines() + "</pre>"
            }.toMutableList()
            if (null != c) translation.second?.let { lines.add("Not translated: $it.") }
            return lines.joinToString("\n * ") { it.replace("*/", "* /").replace("/*", "/ *") }
        }

    override fun hashCode(): Int = arrayOf(parentType, name).contentHashCode()
    override fun equals(other: Any?): Boolean = when {
        other !is MofOperation -> false
        name != other.name -> false
        parentType != other.parentType -> false
        else -> true
    }

    override fun toString(): String = "${parentType?.parentPackage?.qualifiedName}.${parentType?.name}.$name"

}

data class MofParameter(
    val model: MofModel,
    val name: String,
    val xmiId: String,
    val typeXmiId: String?,
    val typeHref: String?,
    val direction: String = "in" // "in", "out", "inout", "return"
) {
    var lowerBound: Int = 1
    var upperBound: Int = 1 // -1 for unbounded (*)
    var isOrdered: Boolean = false
    var isUnique: Boolean = true

    val type: MofType? by lazy { typeXmiId?.let { model.findTypeById(it) } ?: typeHref?.let { model.findTypeById(it) } }
    val isSingle: Boolean get() = 1 == upperBound
    val isCollection: Boolean get() = isSingle.not()
    val isOptional: Boolean get() = 0 == lowerBound && isSingle
    val colTypeName: String
        get() = when {
            isUnique && isOrdered -> "OrderedSet"
            isUnique -> "Set"
            isOrdered -> "List"
            else -> "Bag"
        }
    val validTypeName: String
        get() {
            val t = type?.validName ?: "Any"
            return when {
                isCollection -> "$colTypeName<$t>"
                isOptional -> "$t?"
                else -> t
            }
        }

    fun kotlinName(index: Int): String = if (name.isBlank()) "p$index" else kotlinValidName(name)
}

data class MofAssociation(
    val model: MofModel,
    val name: String?,
    val xmiId: String,
    var memberEnds: List<MofProperty> // Association ends are properties
) {
    var parentPackage: MofPackage? = null
}

/** a stored property [redefined] that the derived property [by] of [owner] redefines (under another name) */
data class MofRedefinedByDerived(
    val owner: MofAbstractType,
    val redefined: MofProperty,
    val by: MofProperty
)

data class MofUnionImpl(
    val union: MofProperty,
    val subsetters: List<MofProperty>
)

/** a feature of a class for the reflective API: the name it is found by, and the property that is set */
data class MofReflectiveFeature(
    val name: String,
    val property: MofProperty
)

/** a 'defaultValue' of a property: a literal (xmiType e.g. 'LiteralBoolean', with its 'value' if given) or an InstanceValue of an enumeration literal */
data class MofDefaultValue(
    val xmiType: String,
    val value: String?,
    val instanceRef: String?
)

data class MofEnumLiteral(
    val name: String,
    val xmiId: String
) {
    /**
     * the Kotlin name of the enum entry, e.g. 'in_' for 'in'.
     * A name that is not a Kotlin identifier (e.g. the Systems Modeling API Operator literals '=', '<', '<=')
     * is spelled with the names of its symbols, e.g. 'EQ', 'LT', 'LT_EQ'.
     */
    val validName: String get() = when {
        Regex("[A-Za-z_][A-Za-z0-9_]*").matches(name) -> kotlinValidName(name)
        else -> {
            val symbolNames = mapOf('=' to "EQ", '<' to "LT", '>' to "GT", '!' to "NOT", '+' to "PLUS", '-' to "MINUS", '*' to "STAR", '/' to "SLASH", '.' to "DOT", '&' to "AND", '|' to "OR")
            val parts = mutableListOf<String>()
            val word = StringBuilder()
            name.forEach { c ->
                when {
                    c.isLetterOrDigit() || c == '_' -> word.append(c)
                    else -> {
                        if (word.isNotEmpty()) { parts.add(word.toString()); word.clear() }
                        symbolNames[c]?.let { parts.add(it) }
                    }
                }
            }
            if (word.isNotEmpty()) parts.add(word.toString())
            val n = parts.joinToString("_").ifEmpty { "_" }
            if (n.first().isDigit()) "_$n" else kotlinValidName(n)
        }
    }
}

data class MofConstraint(
    val name: String,
    val language: String?,
    val body: String,
    /** xmi:ids of the constrained elements */
    val constrainedElement: List<String>
) {
    /** true unless the language names something other than OCL (e.g. 'English') */
    val isOcl: Boolean get() = null == language || language.isBlank() || language.startsWith("OCL", ignoreCase = true)

    /** true when the language is 'Kotlin': the body is a Kotlin expression, used as is (added in a patched XMI where OCL can't express the rule) */
    val isKotlin: Boolean get() = "Kotlin".equals(language?.trim(), ignoreCase = true)
}

enum class MofAggregationKind {
    NONE, reference, composite
}

