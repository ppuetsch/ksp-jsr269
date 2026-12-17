package io.github.ppuetsch.ksp.jsr269.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.gradle.api.GradleException;
import org.junit.jupiter.api.Test;

/** Reads extensions shaped like the allopen plugin's, and like ones from Kotlin versions it does not know. */
class AllOpenAnnotationsTest {

    /** Shaped like the Kotlin-internal getters of the allopen extension, module suffix included. */
    public static final class KnownExtension {
        public List<String> getMyAnnotations$kotlin_allopen_common() {
            return List.of("jakarta.persistence.Entity", "org.springframework.stereotype.Component");
        }

        public List<String> getMyPresets$kotlin_allopen_common() {
            return List.of("spring", "an-unknown-preset");
        }
    }

    /** A Kotlin version whose extension has other properties. */
    public static final class RenamedExtension {}

    /** A Kotlin version whose properties are no lists. */
    public static final class ChangedExtension {
        public String getMyAnnotations() {
            return "jakarta.persistence.Entity";
        }

        public String getMyPresets() {
            return "spring";
        }
    }

    @Test
    void combinesAnnotationsAndPresetsWithoutDuplicates() {
        final var annotations = AllOpenAnnotations.configuredIn(new KnownExtension());

        assertEquals("jakarta.persistence.Entity", annotations.get(0));
        assertEquals(1 + AllOpenAnnotations.PRESETS.get("spring").size(), annotations.size(), annotations.toString());
    }

    @Test
    void unknownExtensionsLeaveTheAnnotationsUnknown() {
        assertEquals(List.of(), AllOpenAnnotations.configuredIn(new RenamedExtension()));
        assertEquals(List.of(), AllOpenAnnotations.configuredIn(new ChangedExtension()));
    }

    @Test
    void aKspWithoutArgumentProvidersIsReported() {
        final var argument = new AllOpenAnnotationsArgument() {
            @Override
            public org.gradle.api.provider.ListProperty<String> getAnnotations() {
                throw new UnsupportedOperationException();
            }
        };

        assertThrows(GradleException.class, () -> KspJsr269Plugin.addArgumentToKsp(new Object(), argument));
    }
}
