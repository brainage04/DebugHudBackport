package io.github.brainage04.debughudbackport.screen;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.brainage04.debughudbackport.DebugHudBackport;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntries;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntryList;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntryStatus;
import io.github.brainage04.debughudbackport.debug.DebugScreenProfile;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;

/** F3+F6: choose, per entry, whether it is shown always, only in the overlay, or never. */
public final class DebugOptionsScreen extends Screen {
    private static final int HEADER_HEIGHT = 61;
    private static final int FOOTER_HEIGHT = 33;
    private static final int ROW_WIDTH = 350;
    private static final int WARNING_COLOR = 0xDF5050;
    private static final int UNSELECTED_COLOR = 0xBABABA;
    private static final int OVERLAY_COLOR = 0xFFFF55;
    private static final int DISABLED_NAME_COLOR = 0x808080;
    private static final Component TITLE = new TranslatableComponent("debug.options.title");
    private static final Component WARNING = new TranslatableComponent("debug.options.warning");
    private static final Component SEARCH = new TranslatableComponent("debug.options.search");
    private static final Component NOT_ALLOWED_TOOLTIP = new TranslatableComponent("debug.options.notAllowed.tooltip");
    private static final Component CATEGORY = new TranslatableComponent("debug.options.category.text");

    private final DebugScreenEntryList entries = DebugHudBackport.entries();
    private final List<Button> profileButtons = new ArrayList<>();
    private OptionList optionList;
    private EditBox searchBox;
    @Nullable
    private Component pendingTooltip;

    public DebugOptionsScreen() {
        super(TITLE);
    }

    @Override
    protected void init() {
        profileButtons.clear();
        int thirdOfRow = ROW_WIDTH / 3;
        int titleWidth = font.width(TITLE);
        int headerRowWidth = thirdOfRow + 8 + titleWidth + 8 + thirdOfRow;
        int headerRowLeft = width / 2 - headerRowWidth / 2;
        String previousSearch = searchBox == null ? "" : searchBox.getValue();
        searchBox = new EditBox(font, headerRowLeft + thirdOfRow + 8 + titleWidth + 8, 7, thirdOfRow, 20, SEARCH);
        searchBox.setValue(previousSearch);

        optionList = new OptionList(minecraft, width, height, HEADER_HEIGHT, height - FOOTER_HEIGHT);
        optionList.updateSearch(previousSearch);
        searchBox.setResponder(optionList::updateSearch);
        children.add(optionList);
        addWidget(searchBox);

        int footerWidth = 120 + 4 + 120 + 4 + 60;
        int x = width / 2 - footerWidth / 2;
        int y = height - FOOTER_HEIGHT + 7;
        addProfileButton(DebugScreenProfile.DEFAULT, x, y);
        addProfileButton(DebugScreenProfile.PERFORMANCE, x + 124, y);
        addButton(new Button(x + 248, y, 60, 20, CommonComponents.GUI_DONE, button -> onClose()));
        setInitialFocus(searchBox);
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

    @Override
    public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
        pendingTooltip = null;
        renderBackground(poseStack);
        optionList.render(poseStack, mouseX, mouseY, partialTick);

        int thirdOfRow = ROW_WIDTH / 3;
        int titleWidth = font.width(TITLE);
        int titleX = width / 2 - (thirdOfRow + 8 + titleWidth + 8 + thirdOfRow) / 2 + thirdOfRow + 8;
        font.drawShadow(poseStack, TITLE, titleX, 13, 0xFFFFFF);
        searchBox.render(poseStack, mouseX, mouseY, partialTick);
        if (searchBox.getValue().isEmpty()) {
            font.drawShadow(poseStack, SEARCH, searchBox.x + 4, searchBox.y + 6, 0x808080);
        }
        int lineY = 35;
        for (FormattedText line : font.split(WARNING, ROW_WIDTH)) {
            font.drawShadow(poseStack, line, width / 2 - font.width(line) / 2, lineY, WARNING_COLOR);
            lineY += 9;
        }

        super.render(poseStack, mouseX, mouseY, partialTick);
        if (pendingTooltip != null) {
            renderTooltip(poseStack, pendingTooltip, mouseX, mouseY);
        }
    }

    private static Component colored(String translationKey, int rgb) {
        MutableComponent component = new TranslatableComponent(translationKey);
        return component.withStyle(Style.EMPTY.withColor(TextColor.fromRgb(rgb)));
    }

    private final class OptionList extends ContainerObjectSelectionList<AbstractOptionEntry> {
        private static final int ITEM_HEIGHT = 22;

        OptionList(Minecraft minecraft, int width, int height, int top, int bottom) {
            super(minecraft, width, height, top, bottom, ITEM_HEIGHT);
        }

        @Override
        public int getRowWidth() {
            return ROW_WIDTH;
        }

        @Override
        protected int getScrollbarPosition() {
            return width / 2 + ROW_WIDTH / 2 + 10;
        }

        void refreshEntries() {
            for (AbstractOptionEntry entry : children()) {
                entry.refreshEntry();
            }
        }

        void updateSearch(String value) {
            clearEntries();
            boolean categoryAdded = false;
            // Every backported entry is screen text, so there is a single category.
            for (Map.Entry<ResourceLocation, DebugScreenEntry> entry : DebugScreenEntries.allEntries().entrySet()) {
                if (entry.getKey().getPath().contains(value)) {
                    if (!categoryAdded) {
                        addEntry(new CategoryEntry());
                        categoryAdded = true;
                    }
                    addEntry(new OptionEntry(entry.getKey(), entry.getValue()));
                }
            }
            setScrollAmount(getScrollAmount());
        }
    }

    private abstract static class AbstractOptionEntry extends ContainerObjectSelectionList.Entry<AbstractOptionEntry> {
        abstract void refreshEntry();
    }

    private final class CategoryEntry extends AbstractOptionEntry {
        @Override
        public void render(
                PoseStack poseStack, int index, int top, int left, int rowWidth, int rowHeight,
                int mouseX, int mouseY, boolean hovered, float partialTick) {
            Font font = DebugOptionsScreen.this.font;
            font.draw(poseStack, CATEGORY, left + rowWidth / 2f - font.width(CATEGORY) / 2f, top + rowHeight / 2f - 4, 0xFFFFFF);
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
            this.always = new Button(0, 0, BUTTON_WIDTH, 20, colored("debug.entry.always", UNSELECTED_COLOR),
                    button -> setStatus(DebugScreenEntryStatus.ALWAYS_ON));
            this.overlay = new Button(0, 0, BUTTON_WIDTH, 20, colored("debug.entry.overlay", UNSELECTED_COLOR),
                    button -> setStatus(DebugScreenEntryStatus.IN_OVERLAY));
            this.never = new Button(0, 0, BUTTON_WIDTH, 20, colored("options.off", UNSELECTED_COLOR),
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
            font.drawShadow(poseStack, name, left, top + 6, allowed ? 0xFFFFFF : DISABLED_NAME_COLOR);
            int buttonsStartX = left + rowWidth - BUTTON_WIDTH * 3;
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
