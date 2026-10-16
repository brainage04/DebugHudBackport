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

/**
 * 26.4's {@code DebugRenderer}: the renderers whose entries are currently shown, rebuilt whenever
 * the shown entries change, run once per frame from {@code LevelRenderer.renderLevel}.
 */
public final class DebugRenderers {
    private static final List<DebugRenderer> RENDERERS = new ArrayList<>();
    private static long lastEntriesVersion = -1;

    private DebugRenderers() {}

    private static void refreshRendererList() {
        DebugScreenEntryList entries = DebugHudBackportClient.entries();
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
        boolean blockLight = entries.isCurrentlyEnabled(DebugScreenEntries.VISUALIZE_BLOCK_LIGHT_LEVELS);
        boolean skyLight = entries.isCurrentlyEnabled(DebugScreenEntries.VISUALIZE_SKY_LIGHT_LEVELS);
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
        boolean sectionPaths = entries.isCurrentlyEnabled(DebugScreenEntries.CHUNK_SECTION_PATHS);
        boolean sectionVisibility = entries.isCurrentlyEnabled(DebugScreenEntries.CHUNK_SECTION_VISIBILITY);
        if (sectionPaths || sectionVisibility) {
            RENDERERS.add(new ChunkCullingDebugRenderer(sectionPaths, sectionVisibility));
        }
    }

    /** Runs the renderers and draws what they emitted, in the world pass. */
    public static void render(Matrix4f modelView, Matrix4f projection, float partialTicks) {
        long version = DebugHudBackportClient.entries().getCurrentlyEnabledVersion();
        if (version != lastEntriesVersion) {
            lastEntriesVersion = version;
            refreshRendererList();
        }
        if (RENDERERS.isEmpty()) {
            return;
        }
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        DebugFrustum frustum = new DebugFrustum(modelView, projection, camera.x, camera.y, camera.z);
        for (DebugRenderer renderer : RENDERERS) {
            renderer.emitGizmos(camera.x, camera.y, camera.z, frustum, partialTicks);
        }
        GizmoRenderer.render(modelView, projection, camera, true);
    }
}
