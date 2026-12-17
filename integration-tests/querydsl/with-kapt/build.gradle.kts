plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.kapt)
}

dependencies {
    // the classifier selects the processor for JPA entities
    kapt(variantOf(libs.querydsl.apt) { classifier("jpa") })
    kapt(libs.jakarta.persistence.api)
    implementation(libs.querydsl.core)
    compileOnly(libs.jakarta.persistence.api)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
