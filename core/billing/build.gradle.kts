plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// The access code for Google Play's app reviewers, never stored on GitHub. Put it in local.properties
// (or in your user gradle.properties), for example:  reviewCode=CALM2026
// Letters and digits only. Empty = the code button is hidden.
val reviewCode: String = (
    (findProperty("reviewCode") as String?)
        ?: rootProject.file("local.properties").takeIf { it.exists() }
            ?.readLines()
            ?.map { it.trim() }
            ?.firstOrNull { it.startsWith("reviewCode=") }
            ?.substringAfter("=")
    ).orEmpty().filter { it.isLetterOrDigit() }

// The code for closed-test testers: 14 days of Premium from the moment it is entered on a phone.
// Like the review code it lives only in local.properties:  testerCode=TEST2026
// Change it for a new test round; the old code then stops working in the next build.
val testerCode: String = (
    (findProperty("testerCode") as String?)
        ?: rootProject.file("local.properties").takeIf { it.exists() }
            ?.readLines()
            ?.map { it.trim() }
            ?.firstOrNull { it.startsWith("testerCode=") }
            ?.substringAfter("=")
    ).orEmpty().filter { it.isLetterOrDigit() }

logger.lifecycle(
    if (testerCode.isEmpty()) "Tester code: not set" else "Tester code: set (${testerCode.length} characters)",
)

logger.lifecycle(
    if (reviewCode.isEmpty()) "Review code: not set"
    else "Review code: set (${reviewCode.length} characters)",
)

android {
    namespace = "com.newjourney.core.billing"
    compileSdk = 36
    defaultConfig {
        minSdk = 26
        buildConfigField("String", "REVIEW_CODE", "\"$reviewCode\"")
        buildConfigField("String", "TESTER_CODE", "\"$testerCode\"")
    }
    // BuildConfig.DEBUG decides whether the developer-only Premium preview exists.
    buildFeatures { buildConfig = true }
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
    api(project(":core:model"))
    implementation(project(":core:datastore"))
    implementation(libs.play.billing)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
}
