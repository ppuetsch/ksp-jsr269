pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        // the Android Gradle plugin, for the Android integration tests
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("androidx?\\..*")
                includeGroupByRegex("com\\.google\\.android.*")
                includeGroupByRegex("com\\.google\\.testing\\.platform")
            }
        }
    }
}

rootProject.name = "ksp-jsr269"

// the Gradle plugin that adds ksp-jsr269 to a build, published next to it
include(":ksp-jsr269-gradle-plugin")
project(":ksp-jsr269-gradle-plugin").projectDir = file("gradle-plugin")

// Per annotation processor, the same Kotlin sources, processed once through this bridge under KSP and once by kapt.
listOf(
    "hibernate",
    "mapstruct",
    "immutables",
    "spring-boot",
    "querydsl",
    "picocli",
    "auto-factory",
    "eventbus",
    "jooby",
    "toothpick",
    "dsl-json",
    "tikxml",
    "quarkus-extension",
).forEach { processor ->
    include(":integration-tests:$processor:with-ksp")
    include(":integration-tests:$processor:with-kapt")
}

// The compatibility workflow builds the integration tests against other versions: -Pcompatibility.hibernate=7.0.5.Final
// replaces the catalog version "hibernate", and so on for every version of gradle/libs.versions.toml.
val compatibilityPrefix = "compatibility."
val buildsAgainstOtherVersions = providers.gradlePropertiesPrefixedBy(compatibilityPrefix).get().isNotEmpty()

// The same comparison in an Android library with the Android Gradle plugin's built-in Kotlin, which leaves kapt to its
// legacy-kapt plugin: Lynx, EventBus and ARouter, whose Android users ask for KSP support. Not in builds against other
// versions: the Android Gradle plugin requires a Kotlin Gradle plugin newer than the oldest Kotlin those builds test.
if (!buildsAgainstOtherVersions) {
    include(":integration-tests:android:with-ksp")
    include(":integration-tests:android:with-kapt")
    // in the class loader of the root project, which holds the Kotlin Gradle plugin the built-in Kotlin needs
    gradle.rootProject {
        listOf("gradle", "gradle-kotlin").forEach { artifact ->
            buildscript.dependencies.add("classpath", "com.android.tools.build:$artifact:${androidGradlePluginVersion()}")
        }
    }
}

fun androidGradlePluginVersion(): String =
    Regex("""(?m)^android-gradle-plugin = "([^"]+)"""")
        .find(file("gradle/libs.versions.toml").readText())!!
        .groupValues[1]

dependencyResolutionManagement {
    // frees the name "libs", which Gradle otherwise fills from gradle/libs.versions.toml before any override
    defaultLibrariesExtensionName = "unusedDefaultCatalog"
    versionCatalogs {
        create("libs") {
            from(files("gradle/libs.versions.toml"))
            providers.gradlePropertiesPrefixedBy(compatibilityPrefix).get().forEach { (property, version) ->
                version(property.removePrefix(compatibilityPrefix), version)
            }
        }
    }
}
