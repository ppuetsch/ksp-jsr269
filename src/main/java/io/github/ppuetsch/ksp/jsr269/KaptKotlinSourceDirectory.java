package io.github.ppuetsch.ksp.jsr269;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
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
    private static final String POSIX_ATTRIBUTE_VIEW = "posix";
    private static final String OWNER_ONLY_PERMISSIONS = "rwx------";
    private static final Logger LOGGER = Logger.getLogger(KaptKotlinSourceDirectory.class.getName());

    private final Path directory;

    private KaptKotlinSourceDirectory(Path directory) {
        this.directory = directory;
    }

    /**
     * The directory lies in the shared temporary directory, so only its owner may use it: other users could otherwise
     * put sources there that the build would compile.
     */
    static KaptKotlinSourceDirectory createTemporary() {
        try {
            return new KaptKotlinSourceDirectory(ownerOnlyTemporaryDirectory());
        } catch (IOException cause) {
            throw new UncheckedIOException("Cannot create the directory for " + OPTION, cause);
        }
    }

    private static Path ownerOnlyTemporaryDirectory() throws IOException {
        final boolean posix =
                FileSystems.getDefault().supportedFileAttributeViews().contains(POSIX_ATTRIBUTE_VIEW);
        if (posix) {
            return Files.createTempDirectory(
                    TEMPORARY_DIRECTORY_PREFIX,
                    PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString(OWNER_ONLY_PERMISSIONS)));
        }
        return restrictedToOwnerIfPossible(
                Files.createTempDirectory(TEMPORARY_DIRECTORY_PREFIX).toFile());
    }

    /**
     * Without POSIX permissions, as on Windows, a file system may not tell the owner from others; the temporary
     * directory there belongs to the user anyway.
     */
    private static Path restrictedToOwnerIfPossible(File directory) {
        final boolean readableByOwnerOnly = directory.setReadable(true, true);
        final boolean writableByOwnerOnly = directory.setWritable(true, true);
        final boolean executableByOwnerOnly = directory.setExecutable(true, true);
        if (!(readableByOwnerOnly && writableByOwnerOnly && executableByOwnerOnly)) {
            LOGGER.fine(() -> "File system cannot restrict " + directory + " to its owner");
        }
        return directory.toPath();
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
