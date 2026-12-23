plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.ledge.app"
    compileSdk = 35

    signingConfigs {
        create("ledge") {
            storeFile = rootProject.file("keystore/ledge.p12")
            storePassword = "ledge123"
            keyAlias = "ledge"
            keyPassword = "ledge123"
            storeType = "PKCS12"
        }
    }

    defaultConfig {
        applicationId = "com.ledge.app"
        minSdk = 21
        targetSdk = 35
        versionCode = 4
        versionName = "1.12"
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("ledge")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("ledge")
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

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
}
