package io.github.brainage04.debughudbackport.mixin;

import io.github.brainage04.debughudbackport.input.DebugModifier;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Opening a screen releases every key mapping, and in 26.4 the debug modifier (F3) is one of them.
 */
@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {
    @Inject(method = "releaseAll", at = @At("HEAD"))
    private static void debughudbackport$releaseDebugModifier(final CallbackInfo ci) {
        DebugModifier.set(false);
    }
}
