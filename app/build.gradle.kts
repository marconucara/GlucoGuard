plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.glucoguard.app"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.glucoguard.app"
        minSdk = 30
        targetSdk = 36
        versionCode = 5
        versionName = "1.0.4"

        // Sentry DSN, never in git: the SENTRY_DSN env var or ~/.config/glucoguard/sentry_dsn.
        // Empty (e.g. a build from the public repo) means Sentry stays off.
        val sentryDsn = System.getenv("SENTRY_DSN")
            ?: File(System.getProperty("user.home"), ".config/glucoguard/sentry_dsn")
                .takeIf { it.isFile }?.readText()?.trim()
            ?: ""
        buildConfigField("String", "SENTRY_DSN", "\"$sentryDsn\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    useLibrary("wear-sdk")
    buildFeatures {
        compose = true
        buildConfig = true
    }
    // scripts/build-release.sh writes sentry-debug-meta.properties here: the ProGuard mapping
    // UUID that lets Sentry deobfuscate stack traces of that build
    sourceSets.getByName("main").assets.srcDir("build/generated/sentry/assets")
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.ui)
    implementation(libs.ui.graphics)
    implementation(libs.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.foundation)
    implementation(libs.wear.input)
    implementation(libs.compose.ui.tooling)
    implementation(libs.wear.tooling.preview)
    implementation(libs.activity.compose)
    implementation(libs.core.splashscreen)
    implementation(libs.okhttp)
    implementation(libs.gson)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.security.crypto)
    implementation(libs.wear.ongoing)
    implementation(libs.sentry.android)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.ui.test.junit4)
    debugImplementation(libs.ui.tooling)
    debugImplementation(libs.ui.test.manifest)
}