plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "dev.abuhurairah.profitmeter"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.abuhurairah.profitmeter"
        minSdk = 33          // Android 13+. Your phone runs Android 16.
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    // A fixed signing key kept in the repo, so every new build can be installed OVER the old one
    // (keeps your accessibility permission). Fine for personal use; not for publishing to the Play Store.
    signingConfigs {
        getByName("debug") {
            storeFile = rootProject.file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")

    testImplementation("junit:junit:4.13.2")
}
