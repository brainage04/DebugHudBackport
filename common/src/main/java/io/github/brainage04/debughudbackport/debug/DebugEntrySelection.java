package io.github.brainage04.debughudbackport.debug;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;

public interface DebugEntrySelection {
    List<ResourceLocation> getCurrentlyEnabled();

    long getCurrentlyEnabledVersion();

    @Nullable
    DebugScreenEntry getEntry(ResourceLocation id);
}
