rootProject.name = "FlashCardLearning"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

include(":androidApp")
include(":shared")

include(":core:domain")
include(":core:data")
include(":core:presentation")
include(":core:design-system")
include(":core:monetization")

include(":feature:dashboard:presentation")
include(":feature:decks:domain")
include(":feature:decks:presentation")
include(":feature:cards:domain")
include(":feature:cards:presentation")
include(":feature:review:domain")
include(":feature:review:presentation")
include(":feature:importcards:domain")
include(":feature:importcards:data")
include(":feature:importcards:presentation")
include(":feature:settings:presentation")
