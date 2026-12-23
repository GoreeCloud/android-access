pluginManagement {
    resolutionStrategy {
        eachPlugin {
            // Resolve the published implementation directly, without a separate marker lookup.
            if (requested.id.id == "org.jetbrains.kotlin.plugin.compose" && requested.version != null) {
                useModule("org.jetbrains.kotlin:compose-compiler-gradle-plugin:${requested.version}")
            }
        }
    }
    repositories {
        google {
            content { excludeGroupByRegex("org\\.jetbrains\\.kotlin(\\..*)?") }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "AndroidAccess"
include(":app")
// Test-only apps for the disposable emulator. The app never depends on them.
include(":helperlab")
include(":helperlabother")
