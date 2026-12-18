package io.github.ppuetsch.ksp.jsr269;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.AclEntryType;
import java.nio.file.attribute.AclFileAttributeView;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import javax.annotation.processing.ProcessingEnvironment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Processors written for kapt generate Kotlin by writing files into the directory of the option
 * {@value KaptKotlinSourceDirectory#OPTION}, past the filer; KSP compiles them as if its code generator had created
 * them.
 */
class KaptKotlinSourceDirectoryTest {

    private static final String SOURCES = """
			package demo

			class Greeter
			""";

    private static final String GENERATED_PATH = "demo/Greeting.kt";
    private static final String OWNER_ONLY = "owner only";

    private static final String GENERATED_SOURCE = """
			package demo

			class Greeting
			""";

    @TempDir
    Path workingDirectory;

    @Test
    void filesWrittenIntoTheDirectoryAreGeneratedSources() {
        final var result = new KspCompilation(workingDirectory)
                .source("demo/Greeter.kt", SOURCES)
                .runProcessors(writingIntoTheKaptDirectory(new AtomicReference<>()));

        assertEquals(List.of(), result.errors());
        assertEquals(GENERATED_SOURCE, result.generatedFiles().get(GENERATED_PATH));
    }

    @Test
    void theNextRoundProcessesThem() {
        final var processor = writingIntoTheKaptDirectory(new AtomicReference<>());

        new KspCompilation(workingDirectory).source("demo/Greeter.kt", SOURCES).runProcessors(processor);

        assertEquals(Set.of("demo.Greeting"), processor.rounds().get(1).rootElements());
    }

    @Test
    void theDirectoryIsDeletedAfterTheLastRound() {
        final var directory = new AtomicReference<Path>();

        new KspCompilation(workingDirectory)
                .source("demo/Greeter.kt", SOURCES)
                .runProcessors(writingIntoTheKaptDirectory(directory));

        assertTrue(directory.get().isAbsolute());
        assertFalse(Files.exists(directory.get()));
    }

    /** It lies in the shared temporary directory, where others must not put sources the build would compile. */
    @Test
    void onlyItsOwnerMayAccessTheDirectory() {
        final var access = new AtomicReference<String>();
        final var processor = ProbeProcessor.supporting("*").inspecting((round, environment) -> {
            if (access.get() == null) {
                access.set(describeAccess(kaptDirectory(environment)));
            }
        });

        new KspCompilation(workingDirectory).source("demo/Greeter.kt", SOURCES).runProcessors(processor);

        assertEquals(OWNER_ONLY, access.get());
    }

    @Test
    void aDirectoryNamedByTheBuildIsKept() {
        final var named = workingDirectory.resolve("named").toString();
        final var seen = new AtomicReference<String>();
        final var processor = ProbeProcessor.supporting("*")
                .inspecting((round, environment) ->
                        seen.set(environment.getOptions().get(KaptKotlinSourceDirectory.OPTION)));

        new KspCompilation(workingDirectory)
                .source("demo/Greeter.kt", SOURCES)
                .option(KaptKotlinSourceDirectory.OPTION, named)
                .runProcessors(processor);

        assertEquals(named, seen.get());
    }

    private static ProbeProcessor writingIntoTheKaptDirectory(AtomicReference<Path> directory) {
        return ProbeProcessor.supporting("*").inspecting((round, environment) -> {
            final boolean firstRound = round.getRootElements().stream()
                    .anyMatch(root -> root.getSimpleName().contentEquals("Greeter"));
            if (firstRound) {
                directory.set(kaptDirectory(environment));
                write(directory.get().resolve(GENERATED_PATH));
            }
        });
    }

    private static String describeAccess(Path directory) {
        try {
            final var posix = Files.getFileAttributeView(directory, PosixFileAttributeView.class);
            if (posix != null) {
                final var permissions =
                        PosixFilePermissions.toString(posix.readAttributes().permissions());
                return permissions.equals("rwx------") ? OWNER_ONLY : permissions;
            }
            final var accessControl = Files.getFileAttributeView(directory, AclFileAttributeView.class);
            final var owner = accessControl.getOwner();
            final boolean onlyOwnerAllowed = accessControl.getAcl().stream()
                    .allMatch(entry -> entry.principal().equals(owner) && entry.type() == AclEntryType.ALLOW);
            return onlyOwnerAllowed ? OWNER_ONLY : accessControl.getAcl().toString();
        } catch (IOException cause) {
            throw new UncheckedIOException(cause);
        }
    }

    private static Path kaptDirectory(ProcessingEnvironment environment) {
        return Path.of(environment.getOptions().get(KaptKotlinSourceDirectory.OPTION));
    }

    private static void write(Path file) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, GENERATED_SOURCE, StandardCharsets.UTF_8);
        } catch (IOException cause) {
            throw new UncheckedIOException(cause);
        }
    }
}
