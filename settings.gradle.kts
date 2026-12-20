pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // Build-time only: Tesseract4Android is distributed via JitPack (per its README).
        maven {
            url = uri("https://jitpack.io")
            content { includeGroupByRegex("cz\\.adaptech.*") }
        }
    }
}
rootProject.name = "PersonalOcr"
include(":app")
