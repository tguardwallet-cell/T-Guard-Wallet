plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val buildNo = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
// TG_PREVIEW=1: "T-Guard Next" test app, installs NEXT TO the official one and allows screenshots.
// TG_PREVIEW=0: the official "T-Guard Wallet" (com.tguard.wallet), screenshots blocked, for Google Play.
val previewBuild = (System.getenv("TG_PREVIEW") ?: "1") == "1"

// Firebase settings read from the GOOGLE_SERVICES_JSON secret (no google-services plugin: the preview app has its own id)
fun fb(): Map<String, String> {
    val raw = System.getenv("GOOGLE_SERVICES_JSON")?.trim().orEmpty()
    if (raw.isEmpty()) return emptyMap()
    return try {
        @Suppress("UNCHECKED_CAST")
        val j = groovy.json.JsonSlurper().parseText(raw) as Map<String, Any?>
        val pi = j["project_info"] as Map<String, Any?>
        val clients = j["client"] as List<Map<String, Any?>>
        val c = clients.firstOrNull { ((it["client_info"] as Map<String, Any?>)["android_client_info"] as Map<String, Any?>)["package_name"] == "com.tguard.wallet" } ?: clients.first()
        val ci = c["client_info"] as Map<String, Any?>
        val key = ((c["api_key"] as List<Map<String, Any?>>).first())["current_key"] as String
        mapOf("APP_ID" to ci["mobilesdk_app_id"] as String, "API_KEY" to key, "PROJECT_ID" to pi["project_id"] as String, "SENDER_ID" to pi["project_number"] as String)
    } catch (e: Exception) { emptyMap() }
}
val fbCfg = fb()

android {
    namespace = "com.tguard.wallet"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.tguard.wallet"
        minSdk = 26
        targetSdk = 36   // required by Google Play
        versionCode = 2000 + buildNo
        versionName = if (previewBuild) "2.0.0-k$buildNo" else "2.0.$buildNo"
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
        buildConfigField("boolean", "ALLOW_SCREENSHOTS", if (previewBuild) "true" else "false")
        resValue("string", "app_name", if (previewBuild) "T-Guard Next" else "T-Guard Wallet")
        if (previewBuild) applicationIdSuffix = ".next"
        listOf("APP_ID", "API_KEY", "PROJECT_ID", "SENDER_ID").forEach { buildConfigField("String", "FB_$it", "\"" + (fbCfg[it] ?: "") + "\"") }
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
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-messaging")
    implementation("androidx.core:core:1.15.0")
}
