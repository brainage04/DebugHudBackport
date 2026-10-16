package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.InfoParity;
import io.github.brainage04.debughudbackport.debug.VanillaLines.Line;
import java.util.Map;
import java.util.Queue;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * 26.4's {@code ParticleEngine.countParticles()}: each render type's shorthand and particle count,
 * then {@code T} and the total, e.g. {@code SQ 109 T 109}. {@link InfoParity#VANILLA} shows only
 * the total, as 1.16.1's F3 does.
 */
public final class DebugEntryParticleRenderStats implements DebugScreenEntry {
    private final InfoParity parity;

    public DebugEntryParticleRenderStats(InfoParity parity) {
        this.parity = parity;
    }

    @Override
    public void display(
            DebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk) {
        if (!displayer.vanillaShows(Line.PARTICLES)) {
            return;
        }
        ParticleEngine engine = Minecraft.getInstance().particleEngine;
        String particles = parity == InfoParity.MODERN ? countParticles(engine) : engine.countParticles();
        displayer.addFactToGroup(DebugGroups.PERFORMANCE_IMPACTORS, "Particles", fact -> fact.value(particles));
    }

    /** Vanilla 1.16.1 keeps the particle count ({@code P:}) when debug info is reduced; 26.4 hides it. */
    @Override
    public boolean isAllowed(boolean reducedDebugInfo) {
        return parity == InfoParity.VANILLA || !reducedDebugInfo;
    }

    private static String countParticles(ParticleEngine engine) {
        StringBuilder builder = new StringBuilder();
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

    private static int appendGroup(StringBuilder builder, ParticleRenderType type, @Nullable Queue<Particle> particles) {
        if (particles == null) {
            return 0;
        }
        int size = particles.size();
        builder.append(shorthand(type)).append(' ').append(size).append(' ');
        return size;
    }

    /** 26.4 abbreviates render types by their initials (SINGLE_QUADS = SQ); 1.16.1's names get the same. */
    private static String shorthand(ParticleRenderType type) {
        StringBuilder shorthand = new StringBuilder();
        for (String word : type.toString().split("_")) {
            if (!word.isEmpty()) {
                shorthand.append(word.charAt(0));
            }
        }
        return shorthand.toString();
    }
}
