package io.github.ppuetsch.ksp.jsr269;

import com.google.devtools.ksp.symbol.KSDeclaration;
import com.google.devtools.ksp.symbol.KSPropertyAccessor;
import java.io.Writer;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.ModuleElement;
import javax.lang.model.element.Name;
import javax.lang.model.element.PackageElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.ExecutableType;
import javax.lang.model.type.PrimitiveType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Elements;
import org.jspecify.annotations.Nullable;

final class KspElements implements Elements {

    private static final Set<ElementKind> NOT_INHERITED =
            EnumSet.of(ElementKind.CONSTRUCTOR, ElementKind.STATIC_INIT, ElementKind.INSTANCE_INIT);
    private static final List<String> DEPRECATED = List.of("java.lang.Deprecated", "kotlin.Deprecated");

    private final KspModel model;
    private final KspTypes types;
    private boolean roundsFinished;

    KspElements(KspModel model, KspTypes types) {
        this.model = model;
        this.types = types;
    }

    /**
     * After the last round, KSP no longer resolves symbols, but the processor still looks up
     * the classes it has seen while writing its index.
     */
    void roundsFinished() {
        roundsFinished = true;
    }

    @Override
    public @Nullable ModuleElement getModuleElement(CharSequence name) {
        return name.length() == 0 && !roundsFinished ? new KspModuleElement(model) : null;
    }

    @Override
    public Set<? extends ModuleElement> getAllModuleElements() {
        return roundsFinished ? Set.of() : Set.of(new KspModuleElement(model));
    }

    @Override
    public @Nullable ModuleElement getModuleOf(Element element) {
        return roundsFinished ? null : new KspModuleElement(model);
    }

    /**
     * javac knows the unnamed package even when no type is in it; other packages exist only with a declaration.
     */
    @Override
    public @Nullable PackageElement getPackageElement(CharSequence name) {
        if (roundsFinished) {
            return null;
        }
        final var qualifiedName = name.toString();
        return qualifiedName.isEmpty()
                ? model.packageElement(qualifiedName)
                : model.packageElementIfExists(qualifiedName);
    }

    @Override
    public @Nullable TypeElement getTypeElement(CharSequence name) {
        final var qualifiedName = name.toString();
        return roundsFinished ? model.cachedTypeElement(qualifiedName) : model.typeElement(qualifiedName);
    }

    /**
     * All sources and libraries form the one module KSP compiles, so every type is visible in it. The
     * inherited default answers {@code null}; MapStruct, for example, looks up types through the module of
     * the mapper.
     */
    @Override
    public @Nullable TypeElement getTypeElement(ModuleElement module, CharSequence name) {
        return getTypeElement(name);
    }

    @Override
    public @Nullable PackageElement getPackageElement(ModuleElement module, CharSequence name) {
        return getPackageElement(name);
    }

    @Override
    public Map<? extends ExecutableElement, ? extends AnnotationValue> getElementValuesWithDefaults(
            AnnotationMirror annotation) {
        return annotation instanceof KspAnnotationMirror mirror
                ? mirror.getElementValuesWithDefaults()
                : annotation.getElementValues();
    }

    @Override
    public @Nullable String getDocComment(Element element) {
        final var node = element instanceof AbstractKspElement kspElement ? kspElement.node() : null;
        if (node instanceof KSPropertyAccessor accessor) {
            return accessor.getReceiver().getDocString();
        }
        return node instanceof KSDeclaration declaration ? declaration.getDocString() : null;
    }

    @Override
    public boolean isDeprecated(Element element) {
        return element.getAnnotationMirrors().stream()
                .anyMatch(annotation ->
                        DEPRECATED.contains(annotation.getAnnotationType().toString()));
    }

    @Override
    public Name getBinaryName(TypeElement type) {
        if (type.getEnclosingElement() instanceof TypeElement enclosing) {
            return new KspName(getBinaryName(enclosing) + "$" + type.getSimpleName());
        }
        return type.getQualifiedName();
    }

