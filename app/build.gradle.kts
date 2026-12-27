plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
 namespace="com.pocketbilliards"
 compileSdk=35
 defaultConfig { applicationId="com.pocketbilliards"; minSdk=23; targetSdk=28; versionCode=1; versionName="1.0.0" }
 compileOptions { sourceCompatibility=JavaVersion.VERSION_1_8; targetCompatibility=JavaVersion.VERSION_1_8 }
 kotlinOptions { jvmTarget="1.8" }
}
dependencies { implementation("androidx.core:core-ktx:1.13.1") }
