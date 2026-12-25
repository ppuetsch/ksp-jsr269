package io.github.ppuetsch.ksp.jsr269;

import static io.github.ppuetsch.ksp.jsr269.KotlinInterop.memoize;
import static io.github.ppuetsch.ksp.jsr269.KotlinInterop.toList;

import com.google.devtools.ksp.symbol.ClassKind;
import com.google.devtools.ksp.symbol.KSClassDeclaration;
import com.google.devtools.ksp.symbol.KSDeclaration;
import com.google.devtools.ksp.symbol.KSFunctionDeclaration;
import com.google.devtools.ksp.symbol.KSPropertyDeclaration;
import com.google.devtools.ksp.symbol.KSTypeParameter;
import com.google.devtools.ksp.symbol.KSValueParameter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.Modifier;
import javax.lang.model.type.TypeMirror;
import org.jspecify.annotations.Nullable;

/**
 * Lists the members of a class the way {@code javac} would see them in the class file,
 * which is also what {@code kapt} stubs show: a Kotlin property becomes a backing field
 * plus getter and setter, each carrying the annotations Kotlin assigns to that target.
 */
final class MemberCollector {

    private static final String JVM_FIELD = "kotlin.jvm.JvmField";
    private static final String CONSTRUCTOR_NAME = "<init>";
    private static final String OBJECT_INSTANCE_FIELD = "INSTANCE";

    private final KspModel model;
    private final KspTypeElement owner;
    private final KSClassDeclaration declaration;
    private final CompanionPart part;
    private final MemberModifiers memberModifiers;
    private final List<Element> members = new ArrayList<>();

    MemberCollector(KspModel model, KspTypeElement owner) {
        this(
                model,
                owner,
                owner.declaration(),
                owner.declaration().isCompanionObject() ? CompanionPart.COMPANION_CLASS : CompanionPart.WHOLE_CLASS);
    }

    private MemberCollector(KspModel model, KspTypeElement owner, KSClassDeclaration declaration, CompanionPart part) {
        this.model = model;
        this.owner = owner;
        this.declaration = declaration;
        this.part = part;
        this.memberModifiers = new MemberModifiers(model, owner, declaration, part);
    }

    List<Element> collect() {
        addDeclaredMembers();
        if (part == CompanionPart.WHOLE_CLASS && isObject()) {
            addObjectInstance();
        }
        if (!declaredInJava() && DefaultArgumentOverloads.hasImplicitConstructor(model, declaration)) {
            addImplicitConstructor(declaration.getPrimaryConstructor());
        }
        return List.copyOf(members);
    }

    private static List<Element> staticsOfCompanion(
            KspModel model, KspTypeElement outerClass, KSClassDeclaration companion) {
        final var collector = new MemberCollector(model, outerClass, companion, CompanionPart.STATICS_OF_COMPANION);
        collector.addDeclaredMembers();
        return collector.members;
    }

    private void addDeclaredMembers() {
        for (KSDeclaration member : toList(declaration.getDeclarations())) {
            if (member instanceof KSPropertyDeclaration property) {
                addProperty(property);
            } else if (member instanceof KSFunctionDeclaration function && !isAnnotationConstructor(function)) {
                addFunction(function);
            } else if (member instanceof KSClassDeclaration nested && part != CompanionPart.STATICS_OF_COMPANION) {
                addNestedClass(nested);
            }
        }
    }

    private boolean isObject() {
        return declaration.getClassKind() == ClassKind.OBJECT;
    }

    static boolean isConstructor(KSFunctionDeclaration function) {
        return CONSTRUCTOR_NAME.equals(function.getSimpleName().asString());
    }

    private boolean declaredInJava() {
        return KspModel.isDeclaredInJava(declaration);
    }

    private boolean isAnnotationType() {
        return declaration.getClassKind() == ClassKind.ANNOTATION_CLASS;
    }

    /** KSP gives a Kotlin annotation class the constructor of its declaration; the class file has none. */
    private boolean isAnnotationConstructor(KSFunctionDeclaration function) {
        return isAnnotationType() && isConstructor(function);
    }

    private void addProperty(KSPropertyDeclaration property) {
        if (property.getExtensionReceiver() != null) {
            return;
        }
        if (isAnnotationType()) {
            addAnnotationMember(property);
        } else if (declaredInJava()) {
            addJavaField(property);
        } else {
            addKotlinProperty(property);
        }
    }

