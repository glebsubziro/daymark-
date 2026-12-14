plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.daymark.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.daymark.app"
        minSdk = 23
        targetSdk = 28
        versionCode = 3
        versionName = "1.2"
    }

    buildTypes {
        debug {
        }
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}
