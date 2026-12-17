pluginManagement {
    // CI builds this example against the plugin of this checkout; in your own project, leave this out
    includeBuild("../..")
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}

rootProject.name = "quarkus-panache-next-kotlin"

// CI builds this example against the bridge of this checkout; in your own project, leave this out
includeBuild("../..")
