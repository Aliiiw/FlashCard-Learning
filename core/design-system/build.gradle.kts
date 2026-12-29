plugins {
    alias(libs.plugins.flashcardKmpCompose)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.domain)
            implementation(projects.core.presentation)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
        }
    }
}
