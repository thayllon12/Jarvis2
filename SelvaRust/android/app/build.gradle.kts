plugins { id("com.android.application") }

android {
    namespace = "com.thayllon.selva"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.thayllon.selva"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
        ndk { abiFilters += listOf("arm64-v8a") }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
        }
        debug { applicationIdSuffix = ".debug" }
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.games.activity)
}
