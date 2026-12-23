import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    id("com.google.gms.google-services")
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.isFile) {
        file.inputStream().use { load(it) }
    }
}

fun resolveConfigProperty(key: String, defaultValue: String): String {
    val fromGradle = (project.findProperty(key) as String?)?.trim()
    if (!fromGradle.isNullOrEmpty()) return fromGradle
    val fromLocal = localProps.getProperty(key)?.trim()
    if (!fromLocal.isNullOrEmpty()) return fromLocal
    return defaultValue
}

// Physical device local testing:
// - Option 1 (USB, recommended): run `adb reverse tcp:8000 tcp:8000` and keep default http://127.0.0.1:8000/
// - Option 2 (Wi-Fi LAN): set KANCINGO_DEBUG_BASE_URL=http://<LAPTOP_LAN_IP>:8000/ in local.properties
val debugBackendBaseUrl: String = resolveConfigProperty(
    key = "KANCINGO_DEBUG_BASE_URL",
    defaultValue = "http://127.0.0.1:8000/",
)

val releaseBackendBaseUrl: String = resolveConfigProperty(
    key = "KANCINGO_RELEASE_BASE_URL",
    defaultValue = "https://api.kancingo.example.com/",
)

val googleWebClientId: String = resolveConfigProperty(
    key = "KANCINGO_GOOGLE_WEB_CLIENT_ID",
    defaultValue = "",
)

android {
    namespace = "com.kancingo.app"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.kancingo.app"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$googleWebClientId\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    buildTypes {
        debug {
            buildConfigField("String", "BACKEND_BASE_URL", "\"$debugBackendBaseUrl\"")
        }
        release {
            buildConfigField("String", "BACKEND_BASE_URL", "\"$releaseBackendBaseUrl\"")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(platform(libs.androidx.compose.bom))
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)

    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp)

    implementation(platform("com.google.firebase:firebase-bom:35.3.0"))
    implementation("com.google.firebase:firebase-analytics")
    implementation("com.google.firebase:firebase-auth")

    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
