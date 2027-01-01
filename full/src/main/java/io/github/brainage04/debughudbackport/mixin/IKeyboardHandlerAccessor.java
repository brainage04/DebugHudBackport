package io.github.brainage04.debughudbackport.mixin;

import net.minecraft.client.KeyboardHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(KeyboardHandler.class)
public interface IKeyboardHandlerAccessor {
    @Accessor("handledDebugKey")
    void debughudbackport$setHandledDebugKey(boolean handledDebugKey);
}
