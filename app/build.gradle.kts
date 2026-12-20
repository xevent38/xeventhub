plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.xeventhub.app"
    compileSdk = 35
    ndkVersion = "27.2.12479018"

    defaultConfig {
        applicationId = "com.xeventhub.app"
        minSdk = 23
        targetSdk = 35
        versionCode = 6
        versionName = "1.5"

        externalNativeBuild {
            cmake {
                cppFlags += "-std=c++17"
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    flavorDimensions += "architecture"
    productFlavors {
        create("arm32") {
            dimension = "architecture"
            ndk { abiFilters += "armeabi-v7a" }
            applicationIdSuffix = ".arm32"
            versionNameSuffix = "-arm32"
        }
        create("arm64") {
            dimension = "architecture"
            ndk { abiFilters += "arm64-v8a" }
            applicationIdSuffix = ".arm64"
            versionNameSuffix = "-arm64"
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    dependencies {
        implementation("androidx.webkit:webkit:1.12.1")
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = false
            // Release package is signed with the standard debug key for easy first installation.
            // For public distribution, replace this with a private, persistent signing key.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
}
