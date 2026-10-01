package io.github.brainage04.debughudbackport.debug;

/** How much an entry shows, for entries whose 26.4 port shows more than 1.16.1's F3 screen. */
public enum InfoParity {
    /** Everything the 26.4 port shows. */
    MODERN,
    /**
     * Only what vanilla 1.16.1's F3 screen shows, in its precision. Entries in this mode expect
     * the renderer's {@link InfoParity#VANILLA} chunk cache (see {@link DebugScreenRenderer}).
     */
    VANILLA
}
