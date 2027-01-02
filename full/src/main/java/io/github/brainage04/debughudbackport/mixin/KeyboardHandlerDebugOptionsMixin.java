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

// Keep F3+F6 ahead of Atum's F6 world reset (docs/COMPATIBILITY.md:18).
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
            if (action == GLFW.GLFW_PRESS) {
                DebugModifier.set(true);
            } else if (action == GLFW.GLFW_RELEASE) {
                DebugModifier.set(false);
            }
            return;
        }
        if (key != GLFW.GLFW_KEY_F6
                || action == GLFW.GLFW_RELEASE
                || !InputConstants.isKeyDown(window, GLFW.GLFW_KEY_F3)) {
            return;
        }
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
        this.handledDebugKey = true;
        KeyMapping.set(InputConstants.getKey(key, scancode), false);
        ci.cancel();
    }

    private static boolean debughudbackport$canInterrupt(final Screen screen) {
        return screen.shouldCloseOnEsc()
                || screen instanceof TitleScreen
                || screen instanceof AbstractContainerScreen;
    }
}
