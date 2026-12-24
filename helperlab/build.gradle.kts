// Test-only. Debug builds only, never shipped and never a dependency of :app.
plugins { id("com.android.application") }
android {
    namespace = "com.goreecloud.androidaccess.helperlab"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig {
        applicationId = "com.goreecloud.androidaccess.helperlab"
        minSdk = 30
        targetSdk = 37
        versionCode = 1
        versionName = "0-test-only"
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    // The same helper code runs in the app and in the test lab.
    sourceSets { getByName("main") { kotlin.srcDir("../helper-shared/src") } }
}
androidComponents { beforeVariants(selector().withBuildType("release")) { it.enable = false } }
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
