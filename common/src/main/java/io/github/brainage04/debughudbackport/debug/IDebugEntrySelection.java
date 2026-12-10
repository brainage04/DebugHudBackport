package io.github.brainage04.debughudbackport.debug;

import java.util.List;
import org.jetbrains.annotations.Nullable;
import net.minecraft.resources.ResourceLocation;

public interface IDebugEntrySelection {
    List<ResourceLocation> getCurrentlyEnabled();

    long getCurrentlyEnabledVersion();

    @Nullable
    IDebugScreenEntry getEntry(ResourceLocation id);
}
