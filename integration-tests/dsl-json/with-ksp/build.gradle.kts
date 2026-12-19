plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ksp)
}

dependencies {
    ksp(project(":"))
    ksp(libs.dsl.json)
    implementation(libs.dsl.json)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

apply(from = rootDir.resolve("gradle/compare-with-kapt.gradle.kts"))
