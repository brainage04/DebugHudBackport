package io.github.brainage04.debughudbackport.debug;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;

/** Which entries an edition shows this frame. */
public interface DebugEntrySelection {
    /** Entries to show this frame, sorted by id. */
    List<ResourceLocation> getCurrentlyEnabled();

    /** Changes whenever {@link #getCurrentlyEnabled()} does. */
    long getCurrentlyEnabledVersion();

    @Nullable
    DebugScreenEntry getEntry(ResourceLocation id);
}
