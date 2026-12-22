package io.github.ppuetsch.ksp.jsr269;

import static java.util.stream.Collectors.joining;

import java.util.List;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.IntersectionType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.type.TypeVisitor;

/**
 * The upper bound of a type variable with several bounds: {@code T extends Number & Comparable<T>}.
 */
final class KspIntersectionType extends AbstractKspType implements IntersectionType {

    private static final String BOUND_SEPARATOR = "&";
    private static final String IMPLICIT_CLASS_BOUND = "java.lang.Object" + BOUND_SEPARATOR;

    private final List<TypeMirror> bounds;

    KspIntersectionType(List<? extends TypeMirror> bounds) {
        this.bounds = List.copyOf(bounds);
    }

    @Override
    public List<? extends TypeMirror> getBounds() {
        return bounds;
    }

    @Override
    public TypeKind getKind() {
        return TypeKind.INTERSECTION;
    }

    @Override
    public <R, P> R accept(TypeVisitor<R, P> visitor, P parameter) {
        return visitor.visitIntersection(this, parameter);
    }

    /** javac writes the implicit bound {@code Object} when all bounds are interfaces. */
    @Override
    public String toString() {
        final boolean onlyInterfaces = bounds.stream()
                .allMatch(bound -> bound instanceof DeclaredType declared
                        && declared.asElement().getKind().isInterface());
        return bounds.stream()
                .map(TypeMirror::toString)
                .collect(joining(BOUND_SEPARATOR, onlyInterfaces ? IMPLICIT_CLASS_BOUND : "", ""));
    }
}
