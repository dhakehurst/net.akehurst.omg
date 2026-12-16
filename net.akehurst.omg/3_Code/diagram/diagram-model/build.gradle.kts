plugins {
    id("project-conventions")
    alias(libs.plugins.serialization)
}

// The diagram, ladder, tree, table and document model classes and their AGL types (no Compose).
// The classes are @Serializable (kotlinx-serialization); DiagramModelJson gives a Json set up for them.
// The Compose views of these models are in diagram-compose.
kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(libs.nal.agl.processor)
                api(libs.kotlinx.datetime)
                api(libs.kotlinx.serialization.json)
            }
        }
    }
}
