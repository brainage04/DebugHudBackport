package io.github.brainage04.debughudbackport.debug;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.network.chat.Component;

/** The lines and facts one group collected this frame, and how they are drawn. */
public final class DebugGroupContents {
    private static final int LINE_HEIGHT = 9;
    private static final int MARGIN = 3;
    private static final int TITLE_LEFT_PADDING = 3;
    private static final int FACT_NAME_VALUE_PADDING = 5;
    private static final int FACTS_LINES_GAP = 2;
    private static final int TITLE_BACKGROUND = 0x90303030;
    private static final int BACKGROUND = 0x90505050;
    private static final int TEXT_COLOR = 0xFFE0E0E0;
    private static final int FILLER_COLOR = 0xFFD0D0D0;
    private static final int TITLE_COLOR = 0xFFFFFFFF;

    private final DebugGroup group;
    private final List<String> lines = new ArrayList<>();
    private final List<String> factNames = new ArrayList<>();
    private final List<Component> factValues = new ArrayList<>();

    public DebugGroupContents(DebugGroup group) {
        this.group = group;
    }

    public DebugGroup group() {
        return group;
    }

    public List<String> lines() {
        return lines;
    }

    public void addFact(String name, Component value) {
        factNames.add(name);
        factValues.add(value);
    }

    public boolean isEmpty() {
        return lines.isEmpty() && factNames.isEmpty();
    }

    /** The group's width, from its title, lines and facts. */
    public int width(Font font) {
        int fullWidth = 0;
        for (String line : lines) {
            fullWidth = Math.max(fullWidth, font.width(line));
        }
        fullWidth = Math.max(fullWidth, font.width(group.title()) + TITLE_LEFT_PADDING);
        int factNameWidth = factNameWidth(font);
        for (Component value : factValues) {
            fullWidth = Math.max(fullWidth, factNameWidth + FACT_NAME_VALUE_PADDING + font.width(value));
        }
        return fullWidth;
    }

    /** The height the group occupies, title included. */
    public int height(Font font) {
        int fullHeight = (lines.size() + factNames.size()) * LINE_HEIGHT;
        if (font.width(group.title()) > 0) {
            fullHeight += LINE_HEIGHT;
        }
        return fullHeight;
    }

    private int factNameWidth(Font font) {
        int factNameWidth = 0;
        for (String name : factNames) {
            factNameWidth = Math.max(factNameWidth, font.width(name));
        }
        return factNameWidth;
    }

    /** Draws the group with its top edge at {@code top} and returns the height it occupies. */
    public int render(PoseStack poseStack, int top, Font font, DebugColumn.Side side, int scaledScreenWidth) {
        int fullWidth = width(font);
        int fullHeight = height(font);
        int titleWidth = font.width(group.title());
        int factNameWidth = factNameWidth(font);

        int left = side == DebugColumn.Side.LEFT ? MARGIN : scaledScreenWidth - MARGIN - fullWidth;
        int y = top;
        if (titleWidth > 0) {
            GuiComponent.fill(poseStack, left - 1, top - 1, left + fullWidth + 1, top + LINE_HEIGHT - 1, TITLE_BACKGROUND);
            font.draw(poseStack, group.title(), left + TITLE_LEFT_PADDING, top, TITLE_COLOR);
            y = top + LINE_HEIGHT;
        }

        GuiComponent.fill(poseStack, left - 1, y - 1, left + fullWidth + 1, top + fullHeight + 1, BACKGROUND);

        for (int i = 0; i < factNames.size(); i++) {
            String name = factNames.get(i);
            font.draw(poseStack, name + ":", left + factNameWidth - font.width(name), y, TEXT_COLOR);
            font.draw(poseStack, factValues.get(i), left + factNameWidth + FACT_NAME_VALUE_PADDING, y, FILLER_COLOR);
            y += LINE_HEIGHT;
        }

        if (!factNames.isEmpty() && !lines.isEmpty()) {
            y += FACTS_LINES_GAP;
        }

        for (String line : lines) {
            if (!line.isEmpty()) {
                font.draw(poseStack, line, left, y, TEXT_COLOR);
            }
            y += LINE_HEIGHT;
        }

        if (group.hasAccentColor()) {
            int accent = 0xFF000000 | group.accentColor();
            if (side == DebugColumn.Side.LEFT) {
                GuiComponent.fill(poseStack, 0, top - 1, 1, top + fullHeight + 1, accent);
            } else {
                GuiComponent.fill(poseStack, scaledScreenWidth - 1, top - 1, scaledScreenWidth, top + fullHeight + 1, accent);
            }
        }

        return fullHeight;
    }
}
