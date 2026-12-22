package io.github.ppuetsch.ksp.jsr269;

import static io.github.ppuetsch.ksp.jsr269.KotlinInterop.annotationsOf;
import static io.github.ppuetsch.ksp.jsr269.KotlinInterop.qualifiedNameOf;
import static io.github.ppuetsch.ksp.jsr269.KotlinInterop.toList;

import com.google.devtools.ksp.processing.Resolver;
import com.google.devtools.ksp.symbol.AnnotationUseSiteTarget;
import com.google.devtools.ksp.symbol.ClassKind;
import com.google.devtools.ksp.symbol.KSAnnotated;
import com.google.devtools.ksp.symbol.KSAnnotation;
import com.google.devtools.ksp.symbol.KSClassDeclaration;
import com.google.devtools.ksp.symbol.KSDeclaration;
import com.google.devtools.ksp.symbol.KSFunctionDeclaration;
import com.google.devtools.ksp.symbol.KSPropertyDeclaration;
import com.google.devtools.ksp.symbol.KSType;
import com.google.devtools.ksp.symbol.KSTypeAlias;
import com.google.devtools.ksp.symbol.KSTypeArgument;
import com.google.devtools.ksp.symbol.KSTypeParameter;
import com.google.devtools.ksp.symbol.KSTypeReference;
import com.google.devtools.ksp.symbol.KSValueParameter;
import com.google.devtools.ksp.symbol.Origin;
import com.google.devtools.ksp.symbol.Variance;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import org.jspecify.annotations.Nullable;

/**
 * Translates KSP symbols into the {@code javax.lang.model} view {@code javac} would have of
 * the class files the Kotlin compiler produces, and caches the resulting elements per round.
 */
final class KspModel {

    private static final String JAVA_LANG_OBJECT = "java.lang.Object";
    private static final String KOTLIN_ARRAY = "kotlin.Array";
    private static final String KOTLIN_UNIT = "kotlin.Unit";
    private static final String JETBRAINS_NOT_NULL = "org.jetbrains.annotations.NotNull";
    private static final String JETBRAINS_NULLABLE = "org.jetbrains.annotations.Nullable";
    private static final String JAVA_TARGET = "java.lang.annotation.Target";
    private static final String KOTLIN_TARGET = "kotlin.annotation.Target";
    private static final String REPEATABLE = "java.lang.annotation.Repeatable";
    private static final String FIELD_TARGET = "FIELD";
    private static final String PROPERTY_TARGET = "PROPERTY";
    static final Set<Modifier> VISIBILITIES = EnumSet.of(Modifier.PUBLIC, Modifier.PROTECTED, Modifier.PRIVATE);
    private static final Pattern KSP_ERROR_TYPE_NAME = Pattern.compile("<ERROR TYPE: (.*)>");

    private static final Map<String, TypeKind> KOTLIN_PRIMITIVES = Map.of(
            "kotlin.Boolean", TypeKind.BOOLEAN,
            "kotlin.Byte", TypeKind.BYTE,
            "kotlin.Char", TypeKind.CHAR,
            "kotlin.Short", TypeKind.SHORT,
            "kotlin.Int", TypeKind.INT,
            "kotlin.Long", TypeKind.LONG,
            "kotlin.Float", TypeKind.FLOAT,
            "kotlin.Double", TypeKind.DOUBLE);

    private static final Map<String, TypeKind> KOTLIN_PRIMITIVE_ARRAYS = Map.of(
            "kotlin.BooleanArray", TypeKind.BOOLEAN,
            "kotlin.ByteArray", TypeKind.BYTE,
            "kotlin.CharArray", TypeKind.CHAR,
            "kotlin.ShortArray", TypeKind.SHORT,
            "kotlin.IntArray", TypeKind.INT,
            "kotlin.LongArray", TypeKind.LONG,
            "kotlin.FloatArray", TypeKind.FLOAT,
            "kotlin.DoubleArray", TypeKind.DOUBLE);

    /**
     * Kotlin built-ins the resolver does not map, or maps to something javac would not show.
     */
    private static final Map<String, String> EXTRA_KOTLIN_TO_JAVA_NAMES = Map.ofEntries(
            Map.entry("kotlin.Nothing", "java.lang.Void"),
            Map.entry("kotlin.Any", JAVA_LANG_OBJECT),
            Map.entry("kotlin.Boolean", "java.lang.Boolean"),
            Map.entry("kotlin.Byte", "java.lang.Byte"),
            Map.entry("kotlin.Char", "java.lang.Character"),
            Map.entry("kotlin.Short", "java.lang.Short"),
            Map.entry("kotlin.Int", "java.lang.Integer"),
            Map.entry("kotlin.Long", "java.lang.Long"),
            Map.entry("kotlin.Float", "java.lang.Float"),
            Map.entry("kotlin.Double", "java.lang.Double"),
            Map.entry("kotlin.String", "java.lang.String"));

