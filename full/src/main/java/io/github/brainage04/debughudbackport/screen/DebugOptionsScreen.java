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

public final class DebugOptionsScreen extends Screen {
    private static final int HEADER_HEIGHT = 61;
    private static final int FOOTER_HEIGHT = 33;
    private static final int FOOTER_HEIGHT_TWO_ROWS = 57;
    private static final int ROW_WIDTH = 350;
    // Vanilla's own footer: LinearLayout.horizontal().spacing(4) and Done at width(60)
    // (26.3 DebugOptionsScreen.java:70, 76).
    private static final int FOOTER_GAP = 4;
    private static final int DONE_WIDTH = 60;
    private static final int PROFILE_BUTTON_PADDING = 12;
    // The caption is drawn in the player's language, 2 px inside each edge of its button. 87 leaves the en_us
    // "GUI Scale: Auto" label (75 px) about 6 px each side. Longer captions scroll, as vanilla's do (26.3
    // AbstractButton.java:39-41). .gridlines/check-labels.py fails if the en_us caption would scroll.
    // At 87, 35 of 122 languages take a second footer row. Vanilla's 110 (26.3 DebugOptionsScreen.java:74) would
    // make it 85.
    private static final int GUI_SCALE_MIN_WIDTH = 87;
    private static final int WARNING_COLOR = 0xDF5050;
    private static final int TITLE_ROW_HEIGHT = 20;
    private static final int HEADER_SPACING = 8;
    private static final int LINE_HEIGHT = 9;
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

        // The footer sits on the rows' content column, so its buttons line up with the rows above them.
        int footerLeft = width / 2 - ROW_WIDTH / 2 + 2;
        int footerWidth = contentWidth(ROW_WIDTH);
        // A profile button is never narrower than its own label: 1.16.1 draws a button label with no scissor
        // (AbstractWidget.java:114), so a narrower button spills its label into the gap and over its neighbour.
        int defaultWidth = profileButtonWidth(DebugScreenProfile.DEFAULT);
        int performanceWidth = profileButtonWidth(DebugScreenProfile.PERFORMANCE);
        int guiScaleWidth = footerWidth - defaultWidth - performanceWidth - FOOTER_GAP * 3 - DONE_WIDTH;
        if (guiScaleWidth < GUI_SCALE_MIN_WIDTH) {
            // The caption gives way first, down to its floor, and scrolls whatever does not fit.
            int shortfall = GUI_SCALE_MIN_WIDTH - guiScaleWidth;
            int defaultSlack = defaultWidth - profileLabelWidth(DebugScreenProfile.DEFAULT);
            int performanceSlack = performanceWidth - profileLabelWidth(DebugScreenProfile.PERFORMANCE);
            int fromDefault = Math.min(defaultSlack, shortfall / 2);
            int fromPerformance = Math.min(performanceSlack, shortfall - fromDefault);
            fromDefault = Math.min(defaultSlack, shortfall - fromPerformance);
            defaultWidth -= fromDefault;
            performanceWidth -= fromPerformance;
            guiScaleWidth = footerWidth - defaultWidth - performanceWidth - FOOTER_GAP * 3 - DONE_WIDTH;
        }
        // The caption keeps its floor, so a language whose labels leave less than that takes a second row:
        // the profiles above, the caption and Done below.
        boolean twoRows = guiScaleWidth < GUI_SCALE_MIN_WIDTH;
        int footerHeight = twoRows ? FOOTER_HEIGHT_TWO_ROWS : FOOTER_HEIGHT;
        if (twoRows) {
            defaultWidth = (footerWidth - FOOTER_GAP) / 2;
            performanceWidth = footerWidth - FOOTER_GAP - defaultWidth;
            guiScaleWidth = footerWidth - FOOTER_GAP - DONE_WIDTH;
        }

        optionList = new OptionList(minecraft, width, height, HEADER_HEIGHT, height - footerHeight);
        optionList.updateSearch(previousSearch);
        searchBox.setResponder(optionList::updateSearch);
        addWidget(searchBox);
        children.add(optionList);

        int y = height - footerHeight + 7;
        int secondRowY = y + 20 + FOOTER_GAP;
        addProfileButton(DebugScreenProfile.DEFAULT, footerLeft, y, defaultWidth);
        addProfileButton(DebugScreenProfile.PERFORMANCE, footerLeft + defaultWidth + FOOTER_GAP, y, performanceWidth);
        int captionX = twoRows ? footerLeft : footerLeft + defaultWidth + performanceWidth + FOOTER_GAP * 2;
        int captionY = twoRows ? secondRowY : y;
        guiScaleButton = addButton(new Button(
                captionX, captionY, guiScaleWidth, 20, guiScaleMessage(),
                button -> cycleGuiScale(Screen.hasShiftDown())) {
            /** Set while the vanilla button draws its background, so that it leaves the caption to {@link #renderScrollingString}. */
            private boolean drawingBackground;

            @Override
            public Component getMessage() {
                return drawingBackground ? TextComponent.EMPTY : super.getMessage();
            }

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
        addButton(new Button(
                footerLeft + footerWidth - DONE_WIDTH, twoRows ? secondRowY : y, DONE_WIDTH, 20,
                CommonComponents.GUI_DONE, button -> onClose()));
        setInitialFocus(searchBox);
    }

    /**
     * Places the header on the list's row column, so the title row and the warning share the rows' left and right
     * edges. The title row is the search box a third of the column wide, the title, and the search box again, 8
     * pixels apart; the warning is centred in the same column.
     */
    private void arrangeHeader() {
        int thirdOfRow = ROW_WIDTH / 3;
        int titleWidth = font.width(TITLE);
        warningLines = font.split(WARNING, ROW_WIDTH);
        int columnHeight = TITLE_ROW_HEIGHT + HEADER_SPACING + warningLines.size() * LINE_HEIGHT;
        // The same column the footer and the rows use, so all three share one left edge at every width.
        int columnWidth = contentWidth(ROW_WIDTH);
        int columnLeft = width / 2 - ROW_WIDTH / 2 + 2;
        headerTop = Math.round(0.5F * (Math.max(HEADER_HEIGHT, columnHeight) - columnHeight));
        int titleRowWidth = thirdOfRow + HEADER_SPACING + titleWidth + HEADER_SPACING + thirdOfRow;
        int titleRowLeft = columnLeft + (columnWidth - titleRowWidth) / 2;
        titleX = titleRowLeft + thirdOfRow + HEADER_SPACING;
        searchX = titleX + titleWidth + HEADER_SPACING;
        warningMidX = columnLeft + columnWidth / 2;
    }

    private void cycleGuiScale(boolean backwards) {
        DebugGuiScaleOption.set(DebugGuiScaleOption.cycle(backwards));
        minecraft.options.save();
        guiScaleButton.setMessage(guiScaleMessage());
    }

    private int profileLabelWidth(DebugScreenProfile profile) {
        return font.width(new TranslatableComponent(profile.translationKey()));
    }

    /** The label plus its padding, so the button never cuts the label it draws. */
    private int profileButtonWidth(DebugScreenProfile profile) {
        return profileLabelWidth(profile) + PROFILE_BUTTON_PADDING;
    }

    private void addProfileButton(DebugScreenProfile profile, int x, int y, int buttonWidth) {
        Button button = addButton(new Button(x, y, buttonWidth, 20, new TranslatableComponent(profile.translationKey()), pressed -> {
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

    private static Component guiScaleMessage() {
        return new TranslatableComponent("options.generic_value", GUI_SCALE, DebugGuiScaleOption.caption(DebugGuiScaleOption.get()));
    }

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
