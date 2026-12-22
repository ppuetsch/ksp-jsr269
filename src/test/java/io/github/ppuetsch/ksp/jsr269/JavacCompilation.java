package io.github.ppuetsch.ksp.jsr269;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.URI;
import java.util.List;
import javax.annotation.processing.Processor;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;

/**
 * Runs an annotation processor in {@code javac} on a Java source, as the reference for what the bridge answers.
 */
final class JavacCompilation {

    private JavacCompilation() {}

    static void runProcessor(String source, Processor processor) {
        final var diagnostics = new DiagnosticCollector<JavaFileObject>();
        final var task = ToolProvider.getSystemJavaCompiler()
                .getTask(null, null, diagnostics, List.of("-proc:only"), null, List.of(new SourceInMemory(source)));
        task.setProcessors(List.of(processor));
        final boolean successful = task.call();
        assertEquals(true, successful, () -> diagnostics.getDiagnostics().toString());
    }

    private static final class SourceInMemory extends SimpleJavaFileObject {

        private final String content;

        SourceInMemory(String content) {
            super(URI.create("string:///demo/Sources.java"), Kind.SOURCE);
            this.content = content;
        }

        @Override
        public CharSequence getCharContent(boolean ignoreEncodingErrors) {
            return content;
        }
    }
}
