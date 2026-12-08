package io.github.ppuetsch.ksp.jsr269;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.DeclaredType;
import org.jspecify.annotations.Nullable;

/**
 * Puts repeated annotations into their container, as {@code javac} shows them, in sources as well as in the
 * class files Kotlin writes: {@code @Mapping(...) @Mapping(...)} is
 * {@code @Mappings({@Mapping(...), @Mapping(...)})}, at the place of the first one. Processors rely on it:
 * MapStruct, for example, reads a single {@code @Mapping} with {@code getAnnotation}, which would see only
 * the first of several.
 */
final class AnnotationContainers {

    private static final String VALUE = "value";

    /**
     * An annotation as written, with the container its type declares through {@code @Repeatable}. The
     * container is looked up only for repeated annotations, and not through the annotation mirrors of the
     * annotation type: those would put meta-annotations into containers, too, which never ends for
     * self-annotated types such as {@code @Documented}.
     */
    record Usage(AnnotationMirror mirror, Supplier<@Nullable DeclaredType> containerType) {}

    private AnnotationContainers() {}

    static List<AnnotationMirror> withRepeatedInContainers(List<Usage> usages) {
        final var occurrences = occurrencesByType(usages);
        final var containedByType = new HashMap<String, List<AnnotationMirror>>();
        final var result = new ArrayList<AnnotationMirror>();
        for (var usage : usages) {
            final var typeName = typeName(usage.mirror());
            final boolean isRepeated = occurrences.getOrDefault(typeName, 0) > 1;
            final var containerType = isRepeated ? usage.containerType().get() : null;
            if (containerType == null) {
                result.add(usage.mirror());
            } else {
                containedIn(containerType, typeName, containedByType, result).add(usage.mirror());
            }
        }
        return List.copyOf(result);
    }

    /**
     * The first repeated annotation of a type puts the container in its place; all of them go into it.
     */
    private static List<AnnotationMirror> containedIn(
            DeclaredType containerType,
            String typeName,
            Map<String, List<AnnotationMirror>> containedByType,
            List<AnnotationMirror> result) {
        final var existing = containedByType.get(typeName);
        if (existing != null) {
            return existing;
        }
        final var contained = new ArrayList<AnnotationMirror>();
        containedByType.put(typeName, contained);
        result.add(new KspAnnotationMirror(containerType, () -> containerValues(containerType, contained)));
        return contained;
    }

    private static Map<String, Integer> occurrencesByType(List<Usage> usages) {
        final var occurrences = new HashMap<String, Integer>();
        for (var usage : usages) {
            occurrences.merge(typeName(usage.mirror()), 1, Integer::sum);
        }
        return occurrences;
    }

    private static KspAnnotationMirror.Values containerValues(
            DeclaredType containerType, List<AnnotationMirror> contained) {
        final var explicit = new LinkedHashMap<ExecutableElement, AnnotationValue>();
        final var withDefaults = new LinkedHashMap<ExecutableElement, AnnotationValue>();
        final var containedValues = new KspAnnotationValue(
                contained.stream().map(KspAnnotationValue::new).toList());
        for (var member : ((TypeElement) containerType.asElement()).getEnclosedElements()) {
            if (member instanceof ExecutableElement method) {
                final boolean isValue = method.getSimpleName().contentEquals(VALUE);
                final var value = isValue ? containedValues : method.getDefaultValue();
                if (value != null) {
                    withDefaults.put(method, value);
                }
                if (isValue) {
                    explicit.put(method, containedValues);
                }
            }
        }
        return new KspAnnotationMirror.Values(
                Collections.unmodifiableMap(explicit), Collections.unmodifiableMap(withDefaults));
    }

    private static String typeName(AnnotationMirror mirror) {
        return mirror.getAnnotationType().toString();
    }
}
