package io.github.ppuetsch.ksp.jsr269;

import static io.github.ppuetsch.ksp.jsr269.KotlinInterop.toList;

import com.google.devtools.ksp.ApiFeatures;
import com.google.devtools.ksp.processing.Resolver;
import com.google.devtools.ksp.processing.SymbolProcessor;
import com.google.devtools.ksp.processing.SymbolProcessorEnvironment;
import com.google.devtools.ksp.symbol.KSAnnotated;
import java.util.LinkedHashSet;
import java.util.List;
import javax.annotation.processing.Processor;
import javax.lang.model.element.TypeElement;

/**
 * Drives the annotation processors through the KSP rounds. Each KSP round is one annotation processing
 * round; {@link #finish()} is the final round in which {@code processingOver()} is true.
 */
final class Jsr269SymbolProcessor implements SymbolProcessor {

    private final KspModel model;
    private final KspProcessingEnvironment processingEnvironment;
    private final List<ProcessorParticipant> participants;
    private boolean initialized;

    Jsr269SymbolProcessor(
            SymbolProcessorEnvironment environment,
            List<Processor> processors,
            IncrementalDeclarations incrementalDeclarations) {
        this.model = KspModel.fromOptions(environment.getOptions());
        this.processingEnvironment = new KspProcessingEnvironment(environment, model);
        this.participants = processors.stream()
                .map(processor -> new ProcessorParticipant(processor, incrementalDeclarations))
                .toList();
    }

    /**
     * Opts in to all current KSP API features: backing fields are exposed as such, which is exactly the
     * view of Kotlin properties that matches the class files. KSP before 2.3.14 has no API features and never
     * calls this; {@link AllApiFeatures} keeps their classes from being loaded until it does.
     */
    @Override
    public ApiFeatures getApiFeatures() {
        return AllApiFeatures.create();
    }

    @Override
    public List<KSAnnotated> process(Resolver resolver) {
        model.beginRound(resolver);
        initializeOnce();
        final var round = KspRoundEnvironment.round(
                model,
                processingEnvironment.getElementUtils(),
                toList(resolver.getNewFiles()),
                processingEnvironment.errorRaised());
        dispatch(round);
        processingEnvironment.roundProcessed();
        return List.of();
    }

    @Override
    public void finish() {
        runFinalRound();
    }

    /**
     * KSP calls this instead of {@link #finish()} once an error was reported; {@code javac} still runs the final
     * round then, with {@code errorRaised()} true.
     */
    @Override
    public void onError() {
        runFinalRound();
    }

    private void runFinalRound() {
        if (initialized) {
            processingEnvironment.roundsFinished();
            dispatch(KspRoundEnvironment.last(
                    processingEnvironment.getElementUtils(), processingEnvironment.errorRaised()));
        }
        processingEnvironment.lastRoundProcessed();
    }

    private void initializeOnce() {
        if (!initialized) {
            participants.forEach(participant ->
                    participant.processor().init(processingEnvironment.forProcessor(participant::incrementalCategory)));
            initialized = true;
        }
    }

    /**
     * Hands every processor the annotations it supports that no earlier processor claimed, as
     * {@code javac} does. A processor that took part once is called in every later round, too.
     */
    private void dispatch(KspRoundEnvironment round) {
        final var unclaimed = new LinkedHashSet<TypeElement>(round.presentAnnotationTypes());
        for (var participant : participants) {
            final var supported = participant.supportedAmong(unclaimed);
            if (participant.takesPartIn(round, supported)) {
                final boolean claimed = participant.process(supported, round);
                if (claimed) {
                    unclaimed.removeAll(supported);
                }
            }
        }
    }
}
