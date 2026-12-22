plugins {
    alias(libs.plugins.android.application)
    id("com.google.gms.google-services")
}

val debugBackendBaseUrl: String =
    (project.findProperty("KANCINGO_DEBUG_BASE_URL") as String?)
        ?: "http://10.0.2.2:8000/"

val releaseBackendBaseUrl: String =
    (project.findProperty("KANCINGO_RELEASE_BASE_URL") as String?)
        ?: "https://api.kancingo.example.com/"

val googleWebClientId: String =
    (project.findProperty("KANCINGO_GOOGLE_WEB_CLIENT_ID") as String?)
        ?: ""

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
        viewBinding = true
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
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.material)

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
