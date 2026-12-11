import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "com.minimallabs.vsync"
    compileSdk = 37

    defaultConfig {
        // The same id and signing key as the Flutter app, so this installs as an UPDATE over it and keeps its place on Play.
        // `-Pvsync.dev=true` adds ".dev" to install beside it for testing instead.
        applicationId = "com.minimallabs.vsync"
        if (providers.gradleProperty("vsync.dev").orNull == "true") applicationIdSuffix = ".dev"
        minSdk = 24
        targetSdk = 36
        versionCode = 203 // 2.2.0. Flutter's last was 1.5.1+15; every store release after must stay above the previous one
        versionName = "2.2.0"
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
    }

    // The Flutter app's upload key (signing/upload-keystore.jks + signing/key.properties, both git-ignored).
    val keyFile = rootProject.file("signing/key.properties")
    val keys = Properties().apply { if (keyFile.exists()) keyFile.inputStream().use { load(it) } }
    signingConfigs {
        if (keyFile.exists()) create("production") {
            storeFile = rootProject.file("signing/${keys["storeFile"]}")
            storePassword = keys["storePassword"] as String
            keyAlias = keys["keyAlias"] as String
            keyPassword = keys["keyPassword"] as String
            enableV1Signing = true; enableV2Signing = true; enableV3Signing = true
        }
    }

    buildTypes {
        release {
            // R8: shrink, optimise and obfuscate. Much faster to start and to scroll than the debug build.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = (if (providers.gradleProperty("vsync.dev").orNull == "true") null else signingConfigs.findByName("production")) ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures { compose = true; buildConfig = true }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    testOptions { unitTests.isReturnDefaultValues = true }
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
    val bom = platform("androidx.compose:compose-bom:2026.09.00")
    implementation(bom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    // Material 3 Expressive (stable in 1.5): shape morphing, wavy progress, LoadingIndicator, expressive buttons.
    implementation("androidx.compose.material3:material3:1.5.0")
    // Rounded glyphs, the icon style Pixel uses.
    implementation("androidx.compose.material:material-icons-extended")
    // Shapes + Morph behind MaterialShapes (cookie, clover, sunny...).
    implementation("androidx.graphics:graphics-shapes:1.1.0")
    // Seed-colour palettes for the non-wallpaper themes (and Android 11 and below).
    implementation("com.materialkolor:material-kolor:5.0.1")
    implementation("com.composables:icons-lucide-cmp:2.2.1")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.core:core-ktx:1.15.0")
    // Chrome Custom Tabs: web links open in a tab over the app, exactly as the Flutter app does (url_launcher).
    implementation("androidx.browser:browser:1.8.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-process:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("com.google.android.play:app-update-ktx:2.1.0")
    // Installs the baseline profile (src/main/baseline-prof.txt) so the app starts pre-compiled on low-end phones.
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
