package io.github.brainage04.debughudbackport.debug;

import org.jetbrains.annotations.Nullable;

public final class DebugGroup {

    private static final int RGB_MASK = 0xFFFFFF;
    private final String title;
    private final int accentColor;
    @Nullable private final DebugColumn.EnumSide preferredColumn;

    private DebugGroup(
            final String title,
            final int accentColor,
            @Nullable final DebugColumn.EnumSide preferredColumn) {
        this.title = title;
        this.accentColor = accentColor;
        this.preferredColumn = preferredColumn;
    }

    public String title() {
        return this.title;
    }

    public boolean hasAccentColor() {
        return this.accentColor >= 0;
    }

    public int accentColor() {
        return this.accentColor;
    }

    @Nullable
    public DebugColumn.EnumSide preferredColumn() {
        return this.preferredColumn;
    }

    public static Builder titleless() {
        return titled("");
    }

    public static Builder titled(final String title) {
        return new Builder(title);
    }

    public static final class Builder {
        private final String title;
        private int accentColor = -1;
        @Nullable private DebugColumn.EnumSide preferredColumn;

        private Builder(final String title) {
            this.title = title;
        }

        public Builder withAccentColor(final int rgb) {
            this.accentColor = rgb & RGB_MASK;
            return this;
        }

        public Builder withPreferredColumn(final DebugColumn.EnumSide column) {
            this.preferredColumn = column;
            return this;
        }

        public DebugGroup build() {
            return new DebugGroup(this.title, this.accentColor, this.preferredColumn);
        }
    }
}