    @Override
    public @Nullable PackageElement getPackageOf(Element element) {
        Element current = element;
        while (current != null && !(current instanceof PackageElement)) {
            current = current.getEnclosingElement();
        }
        return (PackageElement) current;
    }

    /**
     * The members javac reports: declared members plus those inherited from all supertypes, unless overridden or
     * hidden by a member already collected. An interface also has the public methods of {@code Object}.
     */
    @Override
    public List<? extends Element> getAllMembers(TypeElement type) {
        final var members = new ArrayList<Element>(type.getEnclosedElements());
        for (var supertype : allSupertypeElements(type)) {
            for (var member : supertype.getEnclosedElements()) {
                if (isInheritedBy(type, member) && !isOverriddenOrHidden(member, members, type)) {
                    members.add(member);
                }
            }
        }
        return members;
    }

    private boolean isInheritedBy(TypeElement type, Element member) {
        if (NOT_INHERITED.contains(member.getKind()) || isStaticInterfaceMethod(member)) {
            return false;
        }
        final var modifiers = member.getModifiers();
        if (modifiers.contains(Modifier.PUBLIC)) {
            return true;
        }
        if (modifiers.contains(Modifier.PROTECTED)) {
            return !type.getKind().isInterface();
        }
        return !modifiers.contains(Modifier.PRIVATE) && Objects.equals(getPackageOf(member), getPackageOf(type));
    }

    private static boolean isStaticInterfaceMethod(Element member) {
        return member.getKind() == ElementKind.METHOD
                && member.getModifiers().contains(Modifier.STATIC)
                && member.getEnclosingElement() instanceof TypeElement declaringType
                && declaringType.getKind().isInterface();
    }

