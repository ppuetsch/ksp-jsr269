package io.github.ppuetsch.ksp.jsr269;

import com.google.devtools.ksp.symbol.ClassKind;
import com.google.devtools.ksp.symbol.KSClassDeclaration;
import com.google.devtools.ksp.symbol.KSDeclaration;
import com.google.devtools.ksp.symbol.KSFunctionDeclaration;
import com.google.devtools.ksp.symbol.KSPropertyAccessor;
import com.google.devtools.ksp.symbol.KSPropertyDeclaration;
import com.google.devtools.ksp.symbol.KSPropertySetter;
import java.util.EnumSet;
import java.util.Set;
import javax.lang.model.element.Modifier;
import org.jspecify.annotations.Nullable;

/**
 * The modifiers the members of a class have in the class file, which differ from those of the Kotlin declaration: a
 * property's belong to its accessors, its field has its own, and {@code @JvmStatic} or {@code allopen} change them.
 */
final class MemberModifiers {

    private static final String JVM_TRANSIENT = "kotlin.jvm.Transient";
    private static final String JVM_VOLATILE = "kotlin.jvm.Volatile";
    private static final String JVM_STATIC = "kotlin.jvm.JvmStatic";
    private static final Set<Modifier> FIELD_ONLY_MODIFIERS = EnumSet.of(Modifier.VOLATILE, Modifier.TRANSIENT);

    private final KspModel model;
    private final KspTypeElement owner;
    private final KSClassDeclaration declaration;
    private final CompanionPart part;

    /**
     * @param declaration the class that declares the members in Kotlin, which for a companion object's static
     *     members is not that of the owner
     */
    MemberModifiers(KspModel model, KspTypeElement owner, KSClassDeclaration declaration, CompanionPart part) {
        this.model = model;
        this.owner = owner;
        this.declaration = declaration;
        this.part = part;
    }

    private boolean isObject() {
        return declaration.getClassKind() == ClassKind.OBJECT;
    }

    private boolean isKotlinInterface() {
        return declaration.getClassKind() == ClassKind.INTERFACE;
    }

    /**
     * Modifiers of a Kotlin member, taking into account that the {@code allopen} compiler
     * plugin makes members open unless they are declared final explicitly.
     */
    private Set<Modifier> memberModifiers(KSDeclaration member) {
        return withAllOpen(member, model.javaModifiers(member));
    }

    private Set<Modifier> withAllOpen(KSDeclaration member, Set<Modifier> modifiers) {
        final boolean explicitlyFinal = member.getModifiers().contains(com.google.devtools.ksp.symbol.Modifier.FINAL);
        if (model.isOpenedByCompilerPlugin(declaration) && !explicitlyFinal && !modifiers.contains(Modifier.PRIVATE)) {
            modifiers.remove(Modifier.FINAL);
        }
        return modifiers;
    }

    /**
     * KSP gives a property the modifiers of its field as well, but no method is volatile or transient;
     * and for a volatile field, which cannot be final, it leaves out the final of the accessors.
     */
    Set<Modifier> ofAccessors(KSPropertyDeclaration property) {
        final var modifiers = model.javaModifiers(property);
        final boolean finalLeftOutForVolatileField = modifiers.contains(Modifier.VOLATILE) && !isOverridable(property);
        modifiers.removeAll(FIELD_ONLY_MODIFIERS);
        if (finalLeftOutForVolatileField) {
            modifiers.add(Modifier.FINAL);
        }
        return withAllOpen(property, modifiers);
    }

    private boolean isOverridable(KSPropertyDeclaration property) {
        final var kotlinModifiers = property.getModifiers();
        final boolean overridesWithoutFinal = kotlinModifiers.contains(com.google.devtools.ksp.symbol.Modifier.OVERRIDE)
                && !kotlinModifiers.contains(com.google.devtools.ksp.symbol.Modifier.FINAL);
        return isKotlinInterface()
                || kotlinModifiers.contains(com.google.devtools.ksp.symbol.Modifier.OPEN)
                || kotlinModifiers.contains(com.google.devtools.ksp.symbol.Modifier.ABSTRACT)
                || overridesWithoutFinal;
    }

    Set<Modifier> ofField(KSPropertyDeclaration property, Set<Modifier> accessorModifiers, boolean exposesField) {
        final var modifiers = EnumSet.noneOf(Modifier.class);
        if (property.getModifiers().contains(com.google.devtools.ksp.symbol.Modifier.LATEINIT)) {
            modifiers.addAll(visibilityOf(setterModifiers(property.getSetter(), accessorModifiers)));
        } else if (exposesField) {
            modifiers.addAll(visibilityOf(accessorModifiers));
        } else {
            modifiers.add(Modifier.PRIVATE);
        }
        if (!property.isMutable()) {
            modifiers.add(Modifier.FINAL);
        }
        if (isObject() || accessorModifiers.contains(Modifier.STATIC)) {
            modifiers.add(Modifier.STATIC);
        }
        if (model.hasFieldAnnotation(property, JVM_TRANSIENT)) {
            modifiers.add(Modifier.TRANSIENT);
        }
        if (model.hasFieldAnnotation(property, JVM_VOLATILE)) {
            modifiers.add(Modifier.VOLATILE);
        }
        return modifiers;
    }

    private static Set<Modifier> visibilityOf(Set<Modifier> modifiers) {
        final var visibility = EnumSet.copyOf(KspModel.VISIBILITIES);
        visibility.retainAll(modifiers);
        return visibility;
    }

