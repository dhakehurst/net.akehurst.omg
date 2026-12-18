plugins {
    id("project-conventions")
    id("code-generator")
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(libs.nal.agl.processor)
                api(libs.nak.kotlinx.collections)
                api(libs.nak.kotlinx.utils)

                api(project(":sysml-2_0-ram"))
            }
        }
    }
}

tasks.named<generator.GenerateTask>("generate") {
    modelName = "SysML"
    instanceRoots = listOf("Package", "LibraryPackage")
    // the same sources as sysml-2_0-ram, so the types match the generated classes
    sourceXmiPaths = listOf(
        layout.projectDirectory.file("../../../uml/v2_5_1/specs/UML_2-5-1_PT_ptc-18-01-02.xmi"), // for primitive types
        layout.projectDirectory.file("../../../kerml/v1_0/specs/kerml_patched.xmi"),
        layout.projectDirectory.file("../specs/sysml_patched.xmi"),
    )
    generateDir.set(layout.projectDirectory.dir("../../../_templates/agl-types"))
    parameters = mapOf(
        "TARGET_PACKAGE" to "net.akehurst.omg.sysml.v2_0",
        "COPYRIGHT" to file(layout.projectDirectory.dir("../../../_templates/text/COPYRIGHT.txt")).readText(),
        "EXCLUDE_PACKAGE" to listOf("PrimitiveTypes")
    )
    referencedTypeMapping = mapOf(
        "https://www.omg.org/spec/UML/20161101/PrimitiveTypes.xmi#String" to "String",
        "https://www.omg.org/spec/UML/20161101/PrimitiveTypes.xmi#Integer" to "Long",
        "https://www.omg.org/spec/UML/20161101/PrimitiveTypes.xmi#Boolean" to "Boolean",
        "https://www.omg.org/spec/UML/20161101/PrimitiveTypes.xmi#Real" to "Double",
        "https://www.omg.org/spec/UML/20161101/PrimitiveTypes.xmi#UnlimitedNatural" to "Long"
    )
}

// test_SysMLText_toOmgObjects.valid_files runs over the SysML files of a directory, if given: -Psysml.valid.dir=<AGL language-repository>/languages/SysML/v2.0_2026-04/valid
// (only the first n of them with -Psysml.valid.limit=n)
tasks.named<Test>("jvmTest") {
    (project.findProperty("sysml.valid.dir") as String?)?.let {
        systemProperty("sysml.valid.dir", it)
        (project.findProperty("sysml.valid.limit") as String?)?.let { n -> systemProperty("sysml.valid.limit", n) }
        (project.findProperty("sysml.valid.issues.dir") as String?)?.let { d -> systemProperty("sysml.valid.issues.dir", d) }
        maxHeapSize = "4g"
        testLogging.showStandardStreams = true // progress per file
    }
}
