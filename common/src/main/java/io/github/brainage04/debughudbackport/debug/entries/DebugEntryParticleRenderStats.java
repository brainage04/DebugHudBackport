package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.EnumInfoParity;
import io.github.brainage04.debughudbackport.debug.IDebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.IDebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.VanillaLines.EnumLine;
import java.util.Map;
import java.util.Queue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

public final class DebugEntryParticleRenderStats implements IDebugScreenEntry {
    private final EnumInfoParity parity;

    public DebugEntryParticleRenderStats(final EnumInfoParity parity) {
        this.parity = parity;
    }

    @Override
    public void display(
            final IDebugScreenDisplayer displayer,
            @Nullable final Level serverOrClientLevel,
            @Nullable final LevelChunk clientChunk,
            @Nullable final LevelChunk serverChunk) {
        if (!displayer.vanillaShows(EnumLine.PARTICLES)) {
            return;
        }
        final ParticleEngine engine = Minecraft.getInstance().particleEngine;
        final String particles =
                this.parity == EnumInfoParity.MODERN
                        ? countParticles(engine)
                        : engine.countParticles();
        displayer.addFactToGroup(
                DebugGroups.PERFORMANCE_IMPACTORS, "Particles", fact -> fact.value(particles));
    }

    /**
     * Vanilla 1.16.1 keeps the particle count ({@code P:}) when debug info is reduced; 26.4 hides
     * it.
     */
    @Override
    public boolean isAllowed(final boolean reducedDebugInfo) {
        return this.parity == EnumInfoParity.VANILLA || !reducedDebugInfo;
    }

    private static String countParticles(final ParticleEngine engine) {
        final StringBuilder builder = new StringBuilder();
        int total = 0;
        // 1.16.1 keeps the groups in an identity map; walk them in render order for a stable line.
        for (ParticleRenderType type : ParticleEngine.RENDER_ORDER) {
            total += appendGroup(builder, type, engine.particles.get(type));
        }
        for (Map.Entry<ParticleRenderType, Queue<Particle>> group : engine.particles.entrySet()) {
            if (!ParticleEngine.RENDER_ORDER.contains(group.getKey())) {
                total += appendGroup(builder, group.getKey(), group.getValue());
            }
        }
        return builder.append("T ").append(total).toString();
    }

    private static int appendGroup(
            final StringBuilder builder,
            final ParticleRenderType type,
            @Nullable final Queue<Particle> particles) {
        if (particles == null) {
            return 0;
        }
        final int size = particles.size();
        builder.append(shorthand(type)).append(' ').append(size).append(' ');
        return size;
    }

    /**
     * 26.4 abbreviates render types by their initials (SINGLE_QUADS = SQ); 1.16.1's names get the
     * same.
     */
    private static String shorthand(final ParticleRenderType type) {
        final StringBuilder shorthand = new StringBuilder();
        for (String word : type.toString().split("_")) {
            if (!word.isEmpty()) {
                shorthand.append(word.charAt(0));
            }
        }
        return shorthand.toString();
    }
}
