pluginManagement {
    includeBuild("build-logic")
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
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "WanderingTable"

// PowerShell can pass -Pfile=SummerTournament.kt to the Windows wrapper as two
// arguments, -Pfile=SummerTournament and .kt. Only repair that specific invocation.
gradle.startParameter.apply {
    val file = projectProperties["file"]
    if (taskNames == listOf("publishNews", ".kt") && !file.isNullOrBlank() && !file.endsWith(".kt")) {
        setTaskNames(listOf("publishNews"))
    }
}

include(
    ":app",
    ":data:game",
    ":data:user",
    ":data:news",
    ":core:image",
    ":data:remote-ui",
    ":domain:remote-ui",
    ":domain:news",
    ":domain:game",
    ":domain:auth",
    ":domain:user",
    ":domain:notification",
    ":remote-ui:authoring",
    ":remote-ui:content",
    ":remote-ui:publisher",
    ":remote-ui:desktop",
    ":remote-ui:registry",
    ":remote-ui:prototype",
    ":core:deeplink",
    ":core:domain",
    ":core:presentation",
    ":core:remote-compose",
    ":core:data",
    ":core:network",
    ":core:uikit",
    ":feature:auth",
    ":feature:main",
    ":data:auth",
    ":data:notification"
)

