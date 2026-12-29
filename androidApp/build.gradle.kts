import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

fun propOrEnv(key: String, defaultValue: String = ""): String {
    return localProps.getProperty(key)
        ?: System.getenv(key)
        ?: defaultValue
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}

android {
    namespace = "com.alirahimi.flashcard"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.alirahimi.flashcard"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 2
        versionName = "2.0.0"
    }

    buildFeatures {
        buildConfig = true
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("foss") {
            dimension = "distribution"
            versionNameSuffix = "-foss"
            buildConfigField("Boolean", "IS_PLAY_DISTRIBUTION", "false")
        }
        create("play") {
            dimension = "distribution"
            buildConfigField("Boolean", "IS_PLAY_DISTRIBUTION", "true")

            // Defaults to Google's official test AdMob IDs; override via local.properties or CI env for production
            val admobAppId = propOrEnv("ADMOB_APP_ID", "ca-app-pub-3940256099942544~3347511713")
            val bannerId =
                propOrEnv("ADMOB_BANNER_UNIT_ID", "ca-app-pub-3940256099942544/9214589741")
            val rewardedId =
                propOrEnv("ADMOB_REWARDED_UNIT_ID", "ca-app-pub-3940256099942544/5224354917")

            manifestPlaceholders["admobAppId"] = admobAppId
            buildConfigField("String", "ADMOB_BANNER_UNIT_ID", "\"$bannerId\"")
            buildConfigField("String", "ADMOB_REWARDED_UNIT_ID", "\"$rewardedId\"")
        }
    }

    signingConfigs {
        val storeFilePath = propOrEnv("RELEASE_STORE_FILE")
        if (storeFilePath.isNotBlank() && file(storeFilePath).exists()) {
            create("release") {
                storeFile = file(storeFilePath)
                storePassword = propOrEnv("RELEASE_STORE_PASSWORD")
                keyAlias = propOrEnv("RELEASE_KEY_ALIAS")
                keyPassword = propOrEnv("RELEASE_KEY_PASSWORD")
            }
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfigs.findByName("release")?.let {
                signingConfig = it
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(projects.shared)
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.foundation)
    implementation(libs.koin.android)
    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)

    // Play Store distribution dependencies ONLY (never bundled in foss flavor)
    "playImplementation"(libs.play.services.ads)
    "playImplementation"(libs.google.ump)
    "playImplementation"(libs.play.billing.ktx)
}
