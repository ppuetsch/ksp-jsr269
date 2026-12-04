pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

rootProject.name = "ksp-jsr269"

// The same Kotlin sources, processed once through this bridge under KSP and once by kapt.
include(":integration-tests:with-ksp")
include(":integration-tests:with-kapt")
