package io.github.brainage04.debughudbackport.screen;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.brainage04.debughudbackport.DebugHudBackportClient;
import io.github.brainage04.debughudbackport.debug.DebugEntryCategory;
import io.github.brainage04.debughudbackport.debug.DebugGuiScaleOption;
import io.github.brainage04.debughudbackport.debug.DebugOverlay;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntries;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntryList;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntryStatus;
import io.github.brainage04.debughudbackport.debug.DebugScreenProfile;
import io.github.brainage04.debughudbackport.mixin.KeyboardHandlerAccessor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

/** F3+F6: choose, per entry, whether it is shown always, only in the overlay, or never. */
public final class DebugOptionsScreen extends Screen {
    private static final int HEADER_HEIGHT = 61;
    private static final int FOOTER_HEIGHT = 33;
    private static final int ROW_WIDTH = 350;
    private static final int WARNING_COLOR = 0xDF5050;
    private static final int TITLE_ROW_HEIGHT = 20;
    private static final int HEADER_SPACING = 8;
    private static final int LINE_HEIGHT = 9;
    /** The list separators' two rows (26.4's {@code header_separator} and {@code footer_separator} textures). */
    private static final int SEPARATOR_LIGHT = 0x33FFFFFF;
    private static final int SEPARATOR_DARK = 0xBF000000;
    private static final int UNSELECTED_COLOR = 0xBABABA;
    private static final int OVERLAY_COLOR = 0xFFFF55;
    private static final int DISABLED_NAME_COLOR = 0x808080;
    private static final Component TITLE = new TranslatableComponent("debug.options.title");
    private static final Component WARNING = new TranslatableComponent("debug.options.warning");
    private static final Component SEARCH = new TranslatableComponent("debug.options.search");
    private static final Component NOT_ALLOWED_TOOLTIP = new TranslatableComponent("debug.options.notAllowed.tooltip");
    private static final Component GUI_SCALE = new TranslatableComponent("options.guiScale");
    private static final Component GUI_SCALE_TOOLTIP = new TranslatableComponent("options.debugGuiScale.tooltip");
    private static final int GUI_SCALE_TOOLTIP_WIDTH = 200;

    private final DebugScreenEntryList entries = DebugHudBackportClient.entries();
    private final List<Button> profileButtons = new ArrayList<>();
    private Button guiScaleButton;
    private OptionList optionList;
    private EditBox searchBox;
    /** The header as 26.4's layouts place it, in GUI pixels; see {@link #arrangeHeader()}. */
    private int headerTop;
    private int titleX;
    private int searchX;
    private int warningMidX;
    private List<FormattedText> warningLines = Collections.emptyList();
    @Nullable
    private Component pendingTooltip;

    public DebugOptionsScreen() {
        super(TITLE);
    }

