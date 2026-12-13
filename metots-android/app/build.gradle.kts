plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "com.metots.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.metots.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "0.1.0"
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
}
dependencies {
    implementation(project(":core-ui"))
    implementation(project(":core-java-sys"))
    implementation(project(":feature-chat"))
    implementation("androidx.activity:activity-compose:1.9.2")
}
