plugins {
    id("dev.kikugie.stonecutter")
    id("net.fabricmc.fabric-loom-remap") version "1.19.6" apply false
}

stonecutter.active("1.16.5") /* [SC] DO NOT EDIT */

tasks.register("chiseledBuild") {
    group = "project"
    dependsOn(subprojects.map { "${it.path}:buildAndCollect" })
}

tasks.register("chiseledTest") {
    group = "project"
    dependsOn(subprojects.map { "${it.path}:test" })
}
