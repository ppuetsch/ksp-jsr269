package io.github.ppuetsch.ksp.jsr269;

import java.util.List;
import javax.lang.model.type.ErrorType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeVisitor;

/**
 * A type KSP could not resolve, typically one that another processor has yet to generate.
 * Processors typically react to it by deferring the element to a later round.
 */
final class KspErrorType extends KspDeclaredType implements ErrorType {

    KspErrorType(String name) {
        super(new UnresolvedTypeElement(name), List.of());
    }

    @Override
    public TypeKind getKind() {
        return TypeKind.ERROR;
    }

    @Override
    public <R, P> R accept(TypeVisitor<R, P> visitor, P parameter) {
        return visitor.visitError(this, parameter);
    }
}
