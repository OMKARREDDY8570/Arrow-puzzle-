import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) {
        keystorePropsFile.inputStream().use { load(it) }
    }
}

val envStoreFile = System.getenv("KEYSTORE_PATH")
val envStorePassword = System.getenv("KEYSTORE_PASSWORD")
val envKeyAlias = System.getenv("KEY_ALIAS")
val envKeyPassword = System.getenv("KEY_PASSWORD")

val hasReleaseSigning = (!envStoreFile.isNullOrBlank() && !envStorePassword.isNullOrBlank() &&
    !envKeyAlias.isNullOrBlank() && !envKeyPassword.isNullOrBlank()) ||
    (keystorePropsFile.exists() && keystoreProps.getProperty("storeFile") != null)

android {
    namespace = "com.wayline.arrowescape"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.wayline.arrowescape"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        // Default AdMob test IDs — override via gradle properties or CI env for production release
        val admobAppId = project.findProperty("ADMOB_APP_ID")?.toString()
            ?: System.getenv("ADMOB_APP_ID")
            ?: "ca-app-pub-3940256099942544~3347511713"
        val admobRewardedId = project.findProperty("ADMOB_REWARDED_ID")?.toString()
            ?: System.getenv("ADMOB_REWARDED_ID")
            ?: "ca-app-pub-3940256099942544/5224354917"
        val admobInterstitialId = project.findProperty("ADMOB_INTERSTITIAL_ID")?.toString()
            ?: System.getenv("ADMOB_INTERSTITIAL_ID")
            ?: "ca-app-pub-3940256099942544/1033173712"

        manifestPlaceholders["ADMOB_APP_ID"] = admobAppId
        buildConfigField("String", "ADMOB_REWARDED_ID", "\"$admobRewardedId\"")
        buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"$admobInterstitialId\"")
        buildConfigField("boolean", "USE_TEST_ADS", "${admobAppId.startsWith("ca-app-pub-3940256099942544")}")
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                val storePath = envStoreFile ?: keystoreProps.getProperty("storeFile")
                storeFile = file(storePath)
                storePassword = envStorePassword ?: keystoreProps.getProperty("storePassword")
                keyAlias = envKeyAlias ?: keystoreProps.getProperty("keyAlias")
                keyPassword = envKeyPassword ?: keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = if (hasReleaseSigning) {
                signingConfigs.getByName("release")
            } else {
                // Allows reproducible local/CI preview release APKs without leaking private keys.
                // Supply KEYSTORE_PATH/KEYSTORE_PASSWORD/KEY_ALIAS/KEY_PASSWORD for Play Store upload.
                signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    bundle {
        language { enableSplit = true }
        density { enableSplit = true }
        abi { enableSplit = true }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.play.services.ads)

    testImplementation(libs.junit)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
