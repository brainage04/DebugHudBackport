package io.github.brainage04.debughudbackport.debug.render;

import com.mojang.math.Matrix4f;
import io.github.brainage04.debughudbackport.DebugHudBackportClient;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntries;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntryList;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;

public final class DebugRenderers {
    private static final List<IDebugRenderer> RENDERERS = new ArrayList<>();
    private static long lastEntriesVersion = -1;

    private DebugRenderers() {}

    private static void refreshRendererList() {
        final DebugScreenEntryList entries = DebugHudBackportClient.entries();
        RENDERERS.clear();
        if (entries.isCurrentlyEnabled(DebugScreenEntries.CHUNK_BORDERS)) {
            RENDERERS.add(new ChunkBorderRenderer());
        }
        if (entries.isCurrentlyEnabled(DebugScreenEntries.CHUNK_SECTION_OCTREE)) {
            RENDERERS.add(new OctreeDebugRenderer());
        }
        if (entries.isCurrentlyEnabled(DebugScreenEntries.VISUALIZE_WATER_LEVELS)) {
            RENDERERS.add(new WaterDebugRenderer());
        }
        if (entries.isCurrentlyEnabled(DebugScreenEntries.VISUALIZE_HEIGHTMAP)) {
            RENDERERS.add(new HeightMapRenderer());
        }
        if (entries.isCurrentlyEnabled(DebugScreenEntries.VISUALIZE_COLLISION_BOXES)) {
            RENDERERS.add(new CollisionBoxRenderer());
        }
        if (entries.isCurrentlyEnabled(DebugScreenEntries.VISUALIZE_ENTITY_SUPPORTING_BLOCKS)) {
            RENDERERS.add(new SupportBlockRenderer());
        }
        final boolean blockLight =
                entries.isCurrentlyEnabled(DebugScreenEntries.VISUALIZE_BLOCK_LIGHT_LEVELS);
        final boolean skyLight =
                entries.isCurrentlyEnabled(DebugScreenEntries.VISUALIZE_SKY_LIGHT_LEVELS);
        if (blockLight || skyLight) {
            RENDERERS.add(new LightDebugRenderer(blockLight, skyLight));
        }
        if (entries.isCurrentlyEnabled(DebugScreenEntries.VISUALIZE_SOLID_FACES)) {
            RENDERERS.add(new SolidFaceRenderer());
        }
        if (entries.isCurrentlyEnabled(DebugScreenEntries.VISUALIZE_CHUNKS_ON_SERVER)) {
            RENDERERS.add(new ChunkDebugRenderer());
        }
        if (entries.isCurrentlyEnabled(DebugScreenEntries.VISUALIZE_SKY_LIGHT_SECTIONS)) {
            RENDERERS.add(new LightSectionDebugRenderer(LightLayer.SKY));
        }
        if (entries.isCurrentlyEnabled(DebugScreenEntries.ENTITY_HITBOXES)) {
            RENDERERS.add(new EntityHitboxDebugRenderer());
        }
        final boolean sectionPaths =
                entries.isCurrentlyEnabled(DebugScreenEntries.CHUNK_SECTION_PATHS);
        final boolean sectionVisibility =
                entries.isCurrentlyEnabled(DebugScreenEntries.CHUNK_SECTION_VISIBILITY);
        if (sectionPaths || sectionVisibility) {
            RENDERERS.add(new ChunkCullingDebugRenderer(sectionPaths, sectionVisibility));
        }
    }

    public static void render(
            final Matrix4f modelView, final Matrix4f projection, final float partialTicks) {
        final long version = DebugHudBackportClient.entries().getCurrentlyEnabledVersion();
        if (version != lastEntriesVersion) {
            lastEntriesVersion = version;
            refreshRendererList();
        }
        if (RENDERERS.isEmpty()) {
            return;
        }
        final Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        final DebugFrustum frustum =
                new DebugFrustum(modelView, projection, camera.x, camera.y, camera.z);
        for (IDebugRenderer renderer : RENDERERS) {
            renderer.emitGizmos(camera.x, camera.y, camera.z, frustum, partialTicks);
        }
        GizmoRenderer.render(modelView, projection, camera, true);
    }
}
