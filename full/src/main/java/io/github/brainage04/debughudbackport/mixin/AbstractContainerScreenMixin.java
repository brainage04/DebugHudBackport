package io.github.brainage04.debughudbackport.mixin;

import io.github.brainage04.debughudbackport.input.DebugModifier;
import io.github.brainage04.debughudbackport.input.ScreenDebugKeys;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.16.1's container screens (inventory, chests, crafting, creative) consume every key they are
 * given, so no F3 combination ever gets past them. 26.4's consume only the keys they use, and the
 * rest go on to the debug keys. With F3 held, the keys of {@link ScreenDebugKeys} are given back,
 * except the inventory key, which still closes the screen.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
    @Inject(method = "keyPressed", at = @At("RETURN"), cancellable = true)
    private void debughudbackport$passDebugKeysOn(
            final int key,
            final int scancode,
            final int mods,
            final CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()
                && DebugModifier.isDown()
                && ScreenDebugKeys.isCombinationKey(key)
                && !Minecraft.getInstance().options.keyInventory.matches(key, scancode)) {
            cir.setReturnValue(false);
        }
    }
}
