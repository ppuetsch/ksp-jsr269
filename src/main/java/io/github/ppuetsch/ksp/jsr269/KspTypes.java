package io.github.ppuetsch.ksp.jsr269;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.TypeParameterElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.ExecutableType;
import javax.lang.model.type.IntersectionType;
import javax.lang.model.type.NoType;
import javax.lang.model.type.NullType;
import javax.lang.model.type.PrimitiveType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.type.TypeVariable;
import javax.lang.model.type.WildcardType;
import javax.lang.model.util.Types;
import org.jspecify.annotations.Nullable;

/**
 * Type relations, implemented on the Java view of the types, following the JLS
 * closely enough for what annotation processors commonly ask.
 */
final class KspTypes implements Types {

    private static final String JAVA_LANG_OBJECT = "java.lang.Object";
    private static final Set<String> ARRAY_SUPERTYPES =
            Set.of(JAVA_LANG_OBJECT, "java.lang.Cloneable", "java.io.Serializable");
    private static final List<TypeKind> NUMERIC_WIDENING_ORDER =
            List.of(TypeKind.BYTE, TypeKind.SHORT, TypeKind.INT, TypeKind.LONG, TypeKind.FLOAT, TypeKind.DOUBLE);

    private final KspModel model;

    KspTypes(KspModel model) {
        this.model = model;
    }

    @Override
    public @Nullable Element asElement(TypeMirror type) {
        if (type instanceof DeclaredType declared) {
            return declared.asElement();
        } else if (type instanceof TypeVariable variable) {
            return variable.asElement();
        }
        return null;
    }

    @Override
    public boolean isSameType(TypeMirror first, TypeMirror second) {
        if (first.getKind() == TypeKind.WILDCARD || second.getKind() == TypeKind.WILDCARD) {
            return false;
        }
        return first.getKind() == second.getKind() && hasSameStructure(first, second);
    }

    /** Names are not enough: the {@code T} of one method is not the {@code T} of another. */
    private boolean hasSameStructure(TypeMirror first, TypeMirror second) {
        if (first instanceof TypeVariable variable && second instanceof TypeVariable otherVariable) {
            return variable.asElement().equals(otherVariable.asElement());
        }
        if (first instanceof ArrayType array && second instanceof ArrayType otherArray) {
            return isSameType(array.getComponentType(), otherArray.getComponentType());
        }
        if (first instanceof DeclaredType declared && second instanceof DeclaredType otherDeclared) {
            return sameElement(declared.asElement(), otherDeclared.asElement())
                    && areSameArguments(declared.getTypeArguments(), otherDeclared.getTypeArguments());
        }
        return first.toString().equals(second.toString());
    }

    private boolean areSameArguments(List<? extends TypeMirror> first, List<? extends TypeMirror> second) {
        if (first.size() != second.size()) {
            return false;
        }
        for (int index = 0; index < first.size(); index++) {
            if (!isSameArgument(first.get(index), second.get(index))) {
                return false;
            }
        }
        return true;
    }

    /** Unlike a wildcard on its own, one as type argument is the same as another with the same bounds. */
    private boolean isSameArgument(TypeMirror first, TypeMirror second) {
        if (first instanceof WildcardType wildcard && second instanceof WildcardType otherWildcard) {
            return isSameBound(wildcard.getExtendsBound(), otherWildcard.getExtendsBound())
                    && isSameBound(wildcard.getSuperBound(), otherWildcard.getSuperBound());
        }
        return isSameType(first, second);
    }

    private boolean isSameBound(@Nullable TypeMirror first, @Nullable TypeMirror second) {
        if (first == null || second == null) {
            return first == null && second == null;
        }
        return isSameArgument(first, second);
    }

    @Override
    public boolean isSubtype(TypeMirror subtype, TypeMirror supertype) {
        if (isSameType(subtype, supertype)) {
            return true;
        }
        if (subtype.getKind().isPrimitive() || supertype.getKind().isPrimitive()) {
            return subtype.getKind().isPrimitive()
                    && supertype.getKind().isPrimitive()
                    && isPrimitiveWidening(subtype.getKind(), supertype.getKind());
        }
        if (subtype instanceof NullType) {
            return isReference(supertype);
        }
        if (subtype instanceof TypeVariable variable) {
            return isSubtype(variable.getUpperBound(), supertype);
        }
        if (subtype instanceof IntersectionType intersection) {
            return intersection.getBounds().stream().anyMatch(bound -> isSubtype(bound, supertype));
        }
        if (supertype instanceof IntersectionType intersection) {
            return intersection.getBounds().stream().allMatch(bound -> isSubtype(subtype, bound));
        }
        if (supertype instanceof TypeVariable) {
            return false;
        }
        if (subtype instanceof ArrayType array) {
            return isArraySubtype(array, supertype);
        }
        if (subtype instanceof DeclaredType declared && supertype instanceof DeclaredType target) {
            return isDeclaredSubtype(declared, target);
        }
        return false;
    }

