package io.github.brainage04.debughudbackport.debug.entries;

import com.mojang.blaze3d.audio.Library;
import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import javax.annotation.Nullable;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

/** Entries describing client settings, sound and rendering state. */
public final class DebugEntryClientState {
    private DebugEntryClientState() {}

    public static final class SoundMood implements DebugScreenEntry {
        @Override
        public void display(
                DebugScreenDisplayer displayer,
                @Nullable Level serverOrClientLevel,
                @Nullable LevelChunk clientChunk,
                @Nullable LevelChunk serverChunk) {
            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer player = minecraft.player;
            if (player == null) {
                return;
            }
            Library library = minecraft.getSoundManager().soundEngine.library;
            Library.ChannelPool staticChannels = library.staticChannels;
            Library.ChannelPool streamingChannels = library.streamingChannels;
            int staticUsed = staticChannels.getUsedCount();
            int staticMax = staticChannels.getMaxCount();
            int streamingUsed = streamingChannels.getUsedCount();
            int streamingMax = streamingChannels.getMaxCount();
            displayer.addFactToGroup(DebugGroups.MISC, "Sounds", fact -> fact.value(staticUsed)
                    .text("/")
                    .value(staticMax)
                    .text(" static + ")
                    .value(streamingUsed)
                    .text("/")
                    .value(streamingMax)
                    .text(" streaming"));
            float mood = player.getCurrentMood() * 100.0F;
            displayer.addFactToGroup(DebugGroups.MISC, "Mood", fact -> fact.formattedValue("%.2f", mood).text("%"));
        }
    }

    public static final class PostEffects implements DebugScreenEntry {
        private static final String POST_EFFECT_PREFIX = "shaders/post/";
        private static final String POST_EFFECT_SUFFIX = ".json";

        @Override
        public void display(
                DebugScreenDisplayer displayer,
                @Nullable Level serverOrClientLevel,
                @Nullable LevelChunk clientChunk,
                @Nullable LevelChunk serverChunk) {
            PostChain effect = Minecraft.getInstance().gameRenderer.currentEffect();
            if (effect != null) {
                String name = effectId(effect.getName());
                displayer.addFactToGroup(DebugGroups.MISC, "Post Effects", fact -> fact.value(name));
            }
        }

        /** 1.16.1 names a post chain by its file, {@code ns:shaders/post/<id>.json}; 26.4 shows {@code ns:<id>}. */
        private static String effectId(String resourcePath) {
            int colon = resourcePath.indexOf(':');
            String namespace = colon < 0 ? "minecraft" : resourcePath.substring(0, colon);
            String path = colon < 0 ? resourcePath : resourcePath.substring(colon + 1);
            if (path.startsWith(POST_EFFECT_PREFIX)) {
                path = path.substring(POST_EFFECT_PREFIX.length());
            }
            if (path.endsWith(POST_EFFECT_SUFFIX)) {
                path = path.substring(0, path.length() - POST_EFFECT_SUFFIX.length());
            }
            return namespace + ":" + path;
        }
    }

    /**
     * The video settings that cost the most. 26.4 lists OIT, clouds, biome blend, texture filtering
     * and multi-draw; 1.16.1's equivalents are the graphics mode (Fabulous! is its transparency
     * shader), clouds, biome blend and mipmap levels.
     */
    public static final class SimplePerformanceImpactors implements DebugScreenEntry {
        @Override
        public void display(
                DebugScreenDisplayer displayer,
                @Nullable Level serverOrClientLevel,
                @Nullable LevelChunk clientChunk,
                @Nullable LevelChunk serverChunk) {
            Options options = Minecraft.getInstance().options;
            String graphics = graphicsName(options.graphicsMode);
            String clouds = options.renderClouds == CloudStatus.OFF
                    ? "Off"
                    : options.renderClouds == CloudStatus.FAST ? "Fast" : "Fancy";
            int biomeBlend = options.biomeBlendRadius;
            int mipmaps = options.mipmapLevels;
            displayer.addFactToGroup(DebugGroups.PERFORMANCE_IMPACTORS, "Graphics", fact -> fact.value(graphics));
            displayer.addFactToGroup(DebugGroups.PERFORMANCE_IMPACTORS, "Clouds", fact -> fact.value(clouds));
            displayer.addFactToGroup(DebugGroups.PERFORMANCE_IMPACTORS, "Biome Blend", fact -> fact.value(biomeBlend));
            displayer.addFactToGroup(DebugGroups.PERFORMANCE_IMPACTORS, "Mipmaps", fact -> fact.value(mipmaps));
        }

        private static String graphicsName(GraphicsStatus status) {
            switch (status) {
                case FAST:
                    return "Fast";
                case FANCY:
                    return "Fancy";
                default:
                    return "Fabulous!";
            }
        }

        @Override
        public boolean isAllowed(boolean reducedDebugInfo) {
            return true;
        }
    }
}