    @Override
    protected void init() {
        profileButtons.clear();
        arrangeHeader();
        String previousSearch = searchBox == null ? "" : searchBox.getValue();
        searchBox = new SearchBox(font, searchX, headerTop, ROW_WIDTH / 3, TITLE_ROW_HEIGHT, SEARCH);
        searchBox.setValue(previousSearch);

        optionList = new OptionList(minecraft, width, height, HEADER_HEIGHT, height - FOOTER_HEIGHT);
        optionList.updateSearch(previousSearch);
        searchBox.setResponder(optionList::updateSearch);
        // Tab order as in 26.4: header (search), list, footer.
        addWidget(searchBox);
        children.add(optionList);

        int footerWidth = 120 + 4 + 120 + 4 + 110 + 4 + 60;
        int x = width / 2 - footerWidth / 2;
        int y = height - FOOTER_HEIGHT + 7;
        addProfileButton(DebugScreenProfile.DEFAULT, x, y);
        addProfileButton(DebugScreenProfile.PERFORMANCE, x + 124, y);
        guiScaleButton = addButton(new Button(x + 248, y, 110, 20, guiScaleMessage(),
                button -> cycleGuiScale(Screen.hasShiftDown())) {
            /** Set while the vanilla button draws its background, so that it leaves the caption to {@link #renderScrollingString}. */
            private boolean drawingBackground;

            @Override
            public Component getMessage() {
                return drawingBackground ? TextComponent.EMPTY : super.getMessage();
            }

            /**
             * Like 26.4's buttons, a caption wider than the button is clipped to it (2 pixels in from
             * each edge) and scrolls back and forth, instead of overflowing it.
             */
            @Override
            public void renderButton(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
                drawingBackground = true;
                try {
                    super.renderButton(poseStack, mouseX, mouseY, partialTick);
                } finally {
                    drawingBackground = false;
                }
                renderScrollingString(poseStack, this.x + 2, this.x + this.width - 2, this.y, this.height, getMessage(),
                        (this.active ? 0xFFFFFF : 0xA0A0A0) | Mth.ceil(this.alpha * 255.0F) << 24);
            }

            /** Like 26.4's cycle buttons: scrolling up goes back, scrolling down forwards. */
            @Override
            public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
                if (delta > 0.0) {
                    cycleGuiScale(true);
                } else if (delta < 0.0) {
                    cycleGuiScale(false);
                }
                return true;
            }
        });
        addButton(new Button(x + 362, y, 60, 20, CommonComponents.GUI_DONE, button -> onClose()));
        setInitialFocus(searchBox);
    }

    /**
     * Places the header the way 26.4's {@code HeaderAndFooterLayout} does. The title row (a third
     * of the list's row width of nothing, the title, the search box a third wide, 8 pixels apart)
     * and the warning are two rows of a column, 8 pixels apart, each centred in it; the column is
     * centred in the header frame. Horizontal offsets truncate, vertical ones round half up, so
     * this is not {@code width / 2 - size / 2}.
     */
    private void arrangeHeader() {
        int thirdOfRow = ROW_WIDTH / 3;
        int titleWidth = font.width(TITLE);
        warningLines = font.split(WARNING, ROW_WIDTH);
        int warningWidth = 0;
        for (FormattedText line : warningLines) {
            warningWidth = Math.max(warningWidth, font.width(line));
        }
        warningWidth = Math.min(ROW_WIDTH, warningWidth);
        int titleRowWidth = thirdOfRow + HEADER_SPACING + titleWidth + HEADER_SPACING + thirdOfRow;
        int columnWidth = Math.max(titleRowWidth, warningWidth);
        int columnHeight = TITLE_ROW_HEIGHT + HEADER_SPACING + warningLines.size() * LINE_HEIGHT;
        int columnLeft = (int) (0.5F * (Math.max(width, columnWidth) - columnWidth));
        headerTop = Math.round(0.5F * (Math.max(HEADER_HEIGHT, columnHeight) - columnHeight));
        int titleRowLeft = columnLeft + (int) (0.5F * (columnWidth - titleRowWidth));
        titleX = titleRowLeft + thirdOfRow + HEADER_SPACING;
        searchX = titleX + titleWidth + HEADER_SPACING;
        warningMidX = columnLeft + (int) (0.5F * (columnWidth - warningWidth)) + warningWidth / 2;
    }

    private void cycleGuiScale(boolean backwards) {
        DebugGuiScaleOption.set(DebugGuiScaleOption.cycle(backwards));
        minecraft.options.save();
        guiScaleButton.setMessage(guiScaleMessage());
    }

    private void addProfileButton(DebugScreenProfile profile, int x, int y) {
        Button button = addButton(new Button(x, y, 120, 20, new TranslatableComponent(profile.translationKey()), pressed -> {
            entries.loadProfile(profile);
            entries.save();
            optionList.refreshEntries();
            for (Button profileButton : profileButtons) {
                profileButton.active = true;
            }
            pressed.active = false;
        }));
        button.active = !entries.isUsingProfile(profile);
        profileButtons.add(button);
    }

    @Override
    public void tick() {
        searchBox.tick();
    }

    /** Re-reads every row's status, after a debug key such as F3+B changed an entry behind the screen's back. */
    public void refreshRows() {
        optionList.refreshEntries();
    }

    @Override
    public void removed() {
        // F3 is usually released while this screen is open, and vanilla only clears its
        // "F3 combination handled" flag on an F3 release with no screen open. Left set, it would
        // swallow the next plain F3 press. If F3 is still held, the release clears it as usual.
        if (!InputConstants.isKeyDown(minecraft.getWindow().getWindow(), GLFW.GLFW_KEY_F3)) {
            ((KeyboardHandlerAccessor) minecraft.keyboardHandler).debughudbackport$setHandledDebugKey(false);
        }
    }

    @Override
    public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
        pendingTooltip = null;
        // As in 26.4, this screen draws the overlay itself, under its background, and the overlay
        // is left out of the usual place over the screen.
        DebugOverlay.render(poseStack);
        renderBackground(poseStack);
        optionList.render(poseStack, mouseX, mouseY, partialTick);

        // The title is a 9-pixel-high string centred (rounded up) in the 20-pixel title row.
        font.drawShadow(poseStack, TITLE, titleX, headerTop + Math.round(0.5F * (TITLE_ROW_HEIGHT - LINE_HEIGHT)), 0xFFFFFF);
        searchBox.render(poseStack, mouseX, mouseY, partialTick);
        int lineY = headerTop + TITLE_ROW_HEIGHT + HEADER_SPACING;
        for (FormattedText line : warningLines) {
            font.drawShadow(poseStack, line, warningMidX - font.width(line) / 2, lineY, WARNING_COLOR);
            lineY += LINE_HEIGHT;
        }

        super.render(poseStack, mouseX, mouseY, partialTick);
        if (pendingTooltip != null) {
            renderTooltip(poseStack, pendingTooltip, mouseX, mouseY);
        } else if (guiScaleButton.isHovered()) {
            renderTooltip(poseStack, font.split(GUI_SCALE_TOOLTIP, GUI_SCALE_TOOLTIP_WIDTH), mouseX, mouseY);
        }
    }

    /** 26.4's debug GUI scale cycle button caption, e.g. "GUI Scale: Auto". */
    private static Component guiScaleMessage() {
        return new TranslatableComponent("options.generic_value", GUI_SCALE, DebugGuiScaleOption.caption(DebugGuiScaleOption.get()));
    }

    /**
     * 26.4's {@code AbstractWidget.renderScrollingString}: a caption that fits is centred in
     * {@code minX..maxX}; a wider one is clipped to it and slides back and forth between its two
     * ends, a round trip taking half a second per pixel of overflow, at least three seconds.
     */
    private void renderScrollingString(PoseStack poseStack, int minX, int maxX, int buttonY, int buttonHeight, Component text, int color) {
        int textWidth = font.width(text);
        float textY = buttonY + (buttonHeight - 8) / 2;
        int available = maxX - minX;
        if (textWidth <= available) {
            font.drawShadow(poseStack, text, (minX + maxX) / 2 - textWidth / 2, textY, color);
            return;
        }
        int overflow = textWidth - available;
        double seconds = Util.getMillis() / 1000.0;
        double period = Math.max(overflow * 0.5, 3.0);
        double position = Math.sin(Math.PI / 2.0 * Math.cos(Math.PI * 2.0 * seconds / period)) / 2.0 + 0.5;
        int offset = (int) Mth.lerp(position, 0.0, overflow);

        Window window = minecraft.getWindow();
        double scale = window.getGuiScale();
        int scissorBottom = Mth.clamp((int) (window.getHeight() - (buttonY + buttonHeight) * scale), 0, window.getHeight());
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor((int) (minX * scale), scissorBottom, Math.max(0, (int) (available * scale)), Math.max(0, (int) (buttonHeight * scale)));
        font.drawShadow(poseStack, text, minX - offset, textY, color);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    private static Component colored(String translationKey, int rgb) {
        MutableComponent component = new TranslatableComponent(translationKey);
        return component.withStyle(Style.EMPTY.withColor(TextColor.fromRgb(rgb)));
    }

    /** 26.4 lays rows out in the row width minus the list's 2-pixel inset on each side. */
    private static int contentWidth(int rowWidth) {
        return rowWidth - 4;
    }

    private final class OptionList extends ContainerObjectSelectionList<AbstractOptionEntry> {
        private static final int ITEM_HEIGHT = 20;
        private static final int SCROLLBAR_WIDTH = 6;

        OptionList(Minecraft minecraft, int width, int height, int top, int bottom) {
            super(minecraft, width, height, top, bottom, ITEM_HEIGHT);
        }

        @Override
        public int getRowWidth() {
            return ROW_WIDTH;
        }

        @Override
        protected int getScrollbarPosition() {
            // 26.4: the row's right edge, the 6-pixel scrollbar's width and 2 pixels.
            return width / 2 - ROW_WIDTH / 2 + ROW_WIDTH + SCROLLBAR_WIDTH + 2;
        }

        /**
         * Like the vanilla list, minus its opaque dirt background, so the world and the debug
         * overlay stay visible behind the screen as in 26.4. Rows are clipped to the list area.
         */
        @Override
        public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
            Window window = minecraft.getWindow();
            double scale = window.getGuiScale();
            // The list area is empty or inverted in very short windows; a negative size is a GL error.
            int scissorBottom = Mth.clamp((int) (window.getHeight() - y1 * scale), 0, window.getHeight());
            int scissorHeight = Math.max(0, Math.min((int) ((y1 - y0) * scale), window.getHeight() - scissorBottom));
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL11.glScissor(0, scissorBottom, window.getWidth(), scissorHeight);
            renderList(poseStack, getRowLeft(), y0 + 4 - (int) getScrollAmount(), mouseX, mouseY, partialTick);
            GL11.glDisable(GL11.GL_SCISSOR_TEST);

            // 26.4's header and footer separators, outside the list: a light row, then a dark one.
            GuiComponent.fill(poseStack, 0, y0 - 2, width, y0 - 1, SEPARATOR_LIGHT);
            GuiComponent.fill(poseStack, 0, y0 - 1, width, y0, SEPARATOR_DARK);
            GuiComponent.fill(poseStack, 0, y1, width, y1 + 1, SEPARATOR_DARK);
            GuiComponent.fill(poseStack, 0, y1 + 1, width, y1 + 2, SEPARATOR_LIGHT);

            int maxScroll = Math.max(0, getMaxPosition() - (y1 - y0 - 4));
            if (maxScroll > 0) {
                int left = getScrollbarPosition();
                int right = left + 6;
                int thumbHeight = Mth.clamp((y1 - y0) * (y1 - y0) / (getMaxPosition() + 4), 32, y1 - y0 - 8);
                int thumbTop = Math.max(y0, (int) getScrollAmount() * (y1 - y0 - thumbHeight) / maxScroll + y0);
                GuiComponent.fill(poseStack, left, y0, right, y1, 0xFF000000);
                GuiComponent.fill(poseStack, left, thumbTop, right, thumbTop + thumbHeight, 0xFF808080);
                GuiComponent.fill(poseStack, left, thumbTop, right - 1, thumbTop + thumbHeight - 1, 0xFFC0C0C0);
            }
        }

        void refreshEntries() {
            for (AbstractOptionEntry entry : children()) {
                entry.refreshEntry();
            }
        }

        void updateSearch(String value) {
            clearEntries();
            // The focused row is gone; Tab would otherwise resume on its hidden buttons.
            setFocused(null);
            // As 26.4: by category (screen text, then renderers), then by id, each heading once.
            DebugEntryCategory currentCategory = null;
            for (DebugEntryCategory category : DebugEntryCategory.values()) {
                for (Map.Entry<ResourceLocation, DebugScreenEntry> entry : DebugScreenEntries.allEntries().entrySet()) {
                    if (entry.getValue().category() == category && entry.getKey().getPath().contains(value)) {
                        if (category != currentCategory) {
                            addEntry(new CategoryEntry(category));
                            currentCategory = category;
                        }
                        addEntry(new OptionEntry(entry.getKey(), entry.getValue()));
                    }
                }
            }
            setScrollAmount(getScrollAmount());
        }
    }

    private abstract static class AbstractOptionEntry extends ContainerObjectSelectionList.Entry<AbstractOptionEntry> {
        abstract void refreshEntry();
    }

    /**
     * The category heading; like 26.4's FocusableTextWidget it takes keyboard focus. Focus is read
     * from the list and screen, which 1.16.1 updates on clicks without notifying the old child.
     */
    private final class CategoryEntry extends AbstractOptionEntry {
        private static final int PADDING = 4;

        private final Component label;

        CategoryEntry(DebugEntryCategory category) {
            label = new TranslatableComponent(category.translationKey()).withStyle(ChatFormatting.BOLD, ChatFormatting.UNDERLINE);
        }

        private boolean hasKeyboardFocus() {
            return optionList.getFocused() == this && DebugOptionsScreen.this.getFocused() == optionList;
        }

        @Override
        public void render(
                PoseStack poseStack, int index, int top, int left, int rowWidth, int rowHeight,
                int mouseX, int mouseY, boolean hovered, float partialTick) {
            Font font = DebugOptionsScreen.this.font;
            int width = font.width(label) + PADDING * 2;
            int height = 9 + PADDING * 2;
            int x = left + contentWidth(rowWidth) / 2 - width / 2;
            int y = top + rowHeight / 2 - height / 2;
            if (hasKeyboardFocus()) {
                GuiComponent.fill(poseStack, x + 1, y, x + width, y + height, 0xFF000000);
                GuiComponent.fill(poseStack, x, y, x + width, y + 1, 0xFFFFFFFF);
                GuiComponent.fill(poseStack, x, y + height - 1, x + width, y + height, 0xFFFFFFFF);
                GuiComponent.fill(poseStack, x, y, x + 1, y + height, 0xFFFFFFFF);
                GuiComponent.fill(poseStack, x + width - 1, y, x + width, y + height, 0xFFFFFFFF);
            }
            font.drawShadow(poseStack, label, x + PADDING, y + PADDING, 0xFFFFFF);
        }

        @Override
        public boolean changeFocus(boolean forward) {
            // Take focus when arriving from elsewhere; pass it on when Tab is pressed on the heading.
            return !hasKeyboardFocus();
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return Collections.emptyList();
        }

        @Override
        void refreshEntry() {}
    }

    private final class OptionEntry extends AbstractOptionEntry {
        private static final int BUTTON_WIDTH = 60;
        private static final int BUTTON_HEIGHT = 16;

        private final ResourceLocation id;
        private final String name;
        private final boolean allowed;
        private final Button always;
        private final Button overlay;
        private final Button never;
        private final List<Button> buttons;

        OptionEntry(ResourceLocation id, DebugScreenEntry entry) {
            this.id = id;
            this.allowed = entry.isAllowed(minecraft.showOnlyReducedInfo());
            this.name = allowed ? id.getPath() : ChatFormatting.ITALIC + id.getPath();
            this.always = new CompactButton(0, 0, BUTTON_WIDTH, BUTTON_HEIGHT, colored("debug.entry.always", UNSELECTED_COLOR),
                    button -> setStatus(DebugScreenEntryStatus.ALWAYS_ON));
            this.overlay = new CompactButton(0, 0, BUTTON_WIDTH, BUTTON_HEIGHT, colored("debug.entry.overlay", UNSELECTED_COLOR),
                    button -> setStatus(DebugScreenEntryStatus.IN_OVERLAY));
            this.never = new CompactButton(0, 0, BUTTON_WIDTH, BUTTON_HEIGHT, colored("options.off", UNSELECTED_COLOR),
                    button -> setStatus(DebugScreenEntryStatus.NEVER));
            this.buttons = Arrays.asList(never, overlay, always);
            refreshEntry();
        }

        private void setStatus(DebugScreenEntryStatus status) {
            entries.setStatus(id, status);
            for (Button profileButton : profileButtons) {
                profileButton.active = true;
            }
            refreshEntry();
        }

        @Override
        void refreshEntry() {
            DebugScreenEntryStatus status = entries.getStatus(id);
            update(always, status == DebugScreenEntryStatus.ALWAYS_ON, "debug.entry.always", WARNING_COLOR);
            update(overlay, status == DebugScreenEntryStatus.IN_OVERLAY, "debug.entry.overlay", OVERLAY_COLOR);
            update(never, status == DebugScreenEntryStatus.NEVER, "options.off", 0xFFFFFF);
        }

        /** The selected button is inactive and coloured, like 26.4's cycle buttons. */
        private void update(Button button, boolean selected, String translationKey, int selectedColor) {
            button.active = !selected;
            button.setMessage(colored(translationKey, selected ? selectedColor : UNSELECTED_COLOR));
        }

        @Override
        public void render(
                PoseStack poseStack, int index, int top, int left, int rowWidth, int rowHeight,
                int mouseX, int mouseY, boolean hovered, float partialTick) {
            Font font = DebugOptionsScreen.this.font;
            font.drawShadow(poseStack, name, left, top + 5, allowed ? 0xFFFFFF : DISABLED_NAME_COLOR);
            int buttonsStartX = left + contentWidth(rowWidth) - BUTTON_WIDTH * 3;
            if (!allowed && hovered && mouseX < buttonsStartX) {
                pendingTooltip = NOT_ALLOWED_TOOLTIP;
            }
            int x = buttonsStartX;
            for (Button button : buttons) {
                button.x = x;
                button.y = top;
                button.render(poseStack, mouseX, mouseY, partialTick);
                x += BUTTON_WIDTH;
            }
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return buttons;
        }
    }
}