    private static boolean isReference(TypeMirror type) {
        return type.getKind() == TypeKind.DECLARED
                || type.getKind() == TypeKind.ARRAY
                || type.getKind() == TypeKind.TYPEVAR
                || type.getKind() == TypeKind.INTERSECTION;
    }

    private static boolean isPrimitiveWidening(TypeKind from, TypeKind to) {
        if (from == to) {
            return true;
        }
        if (from == TypeKind.CHAR) {
            return NUMERIC_WIDENING_ORDER.indexOf(to) >= NUMERIC_WIDENING_ORDER.indexOf(TypeKind.INT);
        }
        final int fromRank = NUMERIC_WIDENING_ORDER.indexOf(from);
        final int toRank = NUMERIC_WIDENING_ORDER.indexOf(to);
        return fromRank >= 0 && toRank >= 0 && fromRank < toRank;
    }

    private boolean isArraySubtype(ArrayType array, TypeMirror supertype) {
        if (supertype instanceof ArrayType targetArray) {
            final var component = array.getComponentType();
            final var targetComponent = targetArray.getComponentType();
            return component.getKind().isPrimitive()
                    ? component.getKind() == targetComponent.getKind()
                    : isSubtype(component, targetComponent);
        }
        return supertype instanceof DeclaredType declared && ARRAY_SUPERTYPES.contains(qualifiedNameOf(declared));
    }

    private boolean isDeclaredSubtype(DeclaredType subtype, DeclaredType supertype) {
        if (JAVA_LANG_OBJECT.equals(qualifiedNameOf(supertype))) {
            return true;
        }
        final var matchingSupertype = asSuper(subtype, (TypeElement) supertype.asElement());
        if (matchingSupertype == null) {
            return false;
        }
        final var targetArguments = supertype.getTypeArguments();
        final var actualArguments = matchingSupertype.getTypeArguments();
        if (targetArguments.isEmpty()) {
            return true;
        }
        if (targetArguments.size() != actualArguments.size()) {
            return false;
        }
        for (int index = 0; index < targetArguments.size(); index++) {
            if (!contains(targetArguments.get(index), actualArguments.get(index))) {
                return false;
            }
        }
        return true;
    }

