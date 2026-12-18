import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.roborazzi)
    alias(libs.plugins.baselineprofile)
}

val reportEmail = providers.gradleProperty("muslimdaily.reportEmail").getOrElse("")
val updateRepo = providers.gradleProperty("muslimdaily.updateRepo").getOrElse("hystericmoon/muslimdaily")

// Release signing comes from keystore.properties (never committed); see docs/release.md.
val keystoreProps = rootProject.file("keystore.properties").takeIf { it.exists() }?.let { file ->
    Properties().apply { file.inputStream().use { load(it) } }
}
val robolectricRepoUrl: String? = providers.gradleProperty("muslimdaily.robolectricRepoUrl").orNull

// Robolectric's Android runtime, resolved by Gradle (which retries and caches downloads) instead of
// by Robolectric's own one-shot download. One entry per SDK the unit tests use (robolectric.properties
// says sdk=36); the version string is what Robolectric 4.17 asks for. Bump both with libs.robolectric.
val robolectricRuntime: Configuration by configurations.creating {
    isCanBeConsumed = false
    isTransitive = false
}
// CI only: the owner's Mac must stay single-fork. Each fork is its own JVM, so locale/clock
// state set in one test class cannot leak into another.
if (System.getenv("CI") != null) {
    tasks.withType<Test>().configureEach {
        maxParallelForks = (Runtime.getRuntime().availableProcessors() / 2).coerceAtLeast(1)
    }
}

dependencies {
    robolectricRuntime("org.robolectric:android-all-instrumented:16-robolectric-13921718-i7")
}
val robolectricDepsDir = layout.buildDirectory.dir("robolectric-deps")
val syncRobolectricDeps by tasks.registering(Sync::class) {
    from(robolectricRuntime)
    into(robolectricDepsDir)
}

android {
    namespace = "id.haho.muslimdaily"
    compileSdk = 37

    defaultConfig {
        // Adwam's package since the rename; before 1.0 it was id.haho.muslimdaily (see Handover).
        applicationId = "id.haho.adwam"
        minSdk = 26
        // Only Indonesian and English are shipped; drop libraries' other translations.
        androidResources { localeFilters += listOf("in", "id", "en") }
        targetSdk = 37
        versionCode = 81
        versionName = "1.34.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "REPORT_EMAIL", "\"$reportEmail\"")
        // GitHub repository whose releases the sideload updater reads (debug and sideload builds).
        buildConfigField("String", "UPDATE_REPO", "\"$updateRepo\"")
    }

    signingConfigs {
        // Shared debug key (not secret) so sideload updates built on CI install over local builds.
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        if (keystoreProps != null) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    // The in-app language switch needs every language's resources installed, so a Play bundle
    // must not split them out by device language.
    bundle {
        language { enableSplit = false }
    }

    buildTypes {
        debug {
            // Not ".debug": that is the published sideload app, now signed with the rotated key
            // (docs/release.md, "Sideload signing key"). Debug builds install beside it instead.
            applicationIdSuffix = ".dev"
            buildConfigField("boolean", "SELF_UPDATE", "true")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Store builds stay fully offline: no updater, no INTERNET permission.
            buildConfigField("boolean", "SELF_UPDATE", "false")
            signingConfig = signingConfigs.findByName("release")
        }
        // What GitHub Releases ship: optimised like release (R8, not debuggable), but with the
        // debug package, shared key and updater, so it installs over earlier sideload builds.
        create("sideload") {
            initWith(getByName("release"))
            applicationIdSuffix = ".debug"
            buildConfigField("boolean", "SELF_UPDATE", "true")
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
        }
    }

    // The sideload build uses the updater's manifest and file provider paths from the debug set.
    sourceSets.getByName("sideload") {
        manifest.srcFile("src/debug/AndroidManifest.xml")
        res.srcDirs("src/debug/res")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all { test ->
                test.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
                test.jvmArgs(
                    "--add-opens=java.base/jdk.internal.access=ALL-UNNAMED",
                    "--add-exports=java.base/jdk.internal.access=ALL-UNNAMED",
                    "--add-opens=java.base/java.io=ALL-UNNAMED",
                )
                test.maxHeapSize = "3g"
                // Optional mirror for the Robolectric Android runtime (set in ~/.gradle/gradle.properties).
                if (robolectricRepoUrl != null) {
                    test.systemProperty("robolectric.dependency.repo.url", robolectricRepoUrl)
                } else {
                    test.dependsOn(syncRobolectricDeps)
                    test.systemProperty("robolectric.offline", "true")
                    test.systemProperty("robolectric.dependency.dir", robolectricDepsDir.get().asFile.absolutePath)
                }
            }
        }
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

// The app's own startup and Baseline Profiles, generated on a phone with
// `./gradlew :app:generateSideloadBaselineProfile` and committed under src/sideload/generated
// (the build GitHub Releases ship). The startup profile also orders the dex for launch.
baselineProfile {
    automaticGenerationDuringBuild = false
    dexLayoutOptimization = true
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        optIn.add("androidx.compose.material3.ExperimentalMaterial3Api")
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

androidComponents {
    onVariants { variant ->
        val taskName = "generate${variant.name.replaceFirstChar { it.uppercase() }}ContentAssets"
        val task = tasks.register<ContentAssetsTask>(taskName) {
            contentDir.set(rootProject.layout.projectDirectory.dir("content"))
        }
        variant.sources.assets?.addGeneratedSourceDirectory(task, ContentAssetsTask::outputDir)
    }
}

dependencies {
    baselineProfile(project(":baselineprofile"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.text)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(project(":design"))
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.play.services.location)
    implementation(libs.adhan)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.room.testing)
    testImplementation(libs.androidx.work.testing)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)
    testImplementation(libs.roborazzi.accessibility.check)
}

roborazzi {
    outputDir.set(rootProject.layout.projectDirectory.dir("docs/screenshots"))
}
