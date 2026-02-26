plugins {
    id("com.android.application")
}

android {
    namespace = "org.parrothat.picolarium"
    compileSdk = 28

    defaultConfig {
        applicationId = "org.parrothat.picolarium"
        minSdk = 16
        targetSdk = 28
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.3.1")
}