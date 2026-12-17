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
    // the classifier selects the processor for JPA entities
    ksp(variantOf(libs.querydsl.apt) { classifier("jpa") })
    ksp(libs.jakarta.persistence.api)
    implementation(libs.querydsl.core)
    compileOnly(libs.jakarta.persistence.api)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

apply(from = rootDir.resolve("gradle/compare-with-kapt.gradle.kts"))
