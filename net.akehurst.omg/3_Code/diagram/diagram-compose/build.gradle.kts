plugins {
    id("project-conventions")
    alias(libs.plugins.compose)
    alias(libs.plugins.kotlin.compose)
}

// Compose views of the diagram-model classes: layout-graph conversion, ladder layout, tree and table views,
// the document view and the shapes shared by the language shape registries.
kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(project(":diagram-model"))
                api(libs.nak.compose.layout.graph)
                api(libs.nak.compose.components)
                implementation(compose.ui)
                implementation(compose.foundation)
                implementation(compose.material3)
            }
        }
        jvmTest {
            dependencies {
                // off screen rendering (ImageComposeScene) of the Compose views in tests
                implementation(compose.desktop.currentOs)
            }
        }
    }
}
