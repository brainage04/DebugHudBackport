package io.github.brainage04.debughudbackport.debug;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public interface IDebugEntrySelection {
    List<ResourceLocation> getCurrentlyEnabled();

    long getCurrentlyEnabledVersion();

    @Nullable
    IDebugScreenEntry getEntry(ResourceLocation id);
}
