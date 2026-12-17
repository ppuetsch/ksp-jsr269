import net.ltgt.gradle.errorprone.CheckSeverity
import net.ltgt.gradle.errorprone.errorprone

// The Gradle plugin io.github.ppuetsch.ksp-jsr269: adds the bridge to the KSP processor classpaths and passes the
// allopen annotations to it. Published with the bridge, in the same version; the plugin marker resolves through the
// Gradle Plugin Portal, which forwards to Maven Central.

plugins {
    `java-gradle-plugin`
    `maven-publish`
    signing
    jacoco
    id("net.ltgt.errorprone")
}

group = rootProject.group
version = rootProject.version

// as for the bridge: the oldest Java KSP2 runs on, built with a newer JDK
val minimumJavaVersion = 17
val buildJavaVersion = 25

repositories {
    mavenCentral()
}

dependencies {
    compileOnly(libs.jspecify)
    errorprone(libs.errorprone.core)
    errorprone(libs.nullaway)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    testCompileOnly(libs.jspecify)
    // the plugins the tests apply next to this one
    testImplementation(libs.kotlin.gradle.plugin)
    testImplementation(libs.kotlin.allopen.gradle.plugin)
    testImplementation(libs.ksp.gradle.plugin)
}

dependencyLocking {
    lockAllConfigurations()
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(buildJavaVersion))
    }
    withSourcesJar()
    withJavadocJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(minimumJavaVersion)
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Werror"))
    options.errorprone {
        disableWarningsInGeneratedCode.set(true)
        check("NullAway", if (name == "compileJava") CheckSeverity.ERROR else CheckSeverity.OFF)
        option("NullAway:AnnotatedPackages", "io.github.ppuetsch")
    }
}

tasks.javadoc {
    options {
        this as StandardJavadocDocletOptions
        addBooleanOption("Xdoclint:all", true)
        addBooleanOption("Werror", true)
        encoding = "UTF-8"
        locale = "en_US"
        links("https://docs.gradle.org/current/javadoc/")
    }
}

// Builds a Kotlin project with TestKit that applies the plugin and runs a real processor, with the bridge published to
// a local repository; slower than the unit tests, so a suite of its own.
val functionalTest: SourceSet by sourceSets.creating
val bridgeTestRepository = rootProject.layout.buildDirectory.dir("plugin-test-repository")

dependencies {
    "functionalTestImplementation"(platform(libs.junit.bom))
    "functionalTestImplementation"(libs.junit.jupiter)
    "functionalTestRuntimeOnly"(libs.junit.platform.launcher)
    "functionalTestCompileOnly"(libs.jspecify)
}

val functionalTestTask =
    tasks.register<Test>("functionalTest") {
        description = "Builds a Kotlin project that applies the plugin and runs MapStruct through the bridge."
        group = "verification"
        testClassesDirs = functionalTest.output.classesDirs
        classpath = functionalTest.runtimeClasspath
        useJUnitPlatform()
        dependsOn(":publishLibraryPublicationToPluginTestRepository")
        inputs.dir(bridgeTestRepository)
        systemProperty("bridgeRepository", bridgeTestRepository.get().asFile.absolutePath)
        systemProperty("kotlinVersion", libs.versions.kotlin.get())
        systemProperty(
            "kspVersion",
            libs.versions.ksp.gradle.plugin
                .get(),
        )
        systemProperty("mapstructVersion", libs.versions.mapstruct.get())
        // shares the downloads of this build instead of fetching Kotlin and KSP again
        systemProperty("testKitDirectory", gradle.gradleUserHomeDir.absolutePath)
        testLogging {
            events("failed", "skipped")
        }
    }

tasks.check {
    dependsOn(functionalTestTask)
}

gradlePlugin {
    testSourceSets(sourceSets.test.get(), functionalTest)
    plugins {
        create("kspJsr269") {
            id = "io.github.ppuetsch.ksp-jsr269"
            implementationClass = "io.github.ppuetsch.ksp.jsr269.gradle.KspJsr269Plugin"
            displayName = "ksp-jsr269"
            description = "Runs Java annotation processors on Kotlin sources through KSP, without kapt"
        }
    }
}

// the plugin adds the bridge of its own release
tasks.processResources {
    val bridgeVersion = project.version.toString()
    inputs.property("bridgeVersion", bridgeVersion)
    filesMatching("**/bridge.properties") {
        expand("version" to bridgeVersion)
    }
}

jacoco {
    toolVersion = libs.versions.jacoco.get()
}

tasks.test {
    useJUnitPlatform()
    finalizedBy(tasks.jacocoTestReport)
    testLogging {
        events("failed", "skipped")
    }
}

tasks.jacocoTestReport {
    dependsOn(tasks.test)
    reports {
        xml.required.set(true)
    }
}

apply(from = rootDir.resolve("gradle/publishing.gradle.kts"))

publishing {
    publications.withType<MavenPublication>().configureEach {
        pom {
            name.set("ksp-jsr269 Gradle plugin")
            description.set("Gradle plugin that runs Java annotation processors on Kotlin sources through KSP, without kapt")
            licenses {
                license {
                    name.set("The Apache License, Version 2.0")
                    url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                }
            }
        }
    }
}
