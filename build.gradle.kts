import com.google.devtools.ksp.gradle.KspExtension
import net.ltgt.gradle.errorprone.CheckSeverity
import net.ltgt.gradle.errorprone.errorprone
import org.jetbrains.kotlin.allopen.gradle.AllOpenExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
import org.jetbrains.kotlin.gradle.plugin.KaptExtension
import javax.inject.Inject

// The build plugins pull in libraries with known vulnerabilities; these constraints raise them to the lowest fixed
// versions. Nothing of this reaches the published artifact, which has no dependencies.
buildscript {
    configurations.classpath {
        resolutionStrategy.activateDependencyLocking()
    }
    dependencies {
        constraints {
            classpath(libs.floor.jackson2.bom)
            classpath(libs.floor.guava)
            classpath(libs.floor.jsoup)
            classpath(libs.floor.json)
        }
        // A constraint still lets Gradle fetch the metadata of the old version, which OSV scanners then report.
        val gsonFloor =
            libs.versions.floor.gson
                .get()
        // The Android Gradle plugin, on the class path in builds with the Android integration tests, brings more; also
        // its request for an older Kotlin Gradle plugin, so that the catalog's stays the one that is used
        val floorVersions =
            mapOf(
                "com.google.guava:guava" to libs.versions.floor.guava,
                "org.apache.commons:commons-lang3" to libs.versions.floor.commons.lang3,
                "org.apache.httpcomponents:httpclient" to libs.versions.floor.httpclient,
                "org.bitbucket.b_c:jose4j" to libs.versions.floor.jose4j,
                "org.bouncycastle:bcprov-jdk18on" to libs.versions.floor.bouncycastle,
                "org.bouncycastle:bcpkix-jdk18on" to libs.versions.floor.bouncycastle,
                "org.bouncycastle:bcutil-jdk18on" to libs.versions.floor.bouncycastle,
                "org.jdom:jdom2" to libs.versions.floor.jdom2,
                "org.jetbrains.kotlin:kotlin-gradle-plugin" to libs.versions.kotlin,
            ).mapValues { (_, version) -> version.get() }

        fun numericParts(version: String): List<Int> = version.split('.', '-').map { part -> part.toIntOrNull() ?: 0 }

        fun isOlder(
            version: String,
            floor: String,
        ): Boolean {
            val own = numericParts(version)
            val other = numericParts(floor)
            val firstDifference = (0 until maxOf(own.size, other.size)).firstOrNull { own.getOrElse(it) { 0 } != other.getOrElse(it) { 0 } }
            return firstDifference != null && own.getOrElse(firstDifference) { 0 } < other.getOrElse(firstDifference) { 0 }
        }
        components {
            withModule("net.gpedro.integrations.slack:slack-webhook") {
                allVariants {
                    withDependencies {
                        filter { dependency -> dependency.group == "com.google.code.gson" }
                            .forEach { dependency -> dependency.version { require(gsonFloor) } }
                    }
                }
            }
            all {
                allVariants {
                    withDependencies {
                        forEach { dependency ->
                            val floor = floorVersions[dependency.module.toString()]
                            val requested = dependency.versionConstraint.requiredVersion
                            if (floor != null && requested.isNotEmpty() && isOlder(requested, floor)) {
                                dependency.version { require(floor) }
                            }
                        }
                    }
                }
            }
        }
    }
}

plugins {
    `java-library`
    `maven-publish`
    signing
    jacoco
    alias(libs.plugins.spotless)
    alias(libs.plugins.errorprone)
    alias(libs.plugins.dependency.check)
    alias(libs.plugins.sonarqube)
    alias(libs.plugins.pitest)
    alias(libs.plugins.cyclonedx)
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.jpa) apply false
    alias(libs.plugins.kotlin.allopen) apply false
    alias(libs.plugins.kotlin.kapt) apply false
    alias(libs.plugins.ksp) apply false
}

group = "io.github.ppuetsch"
version = "0.4.0"

// Users need at least this Java version: KSP2 itself requires 17. The build runs on a newer JDK.
val minimumJavaVersion = 17
val buildJavaVersion = 25

