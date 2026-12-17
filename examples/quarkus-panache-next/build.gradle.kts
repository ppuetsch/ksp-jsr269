plugins {
    kotlin("jvm") version "2.4.20"
    kotlin("plugin.allopen") version "2.4.20"
    id("com.google.devtools.ksp") version "2.3.16"
    id("io.github.ppuetsch.ksp-jsr269") version "0.3.0"
    id("io.quarkus") version "4.0.2"
}

repositories {
    mavenCentral()
}

dependencies {
    val quarkusBom = enforcedPlatform("io.quarkus:quarkus-bom:4.0.2")
    implementation(quarkusBom)
    implementation("io.quarkus:quarkus-data-hibernate")
    implementation("io.quarkus:quarkus-jdbc-h2")
    implementation("io.quarkus:quarkus-kotlin")

    // Hibernate with Panache ("Panache Next") generates the repository implementations with its annotation
    // processor; the ksp-jsr269 plugin runs it under KSP instead of kapt
    ksp(quarkusBom)
    ksp("io.quarkus:quarkus-data-processor")

    testImplementation("io.quarkus:quarkus-junit5")
}

allOpen {
    annotations("jakarta.persistence.Entity", "jakarta.persistence.MappedSuperclass", "jakarta.persistence.Embeddable")
}
