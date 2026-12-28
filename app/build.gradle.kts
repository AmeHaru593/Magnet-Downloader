plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}
fun gitCommitCount(): Int = runCatching {
    ProcessBuilder("git", "rev-list", "--count", "HEAD").redirectErrorStream(true).start().inputStream.bufferedReader().readText().trim().toInt()
}.getOrDefault(0)
val baseCode = (project.findProperty("OTD_VERSION_CODE_BASE") as String?)?.toIntOrNull() ?: 1000
val storePath = project.findProperty("OTD_STORE_FILE") as String?
val storeF = if (!storePath.isNullOrBlank()) file(storePath) else null
val hasStore = storeF?.exists() == true

android {
    namespace = "com.opentorrent.downloader"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.opentorrent.downloader"
        minSdk = 26
        targetSdk = 34
        versionCode = baseCode + gitCommitCount()
        versionName = (project.findProperty("OTD_VERSION_NAME") as String?) ?: "1.0.0"
        resourceConfigurations += listOf("en", "zh-rCN", "zh-rTW", "ko", "ja")
    }
    splits { abi { isEnable = true; reset(); include("arm64-v8a", "armeabi-v7a"); isUniversalApk = false } }
    signingConfigs {
        if (hasStore) create("shared") {
            storeFile = storeF
            storePassword = project.findProperty("OTD_STORE_PASSWORD") as String?
            keyAlias = project.findProperty("OTD_KEY_ALIAS") as String?
            keyPassword = project.findProperty("OTD_KEY_PASSWORD") as String?
        }
    }
    buildTypes {
        getByName("debug") { if (hasStore) signingConfig = signingConfigs.getByName("shared"); isDebuggable = true }
        getByName("release") {
            if (hasStore) signingConfig = signingConfigs.getByName("shared")
            isMinifyEnabled = true; isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    buildFeatures { compose = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(project(":core-model")); implementation(project(":core-storage"))
    implementation(project(":core-engine-http")); implementation(project(":core-engine-bt"))
    implementation(project(":core-sound")); implementation(project(":core-theme"))
    implementation(project(":core-i18n")); implementation(project(":core-service"))
    implementation(project(":feature-tasks")); implementation(project(":feature-seeding"))
    implementation(project(":feature-settings"))
    implementation(libs.androidx.core.ktx); implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose); implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.androidx.compose.bom)); implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3); implementation(libs.androidx.compose.material.icons.extended)
}
