package io.github.brainage04.debughudbackport.testworld.mixin;

import java.util.Iterator;
import java.util.List;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Changes vanilla's F3 lists the way other mods do, so that the speedrun edition's handling of
 * them can be tried: {@code -Ddhb.f3probe=<flag>[,<flag>]} with {@code removeBiome} (a vanilla line
 * is gone), {@code addCpu} (a second line that starts like a vanilla one, in the system list),
 * {@code addXyz} (the same in the game list) and {@code addPlain} (a line of no vanilla kind).
 */
@Mixin(DebugScreenOverlay.class)
public abstract class DebugScreenOverlayProbeMixin {
    private static boolean debughudbackport$flag(String flag) {
        String value = System.getProperty("dhb.f3probe");
        return value != null && ("," + value + ",").contains("," + flag + ",");
    }

    @Inject(method = "getGameInformation", at = @At("RETURN"))
    private void debughudbackport$probeGame(CallbackInfoReturnable<List<String>> cir) {
        List<String> lines = cir.getReturnValue();
        if (debughudbackport$flag("removeBiome")) {
            Iterator<String> iterator = lines.iterator();
            while (iterator.hasNext()) {
                if (iterator.next().startsWith("Biome: ")) {
                    iterator.remove();
                }
            }
        }
        if (debughudbackport$flag("addXyz")) {
            lines.add("XYZ: probe");
        }
        if (debughudbackport$flag("addPlain")) {
            lines.add("Probe mod: game list");
        }
    }

    @Inject(method = "getSystemInformation", at = @At("RETURN"))
    private void debughudbackport$probeSystem(CallbackInfoReturnable<List<String>> cir) {
        List<String> lines = cir.getReturnValue();
        if (debughudbackport$flag("addCpu")) {
            lines.add("CPU: probe");
        }
    }
}
