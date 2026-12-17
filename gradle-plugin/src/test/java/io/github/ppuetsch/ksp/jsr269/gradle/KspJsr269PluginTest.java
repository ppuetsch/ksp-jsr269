package io.github.ppuetsch.ksp.jsr269.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.devtools.ksp.gradle.KspExtension;
import java.io.File;
import java.util.List;
import java.util.stream.StreamSupport;
import org.gradle.api.Project;
import org.gradle.api.artifacts.Dependency;
import org.gradle.api.internal.project.ProjectInternal;
import org.gradle.testfixtures.ProjectBuilder;
import org.jetbrains.kotlin.allopen.gradle.AllOpenExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Applies the plugin with the Kotlin, KSP and allopen plugins to an evaluated project. */
class KspJsr269PluginTest {

    private static final String PLUGIN_ID = "io.github.ppuetsch.ksp-jsr269";
    private static final String MAIN_PROCESSOR_CLASSPATH = "kspKotlinProcessorClasspath";
    private static final String TEST_PROCESSOR_CLASSPATH = "kspTestKotlinProcessorClasspath";
    private static final String MAPSTRUCT_PROCESSOR = "org.mapstruct:mapstruct-processor:1.6.3";

    @TempDir
    File projectDirectory;

    @Test
    void addsTheBridgeToClasspathsWithProcessors() {
        final var project = kotlinProject("com.google.devtools.ksp", PLUGIN_ID);
        project.getDependencies().add("ksp", MAPSTRUCT_PROCESSOR);
        evaluate(project);

        assertEquals(List.of(BridgeArtifact.notation()), bridgeDependencies(project, MAIN_PROCESSOR_CLASSPATH));
        assertEquals(List.of(), bridgeDependencies(project, TEST_PROCESSOR_CLASSPATH));
    }

    @Test
    void keepsTheBridgeTheBuildDeclares() {
        final var project = kotlinProject("com.google.devtools.ksp", PLUGIN_ID);
        project.getDependencies().add("ksp", MAPSTRUCT_PROCESSOR);
        project.getDependencies().add("ksp", "io.github.ppuetsch:ksp-jsr269:0.1.0");
        evaluate(project);

        assertEquals(
                List.of("io.github.ppuetsch:ksp-jsr269:0.1.0"), bridgeDependencies(project, MAIN_PROCESSOR_CLASSPATH));
    }

    @Test
    void passesTheAllOpenAnnotationsAndPresetsToTheBridge() {
        final var project = kotlinProject(PLUGIN_ID, "com.google.devtools.ksp", "org.jetbrains.kotlin.plugin.spring");
        project.getExtensions().getByType(AllOpenExtension.class).annotation("jakarta.persistence.Entity");
        evaluate(project);

        final var arguments = kspArguments(project);
        assertEquals(1, arguments.size(), arguments.toString());
        final var argument = arguments.get(0);
        assertTrue(
                argument.startsWith(
                        "jsr269.allOpenAnnotations=jakarta.persistence.Entity,org.springframework.stereotype.Component,"),
                argument);
        assertTrue(argument.contains("org.springframework.transaction.annotation.Transactional"), argument);
    }

    @Test
    void passesNothingWithoutTheAllOpenPlugin() {
        final var project = kotlinProject("com.google.devtools.ksp", PLUGIN_ID);
        evaluate(project);

        assertEquals(List.of(), kspArguments(project));
    }

    @Test
    void doesNothingWithoutKsp() {
        final var project = kotlinProject(PLUGIN_ID);
        evaluate(project);

        assertFalse(project.getConfigurations().stream().anyMatch(KspJsr269Plugin::isProcessorClasspath));
    }

    private Project kotlinProject(String... pluginIds) {
        final var project =
                ProjectBuilder.builder().withProjectDir(projectDirectory).build();
        project.getPluginManager().apply("org.jetbrains.kotlin.jvm");
        for (var pluginId : pluginIds) {
            project.getPluginManager().apply(pluginId);
        }
        return project;
    }

    private static void evaluate(Project project) {
        ((ProjectInternal) project).evaluate();
    }

    private static List<String> bridgeDependencies(Project project, String classpathName) {
        final var classpath = project.getConfigurations().getByName(classpathName);
        return classpath.getIncoming().getDependencies().stream()
                .filter(BridgeArtifact::isBridge)
                .map(KspJsr269PluginTest::notation)
                .toList();
    }

    private static String notation(Dependency dependency) {
        return dependency.getGroup() + ":" + dependency.getName() + ":" + dependency.getVersion();
    }

    private static List<String> kspArguments(Project project) {
        final var ksp = project.getExtensions().getByType(KspExtension.class);
        return ksp.getCommandLineArgumentProviders$com_google_devtools_ksp_gradle_plugin().get().stream()
                .flatMap(provider -> StreamSupport.stream(provider.asArguments().spliterator(), false))
                .toList();
    }
}
