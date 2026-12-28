plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.tdvorak.nothingmodes.capabilities"
    compileSdk = 37

    defaultConfig { minSdk = 28 }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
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
    implementation(project(":nothing-integrations"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.kotlinx.coroutines.test)
}