    private void addAnnotationMember(KSPropertyDeclaration property) {
        members.add(new KspExecutableElement(
                model,
                owner,
                new KspExecutableElement.Spec(
                        ElementKind.METHOD,
                        annotationMemberName(property),
                        EnumSet.of(Modifier.PUBLIC, Modifier.ABSTRACT),
                        () -> model.javaType(property.getType().resolve(), model.jvmSignature(property), false),
                        List::of,
                        List.of(),
                        List::of,
                        false,
                        false,
                        property)));
    }

    /**
     * The name of the method Kotlin compiles the property to: its own name, unless {@code @get:JvmName} renames it, as
     * {@code kotlin.Metadata} does with all of its members.
     */
    private String annotationMemberName(KSPropertyDeclaration property) {
        final var getter = property.getGetter();
        final var jvmName = getter == null ? null : model.resolver().getJvmName(getter);
        return jvmName == null ? property.getSimpleName().asString() : jvmName;
    }

    private void addJavaField(KSPropertyDeclaration field) {
        members.add(new KspVariableElement(
                model,
                ElementKind.FIELD,
                owner,
                field.getSimpleName().asString(),
                () -> model.javaType(field.getType().resolve(), model.jvmSignature(field), false),
                model.javaModifiers(field),
                () -> model.annotationMirrors(field),
                field));
    }

    private void addKotlinProperty(KSPropertyDeclaration property) {
        final var accessorModifiers = memberModifiers.ofAccessors(property);
        final boolean jvmField = model.hasFieldAnnotation(property, JVM_FIELD);
        final boolean constant = property.getModifiers().contains(com.google.devtools.ksp.symbol.Modifier.CONST);
        final boolean lateInit = property.getModifiers().contains(com.google.devtools.ksp.symbol.Modifier.LATEINIT);
        final boolean exposesField = jvmField || constant || lateInit;
        final Supplier<String> descriptor = memoize(() -> model.jvmSignature(property));
        final Supplier<TypeMirror> propertyType =
                memoize(() -> model.javaType(property.getType().resolve(), descriptor.get(), false));
        final Supplier<TypeMirror> assignableType =
                memoize(() -> assignableType(property, descriptor.get(), propertyType));

        if (property.getHasBackingField() && !property.isDelegated() && fieldBelongsToPart(jvmField, constant)) {
            members.add(new KspVariableElement(
                    model,
                    ElementKind.FIELD,
                    owner,
                    property.getSimpleName().asString(),
                    property.isMutable() ? assignableType : propertyType,
                    memberModifiers.ofField(property, accessorModifiers, exposesField),
                    () -> withNullability(model.fieldAnnotations(property), property, propertyType.get()),
                    property));
        }
        final boolean isPrivate = accessorModifiers.contains(Modifier.PRIVATE);
        if (jvmField || constant || isPrivate) {
            return;
        }
        addGetter(property, accessorModifiers, propertyType);
        addSetter(property, accessorModifiers, assignableType);
    }

    /**
     * The fields of a companion object are static fields of the class around it. An interface can only have
     * public ones, so there the others stay in the companion's class, and constants are in both.
     */
    private boolean fieldBelongsToPart(boolean jvmField, boolean constant) {
        final boolean inInterface = declaration.getParentDeclaration() instanceof KSClassDeclaration outerClass
                && outerClass.getClassKind() == ClassKind.INTERFACE;
        return switch (part) {
            case WHOLE_CLASS -> true;
            case COMPANION_CLASS -> inInterface && !jvmField;
            case STATICS_OF_COMPANION -> !inInterface || jvmField || constant;
        };
    }

    /**
     * The type of the setter parameter, which for a {@code var} is also the type of its
     * backing field: unlike getters and {@code val} fields, these carry the wildcards Kotlin
     * generates for parameters, so {@code List<Item>} may become {@code List<? extends Item>}.
     */
    private TypeMirror assignableType(
            KSPropertyDeclaration property, String descriptor, Supplier<TypeMirror> propertyType) {
        final var setter = property.getSetter();
        return setter == null
                ? propertyType.get()
                : model.parameterType(setter.getParameter().getType(), descriptor);
    }

    private boolean methodBelongsToPart(boolean jvmStatic) {
        return jvmStatic || part != CompanionPart.STATICS_OF_COMPANION;
    }

