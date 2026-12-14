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
        versionCode = 2
        versionName = "1.1"
    }

    signingConfigs {
        create("stable") {
            storeFile = rootProject.file("daymark-release.jks")
            storePassword = System.getenv("DAYMARK_STORE_PASSWORD") ?: ""
            keyAlias = System.getenv("DAYMARK_KEY_ALIAS") ?: ""
            keyPassword = System.getenv("DAYMARK_KEY_PASSWORD") ?: ""
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("stable")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("stable")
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
