import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.dokka")

    kotlin("plugin.serialization") version "1.9.21"

    // Add the Google services Gradle plugin
    id("com.google.gms.google-services")
}

val keyProperties = Properties()
keyProperties.load(project.rootProject.file("secrets.properties").inputStream())

android {
    namespace = "com.ieeeconcordia.quickinv"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.ieeeconcordia.quickinv"
        minSdk = 21
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        buildConfigField("String", "DIGIKEY_API_DOMAIN", "\"${keyProperties.getProperty("digikey.api.domain")}\"")
        buildConfigField("String", "DIGIKEY_AUTHORIZATION_ENDPOINT", "\"${keyProperties.getProperty("digikey.endpoints.authorization")}\"")
        buildConfigField("String", "DIGIKEY_TOKEN_ENDPOINT", "\"${keyProperties.getProperty("digikey.endpoints.token")}\"")
        buildConfigField("String", "DIGIKEY_CLIENT_ID", "\"${keyProperties.getProperty("digikey.client.id")}\"")
        buildConfigField("String", "DIGIKEY_CLIENT_SECRET", "\"${keyProperties.getProperty("digikey.client.secret")}\"")
        buildConfigField("String", "DIGIKEY_REDIRECT_URI", "\"${keyProperties.getProperty("digikey.redirect.uri")}\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    kotlinOptions {
        jvmTarget = "1.8"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.1"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {

    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.6.2")
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation("androidx.activity:activity-ktx:1.8.2")
    implementation(platform("androidx.compose:compose-bom:2023.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")

    // FIREBASE
    // Import the Firebase BoM
    implementation(platform("com.google.firebase:firebase-bom:32.7.0"))

    // When using the BoM, don't specify versions in Firebase dependencies
    // https://firebase.google.com/docs/android/setup#available-libraries
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-storage")
    // --- FIREBASE

    // APPAUTH
    implementation("net.openid:appauth:0.11.1")
    // --- APPAUTH

    // KTOR
    val ktor_version: String by project

    dependencies {
        implementation("io.ktor:ktor-client-core:$ktor_version")
        implementation("io.ktor:ktor-client-cio:$ktor_version")
    }
    // --- KTOR

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.7.1")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.2")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}