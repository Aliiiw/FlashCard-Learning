package com.alirahimi.flashcard.buildlogic

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.plugins.ExtensionAware
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

internal fun Project.configureKmpBase(
    includeAndroidResources: Boolean = false
) {
    val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
    val moduleNamespace = "com.alirahimi.flashcard." +
        path.removePrefix(":").replace(":", ".").replace("-", "")

    extensions.configure<KotlinMultiplatformExtension> {
        iosArm64()
        iosSimulatorArm64()

        (this as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("androidLibrary") {
            namespace = moduleNamespace
            compileSdk = libs.findVersion("android-compileSdk").get().requiredVersion.toInt()
            minSdk = libs.findVersion("android-minSdk").get().requiredVersion.toInt()

            compilerOptions {
                jvmTarget.set(JvmTarget.JVM_11)
            }
            if (includeAndroidResources) {
                androidResources {
                    enable = true
                }
            }
            withHostTest {
                isIncludeAndroidResources = includeAndroidResources
            }
        }

        sourceSets.commonMain.dependencies {
            implementation(libs.findLibrary("kotlinx-coroutines-core").get())
        }
        sourceSets.commonTest.dependencies {
            implementation(libs.findLibrary("kotlin-test").get())
            implementation(libs.findLibrary("kotlinx-coroutines-test").get())
            implementation(libs.findLibrary("assertk").get())
            implementation(libs.findLibrary("turbine").get())
        }
    }
}

class KmpDomainConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        pluginManager.apply("com.android.kotlin.multiplatform.library")
        configureKmpBase(includeAndroidResources = false)
    }
}
