package io.github.ppuetsch.ksp.jsr269;

import com.google.devtools.ksp.ApiFeatures;
import com.google.devtools.ksp.KSApiFeatures;

/**
 * The only class that names a KSP API feature class other than in a signature. The JVM verifies a method that
 * converts {@code KSApiFeatures} to {@code ApiFeatures} by loading both, and verifies a class as a whole: if
 * {@link Jsr269SymbolProcessor} did the conversion itself, it would not load under KSP before 2.3.14, which lacks
 * these classes.
 */
final class AllApiFeatures {

    private AllApiFeatures() {}

    static ApiFeatures create() {
        return new KSApiFeatures(true, true);
    }
}
