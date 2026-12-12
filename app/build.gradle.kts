// language: Kotlin DSL, file: app/build.gradle.kts, target: Gradle 8.7
// [crez]
plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "com.crez.macro"
    compileSdk = 34
    defaultConfig { applicationId = "com.crez.macro"; minSdk = 26; targetSdk = 34; versionCode = 2; versionName = "1.1" }
    buildFeatures { aidl = true }
    kotlinOptions { jvmTarget = "17" }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
dependencies {
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
}
// [crez]
