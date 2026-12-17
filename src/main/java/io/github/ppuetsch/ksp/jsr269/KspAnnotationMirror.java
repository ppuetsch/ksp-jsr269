package io.github.ppuetsch.ksp.jsr269;

import static io.github.ppuetsch.ksp.jsr269.KotlinInterop.memoize;
import static java.util.stream.Collectors.joining;

import java.util.Map;
import java.util.function.Supplier;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.type.DeclaredType;

/**
 * An annotation usage. Like javac, {@link #getElementValues()} only contains the
 * members given explicitly; KSP's synthetic default arguments are kept separately.
 */
final class KspAnnotationMirror implements AnnotationMirror {

    record Values(
            Map<ExecutableElement, AnnotationValue> explicit, Map<ExecutableElement, AnnotationValue> withDefaults) {

        static final Values NONE = new Values(Map.of(), Map.of());
    }

    private final DeclaredType annotationType;
    private final Supplier<Values> values;

    KspAnnotationMirror(DeclaredType annotationType, Supplier<Values> values) {
        this.annotationType = annotationType;
        this.values = memoize(values);
    }

    @Override
    public DeclaredType getAnnotationType() {
        return annotationType;
    }

    @Override
    public Map<? extends ExecutableElement, ? extends AnnotationValue> getElementValues() {
        return values.get().explicit();
    }

    Map<? extends ExecutableElement, ? extends AnnotationValue> getElementValuesWithDefaults() {
        return values.get().withDefaults();
    }

    @Override
    public String toString() {
        final var explicitValues = getElementValues();
        if (explicitValues.isEmpty()) {
            return "@" + annotationType;
        }
        if (onlyValueMember(explicitValues)) {
            return "@" + annotationType + "("
                    + explicitValues.values().iterator().next() + ")";
        }
        return "@" + annotationType
                + explicitValues.entrySet().stream()
                        .map(entry -> entry.getKey().getSimpleName() + "=" + entry.getValue())
                        .collect(joining(", ", "(", ")"));
    }

    /** As in Java source, javac leaves out the member name when only the member named value is given. */
    private static boolean onlyValueMember(Map<? extends ExecutableElement, ? extends AnnotationValue> values) {
        return values.size() == 1
                && values.keySet().iterator().next().getSimpleName().contentEquals("value");
    }
}