// CI runs the tests once on the minimum version to prove the bytecode and API level really work there.
val testJavaVersion = providers.gradleProperty("testJavaVersion").map(String::toInt).orElse(buildJavaVersion)

// The coverage measured when the thresholds were introduced, so it can only go up. Unit tests only: the
// integration tests run KSP inside the Gradle daemon, where JaCoCo does not see it.
val minimumLineCoverage = "0.89".toBigDecimal()
val minimumBranchCoverage = "0.74".toBigDecimal()

val minimumMutationScorePercent = 85

// The pure building blocks whose tests run without starting KSP.
val mutationTargetClasses =
    listOf(
        "io.github.ppuetsch.ksp.jsr269.JvmDescriptors*",
        "io.github.ppuetsch.ksp.jsr269.ProcessorParticipant*",
        "io.github.ppuetsch.ksp.jsr269.BridgeOptions*",
        "io.github.ppuetsch.ksp.jsr269.IncrementalDeclarations*",
    )
val mutationTargetTests =
    listOf(
        "io.github.ppuetsch.ksp.jsr269.JvmDescriptorsTest",
        "io.github.ppuetsch.ksp.jsr269.ProcessorParticipantTest",
        "io.github.ppuetsch.ksp.jsr269.BridgeOptionsTest",
        "io.github.ppuetsch.ksp.jsr269.IncrementalDeclarationsTest",
    )

repositories {
    mavenCentral()
}

dependencies {
    // provided by KSP at run time
    compileOnly(libs.ksp.api)
    compileOnly(libs.kotlin.stdlib)
    compileOnly(libs.jspecify)
    // the published artifact's only dependency: KSP before 2.3.2 leaves out the defaults of annotation members of
    // library annotations, and the bridge reads them from the annotation class on the processor class path instead;
    // Kotlin's compiler puts these annotations on every library signature, AutoFactory reads their defaults
    runtimeOnly(libs.jetbrains.annotations)

    errorprone(libs.errorprone.core)
    errorprone(libs.nullaway)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.ksp.api)
    testImplementation(libs.ksp.aa.embeddable)
    testImplementation(libs.ksp.common.deps)
    testImplementation(libs.kotlin.stdlib)
    testImplementation(libs.kotlinx.coroutines)
    testImplementation(libs.hibernate.processor)
    testImplementation(libs.hibernate.core)
    testImplementation(libs.jakarta.data.api)
    testCompileOnly(libs.jspecify)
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

// Every public declaration needs Javadoc: missing documentation fails the build.
tasks.javadoc {
    options {
        this as StandardJavadocDocletOptions
        addBooleanOption("Xdoclint:all", true)
        addBooleanOption("Werror", true)
        encoding = "UTF-8"
        overview = "src/main/javadoc/overview.html"
        locale = "en_US"
        windowTitle = "ksp-jsr269 ${project.version}"
        docTitle = "ksp-jsr269 ${project.version}"
        links("https://docs.oracle.com/en/java/javase/17/docs/api/")
    }
}

tasks.jar {
    manifest {
        attributes("Automatic-Module-Name" to "io.github.ppuetsch.ksp.jsr269")
    }
}

// Spotless resolves its formatters outside any lockable configuration, so metadata rules raise what they require.
dependencies {
    components {
        withModule<RaiseDependencyToFloor>("com.pinterest.ktlint:ktlint-cli") {
            params(
                "ch.qos.logback:logback-classic",
                libs.versions.floor.logback
                    .get(),
            )
        }
        withModule<RaiseDependencyToFloor>("com.google.googlejavaformat:google-java-format") {
            params(
                "com.google.guava:guava",
                libs.versions.floor.guava
                    .get(),
            )
        }
    }
}

