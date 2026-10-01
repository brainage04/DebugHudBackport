package io.github.brainage04.debughudbackport.speedrun.mixin;

import io.github.brainage04.debughudbackport.DebugHudBackport;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla empties the debug screen's chunk cache from {@code Gui.clearCache}, which runs every
 * client tick while F3 is closed. The vanilla chunk cache is emptied at the same moment.
 */
@Mixin(Gui.class)
public abstract class GuiMixin {
    @Inject(method = "clearCache", at = @At("HEAD"))
    private void debughudbackport$clearChunkCache(CallbackInfo ci) {
        DebugHudBackport.renderer().clearChunkCache();
    }
}
