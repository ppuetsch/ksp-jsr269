package io.github.ppuetsch.ksp.jsr269;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Kotlin writes {@code List<? extends Book>} into the class file for a parameter of type
 * {@code List<Book>} unless {@code Book} is final. A generated repository implementation
 * must repeat that exact signature to override the method.
 */
class WildcardTest {

    private static final String SOURCES = """
			package demo

			import jakarta.data.repository.Insert
			import jakarta.data.repository.Repository
			import jakarta.persistence.*
			import org.hibernate.StatelessSession

			@Entity
			class Book(@Id var isbn: String = "")

			@Entity
			open class OpenBook(@Id open var isbn: String = "")

			@Repository
			interface Shelf {
				val session: StatelessSession

				@Insert
				fun addBooks(books: List<Book>)

				@Insert
				fun addOpenBooks(books: List<OpenBook>)
			}
			""";

    @TempDir
    Path workingDirectory;

    @Test
    void wildcardOnlyForClassesThatAreNotFinal() {
        final var result = new KspCompilation(workingDirectory)
                .source("demo/Shelf.kt", SOURCES)
                .run(new Jsr269SymbolProcessorProvider());

        assertEquals(List.of(), result.errors());
        final var shelf = result.generatedJava("demo._Shelf");
        assertTrue(shelf.contains("addBooks(@Nonnull List<Book> books)"), shelf);
        assertTrue(shelf.contains("addOpenBooks(@Nonnull List<? extends OpenBook> books)"), shelf);
    }

    @Test
    void classesOpenedByTheAllOpenPluginGetWildcardsWhenConfigured() {
        final var result = new KspCompilation(workingDirectory)
                .source("demo/Shelf.kt", SOURCES)
                .option(BridgeOptions.ALL_OPEN_ANNOTATIONS, "jakarta.persistence.Entity")
                .run(new Jsr269SymbolProcessorProvider());

        assertEquals(List.of(), result.errors());
        final var shelf = result.generatedJava("demo._Shelf");
        assertTrue(shelf.contains("addBooks(@Nonnull List<? extends Book> books)"), shelf);
    }

    @Test
    void annotationsCarryingAnAllOpenAnnotationOpenClassesAtAnyDepth() {
        final var stereotypes = """
				package demo

				@Target(AnnotationTarget.ANNOTATION_CLASS)
				annotation class Opening

				@Opening
				@Target(AnnotationTarget.ANNOTATION_CLASS, AnnotationTarget.CLASS)
				annotation class Stereotype

				@Stereotype
				@MustBeDocumented
				annotation class Special
				""";
        final var result = new KspCompilation(workingDirectory)
                .source("demo/Stereotypes.kt", stereotypes)
                .source("demo/Shelf.kt", SOURCES.replace("@Entity\nclass Book(", "@Entity @Special\nclass Book("))
                .option(BridgeOptions.ALL_OPEN_ANNOTATIONS, "demo.Opening")
                .run(new Jsr269SymbolProcessorProvider());

        assertEquals(List.of(), result.errors());
        final var shelf = result.generatedJava("demo._Shelf");
        assertTrue(shelf.contains("addBooks(@Nonnull List<? extends Book> books)"), shelf);
    }
}