    private static final Map<TypeKind, String> BOXES = Map.of(
            TypeKind.BOOLEAN, "java.lang.Boolean",
            TypeKind.BYTE, "java.lang.Byte",
            TypeKind.CHAR, "java.lang.Character",
            TypeKind.SHORT, "java.lang.Short",
            TypeKind.INT, "java.lang.Integer",
            TypeKind.LONG, "java.lang.Long",
            TypeKind.FLOAT, "java.lang.Float",
            TypeKind.DOUBLE, "java.lang.Double");

    /**
     * Processor option listing the annotations configured for the Kotlin {@code allopen}
     * compiler plugin. KSP does not run compiler plugins, so without this option a class
     * opened by the plugin looks final, and Kotlin's rules for generating wildcards in
     * parameter types of the class file can then not be reproduced.
     */
    private final Set<String> allOpenAnnotations;

    private final boolean kotlinMetadata;

    private @Nullable Resolver resolver;
    private final Map<String, KspTypeElement> typeElements = new HashMap<>();
    private final Map<String, KspPackageElement> packageElements = new HashMap<>();
    private final IdentityHashMap<KSFunctionDeclaration, KspExecutableElement> executablesByFunction =
            new IdentityHashMap<>();

    /**
     * One usage of every annotation type the processors have seen in this round, by the Java name of the
     * type: KSP knows the defaults of annotation members only for a usage.
     */
    private final Map<String, KSAnnotation> annotationUsagesByType = new HashMap<>();

    KspModel(Set<String> allOpenAnnotations) {
        this(allOpenAnnotations, true);
    }

    KspModel(Set<String> allOpenAnnotations, boolean kotlinMetadata) {
        this.allOpenAnnotations = Set.copyOf(allOpenAnnotations);
        this.kotlinMetadata = kotlinMetadata;
    }

    static KspModel fromOptions(Map<String, String> options) {
        return new KspModel(BridgeOptions.allOpenAnnotations(options), BridgeOptions.kotlinMetadata(options));
    }

    void beginRound(Resolver roundResolver) {
        resolver = roundResolver;
        typeElements.clear();
        packageElements.clear();
        executablesByFunction.clear();
        annotationUsagesByType.clear();
    }

    Resolver resolver() {
        if (resolver == null) {
            throw new IllegalStateException("No KSP round in progress");
        }
        return resolver;
    }

    @Nullable TypeElement cachedTypeElement(String qualifiedName) {
        return typeElements.get(qualifiedName);
    }

    @Nullable KspTypeElement typeElement(String javaQualifiedName) {
        final var cached = typeElements.get(javaQualifiedName);
        if (cached != null) {
            return cached;
        }
        final var declaration = classDeclarationByJavaName(javaQualifiedName);
        return declaration == null ? null : cache(new KspTypeElement(this, declaration, javaQualifiedName));
    }

    /**
     * KSP finds some JDK classes, such as {@code java.lang.Iterable} or {@code java.util.Map}, only under the
     * Kotlin class they are mapped to.
     */
    private @Nullable KSClassDeclaration classDeclarationByJavaName(String javaQualifiedName) {
        final var javaName = resolver().getKSNameFromString(javaQualifiedName);
        final var declaration = resolver().getClassDeclarationByName(javaName);
        if (declaration != null) {
            return declaration;
        }
        final var kotlinName = resolver().mapJavaNameToKotlin(javaName);
        return kotlinName == null ? null : resolver().getClassDeclarationByName(kotlinName);
    }

    KspTypeElement typeElement(KSClassDeclaration declaration) {
        final var javaName = javaQualifiedName(declaration);
        final var cached = typeElements.get(javaName);
        if (cached != null) {
            return cached;
        }
        final boolean mappedToJava = !javaName.equals(qualifiedNameOf(declaration));
        final var javaDeclaration = mappedToJava
                ? resolver().getClassDeclarationByName(resolver().getKSNameFromString(javaName))
                : declaration;
        return cache(new KspTypeElement(this, javaDeclaration == null ? declaration : javaDeclaration, javaName));
    }

    private KspTypeElement cache(KspTypeElement typeElement) {
        typeElements.put(typeElement.getQualifiedName().toString(), typeElement);
        return typeElement;
    }

    private String javaQualifiedName(KSClassDeclaration declaration) {
        final var kotlinName = qualifiedNameOf(declaration);
        final var extra = EXTRA_KOTLIN_TO_JAVA_NAMES.get(kotlinName);
        if (extra != null) {
            return extra;
        }
        if (kotlinName.startsWith("kotlin.")) {
            final var javaName = resolver().mapKotlinNameToJava(resolver().getKSNameFromString(kotlinName));
            if (javaName != null) {
                return javaName.asString();
            }
        }
        return kotlinName;
    }

    @Nullable KspPackageElement packageElementIfExists(String qualifiedName) {
        final boolean exists =
                !toList(resolver().getDeclarationsFromPackage(qualifiedName)).isEmpty();
        return exists ? packageElement(qualifiedName) : null;
    }

    KspPackageElement packageElement(String qualifiedName) {
        return packageElements.computeIfAbsent(qualifiedName, name -> new KspPackageElement(this, name));
    }

