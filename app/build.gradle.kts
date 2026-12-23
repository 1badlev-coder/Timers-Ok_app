plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "app.timers"
    compileSdk = 35
    defaultConfig { applicationId = "app.timers"; minSdk = 26; targetSdk = 34; versionCode = 11; versionName = "6.4.0" }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
