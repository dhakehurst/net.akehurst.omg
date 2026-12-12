plugins {
    id("project-conventions")
    alias(libs.plugins.compose)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(libs.nal.agl.processor)
                api(libs.nak.compose.layout.graph)
                api(libs.nak.compose.components)
                api(libs.kotlinx.datetime)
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
