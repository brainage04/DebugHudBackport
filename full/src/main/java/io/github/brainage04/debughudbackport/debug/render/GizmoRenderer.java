package io.github.brainage04.debughudbackport.debug.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.math.Matrix4f;
import com.mojang.math.Vector4f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.opengl.GL11;

/**
 * Draws the gizmos collected this frame the way 26.4's {@code GizmoFeatureRenderer} does: filled
 * quads translucent without depth writes, lines and points a fixed number of window pixels wide
 * (26.4's line shader, done on the CPU because 1.16.1's GL line width is unreliable), and text as
 * camera-facing billboards. Always-on-top gizmos are drawn last without the depth test.
 */
public final class GizmoRenderer {
    /** 26.4's line shader pulls lines 1/256 towards the camera so they win against faces they lie on. */
    private static final float VIEW_SHRINK = 1.0F - 1.0F / 256.0F;
    private static final float NEAR_CLIP = -0.05F;
    private static final int FULL_BRIGHT = 0xF000F0;

    private GizmoRenderer() {}

    /**
     * @param modelView the camera rotation, as passed to {@code LevelRenderer.renderLevel}
     * @param projection the projection the gizmos are drawn with: the world projection, as passed to
     *     {@code LevelRenderer.renderLevel}, or the HUD one for the 3D crosshair
     * @param fogged whether the lines and labels fade into the frame's fog; 26.4 draws its 3D crosshair
     *     with fog off
     */
    public static void render(Matrix4f modelView, Matrix4f projection, Vec3 camera, boolean fogged) {
        Primitives standard = new Primitives();
        Primitives onTop = new Primitives();
        Gizmos.drain(standard, onTop);
        if (standard.isEmpty() && onTop.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        float screenWidth = minecraft.getWindow().getWidth();
        float screenHeight = minecraft.getWindow().getHeight();

        RenderSystem.matrixMode(GL11.GL_PROJECTION);
        RenderSystem.pushMatrix();
        RenderSystem.loadIdentity();
        RenderSystem.multMatrix(projection);
        RenderSystem.matrixMode(GL11.GL_MODELVIEW);
        RenderSystem.pushMatrix();
        RenderSystem.loadIdentity();
        RenderSystem.multMatrix(modelView);
        RenderSystem.disableLighting();
        RenderSystem.disableFog();

        Projector projector = new Projector(
                modelView, projection, camera, screenWidth, screenHeight,
                fogged ? GizmoFog.current(minecraft.getFrameTime()) : GizmoFog.none());
        drawGroups(standard, projector, camera, false);
        drawGroups(onTop, projector, camera, true);
        RenderSystem.enableDepthTest();

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.enableAlphaTest();
        RenderSystem.disableBlend();
        RenderSystem.enableTexture();
        RenderSystem.enableFog();
        RenderSystem.matrixMode(GL11.GL_PROJECTION);
        RenderSystem.popMatrix();
        RenderSystem.matrixMode(GL11.GL_MODELVIEW);
        RenderSystem.popMatrix();
    }

    private static void drawGroups(Primitives primitives, Projector projector, Vec3 camera, boolean onTop) {
        for (Primitives.Group group : new Primitives.Group[] {primitives.opaque, primitives.translucent}) {
            if (group.isEmpty()) {
                continue;
            }
            drawQuads(group, camera, onTop);
            drawLines(group, projector, onTop);
            drawTexts(group, camera, projector.fog, onTop);
            drawPoints(group, projector, onTop);
        }
    }

    /** Untextured, blended, double-sided; text rendering resets some of this. */
    private static void colorState(boolean onTop, boolean depthWrite) {
        RenderSystem.disableTexture();
        RenderSystem.disableAlphaTest();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        if (onTop) {
            RenderSystem.disableDepthTest();
        } else {
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(GL11.GL_LEQUAL);
        }
        RenderSystem.depthMask(depthWrite);
    }

    private static void drawQuads(Primitives.Group group, Vec3 camera, boolean onTop) {
        if (group.quads.isEmpty()) {
            return;
        }
        colorState(onTop, false);
        BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (Primitives.Quad quad : group.quads) {
            vertex(builder, quad.a.subtract(camera), quad.color);
            vertex(builder, quad.b.subtract(camera), quad.color);
            vertex(builder, quad.c.subtract(camera), quad.color);
            vertex(builder, quad.d.subtract(camera), quad.color);
        }
        Tesselator.getInstance().end();
    }

    private static void drawLines(Primitives.Group group, Projector projector, boolean onTop) {
        if (group.lines.isEmpty()) {
            return;
        }
        colorState(onTop, group.opaque);
        // LevelRenderer leaves flat shading on, which would give each quad its last vertex's colour.
        RenderSystem.shadeModel(GL11.GL_SMOOTH);
        projector.beginLineSpace();
        BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (Primitives.Line line : group.lines) {
            projector.line(builder, line.start, line.end, line.color, line.width);
        }
        Tesselator.getInstance().end();
        projector.endScreenSpace();
        RenderSystem.shadeModel(GL11.GL_FLAT);
    }

    private static void drawPoints(Primitives.Group group, Projector projector, boolean onTop) {
        if (group.points.isEmpty()) {
            return;
        }
        colorState(onTop, true);
        projector.beginScreenSpace();
        BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (Primitives.Point point : group.points) {
            projector.point(builder, point.pos, point.color, point.size);
        }
        Tesselator.getInstance().end();
        projector.endScreenSpace();
    }

    private static void drawTexts(Primitives.Group group, Vec3 camera, GizmoFog fog, boolean onTop) {
        if (group.texts.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Font font = minecraft.font;
        MultiBufferSource.BufferSource buffers = MultiBufferSource.immediate(Tesselator.getInstance().getBuilder());
        PoseStack poseStack = new PoseStack();
        for (Primitives.Text text : group.texts) {
            TextStyle style = text.style;
            poseStack.pushPose();
            poseStack.translate(text.pos.x - camera.x, text.pos.y - camera.y, text.pos.z - camera.z);
            poseStack.mulPose(minecraft.getEntityRenderDispatcher().cameraOrientation());
            float scale = style.scale / 16.0F;
            poseStack.scale(-scale, -scale, scale);
            float x = style.adjustLeft.isPresent()
                    ? (float) -style.adjustLeft.getAsDouble() / style.scale
                    : -font.width(text.text) / 2.0F;
            float textX = (float) (text.pos.x - camera.x);
            float textY = (float) (text.pos.y - camera.y);
            float textZ = (float) (text.pos.z - camera.z);
            float fogValue = fog.value(GizmoFog.sphericalDistance(textX, textY, textZ), GizmoFog.cylindricalDistance(textX, textY, textZ));
            font.drawInBatch(text.text, x, 0.0F, fog.apply(style.color, fogValue), false, poseStack.last().pose(), buffers, onTop, 0, FULL_BRIGHT);
            poseStack.popPose();
        }
        buffers.endBatch();
    }

    private static void vertex(BufferBuilder builder, Vec3 pos, int color) {
        builder.vertex(pos.x, pos.y, pos.z)
                .color(Argb.red(color), Argb.green(color), Argb.blue(color), Argb.alpha(color))
                .endVertex();
    }

    /** Projects camera-relative points to normalised device coordinates, like 26.4's line shader. */
    private static final class Projector {
        private final Matrix4f modelView;
        private final Matrix4f projection;
        private final Vec3 camera;
        private final float screenWidth;
        private final float screenHeight;
        final GizmoFog fog;
        /** The projection's x and y scales: view-space offsets to clip-space offsets. */
        private final float projectionX;
        private final float projectionY;

        Projector(Matrix4f modelView, Matrix4f projection, Vec3 camera, float screenWidth, float screenHeight, GizmoFog fog) {
            this.modelView = modelView;
            this.projection = projection;
            this.camera = camera;
            this.screenWidth = screenWidth;
            this.screenHeight = screenHeight;
            this.fog = fog;
            Vector4f xAxis = new Vector4f(1.0F, 0.0F, 0.0F, 0.0F);
            xAxis.transform(projection);
            Vector4f yAxis = new Vector4f(0.0F, 1.0F, 0.0F, 0.0F);
            yAxis.transform(projection);
            this.projectionX = xAxis.x();
            this.projectionY = yAxis.y();
        }

        void beginScreenSpace() {
            RenderSystem.matrixMode(GL11.GL_PROJECTION);
            RenderSystem.pushMatrix();
            RenderSystem.loadIdentity();
            RenderSystem.matrixMode(GL11.GL_MODELVIEW);
            RenderSystem.pushMatrix();
            RenderSystem.loadIdentity();
        }

        /**
         * Lines are drawn in view space with the world projection, so the hardware interpolates
         * their colours (the fog) perspective-correct along them, as it does 26.4's distance
         * varyings. Points are flat and use {@link #beginScreenSpace()}.
         */
        void beginLineSpace() {
            RenderSystem.matrixMode(GL11.GL_PROJECTION);
            RenderSystem.pushMatrix();
            RenderSystem.loadIdentity();
            RenderSystem.multMatrix(projection);
            RenderSystem.matrixMode(GL11.GL_MODELVIEW);
            RenderSystem.pushMatrix();
            RenderSystem.loadIdentity();
        }

        void endScreenSpace() {
            RenderSystem.matrixMode(GL11.GL_PROJECTION);
            RenderSystem.popMatrix();
            RenderSystem.matrixMode(GL11.GL_MODELVIEW);
            RenderSystem.popMatrix();
        }

        private Vector4f toView(Vec3 world) {
            Vector4f view = new Vector4f((float) (world.x - camera.x), (float) (world.y - camera.y), (float) (world.z - camera.z), 1.0F);
            view.transform(modelView);
            return view;
        }

        /** Clip coordinates of a view-space point, shrunk towards the camera as 26.4's lines are. */
        private Vector4f toClip(Vector4f view, boolean shrink) {
            float factor = shrink ? VIEW_SHRINK : 1.0F;
            Vector4f clip = new Vector4f(view.x() * factor, view.y() * factor, view.z() * factor, 1.0F);
            clip.transform(projection);
            return clip;
        }

        /**
         * Draws a line as 26.4's line shader does, but with the fog of its fragments worked out
         * here. The shader fogs by the two distances of each vertex, interpolated along the line
         * perspective-correct, so a chunk border guide whose clipped ends are both far away is
         * fogged along its whole length, even where it passes the camera. The line is cut where
         * the fog ramps start, end or cross, so that the colours at the cuts (interpolated by
         * the hardware, perspective-correct, in view space) give the same fog everywhere.
         */
        void line(BufferBuilder builder, Vec3 start, Vec3 end, int color, float width) {
            float startX = (float) (start.x - camera.x);
            float startY = (float) (start.y - camera.y);
            float startZ = (float) (start.z - camera.z);
            float endX = (float) (end.x - camera.x);
            float endY = (float) (end.y - camera.y);
            float endZ = (float) (end.z - camera.z);
            Vector4f startView = toView(start);
            Vector4f endView = toView(end);
            boolean startBehind = startView.z() > NEAR_CLIP;
            boolean endBehind = endView.z() > NEAR_CLIP;
            if (startBehind && endBehind) {
                return;
            }
            if (startBehind || endBehind) {
                float denominator = endView.z() - startView.z();
                if (Math.abs(denominator) < 1.0E-9F) {
                    return;
                }
                float t = Math.max(0.0F, Math.min(1.0F, (NEAR_CLIP - startView.z()) / denominator));
                Vector4f intersection = new Vector4f(
                        startView.x() + (endView.x() - startView.x()) * t,
                        startView.y() + (endView.y() - startView.y()) * t,
                        startView.z() + (endView.z() - startView.z()) * t,
                        1.0F);
                float x = startX + (endX - startX) * t;
                float y = startY + (endY - startY) * t;
                float z = startZ + (endZ - startZ) * t;
                if (startBehind) {
                    startView = intersection;
                    startX = x;
                    startY = y;
                    startZ = z;
                } else {
                    endView = intersection;
                    endX = x;
                    endY = y;
                    endZ = z;
                }
            }
            float startSpherical = GizmoFog.sphericalDistance(startX, startY, startZ);
            float startCylindrical = GizmoFog.cylindricalDistance(startX, startY, startZ);
            float endSpherical = GizmoFog.sphericalDistance(endX, endY, endZ);
            float endCylindrical = GizmoFog.cylindricalDistance(endX, endY, endZ);
            float[] splits = fog.splitPoints(startSpherical, startCylindrical, endSpherical, endCylindrical);
            Vector4f previousView = startView;
            int previousColor = fog.apply(color, fog.value(startSpherical, startCylindrical));
            for (int split = 1; split < splits.length; split++) {
                float t = splits[split];
                Vector4f nextView = split == splits.length - 1
                        ? endView
                        : new Vector4f(
                                startView.x() + (endView.x() - startView.x()) * t,
                                startView.y() + (endView.y() - startView.y()) * t,
                                startView.z() + (endView.z() - startView.z()) * t,
                                1.0F);
                // The vertex distances, interpolated along the line.
                float nextFog = fog.value(
                        startSpherical + (endSpherical - startSpherical) * t,
                        startCylindrical + (endCylindrical - startCylindrical) * t);
                int nextColor = fog.apply(color, nextFog);
                lineSegment(builder, previousView, nextView, previousColor, nextColor, width);
                previousView = nextView;
                previousColor = nextColor;
            }
        }

        /**
         * One quad of a line, {@code width} window pixels wide, from view-space {@code startView} to
         * {@code endView}. The corners are the ends moved sideways in the view plane by the clip-space
         * offset 26.4's shader applies (a screen-space offset times w), so they keep the ends' depth
         * and w and the hardware interpolates perspective-correct.
         */
        private void lineSegment(
                BufferBuilder builder, Vector4f startView, Vector4f endView, int startColor, int endColor, float width) {
            float startX = startView.x() * VIEW_SHRINK;
            float startY = startView.y() * VIEW_SHRINK;
            float startZ = startView.z() * VIEW_SHRINK;
            float endX = endView.x() * VIEW_SHRINK;
            float endY = endView.y() * VIEW_SHRINK;
            float endZ = endView.z() * VIEW_SHRINK;
            Vector4f startClip = toClip(startView, true);
            Vector4f endClip = toClip(endView, true);
            float x0 = startClip.x() / startClip.w();
            float y0 = startClip.y() / startClip.w();
            float x1 = endClip.x() / endClip.w();
            float y1 = endClip.y() / endClip.w();
            float dx = (x1 - x0) * screenWidth;
            float dy = (y1 - y0) * screenHeight;
            float length = (float) Math.sqrt(dx * dx + dy * dy);
            if (length < 1.0E-6F) {
                return;
            }
            float offsetX = -dy / length * width / screenWidth;
            float offsetY = dx / length * width / screenHeight;
            if (offsetX < 0.0F) {
                offsetX = -offsetX;
                offsetY = -offsetY;
            }
            float startOffsetX = offsetX * startClip.w() / projectionX;
            float startOffsetY = offsetY * startClip.w() / projectionY;
            float endOffsetX = offsetX * endClip.w() / projectionX;
            float endOffsetY = offsetY * endClip.w() / projectionY;
            viewVertex(builder, startX + startOffsetX, startY + startOffsetY, startZ, startColor);
            viewVertex(builder, startX - startOffsetX, startY - startOffsetY, startZ, startColor);
            viewVertex(builder, endX - endOffsetX, endY - endOffsetY, endZ, endColor);
            viewVertex(builder, endX + endOffsetX, endY + endOffsetY, endZ, endColor);
        }

        private static void viewVertex(BufferBuilder builder, float x, float y, float z, int color) {
            builder.vertex(x, y, z)
                    .color(Argb.red(color), Argb.green(color), Argb.blue(color), Argb.alpha(color))
                    .endVertex();
        }

        void point(BufferBuilder builder, Vec3 pos, int color, float size) {
            Vector4f view = toView(pos);
            if (view.z() > NEAR_CLIP) {
                return;
            }
            Vector4f clip = toClip(view, false);
            float x = clip.x() / clip.w();
            float y = clip.y() / clip.w();
            float z = clip.z() / clip.w();
            float halfX = size / screenWidth;
            float halfY = size / screenHeight;
            ndcVertex(builder, x - halfX, y - halfY, z, color);
            ndcVertex(builder, x + halfX, y - halfY, z, color);
            ndcVertex(builder, x + halfX, y + halfY, z, color);
            ndcVertex(builder, x - halfX, y + halfY, z, color);
        }

        private static void ndcVertex(BufferBuilder builder, float x, float y, float z, int color) {
            builder.vertex(x, y, z)
                    .color(Argb.red(color), Argb.green(color), Argb.blue(color), Argb.alpha(color))
                    .endVertex();
        }
    }
}
