import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Generates the app's startup and Baseline Profiles on a connected device (see app/build.gradle.kts).
plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.baselineprofile)
}

android {
    namespace = "id.haho.muslimdaily.baselineprofile"
    compileSdk = 37

    defaultConfig {
        minSdk = 28
        targetSdk = 37
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    targetProjectPath = ":app"

    // Mirrors the app's sideload build type, so profiles are generated against what ships.
    buildTypes {
        create("sideload")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Emulator for CI (.github/workflows/baseline-profile.yml). API 34 AOSP needs no root to
    // generate profiles (API 33+), unlike older images.
    testOptions.managedDevices.localDevices {
        create("pixel6Api34") {
            device = "Pixel 6"
            apiLevel = 34
            systemImageSource = "aosp"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

// Default: a connected device or emulator (ANDROID_SERIAL), as on the owner's Mac.
// -Pbaselineprofile.gmd=true: the Gradle Managed Device above, as CI does.
baselineProfile {
    if (providers.gradleProperty("baselineprofile.gmd").orNull == "true") {
        managedDevices += "pixel6Api34"
        useConnectedDevices = false
    } else {
        useConnectedDevices = true
    }
}

dependencies {
    implementation(libs.androidx.test.ext.junit)
    implementation(libs.androidx.benchmark.macro.junit4)
    implementation(libs.androidx.uiautomator)
}
