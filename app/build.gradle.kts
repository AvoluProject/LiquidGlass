plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.forreal.liquidglass"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.forreal.liquidglass"
        minSdk = 21          // Android 5.0+ (works on Android 12 and below / jalan di Android 12 ke bawah)
        targetSdk = 33
        versionCode = 1
        versionName = "1.0"
    }
    buildTypes {
        release { isMinifyEnabled = false }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
// Zero dependencies: pure Android framework APIs. / Nol dependensi: murni API framework Android.
