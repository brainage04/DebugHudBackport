package io.github.brainage04.debughudbackport.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.brainage04.debughudbackport.DebugHudBackportClient;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntries;
import io.github.brainage04.debughudbackport.screen.DebugOptionsScreen;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.network.chat.TranslatableComponent;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Adds 26.4's debug key combinations: F3+1 toggles the profiler chart, F3+2 the fps (and tps)
 * charts, and F3+F6 opens the debug options screen. F3+B and F3+G switch the entity_hitboxes and
 * chunk_borders entries, as in 26.4, instead of 1.16.1's own hitboxes and chunk borders. Shift+F3
 * and Alt+F3 keep working.
 */
@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    protected abstract void debugFeedbackTranslated(String key, Object... args);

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
            case GLFW.GLFW_KEY_F6:
                minecraft.setScreen(new DebugOptionsScreen());
                cir.setReturnValue(true);
                break;
            default:
                break;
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
