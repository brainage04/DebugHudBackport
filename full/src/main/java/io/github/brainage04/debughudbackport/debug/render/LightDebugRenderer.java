package io.github.brainage04.debughudbackport.debug.render;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;

final class LightDebugRenderer implements IDebugRenderer {

    private static final int LABEL_COLOR = 0xFFFF0000;
    private static final float LABEL_SCALE = 4.8F;
    private static final double QUARTER_BLOCK = 0.25;
    private static final int SEARCH_RADIUS = 10;
    private static final double HALF_BLOCK = 0.5;
    private static final int SECTION_SIZE = 16;
    private static final int MAX_LIGHT_LEVEL = 15;
    private static final int SECTION_HALF = 8;
    private final boolean showBlockLight;
    private final boolean showSkyLight;

    LightDebugRenderer(final boolean showBlockLight, final boolean showSkyLight) {
        this.showBlockLight = showBlockLight;
        this.showSkyLight = showSkyLight;
    }

    @Override
    public void emitGizmos(
            final double camX,
            final double camY,
            final double camZ,
            final DebugFrustum frustum,
            final float partialTicks) {
        final Level level = Minecraft.getInstance().level;
        // A replaced light engine (Starlight) answers n/a for every section; the entries say so
        // instead.
        final boolean sectionStates = RendererAvailability.lightSectionStates();
        final BlockPos playerPos = new BlockPos(camX, camY, camZ);
        final LongSet sections = new LongOpenHashSet();
        for (BlockPos blockPos :
                BlockPos.betweenClosed(
                        playerPos.offset(-SEARCH_RADIUS, -SEARCH_RADIUS, -SEARCH_RADIUS),
                        playerPos.offset(SEARCH_RADIUS, SEARCH_RADIUS, SEARCH_RADIUS))) {
            final int skyBrightness = level.getBrightness(LightLayer.SKY, blockPos);
            final long sectionNode = SectionPos.blockToSection(blockPos.asLong());
            if (sections.add(sectionNode) && sectionStates) {
                Gizmos.billboardText(
                        level.getChunkSource()
                                .getLightEngine()
                                .getDebugData(LightLayer.SKY, SectionPos.of(sectionNode)),
                        new Vec3(
                                SectionPos.x(sectionNode) * SECTION_SIZE + SECTION_HALF,
                                SectionPos.y(sectionNode) * SECTION_SIZE + SECTION_HALF,
                                SectionPos.z(sectionNode) * SECTION_SIZE + SECTION_HALF),
                        TextStyle.forColorAndCentered(LABEL_COLOR).withScale(LABEL_SCALE));
            }
            if (skyBrightness != MAX_LIGHT_LEVEL && this.showSkyLight) {
                final int color = Argb.srgbLerp(skyBrightness / 15.0F, 0xFF0000FF, 0xFF00FFFF);
                Gizmos.billboardText(
                        String.valueOf(skyBrightness),
                        new Vec3(
                                blockPos.getX() + HALF_BLOCK,
                                blockPos.getY() + QUARTER_BLOCK,
                                blockPos.getZ() + HALF_BLOCK),
                        TextStyle.forColorAndCentered(color));
            }
            if (this.showBlockLight) {
                final int blockBrightness = level.getBrightness(LightLayer.BLOCK, blockPos);
                if (blockBrightness != 0) {
                    final int color =
                            Argb.srgbLerp(blockBrightness / 15.0F, 0xFFAA0000, 0xFFFFFF00);
                    Gizmos.billboardText(
                            String.valueOf(blockBrightness),
                            new Vec3(
                                    blockPos.getX() + HALF_BLOCK,
                                    blockPos.getY() + HALF_BLOCK,
                                    blockPos.getZ() + HALF_BLOCK),
                            TextStyle.forColorAndCentered(color));
                }
            }
        }
    }
}
