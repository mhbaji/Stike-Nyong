import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Release signing: put the key details in key.properties (never committed; see docs/UJI_DAN_RILIS.md).
val keyProps = Properties().apply {
    val file = rootProject.file("key.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

// Ad IDs come from local.properties (never committed). Without them, Google's test IDs are used.
val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val releaseRequested = gradle.startParameter.taskNames.any { it.contains("release", ignoreCase = true) }

fun adId(key: String, testId: String, forRelease: Boolean): String {
    val value = localProps.getProperty(key)
    if (value.isNullOrBlank()) {
        if (forRelease && releaseRequested) {
            throw GradleException("local.properties is missing '$key' (needed for a release build; see docs/RENCANA_IKLAN.md)")
        }
        return testId
    }
    return value.trim()
}

// Google's published test IDs: safe to use while developing.
val testAppId = "ca-app-pub-3940256099942544~3347511713"
val testBannerId = "ca-app-pub-3940256099942544/9214589741"
val testRewardedId = "ca-app-pub-3940256099942544/5224354917"

android {
    namespace = "com.mhbaji.stikenyong"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.mhbaji.stikenyong"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    signingConfigs {
        create("release") {
            if (keyProps.isNotEmpty()) {
                storeFile = rootProject.file(keyProps.getProperty("storeFile"))
                storePassword = keyProps.getProperty("storePassword")
                keyAlias = keyProps.getProperty("keyAlias")
                keyPassword = keyProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            manifestPlaceholders["admobAppId"] = testAppId
            buildConfigField("boolean", "ADS_ENABLED", localProps.getProperty("ads.enabled", "true"))
            buildConfigField("boolean", "ADS_CARD_ENABLED", localProps.getProperty("ads.card", "false"))
            buildConfigField("String", "AD_BANNER_SETTINGS", "\"$testBannerId\"")
            buildConfigField("String", "AD_BANNER_CARD", "\"$testBannerId\"")
            buildConfigField("String", "AD_REWARD_GALLERY", "\"$testRewardedId\"")
        }
        release {
            manifestPlaceholders["admobAppId"] = adId("admob.appId", testAppId, forRelease = true)
            buildConfigField("boolean", "ADS_ENABLED", localProps.getProperty("ads.enabled", "true"))
            buildConfigField("boolean", "ADS_CARD_ENABLED", localProps.getProperty("ads.card", "false"))
            buildConfigField("String", "AD_BANNER_SETTINGS", "\"${adId("admob.banner.settings", testBannerId, true)}\"")
            buildConfigField("String", "AD_BANNER_CARD", "\"${adId("admob.banner.card", testBannerId, true)}\"")
            buildConfigField("String", "AD_REWARD_GALLERY", "\"${adId("admob.reward.gallery", testRewardedId, true)}\"")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (keyProps.isNotEmpty()) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

// The Google Mobile Ads SDK is built with a newer Kotlin (metadata 2.4) than this project's compiler (2.2).
// Our code only uses its Java classes, so the version check on its internal Kotlin modules is skipped.
// Remove this when the project's Kotlin is upgraded to 2.4 or newer.
kotlin {
    compilerOptions {
        freeCompilerArgs.add("-Xskip-metadata-version-check")
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    // AppCompat gives per-app language switching (English / Indonesian)
    implementation("androidx.appcompat:appcompat:1.7.0")
    // Reads the rotation of a chosen photo so a background is not shown sideways
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    // Provides the Theme.Material3.* XML themes used by the manifest
    implementation("com.google.android.material:material:1.12.0")
    // Google Mobile Ads (AdMob). Pinned; check the release notes before upgrading.
    implementation("com.google.android.gms:play-services-ads:25.6.0")

    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
    // Real org.json for unit tests (the Android one is only a stub on the JVM)
    testImplementation("org.json:json:20240303")
}
