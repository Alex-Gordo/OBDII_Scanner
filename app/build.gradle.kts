plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "dev.is300h.obd"
    compileSdk = 37
    ndkVersion = "28.2.13676358"
    defaultConfig {
        applicationId = "dev.is300h.obd"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
        }
        externalNativeBuild {
            cmake {
                arguments += listOf("-DANDROID_STL=c++_shared", "-DFO_OUTPUT_RATE=48000")
                cppFlags += "-O2"
            }
        }
    }
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    // Android refuses an update signed with another key, and every computer makes its own debug key.
    // Builds that must install over each other pass one shared key. It never belongs in this public repository.
    val sharedDebugKeystore = providers.gradleProperty("obdDebugKeystore")
        .orElse(providers.environmentVariable("OBD_DEBUG_KEYSTORE"))
    if (sharedDebugKeystore.isPresent) {
        signingConfigs.getByName("debug") {
            storeFile = file(sharedDebugKeystore.get())
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            // R8 removes unused code and optimizes the rest. This is the build that GitHub publishes.
            isMinifyEnabled = true
            isShrinkResources = true
            // The same key as the debug build, so that either one installs over the other.
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        aidl = false
        buildConfig = false
        shaders = false
        prefab = true
    }
    // Robolectric reads the app's resources and manifest.
    testOptions.unitTests.isIncludeAndroidResources = true
    packaging.resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":shared"))

    // The bundles are listed in gradle/libs.versions.toml.
    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)
    implementation(libs.bundles.androidx.app)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.kotlinx.coroutines.android)
    implementation("com.google.oboe:oboe:1.11.2")
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(composeBom)
    testImplementation(libs.bundles.app.unit.test)

    androidTestImplementation(composeBom)
    androidTestImplementation(libs.bundles.app.device.test)
}
