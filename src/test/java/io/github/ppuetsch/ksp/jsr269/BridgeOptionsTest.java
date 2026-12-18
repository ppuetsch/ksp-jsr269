package io.github.ppuetsch.ksp.jsr269;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BridgeOptionsTest {

    @Test
    void namesAreCommaSeparatedTrimmedAndKeepTheirOrder() {
        final var options = Map.of(BridgeOptions.PROCESSORS, " b.Second , a.First,,  ");

        assertEquals(List.of("b.Second", "a.First"), List.copyOf(BridgeOptions.processorNames(options)));
    }

    @Test
    void missingOptionsMeanNoNames() {
        assertEquals(List.of(), List.copyOf(BridgeOptions.processorNames(Map.of())));
        assertEquals(List.of(), List.copyOf(BridgeOptions.allOpenAnnotations(Map.of())));
    }

    @Test
    void kotlinMetadataIsOnUnlessTurnedOff() {
        assertEquals(true, BridgeOptions.kotlinMetadata(Map.of()));
        assertEquals(true, BridgeOptions.kotlinMetadata(Map.of(BridgeOptions.KOTLIN_METADATA, "true")));
        assertEquals(false, BridgeOptions.kotlinMetadata(Map.of(BridgeOptions.KOTLIN_METADATA, " FALSE ")));
    }

    @Test
    void allOpenAnnotationsHaveTheirOwnOption() {
        final var options = Map.of(
                BridgeOptions.ALL_OPEN_ANNOTATIONS, "jakarta.persistence.Entity",
                BridgeOptions.PROCESSORS, "a.Processor");

        assertEquals(List.of("jakarta.persistence.Entity"), List.copyOf(BridgeOptions.allOpenAnnotations(options)));
    }
}
