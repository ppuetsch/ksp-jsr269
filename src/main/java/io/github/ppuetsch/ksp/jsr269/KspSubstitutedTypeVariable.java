package io.github.ppuetsch.ksp.jsr269;

import static io.github.ppuetsch.ksp.jsr269.KotlinInterop.memoize;

import java.util.function.Supplier;
import javax.lang.model.element.Element;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.type.TypeVariable;
import javax.lang.model.type.TypeVisitor;

/**
 * A type variable of a generic method, seen as a member of a parameterized type. javac substitutes the type
 * arguments in its bound: in {@code CrudRepository<Book, Isbn>}, the {@code S} of {@code <S extends T> S insert(S)}
 * extends {@code Book}, and Hibernate Processor implements the method for {@code Book}. The bound is computed on
 * first use, because it may refer to the variable itself, as in {@code <S extends Comparable<S>>}.
 */
final class KspSubstitutedTypeVariable extends AbstractKspType implements TypeVariable {

    private final TypeVariable original;
    private final Supplier<TypeMirror> upperBound;

    KspSubstitutedTypeVariable(TypeVariable original, Supplier<TypeMirror> upperBound) {
        this.original = original;
        this.upperBound = memoize(upperBound);
    }

    @Override
    public Element asElement() {
        return original.asElement();
    }

    @Override
    public TypeMirror getUpperBound() {
        return upperBound.get();
    }

    @Override
    public TypeMirror getLowerBound() {
        return original.getLowerBound();
    }

    @Override
    public TypeKind getKind() {
        return TypeKind.TYPEVAR;
    }

    @Override
    public <R, P> R accept(TypeVisitor<R, P> visitor, P parameter) {
        return visitor.visitTypeVariable(this, parameter);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof KspSubstitutedTypeVariable otherVariable
                && asElement().equals(otherVariable.asElement())
                && getUpperBound()
                        .toString()
                        .equals(otherVariable.getUpperBound().toString());
    }

    @Override
    public int hashCode() {
        return asElement().hashCode();
    }

    @Override
    public String toString() {
        return original.toString();
    }
}
