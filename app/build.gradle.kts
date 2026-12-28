import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

val appVersion =
    Properties().apply {
        rootProject.file("version.properties").inputStream().use { load(it) }
    }

// Opt-in per-ABI release splits for the IzzyOnDroid < 30 MB budget. The
// default stays a universal GitHub APK so release workflow output paths and
// Play's single AAB pipeline are unchanged.
val abiSplit = (findProperty("abiSplit") as String?)?.toBoolean() ?: false

android {
    namespace = "com.tdvorak.nothingmodes"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.tdvorak.nothingmodes"
        minSdk = 28
        targetSdk = 36
        versionCode = appVersion.getProperty("VERSION_CODE").toInt()
        versionName = appVersion.getProperty("VERSION_NAME")
        testInstrumentationRunner = "com.tdvorak.nothingmodes.HiltTestRunner"
    }

    signingConfigs {
        create("release") {
            // Play Store / release signing must come from environment or CI secrets.
            // Never hardcode passwords. If no config is present, release builds fall
            // back to the debug key for local testing.
            val keystorePath = System.getenv("NOTHING_MODES_KEYSTORE")
            if (!keystorePath.isNullOrEmpty()) {
                storeFile = file(keystorePath)
                storePassword = System.getenv("NOTHING_MODES_KEYSTORE_PASSWORD") ?: ""
                keyAlias = System.getenv("NOTHING_MODES_KEY_ALIAS") ?: ""
                keyPassword = System.getenv("NOTHING_MODES_KEY_PASSWORD") ?: ""
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    androidResources {
        generateLocaleConfig = true
        localeFilters += listOf("en", "es", "hi", "cs", "de", "fr")
    }


    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
    buildTypes {
        debug {
            isMinifyEnabled = false
            // Side-by-side debug package: never collides with an installed
            // release build, so device testing can't touch user data.
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs
                .findByName("release")
                ?.takeIf { it.storeFile?.exists() == true }
                ?: signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            ndk {
                debugSymbolLevel = "FULL"
            }
        }
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("github") {
            dimension = "distribution"
            buildConfigField("String", "DISTRIBUTION", "\"github\"")
            buildConfigField("boolean", "ENABLE_IN_APP_UPDATES", "true")
            buildConfigField("boolean", "ENABLE_LOCK_SCREEN", "true")
            manifestPlaceholders["distribution"] = "github"
        }
        create("play") {
            dimension = "distribution"
            buildConfigField("String", "DISTRIBUTION", "\"play\"")
            buildConfigField("boolean", "ENABLE_IN_APP_UPDATES", "false")
            buildConfigField("boolean", "ENABLE_LOCK_SCREEN", "false")
            manifestPlaceholders["distribution"] = "play"
        }
    }

    if (abiSplit) {
        splits {
            abi {
                isEnable = true
                reset()
                include("arm64-v8a", "armeabi-v7a")
                isUniversalApk = false
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":engine-core"))
    implementation(project(":strings"))
    implementation(project(":core-shizuku"))
    implementation(project(":device-tools"))
    implementation(project(":data"))
    implementation(project(":automation-android"))
    implementation(project(":capabilities"))
    implementation(project(":nothing-integrations"))
    implementation(project(":ui"))

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)
    debugImplementation(libs.compose.ui.tooling)

    // Play In-App Updates only ships in the Play Store flavor; the GitHub
    // flavor keeps its own APK updater (UpdateViewModel/UpdateManager).
    "playImplementation"(libs.play.app.update)

    testImplementation(libs.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.hilt.android.testing)
    kspAndroidTest(libs.hilt.compiler)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}