    VariableElement enumConstant(TypeElement enumType, KSClassDeclaration entry) {
        return new KspVariableElement(
                this,
                ElementKind.ENUM_CONSTANT,
                enumType,
                entry.getSimpleName().asString(),
                enumType::asType,
                EnumSet.of(Modifier.PUBLIC, Modifier.STATIC, Modifier.FINAL),
                () -> annotationMirrors(entry),
                entry);
    }

    private VariableElement enumConstantReference(KSClassDeclaration entry) {
        final var enumType = typeElement((KSClassDeclaration) entry.getParentDeclaration());
        final var name = entry.getSimpleName().asString();
        for (var member : enumType.getEnclosedElements()) {
            if (member.getKind() == ElementKind.ENUM_CONSTANT
                    && member.getSimpleName().contentEquals(name)) {
                return (VariableElement) member;
            }
        }
        return enumConstant(enumType, entry);
    }

    void register(KSFunctionDeclaration function, KspExecutableElement executable) {
        executablesByFunction.put(function, executable);
    }

    @Nullable String jvmSignature(KSDeclaration declaration) {
        try {
            final var signature = resolver().mapToJvmSignature(declaration);
            return signature == null || signature.isEmpty() ? null : signature;
        } catch (RuntimeException unsupported) {
            return null;
        }
    }

    /**
     * KSP leaves out the visibility of what is {@code internal} in Kotlin, which would make it package-private; the
     * Kotlin compiler makes it public.
     */
    Set<Modifier> javaModifiers(KSDeclaration declaration) {
        final var modifiers = EnumSet.noneOf(Modifier.class);
        for (var modifier : resolver().effectiveJavaModifiers(declaration)) {
            switch (modifier) {
                case PUBLIC, INTERNAL -> modifiers.add(Modifier.PUBLIC);
                case PROTECTED -> modifiers.add(Modifier.PROTECTED);
                case PRIVATE -> modifiers.add(Modifier.PRIVATE);
                case ABSTRACT -> modifiers.add(Modifier.ABSTRACT);
                case FINAL -> modifiers.add(Modifier.FINAL);
                case JAVA_STATIC -> modifiers.add(Modifier.STATIC);
                case JAVA_DEFAULT -> modifiers.add(Modifier.DEFAULT);
                case JAVA_TRANSIENT -> modifiers.add(Modifier.TRANSIENT);
                case JAVA_VOLATILE -> modifiers.add(Modifier.VOLATILE);
                case JAVA_SYNCHRONIZED -> modifiers.add(Modifier.SYNCHRONIZED);
                case JAVA_NATIVE -> modifiers.add(Modifier.NATIVE);
                case JAVA_STRICT -> modifiers.add(Modifier.STRICTFP);
                default -> {}
            }
        }
        if (isCompiledFromKotlin(declaration) && Collections.disjoint(modifiers, VISIBILITIES)) {
            modifiers.add(Modifier.PUBLIC);
        }
        return modifiers;
    }

