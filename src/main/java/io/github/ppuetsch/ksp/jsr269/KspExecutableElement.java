package io.github.ppuetsch.ksp.jsr269;

import static io.github.ppuetsch.ksp.jsr269.KotlinInterop.memoize;
import static io.github.ppuetsch.ksp.jsr269.KotlinInterop.toList;
import static java.util.stream.Collectors.joining;

import com.google.devtools.ksp.symbol.KSFunctionDeclaration;
import com.google.devtools.ksp.symbol.KSNode;
import com.google.devtools.ksp.symbol.KSPropertyAccessor;
import com.google.devtools.ksp.symbol.KSPropertyDeclaration;
import com.google.devtools.ksp.symbol.KSType;
import com.google.devtools.ksp.symbol.KSTypeParameter;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ElementVisitor;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.Name;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.TypeParameterElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.type.TypeVariable;
import org.jspecify.annotations.Nullable;

/**
 * A method or constructor as it appears in the class file: a Kotlin function, a property
 * accessor, a member of an annotation type, or a constructor.
 */
final class KspExecutableElement extends AbstractKspElement implements ExecutableElement {

    record ParameterSpec(
            String name,
            Supplier<TypeMirror> type,
            Supplier<List<AnnotationMirror>> annotations,
            @Nullable KSNode node) {}

    record Spec(
            ElementKind kind,
            String name,
            Set<Modifier> modifiers,
            Supplier<TypeMirror> returnType,
            Supplier<List<ParameterSpec>> parameters,
            List<KSTypeParameter> typeParameters,
            Supplier<List<AnnotationMirror>> annotations,
            boolean isDefault,
            boolean isVarArgs,
            @Nullable KSNode node) {}

    private final TypeElement owner;
    private final Spec spec;
    private final Supplier<TypeMirror> returnType;
    private final Supplier<List<VariableElement>> parameters;
    private final Supplier<List<TypeParameterElement>> typeParameters;
    private final Supplier<List<AnnotationMirror>> annotations;

    KspExecutableElement(KspModel model, TypeElement owner, Spec spec) {
        super(model);
        this.owner = owner;
        this.spec = spec;
        this.returnType = memoize(spec.returnType());
        this.annotations = memoize(spec.annotations());
        this.typeParameters = memoize(() -> spec.typeParameters().stream()
                .map(parameter -> (TypeParameterElement) new KspTypeParameterElement(model, this, parameter))
                .toList());
        this.parameters = memoize(() -> spec.parameters().get().stream()
                .map(parameter -> (VariableElement) new KspVariableElement(
                        model,
                        ElementKind.PARAMETER,
                        this,
                        parameter.name(),
                        parameter.type(),
                        Set.of(),
                        parameter.annotations(),
                        parameter.node()))
                .toList());
    }

    @Override
    @Nullable KSNode node() {
        return spec.node();
    }

    @Nullable TypeParameterElement typeParameterNamed(String name) {
        for (var typeParameter : typeParameters.get()) {
            if (typeParameter.getSimpleName().contentEquals(name)) {
                return typeParameter;
            }
        }
        return null;
    }

    @Override
    public TypeMirror asType() {
        return new KspExecutableType(
                typeParameters.get().stream()
                        .map(parameter -> (TypeVariable) parameter.asType())
                        .toList(),
                getReturnType(),
                parameters.get().stream().map(Element::asType).toList(),
                this::getThrownTypes);
    }

    @Override
    public List<? extends TypeParameterElement> getTypeParameters() {
        return typeParameters.get();
    }

    @Override
    public TypeMirror getReturnType() {
        return returnType.get();
    }

    @Override
    public List<? extends VariableElement> getParameters() {
        return parameters.get();
    }

    @Override
    public TypeMirror getReceiverType() {
        return KspNoType.NONE;
    }

    @Override
    public boolean isVarArgs() {
        return spec.isVarArgs();
    }

    @Override
    public boolean isDefault() {
        return spec.isDefault();
    }

    /**
     * The checked exceptions in the class file: from {@code throws} in Java and {@code @Throws} in Kotlin.
     */
    @Override
    public List<? extends TypeMirror> getThrownTypes() {
        final var node = spec.node();
        final List<KSType> thrown;
        if (node instanceof KSFunctionDeclaration function) {
            thrown = toList(model.resolver().getJvmCheckedException(function));
        } else if (node instanceof KSPropertyAccessor accessor) {
            thrown = toList(model.resolver().getJvmCheckedException(accessor));
        } else {
            thrown = List.of();
        }
        return thrown.stream().map(type -> model.javaType(type, null, false)).toList();
    }

    @Override
    public @Nullable AnnotationValue getDefaultValue() {
        final boolean isAnnotationMember = owner.getKind() == ElementKind.ANNOTATION_TYPE;
        return isAnnotationMember ? model.annotationDefault(owner, sourceName(), spec.name()) : null;
    }

    /**
     * The name in the source, by which KSP names annotation arguments: an annotation member of a Kotlin annotation
     * class is a property, and its method may be renamed with {@code @get:JvmName}.
     */
    String sourceName() {
        return spec.node() instanceof KSPropertyDeclaration property
                ? property.getSimpleName().asString()
                : spec.name();
    }

    @Override
    public ElementKind getKind() {
        return spec.kind();
    }

    @Override
    public Set<Modifier> getModifiers() {
        return spec.modifiers();
    }

    @Override
    public Name getSimpleName() {
        return new KspName(spec.name());
    }

    @Override
    public Element getEnclosingElement() {
        return owner;
    }

    @Override
    public List<? extends Element> getEnclosedElements() {
        return List.of();
    }

    @Override
    public List<? extends AnnotationMirror> getAnnotationMirrors() {
        return annotations.get();
    }

    @Override
    public <R, P> R accept(ElementVisitor<R, P> visitor, P parameter) {
        return visitor.visitExecutable(this, parameter);
    }

    private String parameterTypeList() {
        return parameters.get().stream()
                .map(parameter -> parameter.asType().toString())
                .collect(joining(",", "(", ")"));
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof KspExecutableElement otherExecutable
                && spec.kind() == otherExecutable.spec.kind()
                && spec.name().equals(otherExecutable.spec.name())
                && owner.equals(otherExecutable.owner)
                && parameterTypeList().equals(otherExecutable.parameterTypeList());
    }

    @Override
    public int hashCode() {
        return spec.name().hashCode() * 31 + owner.hashCode();
    }

    @Override
    public String toString() {
        final var name =
                spec.kind() == ElementKind.CONSTRUCTOR ? owner.getSimpleName().toString() : spec.name();
        return KspExecutableType.typeVariablePrefix(getTypeParameters()) + name + parameterTypeList();
    }
}
