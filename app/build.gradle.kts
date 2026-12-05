import groovy.json.JsonSlurper
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Firebase config is per-developer and is not committed. When app/google-services.json is
// present we apply the Google Services plugin and enable Google sign-in; without it the app
// still builds and runs, with sign-in disabled (browse as guest).
val googleServicesFile = file("google-services.json")
val firebaseConfigured = googleServicesFile.exists()
if (firebaseConfigured) {
    apply(plugin = "com.google.gms.google-services")
} else {
    logger.warn("ReCloth: app/google-services.json not found. Building with Google sign-in disabled.")
}

/** The OAuth "web" client (client_type 3) that Credential Manager needs as the server client ID. */
fun readWebClientId(file: File): String {
    if (!file.exists()) return ""
    val root = JsonSlurper().parse(file) as? Map<*, *> ?: return ""
    return (root["client"] as? List<*>).orEmpty()
        .flatMap { (it as? Map<*, *>)?.get("oauth_client") as? List<*> ?: emptyList<Any?>() }
        .mapNotNull { it as? Map<*, *> }
        .firstOrNull { (it["client_type"] as? Number)?.toInt() == 3 }
        ?.get("client_id") as? String ?: ""
}

val googleWebClientId = readWebClientId(googleServicesFile)
if (firebaseConfigured && googleWebClientId.isBlank()) {
    logger.warn(
        "ReCloth: google-services.json has no Web OAuth client (client_type 3), so Google sign-in " +
            "will be disabled. Enable Google as a sign-in provider in the Firebase console, add your " +
            "SHA-1, and download google-services.json again."
    )
}

android {
    namespace = "com.example.recloth"
    compileSdk = 36

    defaultConfig {
        // Must match the Android app registered in Firebase; change both together.
        applicationId = "com.example.recloth"
        minSdk = 24
        targetSdk = 36
        versionCode = 2
        versionName = "1.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("boolean", "FIREBASE_CONFIGURED", firebaseConfigured.toString())
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$googleWebClientId\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        // Lets JVM unit tests touch android.util.Log and friends without crashing.
        unitTests.isReturnDefaultValues = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.coil.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
