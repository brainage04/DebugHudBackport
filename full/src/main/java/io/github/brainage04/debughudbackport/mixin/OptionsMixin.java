package io.github.brainage04.debughudbackport.mixin;

import io.github.brainage04.debughudbackport.debug.DebugGuiScaleOption;
import java.io.PrintWriter;
import net.minecraft.client.Options;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Reads and writes 26.4's {@code debugGuiScale} in {@code options.txt}. */
@Mixin(Options.class)
public abstract class OptionsMixin {
    private static final String KEY = "debugGuiScale";

    @Inject(method = "dataFix", at = @At("RETURN"))
    private void debughudbackport$loadDebugGuiScale(CompoundTag tag, CallbackInfoReturnable<CompoundTag> cir) {
        CompoundTag options = cir.getReturnValue();
        if (options.contains(KEY)) {
            DebugGuiScaleOption.load(options.getString(KEY));
        }
    }

    @Redirect(method = "save", at = @At(value = "INVOKE", target = "Ljava/io/PrintWriter;println(Ljava/lang/String;)V", ordinal = 0))
    private void debughudbackport$saveDebugGuiScale(PrintWriter writer, String versionLine) {
        writer.println(versionLine);
        writer.println(KEY + ":" + DebugGuiScaleOption.get());
    }
}
