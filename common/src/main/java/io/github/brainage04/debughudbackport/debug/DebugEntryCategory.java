package io.github.brainage04.debughudbackport.debug;

/** The headings of 26.4's Debug Options screen, in the order they are listed. */
public enum DebugEntryCategory {
    SCREEN_TEXT("debug.options.category.text"),
    RENDERER("debug.options.category.renderer");

    private final String translationKey;

    DebugEntryCategory(String translationKey) {
        this.translationKey = translationKey;
    }

    public String translationKey() {
        return translationKey;
    }
}