    private boolean isOverriddenOrHidden(Element member, List<Element> collected, TypeElement type) {
        for (var present : collected) {
            if (present.getKind() == member.getKind()
                    && present.getSimpleName().contentEquals(member.getSimpleName())) {
                final boolean isMethod = member instanceof ExecutableElement;
                if (!isMethod || hasSameParameters((ExecutableElement) present, (ExecutableElement) member, type)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Compares the parameters as members of {@code type}: in a {@code Repository<Long>}, {@code save(Long)}
     * overrides {@code save(T)}, but {@code save(String)} does not.
     */
    private boolean hasSameParameters(ExecutableElement overrider, ExecutableElement overridden, TypeElement type) {
        final var overriderTypes = parameterTypesIn(type, overrider);
        final var overriddenTypes = parameterTypesIn(type, overridden);
        if (overriderTypes.size() != overriddenTypes.size()) {
            return false;
        }
        for (int index = 0; index < overriderTypes.size(); index++) {
            final boolean isGenericParameter =
                    overridden.getParameters().get(index).asType().getKind() == TypeKind.TYPEVAR;
            final var overriderType = types.erasure(overriderTypes.get(index));
            final var comparableType = isGenericParameter ? boxed(overriderType) : overriderType;
            if (!types.isSameType(comparableType, types.erasure(overriddenTypes.get(index)))) {
                return false;
            }
        }
        return true;
    }

    private List<? extends TypeMirror> parameterTypesIn(TypeElement type, ExecutableElement method) {
        return ((ExecutableType) types.asMemberOf((DeclaredType) type.asType(), method)).getParameterTypes();
    }

    /** Kotlin overrides {@code save(T)} of a {@code Repository<Long>} with {@code save(long)} and adds a bridge. */
    private TypeMirror boxed(TypeMirror type) {
        return type instanceof PrimitiveType primitive
                ? types.boxedClass(primitive).asType()
                : type;
    }

    private List<TypeElement> allSupertypeElements(TypeElement type) {
        final var supertypes = new ArrayList<TypeElement>();
        collectSupertypeElements(type, supertypes);
        if (type.getKind().isInterface() && model.objectType().asElement() instanceof TypeElement object) {
            supertypes.add(object);
        }
        return supertypes;
    }

    private void collectSupertypeElements(TypeElement type, List<TypeElement> supertypes) {
        final var direct = new ArrayList<TypeMirror>();
        direct.add(type.getSuperclass());
        direct.addAll(type.getInterfaces());
        for (var supertype : direct) {
            if (supertype instanceof DeclaredType declared
                    && declared.asElement() instanceof TypeElement element
                    && !supertypes.contains(element)) {
                supertypes.add(element);
                collectSupertypeElements(element, supertypes);
            }
        }
    }

    @Override
    public List<? extends AnnotationMirror> getAllAnnotationMirrors(Element element) {
        return InheritedAnnotations.presentOn(element);
    }

    /** Fields and types hide those of the same name in a supertype, static methods those with the same signature. */
    @Override
    public boolean hides(Element hider, Element hidden) {
        return !hider.equals(hidden)
                && hider.getKind() == hidden.getKind()
                && hider.getSimpleName().contentEquals(hidden.getSimpleName())
                && !hidden.getModifiers().contains(Modifier.PRIVATE)
                && isDeclaredInSubtype(hider, hidden)
                && (!(hider instanceof ExecutableElement method) || isHidingMethod(method, (ExecutableElement) hidden));
    }

    private boolean isDeclaredInSubtype(Element hider, Element hidden) {
        return hider.getEnclosingElement() instanceof TypeElement hiderType
                && hidden.getEnclosingElement() instanceof TypeElement hiddenType
                && !hiderType.equals(hiddenType)
                && types.isSubtype(types.erasure(hiderType.asType()), types.erasure(hiddenType.asType()));
    }

    private boolean isHidingMethod(ExecutableElement hider, ExecutableElement hidden) {
        return hider.getKind() == ElementKind.METHOD
                && hider.getModifiers().contains(Modifier.STATIC)
                && types.isSubsignature((ExecutableType) hider.asType(), (ExecutableType) hidden.asType());
    }

    @Override
    public boolean overrides(ExecutableElement overrider, ExecutableElement overridden, TypeElement type) {
        final Element declaringType = overridden.getEnclosingElement();
        return declaringType != null
                && overridden.getKind() == ElementKind.METHOD
                && !overrider.equals(overridden)
                && overrider.getSimpleName().contentEquals(overridden.getSimpleName())
                && !overridden.getModifiers().contains(Modifier.PRIVATE)
                && !overridden.getModifiers().contains(Modifier.STATIC)
                && types.isSubtype(types.erasure(type.asType()), types.erasure(declaringType.asType()))
                && hasSameParameters(overrider, overridden, type);
    }

    @Override
    public String getConstantExpression(Object value) {
        return JavaLiterals.literal(value);
    }

    @Override
    public void printElements(Writer writer, Element... elements) {}

    @Override
    public Name getName(CharSequence name) {
        return new KspName(name.toString());
    }

    /**
     * Like {@code javac}: an interface with exactly one abstract method, not counting the public methods
     * of {@code Object}; a Kotlin {@code fun interface} is one by declaration.
     */
    @Override
    public boolean isFunctionalInterface(TypeElement type) {
        if (type.getKind() != ElementKind.INTERFACE) {
            return false;
        }
        final long abstractMethods = getAllMembers(type).stream()
                .filter(member -> member.getKind() == ElementKind.METHOD)
                .filter(member -> member.getModifiers().contains(Modifier.ABSTRACT))
                .filter(member -> !isPublicObjectMethod((ExecutableElement) member))
                .count();
        return abstractMethods == 1;
    }

    private static boolean isPublicObjectMethod(ExecutableElement method) {
        final var name = method.getSimpleName().toString();
        final int parameterCount = method.getParameters().size();
        final boolean isEquals = name.equals("equals") && parameterCount == 1;
        final boolean isHashCodeOrToString =
                (name.equals("hashCode") || name.equals("toString")) && parameterCount == 0;
        return isEquals || isHashCodeOrToString;
    }
}
