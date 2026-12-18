package io.github.ppuetsch.ksp.jsr269;

import com.google.devtools.ksp.processing.SymbolProcessorEnvironment;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import javax.annotation.processing.Filer;
import javax.annotation.processing.Messager;
import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.SourceVersion;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;

/**
 * Presents a KSP {@link SymbolProcessorEnvironment} as a JSR 269 {@link ProcessingEnvironment}.
 * Processor options are passed through unchanged, so {@code ksp { arg("...", "...") }}
 * accepts the same options as {@code -A...} does with javac. Each processor gets an environment of its
 * own, which differs only in the {@link Filer}, as Gradle does for incremental processors.
 */
final class KspProcessingEnvironment implements ProcessingEnvironment {

    private final Map<String, String> options;
    private final KspMessager messager;
    private final KspFiler filer;
    private final KspElements elements;
    private final KspTypes types;
    private final KaptKotlinSourceDirectory kaptKotlinSources;

    KspProcessingEnvironment(SymbolProcessorEnvironment environment, KspModel model) {
        this.kaptKotlinSources = KaptKotlinSourceDirectory.createTemporary();
        this.options = kaptKotlinSources.addTo(environment.getOptions());
        this.messager = new KspMessager(environment.getLogger());
        this.filer = KspFiler.nonIncremental(environment.getCodeGenerator());
        this.types = new KspTypes(model);
        this.elements = new KspElements(model, types);
    }

    private KspProcessingEnvironment(KspProcessingEnvironment shared, KspFiler filer) {
        this.options = shared.options;
        this.messager = shared.messager;
        this.filer = filer;
        this.types = shared.types;
        this.elements = shared.elements;
        this.kaptKotlinSources = shared.kaptKotlinSources;
    }

    KspProcessingEnvironment forProcessor(Supplier<IncrementalCategory> incrementalCategory) {
        return new KspProcessingEnvironment(this, filer.forProcessor(incrementalCategory));
    }

    boolean errorRaised() {
        return messager.errorReported();
    }

    void roundsFinished() {
        elements.roundsFinished();
    }

    /** Hands the Kotlin sources processors wrote into the directory kapt would compile to KSP. */
    void roundProcessed() {
        kaptKotlinSources.handOverTo(filer);
    }

    void lastRoundProcessed() {
        roundProcessed();
        kaptKotlinSources.delete();
    }

    @Override
    public Map<String, String> getOptions() {
        return options;
    }

    @Override
    public Messager getMessager() {
        return messager;
    }

    @Override
    public Filer getFiler() {
        return filer;
    }

    @Override
    public Elements getElementUtils() {
        return elements;
    }

    @Override
    public Types getTypeUtils() {
        return types;
    }

    @Override
    public SourceVersion getSourceVersion() {
        return SourceVersion.latestSupported();
    }

    @Override
    public Locale getLocale() {
        return Locale.getDefault();
    }
}
