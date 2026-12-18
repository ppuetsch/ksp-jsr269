plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ksp)
}

dependencies {
    ksp(project(":"))
    ksp(libs.eventbus.annotation.processor)
    implementation(libs.eventbus.java)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

// the processor writes the subscriber classes in the order of a HashMap keyed by their elements
extra["compareWithKapt.filesInUndefinedLineOrder"] = setOf("org/example/events/OrderEventIndex.java")

apply(from = rootDir.resolve("gradle/compare-with-kapt.gradle.kts"))
