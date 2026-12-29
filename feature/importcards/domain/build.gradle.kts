plugins {
    alias(libs.plugins.flashcardKmpDomain)
    alias(libs.plugins.kotlinxSerialization)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.domain)
            implementation(libs.kotlinx.serialization.json)
        }
    }
}