    private void addGetter(
            KSPropertyDeclaration property, Set<Modifier> accessorModifiers, Supplier<TypeMirror> propertyType) {
        final var getter = property.getGetter();
        if (getter == null) {
            return;
        }
        final boolean jvmStatic = memberModifiers.isJvmStatic(property, getter);
        if (!methodBelongsToPart(jvmStatic)) {
            return;
        }
        final boolean isDefault = memberModifiers.isDefaultAccessor(accessorModifiers);
        members.add(new KspExecutableElement(
                model,
                owner,
                new KspExecutableElement.Spec(
                        ElementKind.METHOD,
                        model.resolver().getJvmName(getter),
                        memberModifiers.ofGetter(accessorModifiers, jvmStatic),
                        propertyType,
                        List::of,
                        List.of(),
                        () -> withNullability(model.getterAnnotations(property), property, propertyType.get()),
                        isDefault,
                        false,
                        getter)));
    }

    private void addSetter(
            KSPropertyDeclaration property, Set<Modifier> accessorModifiers, Supplier<TypeMirror> parameterType) {
        final var setter = property.getSetter();
        if (setter == null
                || !property.isMutable()
                || setter.getModifiers().contains(com.google.devtools.ksp.symbol.Modifier.PRIVATE)) {
            return;
        }
        final boolean jvmStatic = memberModifiers.isJvmStatic(property, setter);
        if (!methodBelongsToPart(jvmStatic)) {
            return;
        }
        final boolean isDefault = memberModifiers.isDefaultAccessor(accessorModifiers);
        final var parameter = new KspExecutableElement.ParameterSpec(
                setter.getParameter().getName() == null
                        ? "value"
                        : setter.getParameter().getName().asString(),
                parameterType,
                () -> withNullability(model.setterParameterAnnotations(property), property, parameterType.get()),
                setter.getParameter());
        members.add(new KspExecutableElement(
                model,
                owner,
                new KspExecutableElement.Spec(
                        ElementKind.METHOD,
                        model.resolver().getJvmName(setter),
                        memberModifiers.ofSetter(setter, accessorModifiers, jvmStatic),
                        () -> KspNoType.VOID,
                        () -> List.of(parameter),
                        List.of(),
                        () -> model.setterAnnotations(property),
                        isDefault,
                        false,
                        setter)));
    }

    private void addFunction(KSFunctionDeclaration function) {
        if (function.getExtensionReceiver() != null
                || function.getModifiers().contains(com.google.devtools.ksp.symbol.Modifier.SUSPEND)) {
            return;
        }
        if (!methodBelongsToPart(memberModifiers.isJvmStatic(function))) {
            return;
        }
        if (!declaredInJava()) {
            DefaultArgumentOverloads.ofFunction(model, function)
                    .forEach(parameters -> members.add(executable(function, parameters)));
        }
        final var declared = executable(function, function.getParameters());
        model.register(function, declared);
        members.add(declared);
    }

    private void addImplicitConstructor(KSFunctionDeclaration primaryConstructor) {
        members.add(executable(primaryConstructor, List.of()));
    }

    /**
     * @param parameters those of the function, or fewer for an overload that leaves out default arguments
     */
    private KspExecutableElement executable(KSFunctionDeclaration function, List<KSValueParameter> parameters) {
        final boolean constructor = isConstructor(function);
        final boolean kotlin = !declaredInJava();
        final boolean isOverload = parameters.size() < function.getParameters().size();
        final Supplier<JvmDescriptors.MethodDescriptor> descriptor =
                memoize(() -> JvmDescriptors.parseMethod(model.jvmSignature(function)));
        final Supplier<TypeMirror> returnType = memoize(() -> constructor || function.getReturnType() == null
                ? KspNoType.VOID
                : model.javaType(
                        function.getReturnType().resolve(), descriptor.get().returnType(), false));
        final var modifiers = memberModifiers.ofExecutable(function, constructor);
        final boolean isDefault = memberModifiers.isDefaultMethod(function, modifiers);
        if (isDefault) {
            modifiers.add(Modifier.DEFAULT);
            modifiers.remove(Modifier.ABSTRACT);
        }
        if (isOverload && !constructor) {
            modifiers.add(Modifier.FINAL);
        }
        return new KspExecutableElement(
                model,
                owner,
                new KspExecutableElement.Spec(
                        constructor ? ElementKind.CONSTRUCTOR : ElementKind.METHOD,
                        constructor ? CONSTRUCTOR_NAME : model.resolver().getJvmName(function),
                        modifiers,
                        returnType,
                        () -> parameterSpecs(function.getParameters(), descriptor.get(), kotlin).stream()
                                .filter(specification -> parameters.contains(specification.node()))
                                .toList(),
                        ownTypeParameters(function, constructor, kotlin),
                        () -> kotlin
                                ? withNullability(
                                        model.annotationMirrors(function),
                                        function.getReturnType() == null
                                                ? null
                                                : function.getReturnType().resolve(),
                                        returnType.get())
                                : model.annotationMirrors(function),
                        isDefault,
                        !parameters.isEmpty()
                                && parameters.get(parameters.size() - 1).isVararg(),
                        function));
    }

