pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven {
            url = uri("https://maven.pkg.github.com/trustwallet/wallet-core")
            credentials {
                username = System.getenv("GPR_USER") ?: "token"
                password = System.getenv("GPR_TOKEN")
            }
            content { includeGroup("com.trustwallet") }
        }
    }
}
rootProject.name = "TGuardNative"
include(":app")
