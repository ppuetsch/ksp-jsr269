package io.github.ppuetsch.ksp.jsr269;

import com.google.devtools.ksp.processing.Dependencies;
import com.google.devtools.ksp.symbol.KSFile;
import java.util.Set;

/**
 * How the files an annotation processor generates depend on the sources, in Gradle's categories for
 * incremental annotation processing. KSP asks this for every generated file rather than per processor.
 */
enum IncrementalCategory {

    /**
     * A generated file depends only on the sources of its originating elements; KSP adds what it traces
     * from them, such as the superclass declared in another file.
     */
    ISOLATING,

    /**
     * A generated file may depend on any source; KSP regenerates it, and reprocesses the sources of its
     * originating elements, on every change.
     */
    AGGREGATING,

    /**
     * The processor declares no category. Gradle then processes everything again on any change, and so
     * does KSP.
     */
    NON_INCREMENTAL;

    /**
     * A file without originating elements in the sources cannot be tied to any of them: Gradle falls back to
     * a full rebuild then, and KSP to processing every source again.
     */
    Dependencies dependencies(Set<KSFile> originatingFiles) {
        final boolean dependsOnAllSources = this == NON_INCREMENTAL || originatingFiles.isEmpty();
        if (dependsOnAllSources) {
            return Dependencies.Companion.getALL_FILES();
        }
        final boolean aggregating = this == AGGREGATING;
        return new Dependencies(aggregating, originatingFiles.toArray(new KSFile[0]));
    }
}
