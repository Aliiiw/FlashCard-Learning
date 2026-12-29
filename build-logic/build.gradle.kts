plugins {
    `kotlin-dsl`
}

dependencies {
    compileOnly(libs.gradle.android)
    compileOnly(libs.gradle.kotlin)
    compileOnly(libs.gradle.compose)
    compileOnly(libs.gradle.compose.compiler)
    compileOnly(libs.gradle.serialization)
}

gradlePlugin {
    plugins {
        register("flashcardKmpDomain") {
            id = "flashcard.kmp.domain"
            implementationClass = "com.alirahimi.flashcard.buildlogic.KmpDomainConventionPlugin"
        }
        register("flashcardKmpLibrary") {
            id = "flashcard.kmp.library"
            implementationClass = "com.alirahimi.flashcard.buildlogic.KmpLibraryConventionPlugin"
        }
        register("flashcardKmpCompose") {
            id = "flashcard.kmp.compose"
            implementationClass = "com.alirahimi.flashcard.buildlogic.KmpComposeConventionPlugin"
        }
    }
}
