pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

// Shared sito Android code (network, auth, sync-core, ui). Composite build:
// `dev.sito8943.kit:<module>` resolves to ../SitoKit, nothing is published.
// Change the kit and bump every app together (SitoKit/README.md).
includeBuild("../SitoKit")

rootProject.name = "SitoNotas"
include(":app")
