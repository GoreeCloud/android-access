// Test-only. Debug builds only, never shipped and never a dependency of :app.
plugins { id("com.android.application") }
android {
    namespace = "com.goreecloud.androidaccess.helperlabother"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig {
        applicationId = "com.goreecloud.androidaccess.helperlabother"
        minSdk = 30
        targetSdk = 37
        versionCode = 1
        versionName = "0-test-only"
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
androidComponents { beforeVariants(selector().withBuildType("release")) { it.enable = false } }
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
