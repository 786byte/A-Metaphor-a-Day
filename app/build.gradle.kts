plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.aura.daily"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.aura.daily"
        minSdk = 26
        targetSdk = 34
        versionCode = 2
        versionName = "2.0"
    }

    // A fixed key committed to the repo so every CI build has the same
    // signature and new APKs install over old ones without uninstalling.
    signingConfigs {
        create("aura") {
            storeFile = file("keystore/aura.keystore")
            storePassword = "auradaily"
            keyAlias = "aura"
            keyPassword = "auradaily"
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("aura")
        }
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("aura")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation("androidx.activity:activity-ktx:1.8.2")
    implementation("androidx.exifinterface:exifinterface:1.3.7")

    // Only for the CI preview test that renders sample lock screens to PNG.
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.13")
    testImplementation("androidx.work:work-testing:2.9.1")
}
