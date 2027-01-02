package io.github.brainage04.debughudbackport.debug;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class DebugGuiScaleOptionTest {

    @Test
    void parsesValidScale() {
        DebugGuiScaleOption.load("3");
        assertEquals(3, DebugGuiScaleOption.get());
        DebugGuiScaleOption.load(" 2 ");
        assertEquals(2, DebugGuiScaleOption.get());
    }

    @Test
    void clampsNegativeScaleToUnchanged() {
        DebugGuiScaleOption.load("-5");
        assertEquals(DebugOverlayScale.UNCHANGED, DebugGuiScaleOption.get());
    }

    @Test
    void invalidValuesFallBackToAuto() {
        final String[] invalid = {null, "", "auto", "999999999999999999999"};
        for (final String value : invalid) {
            DebugGuiScaleOption.load(value);
            assertEquals(DebugOverlayScale.AUTO, DebugGuiScaleOption.get(), String.valueOf(value));
        }
    }
}
