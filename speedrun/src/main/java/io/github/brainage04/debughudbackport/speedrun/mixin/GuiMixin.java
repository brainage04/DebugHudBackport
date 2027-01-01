package io.github.brainage04.debughudbackport.speedrun.mixin;

import io.github.brainage04.debughudbackport.DebugHudBackport;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class GuiMixin {
    @Inject(method = "clearCache", at = @At("HEAD"))
    private void debughudbackport$debugScreenClosed(final CallbackInfo ci) {
        DebugHudBackport.renderer().debugScreenClosed();
    }
}
