package io.github.brainage04.debughudbackport.debug;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.TextComponent;
import org.junit.jupiter.api.Test;

final class DebugLayoutTest {

    private static Font testFont() {
        return new Font(ignored -> null) {
            @Override
            public int width(final String string) {
                return string.length() * 6;
            }
        };
    }

    @Test
    void groupHeightIncludesFactsToLinesGap() {
        final DebugGroupContents contents = new DebugGroupContents(DebugGroups.MISC);
        contents.addFact("Name", new TextComponent("Value"));
        contents.lines().add("line");
        assertEquals(20, contents.height(testFont()));
    }

    @Test
    void groupWithoutFactsDoesNotAddGap() {
        final DebugGroupContents contents = new DebugGroupContents(DebugGroups.MISC);
        contents.lines().add("line");
        assertEquals(9, contents.height(testFont()));
    }

    @Test
    void columnMeasurementAndClear() {
        final DebugGroupContents contents = new DebugGroupContents(DebugGroups.MISC);
        contents.lines().add("line");
        final DebugColumn column =
                DebugColumn.measuring(new DebugColumn(DebugColumn.EnumSide.LEFT));
        column.add(contents, null, testFont(), 400);
        assertTrue(column.overlaps(0, 10, 10, 11));
        column.clear();
        assertFalse(column.overlaps(0, 0, 10, 100));
        assertEquals(2, column.getHeightSoFar());
    }

    @Test
    void plainColumnOverlapsIsFalse() {
        assertFalse(new DebugColumn(DebugColumn.EnumSide.LEFT).overlaps(0, 0, 100, 100));
    }

    @Test
    void measuringColumnRetainsCurrentFrameGroups() {
        final DebugColumn source = new DebugColumn(DebugColumn.EnumSide.LEFT);
        source.newFrame();
        final DebugGroupContents contents = new DebugGroupContents(DebugGroups.POSITION);
        contents.lines().add("line");
        source.add(contents, null, testFont(), 400);
        final DebugColumn measured = DebugColumn.measuring(source);
        assertTrue(measured.getPreviousGroups().contains(DebugGroups.POSITION));
    }

    @Test
    void columnsKeepTheirGap() {
        assertFalse(DebugScreenRenderer.columnsCollide(100, 100, 212));
        assertTrue(DebugScreenRenderer.columnsCollide(100, 100, 211));
        assertTrue(DebugScreenRenderer.columnsCollide(200, 0, 203));
        assertFalse(DebugScreenRenderer.columnsCollide(200, 0, 204));
        assertTrue(DebugScreenRenderer.columnsCollide(0, 200, 203));
        assertFalse(DebugScreenRenderer.columnsCollide(0, 200, 204));
        assertFalse(DebugScreenRenderer.columnsCollide(0, 0, 10));
    }
}