spotless {
    java {
        target("src/**/*.java", "gradle-plugin/src/**/*.java")
        palantirJavaFormat()
        removeUnusedImports()
        formatAnnotations()
    }
    kotlin {
        target("integration-tests/**/*.kt")
        // jooby's processor generates Kotlin, which the build directories of the integration tests then contain
        targetExclude("integration-tests/**/build/**")
        ktlint(
            libs.versions.ktlint.engine
                .get(),
        )
    }
    kotlinGradle {
        target("*.gradle.kts", "integration-tests/**/*.gradle.kts", "gradle/*.gradle.kts", "gradle-plugin/*.gradle.kts")
        ktlint(
            libs.versions.ktlint.engine
                .get(),
        )
    }
}

jacoco {
    toolVersion = libs.versions.jacoco.get()
}

tasks.test {
    useJUnitPlatform()
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(testJavaVersion.map(JavaLanguageVersion::of)) })
    finalizedBy(tasks.jacocoTestReport)
    testLogging {
        events("failed", "skipped")
    }
}

tasks.jacocoTestReport {
    dependsOn(tasks.test)
    reports {
        xml.required.set(true)
        html.required.set(true)
    }
}

tasks.jacocoTestCoverageVerification {
    dependsOn(tasks.test)
    violationRules {
        rule {
            limit {
                counter = "LINE"
                minimum = minimumLineCoverage
            }
            limit {
                counter = "BRANCH"
                minimum = minimumBranchCoverage
            }
        }
    }
}

pitest {
    pitestVersion.set(libs.versions.pitest.core)
    junit5PluginVersion.set(libs.versions.pitest.junit5)
    targetClasses.set(mutationTargetClasses)
    targetTests.set(mutationTargetTests)
    threads.set(Runtime.getRuntime().availableProcessors())
    outputFormats.set(listOf("HTML", "XML"))
    timestampedReports.set(false)
    mutationThreshold.set(minimumMutationScorePercent)
}

dependencyCheck {
    failBuildOnCVSS = 7.0f
    formats = listOf("HTML", "SARIF")
    scanConfigurations = listOf("runtimeClasspath", "compileClasspath")
    nvd.apiKey = providers.environmentVariable("NVD_API_KEY").orNull
    analyzers.ossIndex.enabled = false
}

sonar {
    properties {
        property("sonar.projectKey", "ppuetsch_ksp-jsr269")
        property("sonar.organization", "ppuetsch")
        property("sonar.host.url", "https://sonarcloud.io")
        property("sonar.coverage.jacoco.xmlReportPaths", "build/reports/jacoco/test/jacocoTestReport.xml")
    }
}

tasks.cyclonedxDirectBom {
    includeConfigs.set(listOf("runtimeClasspath"))
    projectType.set(org.cyclonedx.model.Component.Type.LIBRARY)
    jsonOutput.set(layout.buildDirectory.file("reports/sbom/ksp-jsr269-${project.version}.cdx.json"))
    xmlOutput.unsetConvention()
}

tasks.named("check") {
    dependsOn(tasks.jacocoTestCoverageVerification, tasks.spotlessCheck)
}

tasks.register("printVersion") {
    group = "help"
    description = "Prints the project version; the release workflow compares it with the tag."
    val projectVersion = project.version.toString()
    doLast { println(projectVersion) }
}

apply(from = "gradle/publishing.gradle.kts")

publishing {
    publications {
        create<MavenPublication>("library") {
            from(components["java"])
            artifactId = "ksp-jsr269"
            pom {
                name.set("ksp-jsr269")
                description.set("Runs Java annotation processors (JSR 269) on Kotlin sources through KSP, without kapt")
                licenses {
                    license {
                        name.set("The Apache License, Version 2.0")
                        url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                    }
                }
            }
        }
    }
}

