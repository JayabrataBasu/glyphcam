plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "dev.glyphcam"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1 // Compose 1.13.1 needs at least 37.1
        }
    }
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "dev.glyphcam"
        minSdk = 33
        targetSdk = 36
        versionCode = 1
        versionName = "0.1"
        ndk { abiFilters += "arm64-v8a" } // the owner's phone
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            // For the owner's own phone: the same key as debug, so that either replaces the other and nothing is lost.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    // -PtestBuildType=release runs the phone tests on the fast build.
    testBuildType = providers.gradleProperty("testBuildType").getOrElse("debug")

    androidResources {
        noCompress += "tflite" // read straight from the app file
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.camera.camera2)
    implementation(libs.camera.lifecycle)
    implementation(libs.camera.view)
    implementation(libs.exifinterface)
    implementation(libs.litert)

    testImplementation(libs.junit)
    testImplementation(libs.json) // the real one; Android's is only a stub in computer tests

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.test.runner)
}
