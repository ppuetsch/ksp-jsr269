plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ksp)
}

ksp {
    // KSP does not see what compiler plugins do: repeat the allopen annotations for the bridge
    arg("jsr269.allOpenAnnotations", project.extra["allOpenAnnotations"].toString())
}

dependencies {
    ksp(project(":"))
    ksp(libs.hibernate.processor)
    implementation(libs.hibernate.core)
    implementation(libs.jakarta.data.api)
    testImplementation(libs.h2)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

apply(from = rootDir.resolve("gradle/compare-with-kapt.gradle.kts"))
