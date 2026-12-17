package io.github.ppuetsch.ksp.jsr269.gradle;

import java.util.List;
import org.gradle.api.GradleException;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.artifacts.Configuration;
import org.gradle.api.artifacts.Dependency;
import org.gradle.process.CommandLineArgumentProvider;

/**
 * Runs Java annotation processors (JSR 269) on Kotlin sources through ksp-jsr269 under KSP.
 *
 * <p>Applied together with the KSP plugin, it adds ksp-jsr269 to every KSP processor classpath that has
 * processors, so that {@code ksp("org.mapstruct:mapstruct-processor:...")} is all a build declares. It also
 * passes the annotations of the Kotlin allopen plugin, including those of its presets such as kotlin-spring's,
 * to ksp-jsr269: KSP shows classes as written, before compiler plugins open them.
 *
 * <p>Without the KSP plugin, it does nothing.
 */
public final class KspJsr269Plugin implements Plugin<Project> {

    static final String KSP_PLUGIN_ID = "com.google.devtools.ksp";
    static final String ALL_OPEN_PLUGIN_ID = "org.jetbrains.kotlin.plugin.allopen";
    static final String KSP_EXTENSION = "ksp";
    static final String ALL_OPEN_EXTENSION = "allOpen";
    private static final String PROCESSOR_CLASSPATH_PREFIX = "ksp";
    private static final String PROCESSOR_CLASSPATH_SUFFIX = "ProcessorClasspath";

    /** Creates the plugin; Gradle does when a build applies it. */
    public KspJsr269Plugin() {}

    @Override
    public void apply(Project project) {
        project.getPluginManager().withPlugin(KSP_PLUGIN_ID, kspPlugin -> {
            addBridgeToProcessorClasspaths(project);
            passAllOpenAnnotationsToBridge(project);
        });
    }

    private static void addBridgeToProcessorClasspaths(Project project) {
        project.getConfigurations()
                .matching(KspJsr269Plugin::isProcessorClasspath)
                .configureEach(classpath -> {
                    final Dependency bridge = project.getDependencies().create(BridgeArtifact.notation());
                    classpath.withDependencies(ownDependencies -> {
                        if (hasProcessorsWithoutBridge(classpath)) {
                            ownDependencies.add(bridge);
                        }
                    });
                });
    }

    static boolean isProcessorClasspath(Configuration configuration) {
        final var name = configuration.getName();
        return name.startsWith(PROCESSOR_CLASSPATH_PREFIX) && name.endsWith(PROCESSOR_CLASSPATH_SUFFIX);
    }

    /**
     * A classpath without processors stays empty, so that KSP has nothing to run for it; a bridge the build
     * declares itself, possibly in another version, is kept.
     */
    private static boolean hasProcessorsWithoutBridge(Configuration classpath) {
        final var declared = classpath.getAllDependencies();
        return !declared.isEmpty() && declared.stream().noneMatch(BridgeArtifact::isBridge);
    }

    private static void passAllOpenAnnotationsToBridge(Project project) {
        final var argument = project.getObjects().newInstance(AllOpenAnnotationsArgument.class);
        argument.getAnnotations().convention(List.of());
        project.getPluginManager().withPlugin(ALL_OPEN_PLUGIN_ID, allOpenPlugin -> {
            final Object allOpen = project.getExtensions().getByName(ALL_OPEN_EXTENSION);
            argument.getAnnotations().set(project.provider(() -> AllOpenAnnotations.configuredIn(allOpen)));
        });
        addArgumentToKsp(project.getExtensions().getByName(KSP_EXTENSION), argument);
    }

    /**
     * The KSP plugin is not a compile-time dependency: Gradle may load it in a class loader this plugin
     * does not see, so its extension is called through reflection.
     */
    static void addArgumentToKsp(Object kspExtension, CommandLineArgumentProvider argument) {
        try {
            kspExtension
                    .getClass()
                    .getMethod("arg", CommandLineArgumentProvider.class)
                    .invoke(kspExtension, argument);
        } catch (ReflectiveOperationException unsupportedKsp) {
            throw new GradleException(
                    "This KSP version cannot take argument providers; set "
                            + AllOpenAnnotationsArgument.OPTION
                            + " with ksp { arg(...) } instead of applying the plugin",
                    unsupportedKsp);
        }
    }
}
