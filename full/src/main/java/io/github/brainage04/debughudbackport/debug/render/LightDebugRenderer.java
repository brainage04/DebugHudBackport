package io.github.brainage04.debughudbackport.debug.render;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;

/**
 * 26.4's {@code LightDebugRenderer}: block and/or sky light levels within 10 blocks, and each
 * section's sky light state in large red digits.
 */
final class LightDebugRenderer implements DebugRenderer {
    private final boolean showBlockLight;
    private final boolean showSkyLight;

    LightDebugRenderer(boolean showBlockLight, boolean showSkyLight) {
        this.showBlockLight = showBlockLight;
        this.showSkyLight = showSkyLight;
    }

    @Override
    public void emitGizmos(double camX, double camY, double camZ, DebugFrustum frustum, float partialTicks) {
        Level level = Minecraft.getInstance().level;
        // A replaced light engine (Starlight) answers n/a for every section; the entries say so instead.
        boolean sectionStates = RendererAvailability.lightSectionStates();
        BlockPos playerPos = new BlockPos(camX, camY, camZ);
        LongSet sections = new LongOpenHashSet();
        for (BlockPos blockPos : BlockPos.betweenClosed(playerPos.offset(-10, -10, -10), playerPos.offset(10, 10, 10))) {
            int skyBrightness = level.getBrightness(LightLayer.SKY, blockPos);
            long sectionNode = SectionPos.blockToSection(blockPos.asLong());
            if (sections.add(sectionNode) && sectionStates) {
                Gizmos.billboardText(
                        level.getChunkSource().getLightEngine().getDebugData(LightLayer.SKY, SectionPos.of(sectionNode)),
                        new Vec3(SectionPos.x(sectionNode) * 16 + 8, SectionPos.y(sectionNode) * 16 + 8, SectionPos.z(sectionNode) * 16 + 8),
                        TextStyle.forColorAndCentered(0xFFFF0000).withScale(4.8F));
            }
            if (skyBrightness != 15 && showSkyLight) {
                int color = Argb.srgbLerp(skyBrightness / 15.0F, 0xFF0000FF, 0xFF00FFFF);
                Gizmos.billboardText(String.valueOf(skyBrightness),
                        new Vec3(blockPos.getX() + 0.5, blockPos.getY() + 0.25, blockPos.getZ() + 0.5),
                        TextStyle.forColorAndCentered(color));
            }
            if (showBlockLight) {
                int blockBrightness = level.getBrightness(LightLayer.BLOCK, blockPos);
                if (blockBrightness != 0) {
                    int color = Argb.srgbLerp(blockBrightness / 15.0F, 0xFFAA0000, 0xFFFFFF00);
                    Gizmos.billboardText(String.valueOf(blockBrightness),
                            new Vec3(blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5),
                            TextStyle.forColorAndCentered(color));
                }
            }
        }
    }
}
