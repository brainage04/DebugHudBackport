package io.github.brainage04.debughudbackport.mixin;

import io.github.brainage04.debughudbackport.input.DebugModifier;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {
    @Inject(method = "releaseAll", at = @At("HEAD"))
    private static void debughudbackport$releaseDebugModifier(final CallbackInfo ci) {
        DebugModifier.set(false);
    }
}
