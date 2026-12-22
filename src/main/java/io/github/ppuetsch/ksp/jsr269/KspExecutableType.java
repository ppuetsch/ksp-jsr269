package io.github.ppuetsch.ksp.jsr269;

import static java.util.stream.Collectors.joining;

import java.util.List;
import java.util.function.Supplier;
import javax.lang.model.type.ExecutableType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.type.TypeVariable;
import javax.lang.model.type.TypeVisitor;

final class KspExecutableType extends AbstractKspType implements ExecutableType {

    private final List<TypeVariable> typeVariables;
    private final TypeMirror returnType;
    private final List<TypeMirror> parameterTypes;
    private final Supplier<? extends List<? extends TypeMirror>> thrownTypes;

    KspExecutableType(
            List<? extends TypeVariable> typeVariables,
            TypeMirror returnType,
            List<? extends TypeMirror> parameterTypes,
            Supplier<? extends List<? extends TypeMirror>> thrownTypes) {
        this.typeVariables = List.copyOf(typeVariables);
        this.returnType = returnType;
        this.parameterTypes = List.copyOf(parameterTypes);
        this.thrownTypes = thrownTypes;
    }

    @Override
    public List<? extends TypeVariable> getTypeVariables() {
        return typeVariables;
    }

    @Override
    public TypeMirror getReturnType() {
        return returnType;
    }

    @Override
    public List<? extends TypeMirror> getParameterTypes() {
        return parameterTypes;
    }

    @Override
    public TypeMirror getReceiverType() {
        return KspNoType.NONE;
    }

    @Override
    public List<? extends TypeMirror> getThrownTypes() {
        return thrownTypes.get();
    }

    @Override
    public TypeKind getKind() {
        return TypeKind.EXECUTABLE;
    }

    @Override
    public <R, P> R accept(TypeVisitor<R, P> visitor, P parameter) {
        return visitor.visitExecutable(this, parameter);
    }

    @Override
    public String toString() {
        return typeVariablePrefix(typeVariables)
                + parameterTypes.stream().map(TypeMirror::toString).collect(joining(",", "(", ")"))
                + returnType;
    }

    /** javac writes the type variables of a generic method first, as in {@code <R>map(R)}. */
    static String typeVariablePrefix(List<?> typeVariables) {
        return typeVariables.isEmpty()
                ? ""
                : typeVariables.stream().map(Object::toString).collect(joining(",", "<", ">"));
    }
}
