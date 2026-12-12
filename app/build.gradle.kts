import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.ksp)
}

// ---------------------------------------------------------------------------
// Secrets / signing are NEVER committed.
//  * local.properties (git-ignored) or environment variables provide the values.
//  * keystore.properties (git-ignored) provides release signing.
// Without them the build still works: ads fall back to Google's official
// *test* IDs and release builds fall back to the debug key.
// ---------------------------------------------------------------------------
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun secret(name: String): String =
    (localProperties.getProperty(name) ?: System.getenv(name) ?: "").trim()

// Google's documented, policy-safe sample/test ad IDs.
// IMPORTANT: replace these with YOUR AdMob app ID + banner unit ID in
// local.properties (admob.app.id / admob.banner.unit.id) before publishing.
val admobAppId: String = secret("admob.app.id").ifEmpty { "ca-app-pub-3940256099942544~3347511713" }
val admobBannerUnitId: String = secret("admob.banner.unit.id").ifEmpty { "ca-app-pub-3940256099942544/6300978111" }

val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val hasReleaseKeystore = rootProject.file("keystore.properties").exists()

android {
    namespace = "com.egypt.radio"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.egypt.radio"
        minSdk = 26
        targetSdk = 36
        versionCode = 18
        versionName = "1.6.3"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        // Injected into code via BuildConfig (no more hardcoded ad IDs).
        buildConfigField("String", "ADMOB_BANNER_UNIT_ID", "\"$admobBannerUnitId\"")
        // Injected into the merged manifest (com.google.android.gms.ads.APPLICATION_ID).
        manifestPlaceholders["admobAppId"] = admobAppId

        // Legal / support destinations surfaced in the Settings screen and the
        // Google Play listing. Replace with your own before publishing.
        buildConfigField("String", "PRIVACY_POLICY_URL", "\"https://ademthedeveloper.github.io/radio-app-privacy-policy/\"")
        buildConfigField("String", "SUPPORT_EMAIL", "\"support@egyptianradio.app\"")
        buildConfigField("String", "SUPPORT_URL", "\"https://ademthedeveloper.github.io/radio-app-privacy-policy/\"")
    }

    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // R8 shrinks the ~20 MB bundle substantially and removes unused code.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasReleaseKeystore) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        // A store-identical, signed APK for people installing by hand.
        // Same applicationId as release (so it installs over/beside nothing),
        // minified like release, but signed with the throwaway debug key that
        // CI generates - no signing secrets required. Not for Play upload.
        create("sideload") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
            applicationIdSuffix = ""
            versionNameSuffix = "-sideload"
            isDebuggable = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += listOf("-Xjvm-default=all")
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/*.version"
        }
    }
    ksp {
        // Room schema export — required for release builds and future migrations.
        arg("room.schemaLocation", "$projectDir/schemas")
    }
    lint {
        abortOnError = false
        checkReleaseBuilds = true
        warningsAsErrors = false
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.material)
    implementation(libs.androidx.palette.ktx)
    implementation(libs.play.services.ads)

    // Retrofit / OkHttp — used for the public Radio Browser catalogue
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)

    // Media3
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.media3.ui)
    implementation(libs.androidx.media3.datasource.okhttp)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    // Room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // DataStore
    implementation(libs.androidx.datastore.preferences)

    // Coil
    implementation(libs.coil.compose)
    implementation(libs.coil.gif)
    implementation(libs.coil.svg)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
