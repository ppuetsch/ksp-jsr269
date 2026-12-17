package io.github.ppuetsch.ksp.jsr269.gradle;

import java.util.List;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.tasks.Input;
import org.gradle.process.CommandLineArgumentProvider;

/** The KSP option with the annotations the allopen plugin opens classes for, omitted when there are none. */
public abstract class AllOpenAnnotationsArgument implements CommandLineArgumentProvider {

    static final String OPTION = "jsr269.allOpenAnnotations";

    /** Creates the argument; Gradle does, to inject the property. */
    public AllOpenAnnotationsArgument() {}

    /**
     * The fully qualified names of the annotations.
     *
     * @return the annotations, none if the allopen plugin is not applied
     */
    @Input
    public abstract ListProperty<String> getAnnotations();

    @Override
    public Iterable<String> asArguments() {
        final var annotations = getAnnotations().get();
        return annotations.isEmpty() ? List.of() : List.of(OPTION + "=" + String.join(",", annotations));
    }
}
