pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/") { name = "FabricMC" }
        maven("https://maven.kikugie.dev/releases") {
            name = "KikuGie Releases"
            content {
                includeGroupByRegex("dev\\.kikugie.*")
            }
        }
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.10"
}

rootProject.name = "savestate-book-helper"

stonecutter {
    create(rootProject) {
        versions("1.16.5", "1.18.2", "1.21.4")
        vcsVersion = "1.16.5"
    }
}
