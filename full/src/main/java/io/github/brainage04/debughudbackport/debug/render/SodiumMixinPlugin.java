package io.github.brainage04.debughudbackport.debug.render;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Applies the accessors that match the installed Sodium, and none without it. */
public final class SodiumMixinPlugin implements IMixinConfigPlugin {
    static final String SODIUM_ID = "sodium";

    /** Sodium Mac also provides {@link #SODIUM_ID}. */
    static final String SODIUM_MAC_ID = "sodiummac";

    @Override
    public List<String> getMixins() {
        final FabricLoader loader = FabricLoader.getInstance();
        if (loader.isModLoaded(SODIUM_MAC_ID)) {
            return Arrays.asList("ISodiumWorldRendererAccessor", "ISodiumMacContainerInvoker");
        }
        if (loader.isModLoaded(SODIUM_ID)) {
            return Arrays.asList(
                    "ISodiumWorldRendererAccessor",
                    "IChunkRenderManagerAccessor",
                    "IChunkGraphCullerAccessor");
        }
        return Collections.emptyList();
    }

    @Override
    public void onLoad(final String mixinPackage) {}

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(final String targetClassName, final String mixinClassName) {
        return true;
    }

    @Override
    public void acceptTargets(final Set<String> myTargets, final Set<String> otherTargets) {}

    @Override
    public void preApply(
            final String targetClassName,
            final ClassNode targetClass,
            final String mixinClassName,
            final IMixinInfo mixinInfo) {}

    @Override
    public void postApply(
            final String targetClassName,
            final ClassNode targetClass,
            final String mixinClassName,
            final IMixinInfo mixinInfo) {}
}
