plugins {
    alias(libs.plugins.flashcardKmpCompose)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.domain)
            implementation(projects.core.presentation)
            implementation(projects.core.designSystem)
            implementation(projects.feature.importcards.domain)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
        }
    }
}