// For each annotation processor, two integration test projects compile the very same Kotlin sources and run the very
// same tests; they differ only in how the processor runs: through this bridge under KSP, or by kapt. The processor
// options of a suite go to both alike.
val integrationTestSuites =
    mapOf(
        "hibernate" to mapOf(),
        "mapstruct" to
            mapOf(
                // the comparison with kapt needs output that does not depend on when and by which compiler it was made
                "mapstruct.suppressGeneratorTimestamp" to "true",
                "mapstruct.suppressGeneratorVersionInfoComment" to "true",
            ),
        "immutables" to mapOf(),
        "spring-boot" to mapOf(),
        "querydsl" to mapOf(),
        "picocli" to mapOf(),
        "auto-factory" to mapOf(),
        // the index class the processor generates; it refuses to run without one
        "eventbus" to mapOf("eventBusIndex" to "org.example.events.OrderEventIndex"),
        "jooby" to mapOf(),
        "toothpick" to mapOf(),
        "dsl-json" to mapOf(),
        "tikxml" to mapOf(),
        "quarkus-extension" to mapOf(),
    )
val androidFloorVersions =
    mapOf(
        "com.google.code.gson:gson" to libs.versions.floor.gson,
        "com.google.guava:guava" to libs.versions.floor.guava,
        "org.apache.commons:commons-lang3" to libs.versions.floor.commons.lang3,
        "org.apache.httpcomponents:httpclient" to libs.versions.floor.httpclient,
        "org.bitbucket.b_c:jose4j" to libs.versions.floor.jose4j,
        "org.bouncycastle:bcprov-jdk18on" to libs.versions.floor.bouncycastle,
        "org.bouncycastle:bcpkix-jdk18on" to libs.versions.floor.bouncycastle,
        "org.bouncycastle:bcutil-jdk18on" to libs.versions.floor.bouncycastle,
        "org.jdom:jdom2" to libs.versions.floor.jdom2,
        "com.alibaba:fastjson" to libs.versions.floor.fastjson,
    ).mapValues { (_, version) -> version.get() }

// The Android integration tests configure the Android Gradle plugin in their own build files; what all integration
// tests share is set here.
listOf("with-ksp", "with-kapt").mapNotNull { variant -> findProject(":integration-tests:android:$variant") }.forEach { androidProject ->
    project(androidProject.path) {
        repositories {
            google()
            mavenCentral()
        }
        dependencyLocking {
            lockAllConfigurations()
        }
        // Lint is not what these projects test
        tasks.matching { task -> task.name.startsWith("lint") }.configureEach { enabled = false }
        // Lynx requires Gson 2.8.5 and Guava 27, ARouter fastjson 1.2.69 and Commons Lang 3.5, and the configuration
        // of Android's lint tool, which locking and the software bill of materials still resolve, older libraries with
        // known vulnerabilities
        dependencies.components.all<RaiseDependenciesToFloors> { params(androidFloorVersions) }
    }
}

val guavaFloor =
    libs.versions.floor.guava
        .get()
val tikxmlFloorVersions =
    mapOf(
        "com.google.guava:guava" to guavaFloor,
        "com.squareup.okio:okio" to
            libs.versions.floor.okio
                .get(),
        // the Kotlin the build compiles with, which runs a processor compiled with Kotlin 1.1 as well
        "org.jetbrains.kotlin:kotlin-stdlib" to libs.versions.kotlin.get(),
        "org.jetbrains.kotlin:kotlin-reflect" to libs.versions.kotlin.get(),
    )
val allOpenAnnotations = listOf("jakarta.persistence.Entity", "jakarta.persistence.MappedSuperclass", "jakarta.persistence.Embeddable")

integrationTestSuites.forEach { (suite, processorOptions) ->
    // scripts/benchmark.py compiles generated sources instead, with -Pfixtures.<suite>=<directory>
    val fixtures =
        providers
            .gradleProperty("fixtures.$suite")
            .map(::file)
            .getOrElse(rootDir.resolve("integration-tests/$suite/fixtures/src"))
    listOf("with-ksp", "with-kapt").forEach { variant ->
        configureIntegrationTestProject(
            ":integration-tests:$suite:$variant",
            fixtures,
            processorOptions,
        )
    }
}

