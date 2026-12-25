package io.github.ppuetsch.ksp.jsr269;

import static io.github.ppuetsch.ksp.jsr269.KotlinInterop.memoize;
import static io.github.ppuetsch.ksp.jsr269.KotlinInterop.toList;

import com.google.devtools.ksp.symbol.KSClassDeclaration;
import com.google.devtools.ksp.symbol.KSFile;
import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;

/**
 * One processing round: the root elements are the classes declared in the source files that are new in
 * this KSP round.
 */
final class KspRoundEnvironment implements RoundEnvironment {

    private final Set<TypeElement> rootElements;
    private final Supplier<AnnotatedElements> annotatedElements;
    private final boolean processingOver;
    private final boolean errorRaised;

    private record AnnotatedElements(
            Set<TypeElement> annotationTypes, Map<String, Set<Element>> elementsByAnnotationName) {}

    private KspRoundEnvironment(Set<TypeElement> rootElements, boolean processingOver, boolean errorRaised) {
        this.rootElements = rootElements;
        this.annotatedElements = memoize(this::findAnnotatedElements);
        this.processingOver = processingOver;
        this.errorRaised = errorRaised;
    }

    /**
     * Root elements keep the order of the sources, so that processors generate the same output every time.
     */
    static KspRoundEnvironment round(KspModel model, List<KSFile> newFiles, boolean errorRaised) {
        final var roots = new LinkedHashSet<TypeElement>();
        for (var file : newFiles) {
            for (var declaration : toList(file.getDeclarations())) {
                if (declaration instanceof KSClassDeclaration classDeclaration) {
                    roots.add(model.typeElement(classDeclaration));
                }
            }
        }
        return new KspRoundEnvironment(Collections.unmodifiableSet(roots), false, errorRaised);
    }

    static KspRoundEnvironment last(boolean errorRaised) {
        return new KspRoundEnvironment(Set.of(), true, errorRaised);
    }

    /**
     * The annotation types {@code javac} would pass to processors in this round: those on any element
     * within the root elements, including inherited class annotations.
     */
    Set<TypeElement> presentAnnotationTypes() {
        return annotatedElements.get().annotationTypes();
    }

    @Override
    public boolean processingOver() {
        return processingOver;
    }

    @Override
    public boolean errorRaised() {
        return errorRaised;
    }

    @Override
    public Set<? extends Element> getRootElements() {
        return rootElements;
    }

    @Override
    public Set<? extends Element> getElementsAnnotatedWith(TypeElement annotation) {
        return elementsAnnotatedWith(annotation.getQualifiedName().toString());
    }

    @Override
    public Set<? extends Element> getElementsAnnotatedWith(Class<? extends Annotation> annotation) {
        return elementsAnnotatedWith(annotation.getCanonicalName());
    }

    private Set<Element> elementsAnnotatedWith(String annotationName) {
        return annotatedElements.get().elementsByAnnotationName().getOrDefault(annotationName, Set.of());
    }

    /**
     * Processors ask for one annotation type after the other, so the elements are searched once. Class annotations
     * include those inherited through {@code @Inherited}, as in {@code javac}.
     */
    private AnnotatedElements findAnnotatedElements() {
        final var annotationTypes = new LinkedHashSet<TypeElement>();
        final var elementsByAnnotationName = new HashMap<String, Set<Element>>();
        for (var element : elementsWithinRoots()) {
            for (var mirror : InheritedAnnotations.presentOn(element)) {
                final var annotationType =
                        (TypeElement) mirror.getAnnotationType().asElement();
                annotationTypes.add(annotationType);
                elementsByAnnotationName
                        .computeIfAbsent(annotationType.getQualifiedName().toString(), name -> new LinkedHashSet<>())
                        .add(element);
            }
        }
        elementsByAnnotationName.replaceAll((name, elements) -> Collections.unmodifiableSet(elements));
        return new AnnotatedElements(Collections.unmodifiableSet(annotationTypes), elementsByAnnotationName);
    }

    private List<Element> elementsWithinRoots() {
        final var within = new ArrayList<Element>();
        for (var root : rootElements) {
            collectWithin(root, within);
        }
        return within;
    }

    private static void collectWithin(Element element, List<Element> within) {
        within.add(element);
        if (element instanceof ExecutableElement executable) {
            executable.getTypeParameters().forEach(typeParameter -> collectWithin(typeParameter, within));
            executable.getParameters().forEach(parameter -> collectWithin(parameter, within));
        } else if (element instanceof TypeElement type) {
            type.getTypeParameters().forEach(typeParameter -> collectWithin(typeParameter, within));
        }
        element.getEnclosedElements().forEach(enclosed -> collectWithin(enclosed, within));
    }
}
