plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.newjourney.core.catalog"
    compileSdk = 36
    defaultConfig {
        minSdk = 26
        // The Firebase Storage bucket that holds the online catalog and music, for example
        // "new-journey-1234.firebasestorage.app". Empty = use only the music bundled in the app.
        buildConfigField("String", "CONTENT_BUCKET", "\"new-journey-b935c.firebasestorage.app\"")
    }
    buildFeatures { buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    // Audio is played straight from the app package; keep it uncompressed so it can be streamed.
    androidResources {
        noCompress += listOf("m4a", "mp3", "aac")
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    api(project(":core:model"))
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    testImplementation(libs.junit)
}