fun configureIntegrationTestProject(
    path: String,
    fixtures: File,
    processorOptions: Map<String, String>,
) {
    project(path) {
        repositories {
            mavenCentral()
        }
        apply(plugin = "org.jetbrains.kotlin.jvm")
        apply(plugin = "org.jetbrains.kotlin.plugin.jpa")
        apply(plugin = "org.jetbrains.kotlin.plugin.allopen")
        dependencyLocking {
            lockAllConfigurations()
        }
        // AutoFactory 1.1.0 requires Guava 32.1.3, and the Checkstyle that jooby's processor brings for reading Javadoc
        // Guava 33.7.1, both with a known vulnerability; raised before resolution, so that not even their metadata is
        // downloaded and verified
        listOf("com.google.auto.factory:auto-factory", "com.puppycrawl.tools:checkstyle").forEach { module ->
            dependencies.components.withModule<RaiseDependencyToFloor>(module) {
                params("com.google.guava:guava", guavaFloor)
            }
        }
        // Tikxml requires Guava 20.0-rc1, Kotlin 1.1 and Okio 1.11, all with known vulnerabilities
        listOf("processor", "processor-common", "core").forEach { module ->
            dependencies.components.withModule<RaiseDependenciesToFloors>("com.tickaroo.tikxml:$module") {
                params(tikxmlFloorVersions)
            }
        }

        extensions.configure<AllOpenExtension> {
            annotations(allOpenAnnotations)
        }
        extensions.configure<KotlinJvmProjectExtension> {
            jvmToolchain(25)
            compilerOptions {
                jvmTarget.set(JvmTarget.JVM_17)
            }
            sourceSets.getByName("main").kotlin.srcDir(fixtures.resolve("main/kotlin"))
            sourceSets.getByName("test").kotlin.srcDir(fixtures.resolve("test/kotlin"))
        }
        tasks.withType<JavaCompile>().configureEach {
            options.release.set(17)
        }
        tasks.withType<Test>().configureEach {
            useJUnitPlatform()
        }
        // test fixtures, never published
        tasks.withType<Javadoc>().configureEach {
            enabled = false
        }
        extra["allOpenAnnotations"] = allOpenAnnotations.joinToString(",")
        pluginManager.withPlugin("com.google.devtools.ksp") {
            extensions.configure<KspExtension> { processorOptions.forEach(::arg) }
        }
        pluginManager.withPlugin("org.jetbrains.kotlin.kapt") {
            extensions.configure<KaptExtension> { arguments { processorOptions.forEach { (name, value) -> arg(name, value) } } }
        }
    }
}

/**
 * Raises every dependency on one of the given modules that requires less than its floor version. Never lowers one:
 * the libraries that require newer versions may need them. The buildscript block repeats the comparison, as it cannot
 * use the classes of this script.
 */
abstract class RaiseDependenciesToFloors
    @Inject
    constructor(
        private val floorVersions: Map<String, String>,
    ) : ComponentMetadataRule {
        override fun execute(context: ComponentMetadataContext) {
            context.details.allVariants {
                withDependencies {
                    forEach { dependency ->
                        val floor = floorVersions[dependency.module.toString()]
                        val requested = dependency.versionConstraint.requiredVersion
                        if (floor != null && requested.isNotEmpty() && isOlder(requested, floor)) {
                            dependency.version { require(floor) }
                        }
                    }
                }
            }
        }

        private fun isOlder(
            version: String,
            floor: String,
        ): Boolean {
            val own = numericParts(version)
            val other = numericParts(floor)
            val firstDifference = (0 until maxOf(own.size, other.size)).firstOrNull { own.getOrElse(it) { 0 } != other.getOrElse(it) { 0 } }
            return firstDifference != null && own.getOrElse(firstDifference) { 0 } < other.getOrElse(firstDifference) { 0 }
        }

        private fun numericParts(version: String): List<Int> = version.split('.', '-').map { part -> part.toIntOrNull() ?: 0 }
    }

abstract class RaiseDependencyToFloor
    @Inject
    constructor(
        private val dependencyModule: String,
        private val floorVersion: String,
    ) : ComponentMetadataRule {
        override fun execute(context: ComponentMetadataContext) {
            context.details.allVariants {
                withDependencies {
                    filter { dependency -> dependency.module.toString() == dependencyModule }
                        .forEach { dependency -> dependency.version { require(floorVersion) } }
                }
            }
        }
    }
