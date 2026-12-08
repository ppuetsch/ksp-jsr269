package io.github.ppuetsch.ksp.jsr269;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.hibernate.processor.HibernateProcessor;
import org.junit.jupiter.api.Test;

class IncrementalDeclarationsTest {

    private static final String PROBE = ProbeProcessor.class.getName();

    @Test
    void declaredCategoriesAreReadWhateverTheirCase() {
        assertEquals(IncrementalCategory.ISOLATING, categoryDeclaredAs("isolating"));
        assertEquals(IncrementalCategory.AGGREGATING, categoryDeclaredAs("AGGREGATING"));
        assertEquals(IncrementalCategory.ISOLATING, categoryOf(List.of("  " + PROBE + " , Isolating  ")));
    }

    @Test
    void undeclaredOrUnknownCategoryIsNotIncremental() {
        assertEquals(IncrementalCategory.NON_INCREMENTAL, categoryOf(List.of()));
        assertEquals(IncrementalCategory.NON_INCREMENTAL, categoryDeclaredAs("unknown"));
        assertEquals(IncrementalCategory.NON_INCREMENTAL, categoryOf(List.of(PROBE)));
        assertEquals(IncrementalCategory.NON_INCREMENTAL, categoryOf(List.of("# " + PROBE + ",isolating")));
        assertEquals(IncrementalCategory.NON_INCREMENTAL, categoryOf(List.of("other.Processor,isolating")));
    }

    @Test
    void dynamicProcessorNamesItsCategoryAmongItsOptions() {
        final var declarations = IncrementalDeclarations.parse(List.of(PROBE + ",dynamic"));

        assertEquals(
                IncrementalCategory.ISOLATING,
                declarations.categoryOf(
                        ProbeProcessor.supporting("*").withOptions(IncrementalDeclarations.DYNAMICALLY_ISOLATING)));
        assertEquals(
                IncrementalCategory.AGGREGATING,
                declarations.categoryOf(
                        ProbeProcessor.supporting("*").withOptions(IncrementalDeclarations.DYNAMICALLY_AGGREGATING)));
        assertEquals(
                IncrementalCategory.NON_INCREMENTAL,
                declarations.categoryOf(ProbeProcessor.supporting("*").withOptions("other.option")));
    }

    @Test
    void declarationsAreFoundOnTheProcessorClassPath() {
        final var declarations =
                IncrementalDeclarations.fromClassLoader(getClass().getClassLoader());

        assertEquals(IncrementalCategory.ISOLATING, declarations.categoryOf(new HibernateProcessor()));
    }

    private static IncrementalCategory categoryDeclaredAs(String category) {
        return categoryOf(List.of(PROBE + "," + category));
    }

    private static IncrementalCategory categoryOf(List<String> lines) {
        return IncrementalDeclarations.parse(lines).categoryOf(ProbeProcessor.supporting("*"));
    }
}