    /**
     * The parameterization of {@code target} that {@code type} inherits, with the type
     * arguments of {@code type} substituted along the way.
     */
    @Nullable DeclaredType asSuper(DeclaredType type, TypeElement target) {
        if (sameElement(type.asElement(), target)) {
            return type;
        }
        for (var direct : directSupertypes(type)) {
            if (direct instanceof DeclaredType declaredSupertype) {
                final var found = asSuper(declaredSupertype, target);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static boolean sameElement(Element first, Element second) {
        return first.equals(second) || first.toString().equals(second.toString());
    }

    @Override
    public boolean isAssignable(TypeMirror type, TypeMirror target) {
        if (isSubtype(type, target)) {
            return true;
        }
        if (type instanceof PrimitiveType primitive && !target.getKind().isPrimitive()) {
            final var box = model.boxedTypeElement(primitive.getKind());
            return box != null && isSubtype(box.asType(), target);
        }
        if (target instanceof PrimitiveType targetPrimitive && type instanceof DeclaredType declared) {
            final var unboxed = model.unboxedKind(qualifiedNameOf(declared));
            return unboxed != null && isPrimitiveWidening(unboxed, targetPrimitive.getKind());
        }
        return isUncheckedConversion(type, target);
    }

    /**
     * A raw type may be assigned to any parameterization of a supertype, with an unchecked warning; a
     * parameterized type may not be assigned to another parameterization: {@code List<Order>} is no
     * {@code List<OrderDto>}.
     */
    private boolean isUncheckedConversion(TypeMirror type, TypeMirror target) {
        return type instanceof DeclaredType declared
                && isRaw(declared)
                && isReference(target)
                && isSubtype(type, erasure(target));
    }

    private static boolean isRaw(DeclaredType type) {
        final boolean isGeneric =
                !((TypeElement) type.asElement()).getTypeParameters().isEmpty();
        return isGeneric && type.getTypeArguments().isEmpty();
    }

    @Override
    public boolean contains(TypeMirror container, TypeMirror contained) {
        if (container instanceof WildcardType wildcard) {
            final var extendsBound = wildcard.getExtendsBound();
            final var superBound = wildcard.getSuperBound();
            final var containedUpper = contained instanceof WildcardType containedWildcard
                    ? containedWildcard.getExtendsBound() == null
                            ? model.objectType()
                            : containedWildcard.getExtendsBound()
                    : contained;
            if (extendsBound != null) {
                return isSubtype(containedUpper, extendsBound);
            }
            if (superBound != null) {
                final var containedLower = contained instanceof WildcardType containedWildcard
                        ? containedWildcard.getSuperBound()
                        : contained;
                return containedLower != null && isSubtype(superBound, containedLower);
            }
            return true;
        }
        return isSameType(container, contained);
    }

    @Override
    public boolean isSubsignature(ExecutableType first, ExecutableType second) {
        final var firstParameters = first.getParameterTypes();
        final var secondParameters = second.getParameterTypes();
        if (firstParameters.size() != secondParameters.size()) {
            return false;
        }
        for (int index = 0; index < firstParameters.size(); index++) {
            if (!isSameType(erasure(firstParameters.get(index)), erasure(secondParameters.get(index)))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public List<? extends TypeMirror> directSupertypes(TypeMirror type) {
        if (type instanceof TypeVariable variable) {
            return boundsOf(variable.getUpperBound());
        }
        if (type instanceof IntersectionType intersection) {
            return intersection.getBounds();
        }
        if (!(type instanceof DeclaredType declared) || !(declared.asElement() instanceof TypeElement element)) {
            return List.of();
        }
        final var substitution = substitutionFor(declared);
        final var supertypes = new ArrayList<TypeMirror>();
        if (element.getSuperclass().getKind() == TypeKind.DECLARED) {
            supertypes.add(substitute(element.getSuperclass(), substitution));
        } else if (element.getKind().isInterface()) {
            supertypes.add(model.objectType());
        }
        for (var anInterface : element.getInterfaces()) {
            supertypes.add(substitute(anInterface, substitution));
        }
        return isRaw(declared) ? supertypes.stream().map(this::erasure).toList() : List.copyOf(supertypes);
    }

    private static List<? extends TypeMirror> boundsOf(TypeMirror upperBound) {
        return upperBound instanceof IntersectionType intersection ? intersection.getBounds() : List.of(upperBound);
    }

    private Map<TypeParameterElement, TypeMirror> substitutionFor(DeclaredType type) {
        final var element = (TypeElement) type.asElement();
        final var parameters = element.getTypeParameters();
        final var arguments = type.getTypeArguments();
        final var substitution = new HashMap<TypeParameterElement, TypeMirror>();
        if (arguments.size() == parameters.size()) {
            for (int index = 0; index < parameters.size(); index++) {
                substitution.put(parameters.get(index), arguments.get(index));
            }
        } else {
            for (var parameter : parameters) {
                substitution.put(parameter, erasure(parameter.asType()));
            }
        }
        return substitution;
    }

    private TypeMirror substitute(TypeMirror type, Map<TypeParameterElement, TypeMirror> substitution) {
        if (substitution.isEmpty()) {
            return type;
        }
        if (type instanceof TypeVariable variable) {
            final var replacement = substitution.get((TypeParameterElement) variable.asElement());
            return replacement == null ? type : replacement;
        }
        if (type instanceof KspErrorType) {
            return type;
        }
        if (type instanceof DeclaredType declared) {
            final var arguments = declared.getTypeArguments().stream()
                    .map(argument -> substitute(argument, substitution))
                    .toList();
            return model.declaredType((TypeElement) declared.asElement(), arguments);
        }
        if (type instanceof ArrayType array) {
            return new KspArrayType(substitute(array.getComponentType(), substitution));
        }
        if (type instanceof WildcardType wildcard) {
            return new KspWildcardType(
                    wildcard.getExtendsBound() == null
                            ? null
                            : withoutNestedWildcard(substitute(wildcard.getExtendsBound(), substitution)),
                    wildcard.getSuperBound() == null ? null : substitute(wildcard.getSuperBound(), substitution));
        }
        if (type instanceof IntersectionType intersection) {
            return new KspIntersectionType(intersection.getBounds().stream()
                    .map(bound -> substitute(bound, substitution))
                    .toList());
        }
        if (type instanceof ExecutableType executable) {
            return substituteExecutable(executable, substitution);
        }
        return type;
    }

    /** {@code ? extends T} seen in {@code Repository<? extends Book>} is {@code ? extends Book}. */
    private TypeMirror withoutNestedWildcard(TypeMirror substitutedBound) {
        if (!(substitutedBound instanceof WildcardType nested) || nested.getSuperBound() != null) {
            return substitutedBound;
        }
        return nested.getExtendsBound() == null ? model.objectType() : nested.getExtendsBound();
    }

    /**
     * The method's own type variables get the substituted bounds, and its signature refers to them, as in javac.
     */
    private ExecutableType substituteExecutable(
            ExecutableType executable, Map<TypeParameterElement, TypeMirror> substitution) {
        final var withOwnVariables = new HashMap<>(substitution);
        final var ownVariables = new ArrayList<TypeVariable>();
        for (var variable : executable.getTypeVariables()) {
            final var substituted = new KspSubstitutedTypeVariable(
                    variable, () -> substitute(variable.getUpperBound(), withOwnVariables));
            withOwnVariables.put((TypeParameterElement) variable.asElement(), substituted);
            ownVariables.add(substituted);
        }
        return new KspExecutableType(
                ownVariables,
                substitute(executable.getReturnType(), withOwnVariables),
                executable.getParameterTypes().stream()
                        .map(parameter -> substitute(parameter, withOwnVariables))
                        .toList(),
                () -> executable.getThrownTypes().stream()
                        .map(thrown -> substitute(thrown, withOwnVariables))
                        .toList());
    }

    @Override
    public TypeMirror erasure(TypeMirror type) {
        if (type instanceof KspErrorType) {
            return type;
        }
        if (type instanceof DeclaredType declared) {
            return declared.getTypeArguments().isEmpty()
                    ? declared
                    : model.declaredType((TypeElement) declared.asElement(), List.of());
        }
        if (type instanceof TypeVariable variable) {
            return erasure(variable.getUpperBound());
        }
        if (type instanceof ArrayType array) {
            return new KspArrayType(erasure(array.getComponentType()));
        }
        if (type instanceof WildcardType wildcard) {
            return wildcard.getExtendsBound() == null ? model.objectType() : erasure(wildcard.getExtendsBound());
        }
        if (type instanceof IntersectionType intersection) {
            return erasure(intersection.getBounds().get(0));
        }
        if (type instanceof ExecutableType executable) {
            return erasedExecutable(executable);
        }
        return type;
    }

    private ExecutableType erasedExecutable(ExecutableType executable) {
        return new KspExecutableType(
                List.of(),
                erasure(executable.getReturnType()),
                executable.getParameterTypes().stream().map(this::erasure).toList(),
                () -> executable.getThrownTypes().stream().map(this::erasure).toList());
    }

    @Override
    public TypeElement boxedClass(PrimitiveType primitive) {
        final var box = model.boxedTypeElement(primitive.getKind());
        if (box == null) {
            throw new IllegalArgumentException("Cannot box " + primitive);
        }
        return box;
    }

    @Override
    public PrimitiveType unboxedType(TypeMirror type) {
        final var unboxed = type instanceof DeclaredType declared ? model.unboxedKind(qualifiedNameOf(declared)) : null;
        if (unboxed == null) {
            throw new IllegalArgumentException("Not an unboxable type: " + type);
        }
        return KspPrimitiveType.of(unboxed);
    }

    @Override
    public TypeMirror capture(TypeMirror type) {
        return type;
    }

    @Override
    public PrimitiveType getPrimitiveType(TypeKind kind) {
        return KspPrimitiveType.of(kind);
    }

    @Override
    public NullType getNullType() {
        return KspNullType.INSTANCE;
    }

    @Override
    public NoType getNoType(TypeKind kind) {
        return KspNoType.of(kind);
    }

    @Override
    public ArrayType getArrayType(TypeMirror componentType) {
        return new KspArrayType(componentType);
    }

    @Override
    public WildcardType getWildcardType(TypeMirror extendsBound, TypeMirror superBound) {
        return new KspWildcardType(extendsBound, superBound);
    }

    @Override
    public DeclaredType getDeclaredType(TypeElement element, TypeMirror... typeArguments) {
        return model.declaredType(element, List.of(typeArguments));
    }

    @Override
    public DeclaredType getDeclaredType(DeclaredType containing, TypeElement element, TypeMirror... typeArguments) {
        return getDeclaredType(element, typeArguments);
    }

    @Override
    public TypeMirror asMemberOf(DeclaredType containing, Element element) {
        final var owner =
                element instanceof ExecutableElement || element.getKind().isField()
                        ? element.getEnclosingElement()
                        : null;
        if (!(owner instanceof TypeElement ownerType)) {
            return element.asType();
        }
        final var ownerParameterization = asSuper(containing, ownerType);
        if (ownerParameterization == null) {
            return element.asType();
        }
        final boolean isInstanceMember = !element.getModifiers().contains(Modifier.STATIC);
        return isRaw(ownerParameterization) && isInstanceMember
                ? erasure(element.asType())
                : substitute(element.asType(), substitutionFor(ownerParameterization));
    }

    private static String qualifiedNameOf(DeclaredType type) {
        return ((TypeElement) type.asElement()).getQualifiedName().toString();
    }
}