    /**
     * KSP lists the type parameters of the class for a Kotlin constructor; in the class file, and so for javac,
     * a constructor declares none of its own.
     */
    private static List<KSTypeParameter> ownTypeParameters(
            KSFunctionDeclaration function, boolean constructor, boolean kotlin) {
        return constructor && kotlin ? List.of() : function.getTypeParameters();
    }

    private List<KspExecutableElement.ParameterSpec> parameterSpecs(
            List<KSValueParameter> parameters, JvmDescriptors.MethodDescriptor descriptor, boolean kotlin) {
        final var specs = new ArrayList<KspExecutableElement.ParameterSpec>();
        final var usableDescriptor =
                descriptor.parameterCount() == parameters.size() ? descriptor : JvmDescriptors.MethodDescriptor.UNKNOWN;
        for (int index = 0; index < parameters.size(); index++) {
            final var parameter = parameters.get(index);
            final var parameterDescriptor = usableDescriptor.parameterType(index);
            final Supplier<TypeMirror> type = memoize(() -> parameter.isVararg()
                    ? varargType(parameter, parameterDescriptor, kotlin)
                    : parameterType(parameter, parameterDescriptor, kotlin));
            specs.add(new KspExecutableElement.ParameterSpec(
                    parameter.getName() == null
                            ? "arg" + index
                            : parameter.getName().asString(),
                    type,
                    () -> kotlin
                            ? withNullability(
                                    model.parameterAnnotations(parameter),
                                    parameter.getType().resolve(),
                                    type.get())
                            : model.annotationMirrors(parameter),
                    parameter));
        }
        return specs;
    }

    private TypeMirror parameterType(KSValueParameter parameter, @Nullable String descriptor, boolean kotlin) {
        return kotlin
                ? model.parameterType(parameter.getType(), descriptor)
                : model.javaType(parameter.getType().resolve(), descriptor, false);
    }

    /**
     * KSP models a {@code vararg} parameter by its element type, and its
     * {@code mapToJvmSignature()} omits the array, so the array is added here.
     */
    private TypeMirror varargType(KSValueParameter parameter, @Nullable String descriptor, boolean kotlin) {
        final var elementDescriptor = descriptor != null && JvmDescriptors.isArray(descriptor)
                ? JvmDescriptors.componentOf(descriptor)
                : descriptor;
        return new KspArrayType(parameterType(parameter, elementDescriptor, kotlin));
    }

    private void addNestedClass(KSClassDeclaration nested) {
        if (nested.getClassKind() == ClassKind.ENUM_ENTRY) {
            members.add(model.enumConstant(owner, nested));
            return;
        }
        final var nestedType = model.typeElement(nested);
        members.add(nestedType);
        if (nested.isCompanionObject()) {
            members.add(singletonField(
                    nested.getSimpleName().asString(), nestedType, MemberModifiers.ofCompanionField(nested)));
            members.addAll(staticsOfCompanion(model, owner, nested));
        }
    }

    private void addObjectInstance() {
        members.add(singletonField(OBJECT_INSTANCE_FIELD, owner, Modifier.PUBLIC));
    }

    private Element singletonField(String name, KspTypeElement singleton, Modifier visibility) {
        return new KspVariableElement(
                model,
                ElementKind.FIELD,
                owner,
                name,
                singleton::asType,
                EnumSet.of(visibility, Modifier.STATIC, Modifier.FINAL),
                List::of,
                singleton.declaration());
    }

    private List<AnnotationMirror> withNullability(
            List<AnnotationMirror> annotations, KSPropertyDeclaration property, TypeMirror javaType) {
        return withNullability(annotations, property.getType().resolve(), javaType);
    }

    private List<AnnotationMirror> withNullability(
            List<AnnotationMirror> annotations,
            com.google.devtools.ksp.symbol.@Nullable KSType kotlinType,
            TypeMirror javaType) {
        final var nullability = kotlinType == null ? null : model.nullabilityAnnotation(kotlinType, javaType);
        if (nullability == null) {
            return annotations;
        }
        final var result = new ArrayList<AnnotationMirror>(annotations);
        result.add(nullability);
        return List.copyOf(result);
    }
}
