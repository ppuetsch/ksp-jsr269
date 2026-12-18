pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

rootProject.name = "ksp-jsr269"

// the Gradle plugin that adds ksp-jsr269 to a build, published next to it
include(":ksp-jsr269-gradle-plugin")
project(":ksp-jsr269-gradle-plugin").projectDir = file("gradle-plugin")

// Per annotation processor, the same Kotlin sources, processed once through this bridge under KSP and once by kapt.
listOf("hibernate", "mapstruct", "immutables", "spring-boot", "querydsl", "picocli", "auto-factory", "eventbus").forEach { processor ->
    include(":integration-tests:$processor:with-ksp")
    include(":integration-tests:$processor:with-kapt")
}

// The compatibility workflow builds the integration tests against other versions: -Pcompatibility.hibernate=7.0.5.Final
// replaces the catalog version "hibernate", and so on for every version of gradle/libs.versions.toml.
val compatibilityPrefix = "compatibility."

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
