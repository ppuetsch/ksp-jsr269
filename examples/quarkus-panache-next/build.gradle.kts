plugins {
    kotlin("jvm") version "2.4.20"
    kotlin("plugin.allopen") version "2.4.20"
    id("com.google.devtools.ksp") version "2.3.16"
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
    // processor; ksp-jsr269 runs it under KSP instead of kapt
    ksp(quarkusBom)
    ksp("io.github.ppuetsch:ksp-jsr269:0.2.2")
    ksp("io.quarkus:quarkus-data-processor")

    testImplementation("io.quarkus:quarkus-junit5")
}

val entityAnnotations = listOf("jakarta.persistence.Entity", "jakarta.persistence.MappedSuperclass", "jakarta.persistence.Embeddable")

allOpen {
    annotations(entityAnnotations)
}

ksp {
    // KSP does not see what the allopen plugin does: repeat its annotations for the bridge
    arg("jsr269.allOpenAnnotations", entityAnnotations.joinToString(","))
}
