pluginManagement {
    repositories {
        google()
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
    versionCatalogs {
        // Read-only reuse of root catalog for included pure-Kotlin modules
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
        // Desktop-only dependencies
        create("desktopLibs") {
            from(files("gradle/desktop.versions.toml"))
        }
    }
}

rootProject.name = "opentone-desktop"

// Pure Kotlin modules reused read-only from the parent repo (no Android APIs)
include(":core:model")
include(":core:lyrics")
include(":shared")
include(":ytmusic")
include(":sources:youtube")

project(":core").projectDir = file("../core")
project(":core:model").projectDir = file("../core/model")
project(":core:lyrics").projectDir = file("../core/lyrics")
project(":shared").projectDir = file("../shared")
project(":ytmusic").projectDir = file("../ytmusic")
project(":sources").projectDir = file("../sources")
project(":sources:youtube").projectDir = file("../sources/youtube")
