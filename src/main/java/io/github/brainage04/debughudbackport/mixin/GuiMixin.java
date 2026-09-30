package io.github.brainage04.debughudbackport.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.brainage04.debughudbackport.DebugHudBackport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the entries set to "Always" while the debug overlay (F3) is closed. */
@Mixin(Gui.class)
public abstract class GuiMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/Gui;renderEffects(Lcom/mojang/blaze3d/vertex/PoseStack;)V",
                    shift = At.Shift.AFTER))
    private void debughudbackport$renderAlwaysOnEntries(PoseStack poseStack, float partialTick, CallbackInfo ci) {
        if (!minecraft.options.renderDebug) {
            DebugHudBackport.renderer().render(poseStack);
        }
    }
}
