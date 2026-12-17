plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val buildNo = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
// Preview builds install NEXT TO the current app (different id) and allow screenshots for design review.
// The final Play build will drop the suffix and turn screenshot blocking back on.
val previewBuild = (System.getenv("TG_PREVIEW") ?: "1") == "1"

android {
    namespace = "com.tguard.wallet"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.tguard.wallet"
        minSdk = 26
        targetSdk = 35
        versionCode = 2000 + buildNo
        versionName = "2.0.0-k$buildNo"
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
        buildConfigField("boolean", "ALLOW_SCREENSHOTS", if (previewBuild) "true" else "false")
        resValue("string", "app_name", if (previewBuild) "T-Guard Next" else "T-Guard Wallet")
        if (previewBuild) applicationIdSuffix = ".next"
    }

    signingConfigs {
        create("upload") {
            val ks = System.getenv("KEYSTORE_PATH")
            if (ks != null && file(ks).exists()) {
                storeFile = file(ks)
                storePassword = System.getenv("KEYSTORE_PASS")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASS")
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            val up = signingConfigs.getByName("upload")
            signingConfig = if (up.storeFile != null) up else signingConfigs.getByName("debug")
        }
    }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}

dependencies {
    implementation("com.trustwallet:wallet-core:4.6.0")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
}
