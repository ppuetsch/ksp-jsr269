plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.kapt)
}

dependencies {
    kapt(libs.hibernate.processor)
    implementation(libs.hibernate.core)
    implementation(libs.jakarta.data.api)
    testImplementation(libs.h2)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
