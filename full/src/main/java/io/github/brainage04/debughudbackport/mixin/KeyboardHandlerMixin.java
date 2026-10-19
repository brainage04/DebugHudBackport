package io.github.brainage04.debughudbackport.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.brainage04.debughudbackport.DebugHudBackportClient;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntries;
import io.github.brainage04.debughudbackport.input.DebugModifier;
import io.github.brainage04.debughudbackport.input.ScreenDebugKeys;
import io.github.brainage04.debughudbackport.screen.DebugOptionsScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.TranslatableComponent;
import org.lwjgl.glfw.GLFW;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Adds 26.4's debug key combinations: F3+1 toggles the profiler chart, F3+2 the fps (and tps)
 * charts. F3+B and F3+G switch the entity_hitboxes and chunk_borders entries, as in 26.4, instead
 * of 1.16.1's own hitboxes and chunk borders. Shift+F3 and Alt+F3 keep working. F3+F6 opens the
 * debug options screen ({@link KeyboardHandlerDebugOptionsMixin}). The combinations 26.4 also runs
 * over screens do so here too.
 */
@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    protected abstract void debugFeedbackTranslated(String key, Object... args);

    @Shadow
    protected abstract boolean handleDebugKeys(int key);

    @Shadow
    private boolean handledDebugKey;

    @Inject(method = "handleDebugKeys", at = @At("HEAD"), cancellable = true)
    private void debughudbackport$handleNewDebugKeys(int key, CallbackInfoReturnable<Boolean> cir) {
        Options options = minecraft.options;
        switch (key) {
            case GLFW.GLFW_KEY_1:
                options.renderDebugCharts = !options.renderDebug || !options.renderDebugCharts;
                if (options.renderDebugCharts) {
                    options.renderDebug = true;
                }
                cir.setReturnValue(true);
                break;
            case GLFW.GLFW_KEY_2:
                options.renderFpsChart = !options.renderDebug || !options.renderFpsChart;
                if (options.renderFpsChart) {
                    options.renderDebug = true;
                }
                cir.setReturnValue(true);
                break;
            case GLFW.GLFW_KEY_B:
                if (minecraft.player != null && !minecraft.player.isReducedDebugInfo()) {
                    boolean shown = DebugHudBackportClient.entries().toggleStatus(DebugScreenEntries.ENTITY_HITBOXES);
                    debugFeedbackTranslated(shown ? "debug.show_hitboxes.on" : "debug.show_hitboxes.off");
                    cir.setReturnValue(true);
                } else {
                    cir.setReturnValue(false);
                }
                break;
            case GLFW.GLFW_KEY_G:
                if (minecraft.player != null && !minecraft.player.isReducedDebugInfo()) {
                    boolean shown = DebugHudBackportClient.entries().toggleStatus(DebugScreenEntries.CHUNK_BORDERS);
                    debugFeedbackTranslated(shown ? "debug.chunk_boundaries.on" : "debug.chunk_boundaries.off");
                    cir.setReturnValue(true);
                } else {
                    cir.setReturnValue(false);
                }
                break;
            default:
                break;
        }
    }

    /**
     * F3+Esc (pause without the menu) is a combination in 26.4: the F3 release that follows does
     * not toggle the overlay. 1.16.1 runs it outside {@code handleDebugKeys} and leaves
     * {@code handledDebugKey} unset, which only went unnoticed because its F3 release over the
     * pause screen it opens did nothing; the release over screens below does handle it.
     */
    @Inject(method = "keyPress", at = @At("HEAD"))
    private void debughudbackport$markF3Escape(long window, int key, int scancode, int action, int mods, CallbackInfo ci) {
        if (window == minecraft.getWindow().getWindow()
                && action == GLFW.GLFW_PRESS
                && key == GLFW.GLFW_KEY_ESCAPE
                && (minecraft.screen == null || minecraft.screen.passEvents)
                && InputConstants.isKeyDown(window, GLFW.GLFW_KEY_F3)) {
            handledDebugKey = true;
        }
    }

    /**
     * 26.4 hands every key an open screen does not consume on to its debug keys while F3 is held
     * (the {@link DebugModifier}, which opening a screen clears);
     * vanilla 1.16.1 does so only with no screen open. This runs at the point where vanilla's
     * {@code keyPress} decides whether a screen lets the key through to the game (the one read of
     * {@code passEvents}), so it sees the keys the screen did not consume, and takes the F3
     * combinations 26.4 runs over screens: reload chunks, hitboxes, clear chat, chunk borders,
     * advanced tooltips, recreate command, copy location, spectate, pause on lost focus, reload
     * resource packs, and F3+1 and F3+2. (F3+F6 is {@link KeyboardHandlerDebugOptionsMixin}.)
     * F3+F4 (26.4 opens its game mode switcher only with no screen) and F3+Esc, which 26.4 reads
     * only on the pause screen it opens itself, stay as in 1.16.1, and so do F3+F and F3+Q, which
     * 26.4 no longer has. The rows of the debug options screen are refreshed after each handled
     * combination, as 26.4 does.
     *
     * <p>1.16.1's handlers assume a player; 26.4's answer the same keys with no world (the title
     * screen) by doing nothing, or, for F3+N, by reporting that the player may not switch game mode.
     */
    @Inject(
            method = "keyPress",
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/Screen;passEvents:Z", opcode = Opcodes.GETFIELD),
            cancellable = true)
    private void debughudbackport$debugKeysOverScreens(long window, int key, int scancode, int action, int mods, CallbackInfo ci) {
        Screen screen = minecraft.screen;
        if (screen == null) {
            return;
        }
        if (action == GLFW.GLFW_RELEASE) {
            // Vanilla handles the F3 release only with no screen open (or one that passes events on).
            // 26.4 handles it over any screen that did not use the release itself (which got it
            // first, just above): it ends an F3 combination, or else toggles the overlay.
            if (key == GLFW.GLFW_KEY_F3 && !screen.passEvents) {
                if (handledDebugKey) {
                    handledDebugKey = false;
                } else {
                    Options options = minecraft.options;
                    options.renderDebug = !options.renderDebug;
                    options.renderDebugCharts = options.renderDebug && Screen.hasShiftDown();
                    options.renderFpsChart = options.renderDebug && Screen.hasAltDown();
                }
            }
            return;
        }
        if (key == GLFW.GLFW_KEY_F3 || !DebugModifier.isDown() || !debughudbackport$handleOverScreen(key)) {
            return;
        }
        handledDebugKey = true;
        if (screen instanceof DebugOptionsScreen) {
            ((DebugOptionsScreen) screen).refreshRows();
        }
        // As vanilla does for a handled F3 combination: the key is not also pressed in the game.
        KeyMapping.set(InputConstants.getKey(key, scancode), false);
        ci.cancel();
    }

    /**
     * While F3 is held, no character reaches an open screen: a combination typed into a text field
     * (the debug options search box) must not also type its letter. 26.4 run on X11 types nothing
     * at all while F3 is held, combination or not, and so does this. Only screens are affected;
     * with no screen vanilla ignores characters anyway.
     */
    @Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
    private void debughudbackport$dropCharactersWhileF3IsHeld(long window, int codepoint, int mods, CallbackInfo ci) {
        if (minecraft.screen != null && InputConstants.isKeyDown(window, GLFW.GLFW_KEY_F3)) {
            ci.cancel();
        }
    }

    /** Runs the debug key as 26.4 does over a screen; false when 26.4 does not handle it there. The keys are those of {@link ScreenDebugKeys}. */
    private boolean debughudbackport$handleOverScreen(int key) {
        switch (key) {
            case GLFW.GLFW_KEY_A:
            case GLFW.GLFW_KEY_B:
            case GLFW.GLFW_KEY_D:
            case GLFW.GLFW_KEY_G:
            case GLFW.GLFW_KEY_H:
            case GLFW.GLFW_KEY_P:
            case GLFW.GLFW_KEY_T:
            case GLFW.GLFW_KEY_1:
            case GLFW.GLFW_KEY_2:
                return handleDebugKeys(key);
            case GLFW.GLFW_KEY_C:
                return minecraft.player != null && handleDebugKeys(key);
            case GLFW.GLFW_KEY_I:
                if (minecraft.player != null) {
                    handleDebugKeys(key);
                }
                return true;
            case GLFW.GLFW_KEY_N:
                if (minecraft.player == null) {
                    debugFeedbackTranslated("debug.creative_spectator.error");
                    return true;
                }
                return handleDebugKeys(key);
            default:
                return false;
        }
    }

    /**
     * Digit keys walk the profiler pie's tree, but 26.4 ignores them while F3 is held, so that
     * F3+1 and F3+2 only toggle the charts. 1.16.1 would also descend into slice 1 or 2.
     */
    @Redirect(
            method = "keyPress",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;debugFpsMeterKeyPress(I)V"))
    private void debughudbackport$navigatePieWithoutF3(Minecraft instance, int digit) {
        if (!InputConstants.isKeyDown(instance.getWindow().getWindow(), GLFW.GLFW_KEY_F3)) {
            instance.debugFpsMeterKeyPress(digit);
        }
    }

    /** Lists F3+F6 in the F3+Q help, before its last line. */
    @Inject(method = "handleDebugKeys", at = @At(value = "CONSTANT", args = "stringValue=debug.gamemodes.help"))
    private void debughudbackport$addOptionsHelp(int key, CallbackInfoReturnable<Boolean> cir) {
        minecraft.gui.getChat().addMessage(new TranslatableComponent("debug.options.help"));
    }
}
