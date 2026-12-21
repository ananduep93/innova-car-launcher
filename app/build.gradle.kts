import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.roborazzi)
}

// Release signing is read from a properties file OUTSIDE the repo. Point to it with the Gradle
// property `sportLauncherSigning` (e.g. in ~/.gradle/gradle.properties) or the env var
// SPORT_LAUNCHER_SIGNING. Without it, release builds are produced unsigned.
val signingPropsFile: File? = (findProperty("sportLauncherSigning") as String? ?: System.getenv("SPORT_LAUNCHER_SIGNING"))
    ?.let { file(it) }
    ?.takeIf { it.isFile }
val signingProps: Properties? = signingPropsFile?.let { f -> Properties().apply { f.inputStream().use { load(it) } } }

android {
    namespace = "com.ananduep.sportlauncher"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.ananduep.sportlauncher"
        // Android 8.0. The unit's Settings says Android 11, but many head units show a newer number
        // than the Android they really run, and an APK whose minSdk is above the real version is
        // refused with "There was a problem parsing the package" (0.5.0 had minSdk 30).
        minSdk = 26
        targetSdk = 34
        versionCode = 16
        versionName = "0.9.2"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Head units are ARM. Leaving out x86 makes the APK smaller and avoids shipping code the
        // unit can never run.
        ndk {
            abiFilters += listOf("armeabi-v7a", "arm64-v8a")
        }
    }

    signingConfigs {
        // Sign with BOTH the old v1 (JAR) scheme and v2. AGP drops v1 by itself when minSdk is 24 or
        // more, and some head-unit installers and file managers only accept APKs that carry v1.
        getByName("debug") {
            enableV1Signing = true
            enableV2Signing = true
        }
        if (signingProps != null) {
            create("release") {
                storeFile = file(signingProps.getProperty("storeFile"))
                storePassword = signingProps.getProperty("storePassword")
                keyAlias = signingProps.getProperty("keyAlias")
                keyPassword = signingProps.getProperty("keyPassword")
                enableV1Signing = true
                enableV2Signing = true
            }
        }
    }

    buildTypes {
        release {
            if (signingProps != null) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Screenshot pictures of the screens (Robolectric + Roborazzi), made by CI at car sizes.
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        // Store native libraries compressed and let Android extract them at install time (the
        // classic way every installer understands), instead of loading them straight from the APK.
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.datastore.preferences)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
}
