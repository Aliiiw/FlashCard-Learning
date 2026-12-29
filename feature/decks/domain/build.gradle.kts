plugins {
    alias(libs.plugins.flashcardKmpDomain)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.domain)
        }
    }
}
