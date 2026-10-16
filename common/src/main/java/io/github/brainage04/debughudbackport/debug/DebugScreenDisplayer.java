package io.github.brainage04.debughudbackport.debug;

import java.util.Collection;
import java.util.function.Consumer;

/** Receives what each entry wants shown this frame. */
public interface DebugScreenDisplayer {
    /** Adds a titleless line at the top of the screen, alternating between the two columns. */
    void addPriorityLine(String line);

    void addToGroup(DebugGroup group, Collection<String> lines);

    void addToGroup(DebugGroup group, String line);

    void addFactToGroup(DebugGroup group, String name, Consumer<DebugFact> builder);

    /**
     * Whether vanilla's F3 lists have the line of this kind, for an entry to print the fact that
     * line carries only if so ({@link VanillaLines#classify}). Always true where there are no such
     * lists: the full edition.
     */
    default boolean vanillaShows(VanillaLines.Line line) {
        return true;
    }
}
