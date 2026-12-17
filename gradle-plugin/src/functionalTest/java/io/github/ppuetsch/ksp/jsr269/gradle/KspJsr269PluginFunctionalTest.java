package io.github.ppuetsch.ksp.jsr269.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.gradle.testkit.runner.GradleRunner;
import org.gradle.testkit.runner.TaskOutcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Builds a Kotlin project that declares only the processor, as the plugin's users do. */
class KspJsr269PluginFunctionalTest {

    private static final String MAPPER = """
            package demo

            import org.mapstruct.Mapper
            import org.mapstruct.Mapping

            data class Car(val make: String, val seats: Int)

            data class CarDto(val make: String, val seatCount: Int)

            @Mapper
            interface CarMapper {
                @Mapping(source = "seats", target = "seatCount")
                fun toDto(car: Car): CarDto
            }
            """;

    @TempDir
    Path projectDirectory;

    @Test
    void runsTheProcessorThroughTheBridgeTheBuildDoesNotDeclare() throws IOException {
        write("settings.gradle.kts", settings(systemProperty("bridgeRepository").replace('\\', '/')));
        write(
                "build.gradle.kts",
                buildScript(
                        systemProperty("kotlinVersion"),
                        systemProperty("kspVersion"),
                        systemProperty("mapstructVersion")));
        write("src/main/kotlin/demo/CarMapper.kt", MAPPER);

        final var result = GradleRunner.create()
                .withProjectDir(projectDirectory.toFile())
                .withTestKitDir(new File(systemProperty("testKitDirectory")))
                .withPluginClasspath()
                .withArguments("build", "--stacktrace")
                .build();

        assertEquals(TaskOutcome.SUCCESS, result.task(":kspKotlin").getOutcome(), result.getOutput());
        assertTrue(
                Files.exists(projectDirectory.resolve("build/generated/ksp/main/java/demo/CarMapperImpl.java")),
                result.getOutput());
    }

    private static String settings(String bridgeRepository) {
        return """
                pluginManagement {
                    repositories {
                        gradlePluginPortal()
                        mavenCentral()
                    }
                }

                dependencyResolutionManagement {
                    repositories {
                        maven { url = uri("%s") }
                        mavenCentral()
                    }
                }
                """.formatted(bridgeRepository);
    }

    private static String buildScript(String kotlinVersion, String kspVersion, String mapstructVersion) {
        return """
                import org.jetbrains.kotlin.gradle.dsl.JvmTarget

                plugins {
                    kotlin("jvm") version "%1$s"
                    id("com.google.devtools.ksp") version "%2$s"
                    id("io.github.ppuetsch.ksp-jsr269")
                }

                dependencies {
                    implementation("org.mapstruct:mapstruct:%3$s")
                    ksp("org.mapstruct:mapstruct-processor:%3$s")
                }

                kotlin {
                    compilerOptions {
                        jvmTarget.set(JvmTarget.JVM_17)
                    }
                }

                tasks.withType<JavaCompile>().configureEach {
                    options.release.set(17)
                }
                """.formatted(kotlinVersion, kspVersion, mapstructVersion);
    }

    private void write(String relativePath, String content) throws IOException {
        final var file = projectDirectory.resolve(relativePath);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }

    private static String systemProperty(String name) {
        final var value = System.getProperty(name);
        if (value == null) {
            throw new IllegalStateException("The functionalTest task sets " + name);
        }
        return value;
    }
}
