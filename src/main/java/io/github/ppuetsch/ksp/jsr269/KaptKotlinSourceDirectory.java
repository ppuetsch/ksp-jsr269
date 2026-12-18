package io.github.ppuetsch.ksp.jsr269;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * The directory kapt names in the option {@value #OPTION}: processors that generate Kotlin write it there with
 * {@code java.nio}, bypassing the {@link javax.annotation.processing.Filer}, and kapt compiles whatever ends up
 * there. KSP only compiles what its code generator created, so the bridge gives processors a directory of its own
 * and hands every file in it to KSP after each round.
 */
final class KaptKotlinSourceDirectory {

    static final String OPTION = "kapt.kotlin.generated";
    private static final String TEMPORARY_DIRECTORY_PREFIX = "ksp-jsr269-kotlin";

    private final Path directory;

    private KaptKotlinSourceDirectory(Path directory) {
        this.directory = directory;
    }

    static KaptKotlinSourceDirectory createTemporary() {
        try {
            return new KaptKotlinSourceDirectory(Files.createTempDirectory(TEMPORARY_DIRECTORY_PREFIX));
        } catch (IOException cause) {
            throw new UncheckedIOException("Cannot create the directory for " + OPTION, cause);
        }
    }

    /** The options with this directory as {@value #OPTION}, unless the build names a directory itself. */
    Map<String, String> addTo(Map<String, String> options) {
        if (options.containsKey(OPTION)) {
            return Map.copyOf(options);
        }
        final var withDirectory = new HashMap<>(options);
        withDirectory.put(OPTION, directory.toString());
        return Map.copyOf(withDirectory);
    }

    /** Hands the files written since the last call to the filer, which creates them through KSP. */
    void handOverTo(KspFiler filer) {
        for (var file : writtenFiles()) {
            handOver(file, filer);
        }
    }

    void delete() {
        try (Stream<Path> paths = Files.walk(directory)) {
            for (var path : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        } catch (IOException cause) {
            throw new UncheckedIOException("Cannot delete " + directory, cause);
        }
    }

    private List<Path> writtenFiles() {
        try (Stream<Path> paths = Files.walk(directory)) {
            return paths.filter(Files::isRegularFile).sorted().toList();
        } catch (IOException cause) {
            throw new UncheckedIOException("Cannot read " + directory, cause);
        }
    }

    private void handOver(Path file, KspFiler filer) {
        final var relativePath = directory
                .relativize(file)
                .toString()
                .replace(file.getFileSystem().getSeparator(), "/");
        try {
            filer.createWrittenFile(relativePath, Files.readAllBytes(file));
            Files.delete(file);
        } catch (IOException cause) {
            throw new UncheckedIOException("Cannot hand " + relativePath + " over to KSP", cause);
        }
    }
}