    /** A setter may be less visible than its property; the field of a {@code lateinit} property follows the setter. */
    private static Set<Modifier> setterModifiers(@Nullable KSPropertySetter setter, Set<Modifier> accessorModifiers) {
        final var modifiers = EnumSet.noneOf(Modifier.class);
        modifiers.addAll(accessorModifiers);
        final var ownVisibility = setter == null ? null : restrictedVisibility(setter);
        if (ownVisibility != null) {
            modifiers.removeAll(KspModel.VISIBILITIES);
            modifiers.add(ownVisibility);
        }
        return modifiers;
    }

    private static @Nullable Modifier restrictedVisibility(KSPropertySetter setter) {
        if (setter.getModifiers().contains(com.google.devtools.ksp.symbol.Modifier.PRIVATE)) {
            return Modifier.PRIVATE;
        }
        return setter.getModifiers().contains(com.google.devtools.ksp.symbol.Modifier.PROTECTED)
                ? Modifier.PROTECTED
                : null;
    }

    /**
     * {@code @JvmStatic} makes a method of an object static; for a companion object, the method of the companion's
     * class stays an instance method and the class around it gets a static one.
     */
    private Set<Modifier> withStaticOfObject(Set<Modifier> modifiers, boolean jvmStatic) {
        if (!isObject()) {
            return modifiers;
        }
        final var adjusted = EnumSet.noneOf(Modifier.class);
        adjusted.addAll(modifiers);
        adjusted.remove(Modifier.STATIC);
        if (jvmStatic && part != CompanionPart.COMPANION_CLASS) {
            adjusted.add(Modifier.STATIC);
        }
        if (owner.getKind().isInterface()) {
            adjusted.remove(Modifier.FINAL);
        }
        return adjusted;
    }

    boolean isJvmStatic(KSFunctionDeclaration function) {
        return model.hasAnnotation(function, JVM_STATIC);
    }

    boolean isJvmStatic(KSPropertyDeclaration property, KSPropertyAccessor accessor) {
        return model.hasAnnotation(property, JVM_STATIC) || model.hasAnnotation(accessor, JVM_STATIC);
    }

    /** The accessor of an interface property is a default method if it has a body. */
    boolean isDefaultAccessor(Set<Modifier> modifiers) {
        return isKotlinInterface() && !modifiers.contains(Modifier.ABSTRACT);
    }

    Set<Modifier> ofGetter(Set<Modifier> accessorModifiers, boolean jvmStatic) {
        return ofAccessorMethod(accessorModifiers, jvmStatic);
    }

    Set<Modifier> ofSetter(KSPropertySetter setter, Set<Modifier> accessorModifiers, boolean jvmStatic) {
        return ofAccessorMethod(setterModifiers(setter, accessorModifiers), jvmStatic);
    }

    private Set<Modifier> ofAccessorMethod(Set<Modifier> accessorModifiers, boolean jvmStatic) {
        final var modifiers = EnumSet.copyOf(withStaticOfObject(accessorModifiers, jvmStatic));
        if (isDefaultAccessor(accessorModifiers)) {
            modifiers.add(Modifier.DEFAULT);
        }
        return modifiers;
    }

    /**
     * KSP marks a Kotlin constructor final, which a Java constructor cannot be: javac shows only its visibility. That
     * of an object is private, as only its class creates the instance, and so is that of a sealed class, whose
     * subclasses call a synthetic one.
     */
    Set<Modifier> ofExecutable(KSFunctionDeclaration function, boolean constructor) {
        if (KspModel.isDeclaredInJava(declaration)) {
            return constructor ? visibilityOf(model.javaModifiers(function)) : model.javaModifiers(function);
        }
        if (constructor) {
            final boolean onlyCalledByOwnClass = isObject() || KspModel.isSealedKotlinClass(declaration);
            return onlyCalledByOwnClass ? EnumSet.of(Modifier.PRIVATE) : visibilityOf(model.javaModifiers(function));
        }
        return withStaticOfObject(memberModifiers(function), isJvmStatic(function));
    }

    /**
     * KSP marks default methods of Java interfaces only when it reads them from source, not from a class file,
     * so for Java they are recognized like those of Kotlin interfaces: an instance method with a body. Hibernate
     * Processor, for one, refuses to implement a repository that inherits a method it takes for abstract.
     */
    boolean isDefaultMethod(KSFunctionDeclaration function, Set<Modifier> modifiers) {
        final boolean hasBody = !function.isAbstract() && !modifiers.contains(Modifier.STATIC);
        if (!KspModel.isDeclaredInJava(declaration)) {
            return hasBody && isKotlinInterface();
        }
        final boolean javaDefaultWithBody = hasBody
                && !modifiers.contains(Modifier.PRIVATE)
                && owner.getKind().isInterface();
        return modifiers.contains(Modifier.DEFAULT) || javaDefaultWithBody;
    }

    static Modifier ofCompanionField(KSClassDeclaration companion) {
        final var kotlinModifiers = companion.getModifiers();
        if (kotlinModifiers.contains(com.google.devtools.ksp.symbol.Modifier.PRIVATE)) {
            return Modifier.PRIVATE;
        }
        return kotlinModifiers.contains(com.google.devtools.ksp.symbol.Modifier.PROTECTED)
                ? Modifier.PROTECTED
                : Modifier.PUBLIC;
    }
}
