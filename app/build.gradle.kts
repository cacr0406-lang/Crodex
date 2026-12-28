plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.crodex.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.crodex.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("debug")
        }
        debug {
            isDebuggable = true
        }
    }

    flavorDimensions += "formfactor"
    productFlavors {
        create("phone") {
            dimension = "formfactor"
            applicationIdSuffix = ".phone"
            versionNameSuffix = "-phone"
            buildConfigField("String", "FORM_FACTOR", "\"PHONE\"")
            buildConfigField("boolean", "IS_CHROMEOS", "false")
            resValue("string", "app_name", "Crodex")
        }
        create("tablet") {
            dimension = "formfactor"
            applicationIdSuffix = ".tablet"
            versionNameSuffix = "-tablet"
            buildConfigField("String", "FORM_FACTOR", "\"TABLET\"")
            buildConfigField("boolean", "IS_CHROMEOS", "false")
            resValue("string", "app_name", "Crodex")
        }
        create("chromebook") {
            dimension = "formfactor"
            applicationIdSuffix = ".chromebook"
            versionNameSuffix = "-chromebook"
            buildConfigField("String", "FORM_FACTOR", "\"CHROMEBOOK\"")
            buildConfigField("boolean", "IS_CHROMEOS", "true")
            resValue("string", "app_name", "Crodex")
            ndk {
                abiFilters += listOf("x86_64", "arm64-v8a", "armeabi-v7a")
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
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material3.window.size)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.security.crypto)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.window)
    implementation(libs.androidx.webkit)
    implementation(libs.okhttp)
    implementation(libs.okhttp.sse)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    debugImplementation(libs.androidx.ui.tooling)
}
