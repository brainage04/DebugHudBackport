package io.github.brainage04.debughudbackport.debug;

/** The headings of 26.4's Debug Options screen, in the order they are listed. */
public enum EnumDebugEntryCategory {
    SCREEN_TEXT("debug.options.category.text"),
    RENDERER("debug.options.category.renderer");

    private final String translationKey;

    EnumDebugEntryCategory(final String translationKey) {
        this.translationKey = translationKey;
    }

    public String translationKey() {
        return this.translationKey;
    }
}
