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

rootProject.name = "OMNI"

include(":app")
include(":core:common")
include(":core:model")
include(":core:designsystem")
include(":core:database")
include(":domain")
include(":data:device")
include(":data:telemetry")
include(":data:battery")
include(":data:storage")
include(":feature:dashboard")
include(":feature:device")
include(":feature:performance")
include(":feature:battery")
include(":feature:storage")
include(":feature:assistant")
include(":privileged:shizuku")
