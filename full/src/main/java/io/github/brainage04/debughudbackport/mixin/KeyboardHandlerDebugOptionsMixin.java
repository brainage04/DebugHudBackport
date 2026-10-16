package io.github.brainage04.debughudbackport.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.brainage04.debughudbackport.screen.DebugOptionsScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Opens the debug options screen on F3+F6 before any other mod's keyboard hook sees the key, as
 * vanilla treats F3 combinations: the key belongs to F3 while F3 is held. Mods that bind plain F6
 * (Atum's reset) would otherwise take it at the head of {@code keyPress}, with F3 held or not. Plain
 * F6 is left alone and still reaches them. The low priority puts this hook ahead of theirs.
 */
@Mixin(value = KeyboardHandler.class, priority = 500)
public abstract class KeyboardHandlerDebugOptionsMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    private boolean handledDebugKey;

    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void debughudbackport$openDebugOptions(long window, int key, int scancode, int action, int mods, CallbackInfo ci) {
        if (key != GLFW.GLFW_KEY_F6
                || action == GLFW.GLFW_RELEASE
                || window != minecraft.getWindow().getWindow()
                || minecraft.screen != null
                || !InputConstants.isKeyDown(window, GLFW.GLFW_KEY_F3)) {
            return;
        }
        minecraft.setScreen(new DebugOptionsScreen());
        // As vanilla does for a handled F3 combination: releasing F3 must not also toggle the overlay.
        handledDebugKey = true;
        KeyMapping.set(InputConstants.getKey(key, scancode), false);
        ci.cancel();
    }
}
