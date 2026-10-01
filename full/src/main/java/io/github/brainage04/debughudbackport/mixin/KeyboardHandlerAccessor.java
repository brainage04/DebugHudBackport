package io.github.brainage04.debughudbackport.mixin;

import net.minecraft.client.KeyboardHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(KeyboardHandler.class)
public interface KeyboardHandlerAccessor {
    /** Set when an F3 combination ran, so releasing F3 does not also toggle the overlay. */
    @Accessor("handledDebugKey")
    void debughudbackport$setHandledDebugKey(boolean handledDebugKey);
}
