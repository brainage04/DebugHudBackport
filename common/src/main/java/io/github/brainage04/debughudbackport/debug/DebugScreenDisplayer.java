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
}
