plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.mirror.ai"
    compileSdk = 35
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    androidResources {
        noCompress += "tflite"
    }
    defaultConfig {
        applicationId = "com.mirror.ai"
        minSdk = 23
        targetSdk = 35
        versionCode = 2
        versionName = "0.2.0-offline"
    }
}
