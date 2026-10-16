package io.github.brainage04.debughudbackport.debug;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Stands in for one of vanilla's F3 text lists while the {@link InfoParity#VANILLA} layout runs
 * vanilla's draw methods only to read the list: it holds nothing, so those methods (and any mod
 * that draws the list itself) find no line to draw, and what is added to it afterwards is kept
 * apart in {@link #added()}.
 */
public final class DiscardingList extends ArrayList<String> {
    private static final long serialVersionUID = 1L;

    private final List<String> added = new ArrayList<>();

    /** The lines added after the real list was swapped out, in order. */
    public List<String> added() {
        return added;
    }

    @Override
    public boolean add(String line) {
        return added.add(line);
    }

    @Override
    public void add(int index, String line) {
        added.add(line);
    }

    @Override
    public boolean addAll(Collection<? extends String> lines) {
        return added.addAll(lines);
    }
}
