package io.github.ppuetsch.ksp.jsr269;

import com.google.devtools.ksp.processing.CodeGenerator;
import com.google.devtools.ksp.processing.Dependencies;
import com.google.devtools.ksp.symbol.KSClassDeclaration;
import com.google.devtools.ksp.symbol.KSFile;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Supplier;
import javax.annotation.processing.Filer;
import javax.annotation.processing.FilerException;
import javax.lang.model.element.Element;
import javax.lang.model.element.TypeElement;
import javax.tools.FileObject;
import javax.tools.JavaFileManager;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import org.jspecify.annotations.Nullable;

/**
 * Routes generated sources and resources to KSP's {@link CodeGenerator}.
 * <p>
 * Every processor gets a filer of its own, which registers the generated files with KSP according to the
 * processor's {@link IncrementalCategory}. The names of the generated files are shared among them: no two
 * processors may create the same file, as with {@code javac}. Reading resources is not supported; the
 * processor then falls back to the class path.
 */
final class KspFiler implements Filer {

    private final CodeGenerator codeGenerator;
    private final Set<String> createdFiles;
    private final Supplier<IncrementalCategory> incrementalCategory;

    private KspFiler(
            CodeGenerator codeGenerator, Set<String> createdFiles, Supplier<IncrementalCategory> incrementalCategory) {
        this.codeGenerator = codeGenerator;
        this.createdFiles = createdFiles;
        this.incrementalCategory = incrementalCategory;
    }

    /**
     * The filer for code that is not one of the processors; what it generates is processed again on every
     * change.
     */
    static KspFiler nonIncremental(CodeGenerator codeGenerator) {
        return new KspFiler(codeGenerator, new HashSet<>(), () -> IncrementalCategory.NON_INCREMENTAL);
    }

    /**
     * @param incrementalCategory asked when a file is created, so a dynamic processor can decide during its
     *     initialization
     */
    KspFiler forProcessor(Supplier<IncrementalCategory> incrementalCategory) {
        return new KspFiler(codeGenerator, createdFiles, incrementalCategory);
    }

    @Override
    public JavaFileObject createSourceFile(CharSequence name, Element... originatingElements) throws IOException {
        final var qualifiedName = withoutModulePrefix(name.toString());
        registerNewFile(qualifiedName + ".java");
        final int lastDot = qualifiedName.lastIndexOf('.');
        final var packageName = lastDot < 0 ? "" : qualifiedName.substring(0, lastDot);
        final var simpleName = qualifiedName.substring(lastDot + 1);
        final var dependencies = dependencies(originatingElements);
        return new GeneratedFile(
                URI.create("ksp:///" + qualifiedName.replace('.', '/') + ".java"),
                JavaFileObject.Kind.SOURCE,
                () -> codeGenerator.createNewFile(dependencies, packageName, simpleName, "java"));
    }

    /**
     * Creates a file a processor wrote past the filer, depending on all sources, because nothing tells which it was
     * generated from.
     */
    void createWrittenFile(String path, byte[] content) throws IOException {
        registerNewFile(path);
        final int lastDot = path.lastIndexOf('.');
        final boolean hasExtension = lastDot > path.lastIndexOf('/');
        final var pathWithoutExtension = hasExtension ? path.substring(0, lastDot) : path;
        final var extension = hasExtension ? path.substring(lastDot + 1) : "";
        final var dependencies = IncrementalCategory.NON_INCREMENTAL.dependencies(Set.of());
        try (var output = codeGenerator.createNewFileByPath(dependencies, pathWithoutExtension, extension)) {
            output.write(content);
        }
    }

    @Override
    public JavaFileObject createClassFile(CharSequence name, Element... originatingElements) throws IOException {
        throw new FilerException("Generating class files is not supported with KSP: " + name);
    }

    @Override
    public FileObject createResource(
            JavaFileManager.Location location,
            CharSequence moduleAndPackage,
            CharSequence relativeName,
            Element... originatingElements)
            throws IOException {
        final var packageName = withoutModulePrefix(moduleAndPackage.toString());
        final var path =
                packageName.isEmpty() ? relativeName.toString() : packageName.replace('.', '/') + '/' + relativeName;
        registerNewFile(path);
        final var dependencies = dependencies(originatingElements);
        final int lastDot = path.lastIndexOf('.');
        final boolean hasExtension = lastDot > path.lastIndexOf('/');
        final var pathWithoutExtension = hasExtension ? path.substring(0, lastDot) : path;
        final var extension = hasExtension ? path.substring(lastDot + 1) : "";
        return new GeneratedFile(
                URI.create("ksp:///" + path),
                JavaFileObject.Kind.OTHER,
                () -> codeGenerator.createNewFileByPath(dependencies, pathWithoutExtension, extension));
    }

    @Override
    public FileObject getResource(
            JavaFileManager.Location location, CharSequence moduleAndPackage, CharSequence relativeName)
            throws IOException {
        throw new FileNotFoundException("Reading resources is not supported with KSP: " + relativeName);
    }

    private void registerNewFile(String path) throws FilerException {
        if (!createdFiles.add(path)) {
            throw new FilerException("Attempt to recreate a file: " + path);
        }
    }

    private static String withoutModulePrefix(String name) {
        final int slash = name.indexOf('/');
        return slash < 0 ? name : name.substring(slash + 1);
    }

    private Dependencies dependencies(Element... originatingElements) {
        final var originatingFiles = new LinkedHashSet<KSFile>();
        for (var element : originatingElements) {
            final var file = containingFile(element);
            if (file != null) {
                originatingFiles.add(file);
            }
        }
        return incrementalCategory.get().dependencies(originatingFiles);
    }

    private static @Nullable KSFile containingFile(Element element) {
        @Nullable Element current = element;
        while (current != null && !(current instanceof TypeElement)) {
            current = current.getEnclosingElement();
        }
        return current instanceof KspTypeElement type && type.node() instanceof KSClassDeclaration declaration
                ? declaration.getContainingFile()
                : null;
    }

    private static final class GeneratedFile extends SimpleJavaFileObject {

        private final Supplier<OutputStream> output;

        GeneratedFile(URI uri, Kind kind, Supplier<OutputStream> output) {
            super(uri, kind);
            this.output = output;
        }

        @Override
        public OutputStream openOutputStream() {
            return output.get();
        }

        @Override
        public Writer openWriter() {
            return new OutputStreamWriter(openOutputStream(), StandardCharsets.UTF_8);
        }
    }
}
