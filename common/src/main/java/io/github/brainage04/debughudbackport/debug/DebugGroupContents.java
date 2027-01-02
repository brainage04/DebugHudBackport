package io.github.brainage04.debughudbackport.debug;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.network.chat.Component;

public final class DebugGroupContents {
    private static final int LINE_HEIGHT = 9;
    static final int MARGIN = 3;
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

    public DebugGroupContents(final DebugGroup group) {
        this.group = group;
    }

    public DebugGroup group() {
        return this.group;
    }

    public List<String> lines() {
        return this.lines;
    }

    public void addFact(final String name, final Component value) {
        this.factNames.add(name);
        this.factValues.add(value);
    }

    public boolean isEmpty() {
        return this.lines.isEmpty() && this.factNames.isEmpty();
    }

    public int width(final Font font) {
        int fullWidth = 0;
        for (String line : this.lines) {
            fullWidth = Math.max(fullWidth, font.width(line));
        }
        fullWidth = Math.max(fullWidth, font.width(this.group.title()) + TITLE_LEFT_PADDING);
        final int factNameWidth = this.factNameWidth(font);
        for (Component value : this.factValues) {
            fullWidth =
                    Math.max(
                            fullWidth, factNameWidth + FACT_NAME_VALUE_PADDING + font.width(value));
        }
        return fullWidth;
    }

    public int height(final Font font) {
        int fullHeight = (this.lines.size() + this.factNames.size()) * LINE_HEIGHT;
        if (!this.factNames.isEmpty() && !this.lines.isEmpty()) {
            fullHeight += FACTS_LINES_GAP;
        }
        if (font.width(this.group.title()) > 0) {
            fullHeight += LINE_HEIGHT;
        }
        return fullHeight;
    }

    private int factNameWidth(final Font font) {
        int factNameWidth = 0;
        for (String name : this.factNames) {
            factNameWidth = Math.max(factNameWidth, font.width(name));
        }
        return factNameWidth;
    }

    public int render(
            final PoseStack poseStack,
            final int top,
            final Font font,
            final DebugColumn.EnumSide side,
            final int scaledScreenWidth) {
        final int fullWidth = this.width(font);
        final int fullHeight = this.height(font);
        final int titleWidth = font.width(this.group.title());
        final int factNameWidth = this.factNameWidth(font);

        final int left =
                side == DebugColumn.EnumSide.LEFT ? MARGIN : scaledScreenWidth - MARGIN - fullWidth;
        int y = top;
        if (titleWidth > 0) {
            GuiComponent.fill(
                    poseStack,
                    left - 1,
                    top - 1,
                    left + fullWidth + 1,
                    top + LINE_HEIGHT - 1,
                    TITLE_BACKGROUND);
            font.draw(poseStack, this.group.title(), left + TITLE_LEFT_PADDING, top, TITLE_COLOR);
            y = top + LINE_HEIGHT;
        }

        GuiComponent.fill(
                poseStack, left - 1, y - 1, left + fullWidth + 1, top + fullHeight + 1, BACKGROUND);

        for (int i = 0; i < this.factNames.size(); i++) {
            final String name = this.factNames.get(i);
            font.draw(
                    poseStack, name + ":", left + factNameWidth - font.width(name), y, TEXT_COLOR);
            font.draw(
                    poseStack,
                    this.factValues.get(i),
                    left + factNameWidth + FACT_NAME_VALUE_PADDING,
                    y,
                    FILLER_COLOR);
            y += LINE_HEIGHT;
        }

        if (!this.factNames.isEmpty() && !this.lines.isEmpty()) {
            y += FACTS_LINES_GAP;
        }

        for (String line : this.lines) {
            if (!line.isEmpty()) {
                font.draw(poseStack, line, left, y, TEXT_COLOR);
            }
            y += LINE_HEIGHT;
        }

        if (this.group.hasAccentColor()) {
            final int accent = 0xFF000000 | this.group.accentColor();
            if (side == DebugColumn.EnumSide.LEFT) {
                GuiComponent.fill(poseStack, 0, top - 1, 1, top + fullHeight + 1, accent);
            } else {
                GuiComponent.fill(
                        poseStack,
                        scaledScreenWidth - 1,
                        top - 1,
                        scaledScreenWidth,
                        top + fullHeight + 1,
                        accent);
            }
        }

        return fullHeight;
    }
}
