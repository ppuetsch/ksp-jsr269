package io.github.ppuetsch.ksp.jsr269.gradle;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.gradle.api.logging.Logger;
import org.gradle.api.logging.Logging;
import org.jspecify.annotations.Nullable;

/**
 * The annotations the Kotlin allopen plugin is configured with. Its Gradle extension keeps them in
 * Kotlin-internal properties, whose getters carry a module suffix in their names, so they are found by
 * prefix. The presets are those of the compiler plugin's {@code AllOpenPluginNames}.
 */
final class AllOpenAnnotations {

    static final Map<String, List<String>> PRESETS = Map.of(
            "spring",
            List.of(
                    "org.springframework.stereotype.Component",
                    "org.springframework.transaction.annotation.Transactional",
                    "org.springframework.scheduling.annotation.Async",
                    "org.springframework.cache.annotation.Cacheable",
                    "org.springframework.boot.test.context.SpringBootTest",
                    "org.springframework.validation.annotation.Validated"),
            "quarkus",
            List.of("javax.enterprise.context.ApplicationScoped", "javax.enterprise.context.RequestScoped"),
            "micronaut",
            List.of(
                    "io.micronaut.aop.Around",
                    "io.micronaut.aop.Introduction",
                    "io.micronaut.aop.InterceptorBinding",
                    "io.micronaut.aop.InterceptorBindingDefinitions"));

    static final String ANNOTATIONS_GETTER_PREFIX = "getMyAnnotations";
    static final String PRESETS_GETTER_PREFIX = "getMyPresets";

    private static final Logger LOGGER = Logging.getLogger(AllOpenAnnotations.class);

    private AllOpenAnnotations() {}

    static List<String> configuredIn(Object allOpenExtension) {
        final var annotations = new LinkedHashSet<>(strings(allOpenExtension, ANNOTATIONS_GETTER_PREFIX));
        for (var preset : strings(allOpenExtension, PRESETS_GETTER_PREFIX)) {
            annotations.addAll(PRESETS.getOrDefault(preset, List.of()));
        }
        return List.copyOf(annotations);
    }

    /**
     * A Kotlin version that renamed these properties leaves the annotations unknown: then the build still
     * runs, with the warning to set the option by hand.
     */
    private static List<String> strings(Object allOpenExtension, String getterPrefix) {
        final var values = getter(allOpenExtension, getterPrefix).map(getter -> invoke(getter, allOpenExtension));
        if (values.isEmpty()) {
            LOGGER.warn(
                    "ksp-jsr269 cannot read the allopen configuration of this Kotlin version;"
                            + " set ksp { arg(\"{}\", \"...\") } yourself",
                    AllOpenAnnotationsArgument.OPTION);
            return List.of();
        }
        final var strings = new LinkedHashSet<String>();
        values.get().forEach(value -> strings.add(String.valueOf(value)));
        return List.copyOf(strings);
    }

    private static @Nullable Iterable<?> invoke(Method getter, Object allOpenExtension) {
        try {
            return getter.invoke(allOpenExtension) instanceof Iterable<?> values ? values : null;
        } catch (ReflectiveOperationException unreadable) {
            LOGGER.debug("ksp-jsr269 cannot read the allopen configuration", unreadable);
            return null;
        }
    }

    private static Optional<Method> getter(Object allOpenExtension, String getterPrefix) {
        return Arrays.stream(allOpenExtension.getClass().getMethods())
                .filter(method -> method.getName().startsWith(getterPrefix) && method.getParameterCount() == 0)
                .findFirst();
    }
}
