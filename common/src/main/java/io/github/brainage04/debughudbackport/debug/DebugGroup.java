package io.github.brainage04.debughudbackport.debug;

import javax.annotation.Nullable;

/** A titled box on the debug screen, with an optional accent stripe and preferred column. */
public final class DebugGroup {
    private final String title;
    /** RGB without alpha, or -1 for none. */
    private final int accentColor;
    @Nullable
    private final DebugColumn.Side preferredColumn;

    private DebugGroup(String title, int accentColor, @Nullable DebugColumn.Side preferredColumn) {
        this.title = title;
        this.accentColor = accentColor;
        this.preferredColumn = preferredColumn;
    }

    public String title() {
        return title;
    }

    public boolean hasAccentColor() {
        return accentColor >= 0;
    }

    public int accentColor() {
        return accentColor;
    }

    @Nullable
    public DebugColumn.Side preferredColumn() {
        return preferredColumn;
    }

    public static Builder titleless() {
        return titled("");
    }

    public static Builder titled(String title) {
        return new Builder(title);
    }

    public static final class Builder {
        private final String title;
        private int accentColor = -1;
        @Nullable
        private DebugColumn.Side preferredColumn;

        private Builder(String title) {
            this.title = title;
        }

        public Builder withAccentColor(int rgb) {
            this.accentColor = rgb & 0xFFFFFF;
            return this;
        }

        public Builder withPreferredColumn(DebugColumn.Side column) {
            this.preferredColumn = column;
            return this;
        }

        public DebugGroup build() {
            return new DebugGroup(title, accentColor, preferredColumn);
        }
    }
}
