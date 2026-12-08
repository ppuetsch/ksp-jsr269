pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

rootProject.name = "ksp-jsr269"

// Per annotation processor, the same Kotlin sources, processed once through this bridge under KSP and once by kapt.
listOf("hibernate", "mapstruct", "immutables").forEach { processor ->
    include(":integration-tests:$processor:with-ksp")
    include(":integration-tests:$processor:with-kapt")
}
