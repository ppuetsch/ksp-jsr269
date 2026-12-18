package io.github.ppuetsch.ksp.jsr269;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.AclEntry;
import java.nio.file.attribute.AclEntryFlag;
import java.nio.file.attribute.AclEntryPermission;
import java.nio.file.attribute.AclEntryType;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Comparator;
import java.util.EnumSet;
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
    private static final String POSIX_ATTRIBUTE_VIEW = "posix";
    private static final String OWNER_ONLY_PERMISSIONS = "rwx------";
    private static final String ACL_ATTRIBUTE = "acl:acl";
    private static final String USER_NAME = "user.name";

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
        final var fileSystem = FileSystems.getDefault();
        final boolean posix = fileSystem.supportedFileAttributeViews().contains(POSIX_ATTRIBUTE_VIEW);
        final FileAttribute<?> ownerOnly = posix
                ? PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString(OWNER_ONLY_PERMISSIONS))
                : ownerOnlyAccessControlList(fileSystem);
        return Files.createTempDirectory(TEMPORARY_DIRECTORY_PREFIX, ownerOnly);
    }

    /** Windows has no POSIX permissions, but an access control list that allows only the user, inherited inside. */
    private static FileAttribute<List<AclEntry>> ownerOnlyAccessControlList(FileSystem fileSystem) throws IOException {
        final var owner =
                fileSystem.getUserPrincipalLookupService().lookupPrincipalByName(System.getProperty(USER_NAME));
        final var ownerMayDoAnything = AclEntry.newBuilder()
                .setType(AclEntryType.ALLOW)
                .setPrincipal(owner)
                .setPermissions(EnumSet.allOf(AclEntryPermission.class))
                .setFlags(AclEntryFlag.FILE_INHERIT, AclEntryFlag.DIRECTORY_INHERIT)
                .build();
        return new FileAttribute<>() {
            @Override
            public String name() {
                return ACL_ATTRIBUTE;
            }

            @Override
            public List<AclEntry> value() {
                return List.of(ownerMayDoAnything);
            }
        };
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
