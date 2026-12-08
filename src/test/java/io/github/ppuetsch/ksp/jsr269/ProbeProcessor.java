package io.github.ppuetsch.ksp.jsr269;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.ProcessingEnvironment;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.TypeElement;

/**
 * An annotation processor that records what it is shown in each round, and runs a test's inspection
 * while the round's elements are valid.
 */
final class ProbeProcessor extends AbstractProcessor {

    record Round(Set<String> annotations, Set<String> rootElements, boolean processingOver) {}

    @FunctionalInterface
    interface Inspection {
        void inspect(RoundEnvironment round, ProcessingEnvironment environment) throws Exception;
    }

    private final Set<String> supportedAnnotationTypes;
    private final Set<String> supportedOptions;
    private final boolean claimsAnnotations;
    private final Inspection inspection;
    private final List<Round> rounds = new ArrayList<>();
    private int supportedOptionsRequests;

    private ProbeProcessor(
            Set<String> supportedAnnotationTypes,
            Set<String> supportedOptions,
            boolean claimsAnnotations,
            Inspection inspection) {
        this.supportedAnnotationTypes = supportedAnnotationTypes;
        this.supportedOptions = supportedOptions;
        this.claimsAnnotations = claimsAnnotations;
        this.inspection = inspection;
    }

    static ProbeProcessor supporting(String... annotationTypes) {
        return new ProbeProcessor(Set.of(annotationTypes), Set.of(), false, (round, environment) -> {});
    }

    ProbeProcessor claiming() {
        return new ProbeProcessor(supportedAnnotationTypes, supportedOptions, true, inspection);
    }

    ProbeProcessor inspecting(Inspection roundInspection) {
        return new ProbeProcessor(supportedAnnotationTypes, supportedOptions, claimsAnnotations, roundInspection);
    }

    /**
     * A processor declared {@code dynamic} for Gradle names its incremental category among these.
     */
    ProbeProcessor withOptions(String... options) {
        return new ProbeProcessor(supportedAnnotationTypes, Set.of(options), claimsAnnotations, inspection);
    }

    List<Round> rounds() {
        return rounds;
    }

    int supportedOptionsRequests() {
        return supportedOptionsRequests;
    }

    @Override
    public Set<String> getSupportedOptions() {
        supportedOptionsRequests++;
        return supportedOptions;
    }

    @Override
    public Set<String> getSupportedAnnotationTypes() {
        return supportedAnnotationTypes;
    }

    @Override
    public SourceVersion getSupportedSourceVersion() {
        return SourceVersion.latestSupported();
    }

    /**
     * Claims its annotations when asked to: the tests check that the bridge withholds claimed annotations
     * from later processors, as {@code javac} does.
     */
    @Override
    @SuppressWarnings("DoNotClaimAnnotations")
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment round) {
        rounds.add(new Round(
                qualifiedNames(annotations), qualifiedNames(round.getRootElements()), round.processingOver()));
        try {
            inspection.inspect(round, processingEnv);
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
        return claimsAnnotations;
    }

    static Set<String> qualifiedNames(Collection<? extends Element> elements) {
        final var names = new TreeSet<String>();
        for (var element : elements) {
            names.add(
                    element instanceof TypeElement type
                            ? type.getQualifiedName().toString()
                            : element.getSimpleName().toString());
        }
        return names;
    }
}
