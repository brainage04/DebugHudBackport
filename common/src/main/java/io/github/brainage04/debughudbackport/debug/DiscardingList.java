package io.github.brainage04.debughudbackport.debug;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class DiscardingList extends ArrayList<String> {
    private static final long serialVersionUID = 1L;

    private final List<String> added = new ArrayList<>();

    public List<String> added() {
        return this.added;
    }

    @Override
    public boolean add(final String line) {
        return this.added.add(line);
    }

    @Override
    public void add(final int index, final String line) {
        this.added.add(line);
    }

    @Override
    public boolean addAll(final Collection<? extends String> lines) {
        return this.added.addAll(lines);
    }
}
