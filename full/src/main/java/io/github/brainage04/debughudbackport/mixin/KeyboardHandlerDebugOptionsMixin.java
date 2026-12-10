package io.github.brainage04.debughudbackport.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.brainage04.debughudbackport.input.DebugModifier;
import io.github.brainage04.debughudbackport.screen.DebugOptionsScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * F3+F6 as in 26.4's {@code KeyboardHandler}: it closes the debug options screen if that is the
 * open screen, and otherwise opens it in place of any interruptible screen (the pause screen
 * included). It is read at the head of {@code keyPress}, before any other mod's keyboard hook sees
 * the key, as vanilla treats F3 combinations: the key belongs to F3 while F3 is held. Mods that
 * bind plain F6 (Atum's reset) would otherwise take it first, with F3 held or not. Plain F6 is left
 * alone and still reaches them. The low priority puts this hook ahead of theirs. F3 with a screen
 * opened since it was pressed is not a modifier any more ({@link DebugModifier}), so then F3+F6
 * does nothing, as in 26.4, and is still kept from those mods.
 *
 * <p>Because this hook runs before vanilla offers the key to the open screen, it offers it itself
 * first, as 26.4 does: a screen that takes F6 (the controls screen while it waits for a key to
 * bind) keeps it. The other F3 combinations over screens are in {@link KeyboardHandlerMixin}.
 */
@Mixin(value = KeyboardHandler.class, priority = 500)
public abstract class KeyboardHandlerDebugOptionsMixin {
    @Shadow @Final private Minecraft minecraft;

    @Shadow private boolean handledDebugKey;

    @Shadow private boolean sendRepeatsToGui;

    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void debughudbackport$toggleDebugOptions(
            final long window,
            final int key,
            final int scancode,
            final int action,
            final int mods,
            final CallbackInfo ci) {
        if (window != this.minecraft.getWindow().getWindow()) {
            return;
        }
        if (key == GLFW.GLFW_KEY_F3) {
            DebugModifier.set(action != GLFW.GLFW_RELEASE);
            return;
        }
        if (key != GLFW.GLFW_KEY_F6
                || action == GLFW.GLFW_RELEASE
                || !InputConstants.isKeyDown(window, GLFW.GLFW_KEY_F3)) {
            return;
        }
        // Vanilla's order: the open screen gets the key first, and a screen that consumes it ends
        // the event.
        final Screen screen = this.minecraft.screen;
        if (screen != null && (action == GLFW.GLFW_PRESS || this.sendRepeatsToGui)) {
            final boolean[] consumed = {false};
            Screen.wrapScreenError(
                    () -> consumed[0] = screen.keyPressed(key, scancode, mods),
                    "keyPressed event handler",
                    screen.getClass().getCanonicalName());
            if (consumed[0]) {
                ci.cancel();
                return;
            }
        }
        if (!DebugModifier.isDown()) {
            // F3 is held, but opening a screen released it as far as 26.4's key handling goes (see
            // DebugModifier): nothing happens. The key is still F3's, so it must not reach Atum's
            // reset.
            ci.cancel();
            return;
        }
        final Screen current = this.minecraft.screen;
        if (current instanceof DebugOptionsScreen) {
            current.onClose();
        } else if (current == null) {
            this.minecraft.setScreen(new DebugOptionsScreen());
        } else if (debughudbackport$canInterrupt(current)) {
            current.onClose();
            this.minecraft.setScreen(new DebugOptionsScreen());
        }
        // As vanilla does for a handled F3 combination: releasing F3 must not also toggle the
        // overlay.
        this.handledDebugKey = true;
        KeyMapping.set(InputConstants.getKey(key, scancode), false);
        ci.cancel();
    }

    /**
     * 26.4's {@code Screen.canInterruptWithAnotherScreen}: a screen that closes on Escape, and the
     * title screen. 1.16.1's container screens answer false to {@code shouldCloseOnEsc} because
     * they close themselves in {@code keyPressed}; 26.4's close on Escape, so they count as
     * interruptible.
     */
    private static boolean debughudbackport$canInterrupt(final Screen screen) {
        return screen.shouldCloseOnEsc()
                || screen instanceof TitleScreen
                || screen instanceof AbstractContainerScreen;
    }
}
