package io.github.brainage04.debughudbackport.debug.render;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class SodiumMixinPlugin implements IMixinConfigPlugin {
    /** Sodium Mac provides this ID too. */
    static final String SODIUM_ID = "sodium";

    private static final String GRAPH_CULLER_CLASS =
            "me/jellysquid/mods/sodium/client/render/chunk/cull/graph/ChunkGraphCuller.class";

    /** Without a graph culler (0.1.1, Sodium Mac), each section keeps how it was reached. */
    static boolean hasGraphCuller() {
        return FabricLoader.getInstance()
                .getModContainer(SODIUM_ID)
                .flatMap(sodium -> sodium.findPath(GRAPH_CULLER_CLASS))
                .isPresent();
    }

    @Override
    public List<String> getMixins() {
        if (!FabricLoader.getInstance().isModLoaded(SODIUM_ID)) {
            return Collections.emptyList();
        }
        return hasGraphCuller()
                ? Arrays.asList(
                        "ISodiumWorldRendererAccessor",
                        "IChunkRenderManagerAccessor",
                        "IChunkGraphCullerAccessor")
                : Arrays.asList("ISodiumWorldRendererAccessor", "IChunkRenderContainerInvoker");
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
