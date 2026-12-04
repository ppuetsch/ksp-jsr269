package io.github.ppuetsch.ksp.jsr269;

import java.lang.annotation.Annotation;
import java.util.List;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.type.TypeMirror;
import org.jspecify.annotations.Nullable;

/**
 * Base of the {@link TypeMirror}s backed by KSP. Type annotations are not modelled.
 * <p>
 * Equality is structural, based on the javac-compatible rendering, because the
 * processor occasionally keeps types in hash-based collections.
 */
abstract class AbstractKspType implements TypeMirror {

    @Override
    public List<? extends AnnotationMirror> getAnnotationMirrors() {
        return List.of();
    }

    @Override
    public <A extends Annotation> @Nullable A getAnnotation(Class<A> annotationType) {
        return null;
    }

    @Override
    public <A extends Annotation> A[] getAnnotationsByType(Class<A> annotationType) {
        return AnnotationProxies.emptyArray(annotationType);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof AbstractKspType otherType
                && getKind() == otherType.getKind()
                && toString().equals(otherType.toString());
    }

    @Override
    public int hashCode() {
        return toString().hashCode();
    }
}
