plugins {
    id("project-conventions")
}

// The diagram, ladder, tree, table and document model classes and their AGL types (no Compose).
// The Compose views of these models are in diagram-compose.
kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(libs.nal.agl.processor)
                api(libs.kotlinx.datetime)
            }
        }
    }
}
