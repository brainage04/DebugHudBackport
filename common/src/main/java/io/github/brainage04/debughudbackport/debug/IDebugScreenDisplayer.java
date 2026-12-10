package io.github.brainage04.debughudbackport.debug;

import java.util.Collection;
import java.util.function.Consumer;

public interface IDebugScreenDisplayer {
    void addPriorityLine(String line);

    void addToGroup(DebugGroup group, Collection<String> lines);

    void addToGroup(DebugGroup group, String line);

    void addFactToGroup(DebugGroup group, String name, Consumer<DebugFact> builder);

    default boolean vanillaShows(final VanillaLines.EnumLine line) {
        return true;
    }
}
