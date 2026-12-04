package io.github.ppuetsch.ksp.jsr269;

import static io.github.ppuetsch.ksp.jsr269.KotlinInterop.toList;

import com.google.devtools.ksp.symbol.KSClassDeclaration;
import com.google.devtools.ksp.symbol.KSFile;
import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.util.Elements;

/**
 * One processing round: the root elements are the classes declared in the source files that are new in
 * this KSP round.
 */
final class KspRoundEnvironment implements RoundEnvironment {

    private final Set<TypeElement> rootElements;
    private final Elements elements;
    private final boolean processingOver;
    private final boolean errorRaised;

    private KspRoundEnvironment(
            Set<TypeElement> rootElements, Elements elements, boolean processingOver, boolean errorRaised) {
        this.rootElements = rootElements;
        this.elements = elements;
        this.processingOver = processingOver;
        this.errorRaised = errorRaised;
    }

    /**
     * Root elements keep the order of the sources, so that processors generate the same output every time.
     */
    static KspRoundEnvironment round(KspModel model, Elements elements, List<KSFile> newFiles, boolean errorRaised) {
        final var roots = new LinkedHashSet<TypeElement>();
        for (var file : newFiles) {
            for (var declaration : toList(file.getDeclarations())) {
                if (declaration instanceof KSClassDeclaration classDeclaration) {
                    roots.add(model.typeElement(classDeclaration));
                }
            }
        }
        return new KspRoundEnvironment(Collections.unmodifiableSet(roots), elements, false, errorRaised);
    }

    static KspRoundEnvironment last(Elements elements, boolean errorRaised) {
        return new KspRoundEnvironment(Set.of(), elements, true, errorRaised);
    }

    /**
     * The annotation types {@code javac} would pass to processors in this round: those on any element
     * within the root elements, including inherited class annotations.
     */
    Set<TypeElement> presentAnnotationTypes() {
        final var annotationTypes = new LinkedHashSet<TypeElement>();
        for (var element : elementsWithinRoots()) {
            for (var mirror : annotationsOf(element)) {
                annotationTypes.add((TypeElement) mirror.getAnnotationType().asElement());
            }
        }
        return annotationTypes;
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
        final var annotated = new LinkedHashSet<Element>();
        for (var element : elementsWithinRoots()) {
            final boolean hasAnnotation = annotationsOf(element).stream()
                    .anyMatch(mirror -> mirror.getAnnotationType().toString().equals(annotationName));
            if (hasAnnotation) {
                annotated.add(element);
            }
        }
        return annotated;
    }

    /**
     * Class annotations include those inherited through {@code @Inherited}, as in {@code javac}.
     */
    private List<? extends AnnotationMirror> annotationsOf(Element element) {
        return element instanceof TypeElement
                ? elements.getAllAnnotationMirrors(element)
                : element.getAnnotationMirrors();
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
