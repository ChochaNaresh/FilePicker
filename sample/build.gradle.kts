import java.util.Properties
import kotlin.apply

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.parcelize)
}

// The next-gen AdMob SDK (ads-mobile-sdk) already bundles all play-services-ads classes.
// Mediation adapters pull play-services-ads as a transitive dependency which causes
// duplicate class errors at build time. Exclude the old SDK modules globally.
configurations.configureEach {
    exclude(group = "com.google.android.gms", module = "play-services-ads")
    exclude(group = "com.google.android.gms", module = "play-services-ads-lite")
    exclude(group = "com.google.android.gms", module = "play-services-ads-api")
}

val keystoreProperties =
    Properties().apply {
        val keystorePropertiesFile = rootProject.file("release-keystore.properties")
        if (keystorePropertiesFile.exists()) {
            load(keystorePropertiesFile.inputStream())
        }
    }

val localProperties =
    Properties().apply {
        val localPropertiesFile = rootProject.file("local.properties")
        if (localPropertiesFile.exists()) {
            load(localPropertiesFile.inputStream())
        }
    }

// Helper: local.properties → System env → fallback
fun adProperty(
    key: String,
    fallback: String
): String =
    localProperties.getProperty(key)
        ?: System.getenv(key)
        ?: fallback

// Google's public sample AdMob IDs: https://developers.google.com/admob/android/test-ads
val testAdMobAppId = "ca-app-pub-3940256099942544~3347511713"
val testBannerAdUnitId = "ca-app-pub-3940256099942544/9214589741"
val testInterstitialAdUnitId = "ca-app-pub-3940256099942544/1033173712"
val testAppOpenAdUnitId = "ca-app-pub-3940256099942544/9257395921"

fun com.android.build.api.dsl.ApplicationBuildType.setAdMobIds(
    appId: String,
    bannerId: String,
    interstitialId: String,
    appOpenId: String
) {
    manifestPlaceholders["ADMOB_APP_ID"] = appId
    buildConfigField("String", "ADMOB_APP_ID", "\"$appId\"")
    buildConfigField("String", "ADMOB_BANNER_AD_UNIT_ID", "\"$bannerId\"")
    buildConfigField("String", "ADMOB_INTERSTITIAL_AD_UNIT_ID", "\"$interstitialId\"")
    buildConfigField("String", "ADMOB_APP_OPEN_AD_UNIT_ID", "\"$appOpenId\"")
}

android {
    namespace = AppConfig.Sample.NAMESPACE
    compileSdk {
        version =
            release(Versions.COMPILE_SDK) {
                minorApiLevel = Versions.COMPILE_SDK_MINOR
            }
    }

    defaultConfig {
        applicationId = AppConfig.Sample.APPLICATION_ID
        minSdk = 24 // ads-mobile-sdk requires minSdk 24
        targetSdk = Versions.TARGET_SDK
        versionCode = AppConfig.Sample.VERSION_CODE
        versionName = AppConfig.Sample.VERSION_NAME
        testInstrumentationRunner = AppConfig.TEST_INSTRUMENTATION_RUNNER
    }

    packaging {
        jniLibs {
            excludes.add("lib/arm64-v8a/libandroidx.graphics.path.so")
            excludes.add("lib/armeabi-v7a/libandroidx.graphics.path.so")
            excludes.add("lib/x86/libandroidx.graphics.path.so")
            excludes.add("lib/x86_64/libandroidx.graphics.path.so")
        }
    }
    signingConfigs {
        create("release") {
            keyAlias = keystoreProperties["keyAlias"] as String?
            keyPassword = keystoreProperties["keyPassword"] as String?
            storeFile = keystoreProperties["storeFile"]?.let { file(it as String) }
            storePassword = keystoreProperties["storePassword"] as String?

            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
            enableV4Signing = true
        }
    }

    buildTypes {
        debug {
            // Debug builds always use Google's sample AdMob IDs, even when real IDs
            // are set in local.properties or the environment, so no real ads are served.
            setAdMobIds(
                appId = testAdMobAppId,
                bannerId = testBannerAdUnitId,
                interstitialId = testInterstitialAdUnitId,
                appOpenId = testAppOpenAdUnitId
            )
        }
        release {
            // AdMob IDs: local.properties → env var → test IDs
            setAdMobIds(
                appId = adProperty("ADMOB_APP_ID", testAdMobAppId),
                bannerId = adProperty("ADMOB_BANNER_AD_UNIT_ID", testBannerAdUnitId),
                interstitialId = adProperty("ADMOB_INTERSTITIAL_AD_UNIT_ID", testInterstitialAdUnitId),
                appOpenId = adProperty("ADMOB_APP_OPEN_AD_UNIT_ID", testAppOpenAdUnitId)
            )
            isMinifyEnabled = true
            isShrinkResources = true
            isJniDebuggable = false
            isDebuggable = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }

    buildFeatures {
        compose = true
        aidl = false
        buildConfig = true
        shaders = false
    }

    compileOptions {
        sourceCompatibility = CompileOptions.SOURCE_COMPATIBILITY
        targetCompatibility = CompileOptions.TARGET_COMPATIBILITY
    }
}

dependencies {
    implementation(libs.core.splashscreen)
    implementation(libs.androidx.activity.ktx)

    // datastore (persists the consent-ready flag across process restarts)
    implementation(libs.androidx.datastore.preferences)

    // compose
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)

    // landscapist
    implementation(libs.skydoves.landscapist.coil3)

    // ads
    implementation(libs.ads.mobile.sdk)
    implementation(libs.liftoff.adapter)

    // user consent (GDPR / UMP) for EEA, UK, Switzerland
    implementation(libs.user.messaging.platform)

    // lifecycle (for App Open ads)
    implementation(libs.androidx.lifecycle.process)

    // fragment: force a current version over the outdated one pulled in transitively by mediation adapters
    implementation(libs.androidx.fragment)

    // FilePicker library
    implementation(project(":filepickerlibrary"))

    // testing compose
    androidTestImplementation(platform(libs.androidx.compose.bom))
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
