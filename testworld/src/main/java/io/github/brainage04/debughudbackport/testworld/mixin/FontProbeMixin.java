package io.github.brainage04.debughudbackport.testworld.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.brainage04.debughudbackport.testworld.F3Probe;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.FormattedText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hands every string the font draws to {@link F3Probe}, which keeps those of a debug overlay frame. */
@Mixin(Font.class)
public abstract class FontProbeMixin {
    @Inject(method = "draw(Lcom/mojang/blaze3d/vertex/PoseStack;Ljava/lang/String;FFI)I", at = @At("HEAD"))
    private void debughudbackport$drawString(PoseStack poseStack, String text, float x, float y, int color, CallbackInfoReturnable<Integer> cir) {
        F3Probe.drawn(x, y, text);
    }

    @Inject(method = "draw(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/network/chat/FormattedText;FFI)I", at = @At("HEAD"))
    private void debughudbackport$drawText(PoseStack poseStack, FormattedText text, float x, float y, int color, CallbackInfoReturnable<Integer> cir) {
        F3Probe.drawn(x, y, text.getString());
    }
}
