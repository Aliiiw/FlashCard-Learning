plugins {
    alias(libs.plugins.flashcardKmpCompose)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.domain)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.koin.android)
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "com.alirahimi.flashcard.core.presentation.resources"
}
