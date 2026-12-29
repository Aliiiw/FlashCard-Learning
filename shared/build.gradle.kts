import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinxSerialization)
}

kotlin {
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = false
        }
    }

    androidLibrary {
        namespace = "com.alirahimi.flashcard.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        withHostTest {
            isIncludeAndroidResources = true
        }
    }

    sourceSets {
        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.koin.android)
            implementation(libs.androidx.activity.compose)
        }
        commonMain.dependencies {
            api(projects.core.domain)
            api(projects.core.data)
            api(projects.core.presentation)
            api(projects.core.designSystem)
            api(projects.core.monetization)

            implementation(projects.feature.dashboard.presentation)
            implementation(projects.feature.decks.domain)
            implementation(projects.feature.decks.presentation)
            implementation(projects.feature.cards.domain)
            implementation(projects.feature.cards.presentation)
            implementation(projects.feature.review.domain)
            implementation(projects.feature.review.presentation)
            implementation(projects.feature.importcards.domain)
            implementation(projects.feature.importcards.data)
            implementation(projects.feature.importcards.presentation)
            implementation(projects.feature.settings.presentation)

            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.androidx.navigation.compose)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.assertk)
            implementation(libs.turbine)
            implementation(projects.feature.decks.domain)
            implementation(projects.feature.cards.domain)
            implementation(projects.feature.review.domain)
            implementation(projects.feature.importcards.domain)
        }
    }
}

compose.resources {
    generateResClass = never
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
}
