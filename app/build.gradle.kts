plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.anan.pet"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.anan.pet"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "0.1.0"
    }

    signingConfigs {
        create("fixed") {
            storeFile = file(System.getenv("ANAN_KEYSTORE") ?: "../keystore/anan.jks")
            storePassword = System.getenv("ANAN_STORE_PASS") ?: "anankey"
            keyAlias = System.getenv("ANAN_KEY_ALIAS") ?: "anan"
            keyPassword = System.getenv("ANAN_KEY_PASS") ?: "anankey"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("fixed")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("fixed")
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
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.androidx.activity)
    implementation(libs.kotlinx.coroutines.android)
}
