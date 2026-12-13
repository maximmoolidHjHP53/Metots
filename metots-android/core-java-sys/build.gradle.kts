plugins { id("com.android.library") }
android {
    namespace = "com.metots.core.sys"
    compileSdk = 35
    defaultConfig { minSdk = 26 }
    externalNativeBuild { cmake { path = file("../../metots-core-cpp/CMakeLists.txt") } }
}
