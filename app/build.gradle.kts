plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Which stores a build is for: "play" (Google Play) or "web" (every other store; without Google's parts, sold on slashtype.co).
val edition = System.getenv("EDITION")?.takeIf { it.isNotBlank() } ?: "play"
require(edition == "play" || edition == "web") { "no such edition: $edition" }

android {
    sourceSets.named("main") { kotlin.directories += "src/$edition/java" }
    namespace = "co.slashtype.android"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    defaultConfig {
        applicationId = "co.slashtype.android"
        minSdk = 26
        targetSdk = 36
        versionCode = (System.getenv("BUILD_NUMBER") ?: "1").toInt()
        versionName = rootProject.file("VERSION").readText().trim()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    androidResources { localeFilters += listOf("en", "de", "fr", "es", "pt-rBR", "it", "nl", "ar", "cs", "da", "el", "fi", "iw", "hu", "in", "ja", "ko", "nb", "pl", "pt-rPT", "ro", "ru", "sv", "th", "tr", "uk", "vi", "zh-rCN", "zh-rTW") }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Signed with the upload key where the release is made, never here (README).
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true; buildConfig = true }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.core:core-ktx:1.20.0")
    if (edition == "play") {
        implementation("com.android.billingclient:billing:9.2.1")
        implementation("com.google.android.play:review:2.0.2")
    }
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.4.1")
}
