plugins {
    alias(libs.plugins.flashcardKmpLibrary)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.domain)
            implementation(projects.feature.importcards.domain)
        }
        androidMain.dependencies {
            implementation(libs.koin.android)
        }
    }
}
