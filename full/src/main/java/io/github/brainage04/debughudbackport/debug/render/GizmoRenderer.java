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

    private static final float PARALLEL_EPSILON = 1.0E-9F;
    private static final float ZERO_LENGTH_EPSILON = 1.0E-6F;

    /**
     * 26.4's line shader pulls lines 1/256 towards the camera so they win against faces they lie
     * on.
     */
    private static final float VIEW_SHRINK = 1.0F - 1.0F / 256.0F;

    private static final float NEAR_CLIP = -0.05F;
    private static final int FULL_BRIGHT = 0xF000F0;

    private GizmoRenderer() {}

    /**
     * @param fogged whether the lines and labels fade into the frame's fog; 26.4 draws its 3D
     *     crosshair with fog off
     */
    public static void render(
            final Matrix4f modelView,
            final Matrix4f projection,
            final Vec3 camera,
            final boolean fogged) {
        final Primitives standard = new Primitives();
        final Primitives onTop = new Primitives();
        Gizmos.drain(standard, onTop);
        if (standard.isEmpty() && onTop.isEmpty()) {
            return;
        }
        final Minecraft minecraft = Minecraft.getInstance();
        final float screenWidth = minecraft.getWindow().getWidth();
        final float screenHeight = minecraft.getWindow().getHeight();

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

        final Projector projector =
                new Projector(
                        modelView,
                        projection,
                        camera,
                        screenWidth,
                        screenHeight,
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

    private static void drawGroups(
            final Primitives primitives,
            final Projector projector,
            final Vec3 camera,
            final boolean onTop) {
        for (Primitives.Group group :
                new Primitives.Group[] {primitives.opaque, primitives.translucent}) {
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
    private static void colorState(final boolean onTop, final boolean depthWrite) {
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

    private static void drawQuads(
            final Primitives.Group group, final Vec3 camera, final boolean onTop) {
        if (group.quads.isEmpty()) {
            return;
        }
        colorState(onTop, false);
        final BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (Primitives.Quad quad : group.quads) {
            vertex(builder, quad.a.subtract(camera), quad.color);
            vertex(builder, quad.b.subtract(camera), quad.color);
            vertex(builder, quad.c.subtract(camera), quad.color);
            vertex(builder, quad.d.subtract(camera), quad.color);
        }
        Tesselator.getInstance().end();
    }

    private static void drawLines(
            final Primitives.Group group, final Projector projector, final boolean onTop) {
        if (group.lines.isEmpty()) {
            return;
        }
        colorState(onTop, group.opaque);
        // LevelRenderer leaves flat shading on, which would give each quad its last vertex's
        // colour.
        RenderSystem.shadeModel(GL11.GL_SMOOTH);
        projector.beginLineSpace();
        final BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (Primitives.EnumLine line : group.lines) {
            projector.line(builder, line.start, line.end, line.color, line.width);
        }
        Tesselator.getInstance().end();
        projector.endScreenSpace();
        RenderSystem.shadeModel(GL11.GL_FLAT);
    }

    private static void drawPoints(
            final Primitives.Group group, final Projector projector, final boolean onTop) {
        if (group.points.isEmpty()) {
            return;
        }
        colorState(onTop, true);
        projector.beginScreenSpace();
        final BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (Primitives.Point point : group.points) {
            projector.point(builder, point.pos, point.color, point.size);
        }
        Tesselator.getInstance().end();
        projector.endScreenSpace();
    }

    private static void drawTexts(
            final Primitives.Group group,
            final Vec3 camera,
            final GizmoFog fog,
            final boolean onTop) {
        if (group.texts.isEmpty()) {
            return;
        }
        final Minecraft minecraft = Minecraft.getInstance();
        final Font font = minecraft.font;
        final MultiBufferSource.BufferSource buffers =
                MultiBufferSource.immediate(Tesselator.getInstance().getBuilder());
        final PoseStack poseStack = new PoseStack();
        for (Primitives.Text text : group.texts) {
            final TextStyle style = text.style;
            poseStack.pushPose();
            poseStack.translate(
                    text.pos.x - camera.x, text.pos.y - camera.y, text.pos.z - camera.z);
            poseStack.mulPose(minecraft.getEntityRenderDispatcher().cameraOrientation());
            final float scale = style.scale / 16.0F;
            poseStack.scale(-scale, -scale, scale);
            final float x =
                    style.adjustLeft.isPresent()
                            ? (float) -style.adjustLeft.getAsDouble() / style.scale
                            : -font.width(text.text) / 2.0F;
            final float textX = (float) (text.pos.x - camera.x);
            final float textY = (float) (text.pos.y - camera.y);
            final float textZ = (float) (text.pos.z - camera.z);
            final float fogValue =
                    fog.value(
                            GizmoFog.sphericalDistance(textX, textY, textZ),
                            GizmoFog.cylindricalDistance(textX, textY, textZ));
            font.drawInBatch(
                    text.text,
                    x,
                    0.0F,
                    fog.apply(style.color, fogValue),
                    false,
                    poseStack.last().pose(),
                    buffers,
                    onTop,
                    0,
                    FULL_BRIGHT);
            poseStack.popPose();
        }
        buffers.endBatch();
    }

    private static void vertex(final BufferBuilder builder, final Vec3 pos, final int color) {
        builder.vertex(pos.x, pos.y, pos.z)
                .color(Argb.red(color), Argb.green(color), Argb.blue(color), Argb.alpha(color))
                .endVertex();
    }

    private static final class Projector {
        private final Matrix4f modelView;
        private final Matrix4f projection;
        private final Vec3 camera;
        private final float screenWidth;
        private final float screenHeight;
        final GizmoFog fog;
        private final float projectionX;
        private final float projectionY;

        Projector(
                final Matrix4f modelView,
                final Matrix4f projection,
                final Vec3 camera,
                final float screenWidth,
                final float screenHeight,
                final GizmoFog fog) {
            this.modelView = modelView;
            this.projection = projection;
            this.camera = camera;
            this.screenWidth = screenWidth;
            this.screenHeight = screenHeight;
            this.fog = fog;
            final Vector4f xAxis = new Vector4f(1.0F, 0.0F, 0.0F, 0.0F);
            xAxis.transform(projection);
            final Vector4f yAxis = new Vector4f(0.0F, 1.0F, 0.0F, 0.0F);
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
            RenderSystem.multMatrix(this.projection);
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

        private Vector4f toView(final Vec3 world) {
            final Vector4f view =
                    new Vector4f(
                            (float) (world.x - this.camera.x),
                            (float) (world.y - this.camera.y),
                            (float) (world.z - this.camera.z),
                            1.0F);
            view.transform(this.modelView);
            return view;
        }

        private Vector4f toClip(final Vector4f view, final boolean shrink) {
            final float factor = shrink ? VIEW_SHRINK : 1.0F;
            final Vector4f clip =
                    new Vector4f(view.x() * factor, view.y() * factor, view.z() * factor, 1.0F);
            clip.transform(this.projection);
            return clip;
        }

        /**
         * Draws a line as 26.4's line shader does, but with the fog of its fragments worked out
         * here. The shader fogs by the two distances of each vertex, interpolated along the line
         * perspective-correct, so a chunk border guide whose clipped ends are both far away is
         * fogged along its whole length, even where it passes the camera. The line is cut where the
         * fog ramps start, end or cross, so that the colours at the cuts (interpolated by the
         * hardware, perspective-correct, in view space) give the same fog everywhere.
         */
        void line(
                final BufferBuilder builder,
                final Vec3 start,
                final Vec3 end,
                final int color,
                final float width) {
            float startX = (float) (start.x - this.camera.x);
            float startY = (float) (start.y - this.camera.y);
            float startZ = (float) (start.z - this.camera.z);
            float endX = (float) (end.x - this.camera.x);
            float endY = (float) (end.y - this.camera.y);
            float endZ = (float) (end.z - this.camera.z);
            Vector4f startView = this.toView(start);
            Vector4f endView = this.toView(end);
            final boolean startBehind = startView.z() > NEAR_CLIP;
            final boolean endBehind = endView.z() > NEAR_CLIP;
            if (startBehind && endBehind) {
                return;
            }
            if (startBehind || endBehind) {
                final float denominator = endView.z() - startView.z();
                if (Math.abs(denominator) < PARALLEL_EPSILON) {
                    return;
                }
                final float t =
                        Math.max(0.0F, Math.min(1.0F, (NEAR_CLIP - startView.z()) / denominator));
                final Vector4f intersection =
                        new Vector4f(
                                startView.x() + (endView.x() - startView.x()) * t,
                                startView.y() + (endView.y() - startView.y()) * t,
                                startView.z() + (endView.z() - startView.z()) * t,
                                1.0F);
                final float x = startX + (endX - startX) * t;
                final float y = startY + (endY - startY) * t;
                final float z = startZ + (endZ - startZ) * t;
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
            final float startSpherical = GizmoFog.sphericalDistance(startX, startY, startZ);
            final float startCylindrical = GizmoFog.cylindricalDistance(startX, startY, startZ);
            final float endSpherical = GizmoFog.sphericalDistance(endX, endY, endZ);
            final float endCylindrical = GizmoFog.cylindricalDistance(endX, endY, endZ);
            final float[] splits =
                    this.fog.splitPoints(
                            startSpherical, startCylindrical, endSpherical, endCylindrical);
            Vector4f previousView = startView;
            int previousColor =
                    this.fog.apply(color, this.fog.value(startSpherical, startCylindrical));
            for (int split = 1; split < splits.length; split++) {
                final float t = splits[split];
                final Vector4f nextView =
                        split == splits.length - 1
                                ? endView
                                : new Vector4f(
                                        startView.x() + (endView.x() - startView.x()) * t,
                                        startView.y() + (endView.y() - startView.y()) * t,
                                        startView.z() + (endView.z() - startView.z()) * t,
                                        1.0F);
                final float nextFog =
                        this.fog.value(
                                startSpherical + (endSpherical - startSpherical) * t,
                                startCylindrical + (endCylindrical - startCylindrical) * t);
                final int nextColor = this.fog.apply(color, nextFog);
                this.lineSegment(builder, previousView, nextView, previousColor, nextColor, width);
                previousView = nextView;
                previousColor = nextColor;
            }
        }

        /**
         * One quad of a line, {@code width} window pixels wide, from view-space {@code startView}
         * to {@code endView}. The corners are the ends moved sideways in the view plane by the
         * clip-space offset 26.4's shader applies (a screen-space offset times w), so they keep the
         * ends' depth and w and the hardware interpolates perspective-correct.
         */
        private void lineSegment(
                final BufferBuilder builder,
                final Vector4f startView,
                final Vector4f endView,
                final int startColor,
                final int endColor,
                final float width) {
            final float startX = startView.x() * VIEW_SHRINK;
            final float startY = startView.y() * VIEW_SHRINK;
            final float startZ = startView.z() * VIEW_SHRINK;
            final float endX = endView.x() * VIEW_SHRINK;
            final float endY = endView.y() * VIEW_SHRINK;
            final float endZ = endView.z() * VIEW_SHRINK;
            final Vector4f startClip = this.toClip(startView, true);
            final Vector4f endClip = this.toClip(endView, true);
            final float x0 = startClip.x() / startClip.w();
            final float y0 = startClip.y() / startClip.w();
            final float x1 = endClip.x() / endClip.w();
            final float y1 = endClip.y() / endClip.w();
            final float dx = (x1 - x0) * this.screenWidth;
            final float dy = (y1 - y0) * this.screenHeight;
            final float length = (float) Math.sqrt(dx * dx + dy * dy);
            if (length < ZERO_LENGTH_EPSILON) {
                return;
            }
            float offsetX = -dy / length * width / this.screenWidth;
            float offsetY = dx / length * width / this.screenHeight;
            if (offsetX < 0.0F) {
                offsetX = -offsetX;
                offsetY = -offsetY;
            }
            final float startOffsetX = offsetX * startClip.w() / this.projectionX;
            final float startOffsetY = offsetY * startClip.w() / this.projectionY;
            final float endOffsetX = offsetX * endClip.w() / this.projectionX;
            final float endOffsetY = offsetY * endClip.w() / this.projectionY;
            viewVertex(builder, startX + startOffsetX, startY + startOffsetY, startZ, startColor);
            viewVertex(builder, startX - startOffsetX, startY - startOffsetY, startZ, startColor);
            viewVertex(builder, endX - endOffsetX, endY - endOffsetY, endZ, endColor);
            viewVertex(builder, endX + endOffsetX, endY + endOffsetY, endZ, endColor);
        }

        private static void viewVertex(
                final BufferBuilder builder,
                final float x,
                final float y,
                final float z,
                final int color) {
            builder.vertex(x, y, z)
                    .color(Argb.red(color), Argb.green(color), Argb.blue(color), Argb.alpha(color))
                    .endVertex();
        }

        void point(final BufferBuilder builder, final Vec3 pos, final int color, final float size) {
            final Vector4f view = this.toView(pos);
            if (view.z() > NEAR_CLIP) {
                return;
            }
            final Vector4f clip = this.toClip(view, false);
            final float x = clip.x() / clip.w();
            final float y = clip.y() / clip.w();
            final float z = clip.z() / clip.w();
            final float halfX = size / this.screenWidth;
            final float halfY = size / this.screenHeight;
            ndcVertex(builder, x - halfX, y - halfY, z, color);
            ndcVertex(builder, x + halfX, y - halfY, z, color);
            ndcVertex(builder, x + halfX, y + halfY, z, color);
            ndcVertex(builder, x - halfX, y + halfY, z, color);
        }

        private static void ndcVertex(
                final BufferBuilder builder,
                final float x,
                final float y,
                final float z,
                final int color) {
            builder.vertex(x, y, z)
                    .color(Argb.red(color), Argb.green(color), Argb.blue(color), Argb.alpha(color))
                    .endVertex();
        }
    }
}