    /**
     * Whether the {@code allopen} compiler plugin makes this class open, as configured
     * via {@value BridgeOptions#ALL_OPEN_ANNOTATIONS}. Like the plugin, this honours annotations
     * used directly and annotations meta-annotated with a configured one, at any depth: Spring's
     * {@code @RestController} is a {@code @Controller}, which is a {@code @Component}.
     */
    boolean isOpenedByCompilerPlugin(KSClassDeclaration declaration) {
        if (allOpenAnnotations.isEmpty()
                || declaration.getOrigin() != Origin.KOTLIN
                || declaration.getClassKind() != ClassKind.CLASS) {
            return false;
        }
        final var visitedAnnotationClasses = new HashSet<String>();
        for (var annotation : annotationsOf(declaration)) {
            if (isOrCarriesAllOpenAnnotation(annotation, visitedAnnotationClasses)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Annotation classes annotate each other in cycles ({@code @Documented} is documented), so
     * each one is looked into once.
     */
    private boolean isOrCarriesAllOpenAnnotation(KSAnnotation annotation, Set<String> visitedAnnotationClasses) {
        final var annotationClassName = annotationClassName(annotation);
        if (allOpenAnnotations.contains(annotationClassName)) {
            return true;
        }
        if (!visitedAnnotationClasses.add(annotationClassName)) {
            return false;
        }
        final var annotationClass = annotation.getAnnotationType().resolve().getDeclaration();
        for (var meta : annotationsOf(annotationClass)) {
            if (isOrCarriesAllOpenAnnotation(meta, visitedAnnotationClasses)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The type of a parameter of a Kotlin function, with the wildcards the Kotlin compiler
     * writes into the class file: {@code List<Book>} becomes {@code List<? extends Book>}
     * unless {@code Book} is final.
     */
    TypeMirror parameterType(KSTypeReference reference, @Nullable String descriptor) {
        final var javaType = javaType(resolver().getJavaWildcard(reference).resolve(), descriptor, false);
        return withAllOpenWildcards(reference.resolve(), javaType);
    }

    private TypeMirror withAllOpenWildcards(KSType kotlinType, TypeMirror javaType) {
        if (!(javaType instanceof KspDeclaredType declared)
                || declared instanceof KspErrorType
                || !(kotlinType.getDeclaration() instanceof KSClassDeclaration kotlinClass)) {
            return javaType;
        }
        final var javaArguments = declared.getTypeArguments();
        final var kotlinArguments = kotlinType.getArguments();
        final var typeParameters = kotlinClass.getTypeParameters();
        if (javaArguments.isEmpty()
                || javaArguments.size() != kotlinArguments.size()
                || typeParameters.size() != kotlinArguments.size()) {
            return javaType;
        }
        final var adjusted = new ArrayList<TypeMirror>();
        for (int index = 0; index < javaArguments.size(); index++) {
            adjusted.add(withAllOpenWildcard(
                    javaArguments.get(index),
                    kotlinArguments.get(index),
                    typeParameters.get(index).getVariance() == Variance.COVARIANT));
        }
        return declaredType((TypeElement) declared.asElement(), adjusted);
    }

    private TypeMirror withAllOpenWildcard(
            TypeMirror javaArgument, KSTypeArgument kotlinArgument, boolean covariantParameter) {
        if (kotlinArgument.getType() == null) {
            return javaArgument;
        }
        final var kotlinArgumentType = kotlinArgument.getType().resolve();
        if (javaArgument instanceof KspWildcardType wildcard) {
            return wildcard.getExtendsBound() == null
                    ? wildcard
                    : new KspWildcardType(withAllOpenWildcards(kotlinArgumentType, wildcard.getExtendsBound()), null);
        }
        final var adjusted = withAllOpenWildcards(kotlinArgumentType, javaArgument);
        final boolean openedByPlugin = kotlinArgumentType.getDeclaration() instanceof KSClassDeclaration argumentClass
                && isOpenedByCompilerPlugin(argumentClass);
        final boolean needsWildcard =
                covariantParameter && kotlinArgument.getVariance() == Variance.INVARIANT && openedByPlugin;
        return needsWildcard ? new KspWildcardType(adjusted, null) : adjusted;
    }

    DeclaredType declaredType(TypeElement element, List<? extends TypeMirror> typeArguments) {
        return new KspDeclaredType(element, typeArguments);
    }

    DeclaredType objectType() {
        final var object = typeElement(JAVA_LANG_OBJECT);
        return object == null ? new KspErrorType(JAVA_LANG_OBJECT) : declaredType(object, List.of());
    }

    @Nullable TypeElement boxedTypeElement(TypeKind primitive) {
        final var boxName = BOXES.get(primitive);
        return boxName == null ? null : typeElement(boxName);
    }

    @Nullable TypeKind unboxedKind(String qualifiedName) {
        for (var box : BOXES.entrySet()) {
            if (box.getValue().equals(qualifiedName)) {
                return box.getKey();
            }
        }
        return null;
    }

    /**
     * KSP names an unresolved type {@code <ERROR TYPE: Name>}, javac as written in the source: processors use that
     * name to refer to a type that a later round generates.
     */
    static String unresolvedName(String kspName) {
        final var matcher = KSP_ERROR_TYPE_NAME.matcher(kspName);
        return matcher.matches() ? matcher.group(1) : kspName;
    }

    /**
     * Maps a Kotlin type to the Java type javac would see.
     *
     * @param descriptor the JVM descriptor of this exact position, when known: it decides
     * between primitive and boxed types, and turns vararg element types into arrays
     * @param typeArgument whether the type is a type argument, where Kotlin never uses primitives
     */
    TypeMirror javaType(KSType type, @Nullable String descriptor, boolean typeArgument) {
        if (type.isError()) {
            return new KspErrorType(
                    unresolvedName(type.getDeclaration().getSimpleName().asString()));
        }
        if (descriptor != null) {
            final var primitiveKind = JvmDescriptors.primitiveKind(descriptor);
            if (primitiveKind != null) {
                return primitiveKind == TypeKind.VOID ? KspNoType.VOID : KspPrimitiveType.of(primitiveKind);
            }
            if (JvmDescriptors.isArray(descriptor) && !isKotlinArray(type)) {
                return new KspArrayType(javaType(type, JvmDescriptors.componentOf(descriptor), false));
            }
        }
        final var declaration = type.getDeclaration();
        if (declaration instanceof KSTypeAlias) {
            return javaType(expandTypeAlias(type), descriptor, typeArgument);
        }
        if (declaration instanceof KSTypeParameter typeParameter) {
            return typeVariable(typeParameter);
        }
        final var classDeclaration = (KSClassDeclaration) declaration;
        final var kotlinName = qualifiedNameOf(classDeclaration);
        final var primitiveKind = KOTLIN_PRIMITIVES.get(kotlinName);
        if (primitiveKind != null && descriptor == null && !typeArgument && !type.isMarkedNullable()) {
            return KspPrimitiveType.of(primitiveKind);
        }
        if (KOTLIN_UNIT.equals(kotlinName) && descriptor == null && !typeArgument) {
            return KspNoType.VOID;
        }
        final var primitiveArrayKind = KOTLIN_PRIMITIVE_ARRAYS.get(kotlinName);
        if (primitiveArrayKind != null) {
            return new KspArrayType(KspPrimitiveType.of(primitiveArrayKind));
        }
        if (KOTLIN_ARRAY.equals(kotlinName)) {
            return new KspArrayType(arrayComponent(type, descriptor));
        }
        final var element = typeElement(classDeclaration);
        if (resolver().isJavaRawType(type)) {
            return declaredType(element, List.of());
        }
        final var typeArguments =
                type.getArguments().stream().map(this::typeArgument).toList();
        final boolean argumentsMatchParameters =
                typeArguments.size() == element.getTypeParameters().size();
        return declaredType(element, argumentsMatchParameters ? typeArguments : List.of());
    }

    /**
     * Replaces a type alias such as {@code kotlin.collections.ArrayList<Book>} by the type it
     * stands for, here {@code java.util.ArrayList<Book>}, substituting the alias' type arguments.
     */
    private KSType expandTypeAlias(KSType aliasType) {
        final var alias = (KSTypeAlias) aliasType.getDeclaration();
        final var substitution = new HashMap<String, KSTypeArgument>();
        final var aliasParameters = alias.getTypeParameters();
        final var aliasArguments = aliasType.getArguments();
        for (int index = 0; index < Math.min(aliasParameters.size(), aliasArguments.size()); index++) {
            substitution.put(aliasParameters.get(index).getName().asString(), aliasArguments.get(index));
        }
        final var expanded = substituteTypeParameters(alias.getType().resolve(), substitution);
        return aliasType.isMarkedNullable() ? expanded.makeNullable() : expanded;
    }

    private KSType substituteTypeParameters(KSType type, Map<String, KSTypeArgument> substitution) {
        if (substitution.isEmpty() || type.getArguments().isEmpty()) {
            return type;
        }
        final var arguments = new ArrayList<KSTypeArgument>();
        for (var argument : type.getArguments()) {
            arguments.add(substituteTypeParameters(argument, substitution));
        }
        return type.replace(arguments);
    }

    private KSTypeArgument substituteTypeParameters(KSTypeArgument argument, Map<String, KSTypeArgument> substitution) {
        if (argument.getType() == null) {
            return argument;
        }
        final var argumentType = argument.getType().resolve();
        if (argumentType.getDeclaration() instanceof KSTypeParameter parameter) {
            final var replacement = substitution.get(parameter.getName().asString());
            if (replacement != null) {
                return argument.getVariance() == Variance.INVARIANT || replacement.getType() == null
                        ? replacement
                        : resolver().getTypeArgument(replacement.getType(), argument.getVariance());
            }
            return argument;
        }
        final var substituted = substituteTypeParameters(argumentType, substitution);
        return resolver()
                .getTypeArgument(resolver().createKSTypeReferenceFromKSType(substituted), argument.getVariance());
    }

    private static boolean isKotlinArray(KSType type) {
        final var name = qualifiedNameOf(type.getDeclaration());
        return KOTLIN_ARRAY.equals(name) || KOTLIN_PRIMITIVE_ARRAYS.containsKey(name);
    }

    private TypeMirror arrayComponent(KSType arrayType, @Nullable String descriptor) {
        final var componentArgument = arrayType.getArguments().isEmpty()
                ? null
                : arrayType.getArguments().get(0);
        if (componentArgument == null || componentArgument.getType() == null) {
            return objectType();
        }
        final var componentDescriptor = descriptor != null && JvmDescriptors.isArray(descriptor)
                ? JvmDescriptors.componentOf(descriptor)
                : null;
        return javaType(componentArgument.getType().resolve(), componentDescriptor, componentDescriptor == null);
    }

    private TypeMirror typeArgument(KSTypeArgument argument) {
        final var reference = argument.getType();
        return switch (argument.getVariance()) {
            case STAR -> new KspWildcardType(null, null);
            case COVARIANT -> {
                final var bound = javaType(reference.resolve(), null, true);
                yield isJavaLangObject(bound) ? new KspWildcardType(null, null) : new KspWildcardType(bound, null);
            }
            case CONTRAVARIANT -> new KspWildcardType(null, javaType(reference.resolve(), null, true));
            default -> javaType(reference.resolve(), null, true);
        };
    }

    private static boolean isJavaLangObject(TypeMirror type) {
        return type instanceof KspDeclaredType declaredType && JAVA_LANG_OBJECT.equals(declaredType.qualifiedName());
    }

    private TypeMirror typeVariable(KSTypeParameter typeParameter) {
        final var name = typeParameter.getName().asString();
        final var parent = typeParameter.getParentDeclaration();
        if (parent instanceof KSClassDeclaration owner) {
            for (var candidate : typeElement(owner).getTypeParameters()) {
                if (candidate.getSimpleName().contentEquals(name)) {
                    return candidate.asType();
                }
            }
        } else if (parent instanceof KSFunctionDeclaration function) {
            final var executable = executablesByFunction.get(function);
            final var candidate = executable == null ? null : executable.typeParameterNamed(name);
            if (candidate != null) {
                return candidate.asType();
            }
        }
        final Element genericElement =
                parent instanceof KSClassDeclaration owner ? typeElement(owner) : new UnresolvedTypeElement(name);
        return new KspTypeParameterElement(this, genericElement, typeParameter).asType();
    }

    List<AnnotationMirror> annotationMirrors(KSAnnotated annotated) {
        return annotationMirrors(annotationsOf(annotated));
    }

    /**
     * A class compiled from Kotlin also carries {@code kotlin.Metadata}, first, as in kapt's stubs; see
     * {@link KotlinMetadataAnnotation}. A Java annotation type shows its meta-annotations as written in Java; see
     * {@link JavaMetaAnnotations}.
     */
    List<AnnotationMirror> classAnnotationMirrors(KSClassDeclaration declaration) {
        final var annotations = isJavaAnnotationType(declaration)
                ? JavaMetaAnnotations.asInJava(this, annotationMirrors(declaration))
                : annotationMirrors(declaration);
        final var metadata =
                kotlinMetadata && isCompiledFromKotlin(declaration) ? KotlinMetadataAnnotation.ofClass(this) : null;
        if (metadata == null) {
            return annotations;
        }
        final var withMetadata = new ArrayList<AnnotationMirror>(annotations.size() + 1);
        withMetadata.add(metadata);
        withMetadata.addAll(annotations);
        return List.copyOf(withMetadata);
    }

    /** Java has {@code sealed}, too, but there such a class need not be abstract. */
    static boolean isSealedKotlinClass(KSClassDeclaration declaration) {
        return isCompiledFromKotlin(declaration)
                && declaration.getModifiers().contains(com.google.devtools.ksp.symbol.Modifier.SEALED);
    }

    static boolean isDeclaredInJava(KSDeclaration declaration) {
        return declaration.getOrigin() == Origin.JAVA || declaration.getOrigin() == Origin.JAVA_LIB;
    }

    private static boolean isCompiledFromKotlin(KSDeclaration declaration) {
        return declaration.getOrigin() == Origin.KOTLIN || declaration.getOrigin() == Origin.KOTLIN_LIB;
    }

    private static boolean isJavaAnnotationType(KSClassDeclaration declaration) {
        return isDeclaredInJava(declaration) && declaration.getClassKind() == ClassKind.ANNOTATION_CLASS;
    }

    List<AnnotationMirror> annotationMirrors(List<KSAnnotation> annotations) {
        return AnnotationContainers.withRepeatedInContainers(annotations.stream()
                .map(annotation -> new AnnotationContainers.Usage(
                        annotationMirror(annotation), () -> repeatableContainer(annotation)))
                .toList());
    }

    private @Nullable DeclaredType repeatableContainer(KSAnnotation annotation) {
        final var annotationClass = annotation.getAnnotationType().resolve().getDeclaration();
        for (var metaAnnotation : annotationsOf(annotationClass)) {
            if (REPEATABLE.equals(annotationClassName(metaAnnotation))) {
                return containerNamedBy(metaAnnotation);
            }
        }
        return null;
    }

    private @Nullable DeclaredType containerNamedBy(KSAnnotation repeatable) {
        for (var argument : repeatable.getArguments()) {
            final var argumentName = argument.getName();
            final boolean isValue =
                    argumentName == null || argumentName.asString().equals("value");
            if (isValue
                    && argument.getValue() instanceof KSType containerType
                    && classLiteral(javaType(containerType, null, false)) instanceof DeclaredType declared) {
                return declared;
            }
        }
        return null;
    }

    boolean hasAnnotation(KSAnnotated annotated, String qualifiedName) {
        for (var annotation : annotationsOf(annotated)) {
            if (qualifiedName.equals(annotationClassName(annotation))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Depending on the Kotlin version and its annotation target rules, KSP reports an annotation
     * such as {@code @JvmField} on the property or only on its backing field.
     */
    boolean hasFieldAnnotation(KSPropertyDeclaration property, String qualifiedName) {
        final var backingField = KspApiLevel.BACKING_FIELDS ? property.getBackingField() : null;
        return hasAnnotation(property, qualifiedName)
                || (backingField != null && hasAnnotation(backingField, qualifiedName));
    }

    private static String annotationClassName(KSAnnotation annotation) {
        return qualifiedNameOf(annotation.getAnnotationType().resolve().getDeclaration());
    }

    AnnotationMirror annotationMirror(KSAnnotation annotation) {
        final var annotationType =
                (DeclaredType) javaType(annotation.getAnnotationType().resolve(), null, true);
        final var annotationTypeName =
                ((TypeElement) annotationType.asElement()).getQualifiedName().toString();
        annotationUsagesByType.putIfAbsent(annotationTypeName, annotation);
        return new KspAnnotationMirror(annotationType, () -> annotationValues(annotation, annotationType));
    }

    /**
     * Processors usually ask for the defaults of an annotation type they found used, as MapStruct does for
     * {@code @Mapper}; the usage then carries them. Without a usage, the annotation class on the processor
     * class path is the remaining source.
     */
    @Nullable AnnotationValue annotationDefault(TypeElement annotationType, String sourceName, String methodName) {
        final var usage =
                annotationUsagesByType.get(annotationType.getQualifiedName().toString());
        if (usage != null) {
            for (var argument : usage.getDefaultArguments()) {
                final var argumentName = argument.getName();
                if (argumentName != null && argumentName.asString().equals(sourceName)) {
                    return annotationValue(argument.getValue());
                }
            }
        }
        return AnnotationDefaults.defaultValue(this, annotationType, methodName);
    }

    private KspAnnotationMirror.Values annotationValues(KSAnnotation annotation, DeclaredType annotationType) {
        final var explicit = new LinkedHashMap<ExecutableElement, AnnotationValue>();
        final var withDefaults = new LinkedHashMap<ExecutableElement, AnnotationValue>();
        for (var argument : annotation.getArguments()) {
            final var member = annotationMember(
                    annotationType,
                    argument.getName() == null ? "value" : argument.getName().asString());
            final var value = annotationValue(argument.getValue());
            withDefaults.put(member, value);
            if (argument.getOrigin() != Origin.SYNTHETIC) {
                explicit.put(member, value);
            }
        }
        return new KspAnnotationMirror.Values(
                Collections.unmodifiableMap(explicit), Collections.unmodifiableMap(withDefaults));
    }

    /** KSP names arguments by their name in the source, which differs where {@code @get:JvmName} renames them. */
    private static boolean isNamed(ExecutableElement member, String name) {
        final boolean sourceNamed = member instanceof KspExecutableElement kotlinMember
                && kotlinMember.sourceName().equals(name);
        return sourceNamed || member.getSimpleName().contentEquals(name);
    }

    private ExecutableElement annotationMember(DeclaredType annotationType, String name) {
        final var annotationElement = (TypeElement) annotationType.asElement();
        for (var member : annotationElement.getEnclosedElements()) {
            if (member instanceof ExecutableElement method && isNamed(method, name)) {
                return method;
            }
        }
        return new KspExecutableElement(
                this,
                annotationElement,
                new KspExecutableElement.Spec(
                        ElementKind.METHOD,
                        name,
                        EnumSet.of(Modifier.PUBLIC, Modifier.ABSTRACT),
                        () -> KspNoType.NONE,
                        List::of,
                        List.of(),
                        List::of,
                        false,
                        false,
                        null));
    }

    private AnnotationValue annotationValue(@Nullable Object value) {
        if (value instanceof KSType type) {
            return new KspAnnotationValue(classLiteralOrEnumConstant(type));
        } else if (value instanceof KSClassDeclaration declaration
                && declaration.getClassKind() == ClassKind.ENUM_ENTRY) {
            return new KspAnnotationValue(enumConstantReference(declaration));
        } else if (value instanceof KSAnnotation nested) {
            return new KspAnnotationValue(annotationMirror(nested));
        } else if (value instanceof List<?> list) {
            final var elements = new ArrayList<AnnotationValue>();
            for (var item : list) {
                elements.add(annotationValue(item));
            }
            return new KspAnnotationValue(List.copyOf(elements));
        } else {
            return new KspAnnotationValue(value == null ? "" : value);
        }
    }

    private Object classLiteralOrEnumConstant(KSType type) {
        if (type.getDeclaration() instanceof KSClassDeclaration declaration
                && declaration.getClassKind() == ClassKind.ENUM_ENTRY) {
            return enumConstantReference(declaration);
        }
        return classLiteral(javaType(type, null, false));
    }

    /**
     * A class literal names a class, not a parameterized type: {@code List::class} is {@code java.util.List}.
     */
    private TypeMirror classLiteral(TypeMirror type) {
        if (type instanceof DeclaredType declared
                && !declared.getTypeArguments().isEmpty()) {
            return declaredType((TypeElement) declared.asElement(), List.of());
        }
        if (type instanceof ArrayType array) {
            return new KspArrayType(classLiteral(array.getComponentType()));
        }
        return type;
    }

    /**
     * Kotlin's rule for annotations without use-site target on a property: a Java annotation
     * lands on the backing field when it may be applied to fields. Annotations that may be
     * applied to Kotlin properties go there instead, which is invisible to Java.
     */
    List<AnnotationMirror> fieldAnnotations(KSPropertyDeclaration property) {
        final var selected = new ArrayList<KSAnnotation>();
        for (var annotation : annotationsOf(property)) {
            final var target = annotation.getUseSiteTarget();
            final boolean implicitlyOnField = (target == null || target == AnnotationUseSiteTarget.ALL)
                    && isApplicableTo(annotation, FIELD_TARGET)
                    && !isApplicableTo(annotation, PROPERTY_TARGET);
            if (target == AnnotationUseSiteTarget.FIELD || implicitlyOnField) {
                selected.add(annotation);
            }
        }
        if (KspApiLevel.BACKING_FIELDS && property.getBackingField() != null) {
            addAbsent(selected, annotationsOf(property.getBackingField()));
        }
        return annotationMirrors(selected);
    }

    List<AnnotationMirror> getterAnnotations(KSPropertyDeclaration property) {
        final var selected = new ArrayList<KSAnnotation>(withUseSiteTarget(property, AnnotationUseSiteTarget.GET));
        if (property.getGetter() != null) {
            addAbsent(selected, annotationsOf(property.getGetter()));
        }
        return annotationMirrors(selected);
    }

    List<AnnotationMirror> setterAnnotations(KSPropertyDeclaration property) {
        final var selected = new ArrayList<KSAnnotation>(withUseSiteTarget(property, AnnotationUseSiteTarget.SET));
        if (property.getSetter() != null) {
            addAbsent(selected, annotationsOf(property.getSetter()));
        }
        return annotationMirrors(selected);
    }

    List<AnnotationMirror> setterParameterAnnotations(KSPropertyDeclaration property) {
        final var selected = new ArrayList<KSAnnotation>(withUseSiteTarget(property, AnnotationUseSiteTarget.SETPARAM));
        if (property.getSetter() != null) {
            addAbsent(selected, annotationsOf(property.getSetter().getParameter()));
        }
        return annotationMirrors(selected);
    }

    List<AnnotationMirror> parameterAnnotations(KSValueParameter parameter) {
        final var selected = new ArrayList<KSAnnotation>();
        for (var annotation : annotationsOf(parameter)) {
            final var target = annotation.getUseSiteTarget();
            if (target == null || target == AnnotationUseSiteTarget.PARAM || target == AnnotationUseSiteTarget.ALL) {
                selected.add(annotation);
            }
        }
        return annotationMirrors(selected);
    }

    private static List<KSAnnotation> withUseSiteTarget(
            KSPropertyDeclaration property, AnnotationUseSiteTarget target) {
        return annotationsOf(property).stream()
                .filter(annotation -> annotation.getUseSiteTarget() == target)
                .toList();
    }

    /**
     * By identity: the same annotation may reach both lists, while two equal annotations at different
     * places in the source are distinct annotations.
     */
    private static void addAbsent(List<KSAnnotation> selected, List<KSAnnotation> candidates) {
        final var alreadySelected = new IdentityHashMap<KSAnnotation, Boolean>();
        selected.forEach(annotation -> alreadySelected.put(annotation, Boolean.TRUE));
        for (var candidate : candidates) {
            final boolean isNew = alreadySelected.put(candidate, Boolean.TRUE) == null;
            if (isNew) {
                selected.add(candidate);
            }
        }
    }

    /** Without {@code @Target}, Kotlin allows an annotation, also one declared in Java, on fields and properties. */
    private boolean isApplicableTo(KSAnnotation annotation, String target) {
        final var declaration = annotation.getAnnotationType().resolve().getDeclaration();
        for (var meta : annotationsOf(declaration)) {
            final var metaName = annotationClassName(meta);
            if (JAVA_TARGET.equals(metaName) || KOTLIN_TARGET.equals(metaName)) {
                return targetNames(meta).contains(target);
            }
        }
        return true;
    }

    private static List<String> targetNames(KSAnnotation targetAnnotation) {
        final var names = new ArrayList<String>();
        for (var argument : targetAnnotation.getArguments()) {
            collectTargetNames(argument.getValue(), names);
        }
        return names;
    }

    private static void collectTargetNames(@Nullable Object value, List<String> names) {
        if (value instanceof List<?> list) {
            list.forEach(item -> collectTargetNames(item, names));
        } else if (value instanceof KSClassDeclaration entry) {
            names.add(entry.getSimpleName().asString());
        } else if (value instanceof KSType type) {
            names.add(type.getDeclaration().getSimpleName().asString());
        } else if (value != null) {
            final var text = value.toString();
            names.add(text.substring(text.lastIndexOf('.') + 1));
        }
    }

    /**
     * The {@code org.jetbrains.annotations} nullness annotation the Kotlin compiler adds to
     * reference types in the class file, so that kapt and KSP present the same view.
     */
    @Nullable AnnotationMirror nullabilityAnnotation(KSType kotlinType, TypeMirror javaType) {
        if (javaType.getKind().isPrimitive() || javaType.getKind() == TypeKind.VOID) {
            return null;
        }
        final var annotationName = kotlinType.isMarkedNullable() ? JETBRAINS_NULLABLE : JETBRAINS_NOT_NULL;
        final var annotationElement = typeElement(annotationName);
        return annotationElement == null
                ? null
                : new KspAnnotationMirror(
                        declaredType(annotationElement, List.of()), () -> KspAnnotationMirror.Values.NONE);
    }
}
