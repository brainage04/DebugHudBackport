package io.github.brainage04.debughudbackport.debug.render;

import java.util.Arrays;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.material.FluidState;

/**
 * The fog 26.4 applies to the lines and labels of the debug renderers. 26.4's line and world text
 * shaders blend the colour towards the fog colour by the larger of two ramps: the environmental one
 * over the straight distance from the camera, and the render distance one over the cylindrical
 * distance (the larger of the horizontal and the vertical distance). Quads, fans and points are not
 * fogged. The environments follow 26.4's {@code FogRenderer} setup (lava, blindness, water,
 * atmospheric with its rain and boss adjustments). 1.16.1's fixed-function fog has neither ramp,
 * and the lines are drawn in screen space, so the blend is done on the colours. The fog colour is
 * the one 1.16.1 computed for this frame.
 */
final class GizmoFog {

    private static final float OVERWORLD_FOG_END = 1024.0F;
    private static final float FLUID_FOG_START = 8.0F;
    private static final float QUARTER_FACTOR = 0.25F;
    private static final float FOG_END_LIMIT = 96.0F;
    private static final float NETHER_FOG_START = 10.0F;
    private static final float SPECTATOR_LAVA_FOG_FACTOR = 0.5F;
    private static final float LAVA_RESISTANT_FOG_END = 5.0F;
    private static final float RAIN_FOG_LERP = 0.2F;
    private static final int CANDIDATE_COUNT = 6;
    private static final float RAIN_FOG_START_OFFSET = -160.0F;
    private static final float RAIN_FOG_END_OFFSET = -256.0F;
    private static final float MIN_RAIN_FOG_SKY_LIGHT = 8.0F;

    /**
     * 26.4's smoothed rain fog factor; it follows the rain with a lag, so it is carried between
     * frames.
     */
    private static float rainFogMultiplier;

    private static long lastRainUpdate;

    private final float environmentalStart;
    private final float environmentalEnd;
    private final float renderDistanceStart;
    private final float renderDistanceEnd;
    private final float red;
    private final float green;
    private final float blue;

    private GizmoFog(
            final float environmentalStart,
            final float environmentalEnd,
            final float renderDistanceStart,
            final float renderDistanceEnd) {
        this.environmentalStart = environmentalStart;
        this.environmentalEnd = environmentalEnd;
        this.renderDistanceStart = renderDistanceStart;
        this.renderDistanceEnd = renderDistanceEnd;
        this.red = FogRenderer.fogRed;
        this.green = FogRenderer.fogGreen;
        this.blue = FogRenderer.fogBlue;
    }

    static GizmoFog none() {
        return new GizmoFog(
                Float.POSITIVE_INFINITY,
                Float.POSITIVE_INFINITY,
                Float.POSITIVE_INFINITY,
                Float.POSITIVE_INFINITY);
    }

    static GizmoFog current(final float partialTicks) {
        final Minecraft minecraft = Minecraft.getInstance();
        final ClientLevel level = minecraft.level;
        final Camera camera = minecraft.gameRenderer.getMainCamera();
        final float renderDistance = minecraft.options.renderDistance * 16;
        float start;
        float end;

        final Entity entity = camera.getEntity();
        final FluidState fluid = camera.getFluidInCamera();
        final LivingEntity living = entity instanceof LivingEntity ? (LivingEntity) entity : null;
        final MobEffectInstance blindness =
                living == null ? null : living.getEffect(MobEffects.BLINDNESS);
        if (fluid.is(FluidTags.LAVA)) {
            if (entity.isSpectator()) {
                start = -FLUID_FOG_START;
                end = renderDistance * SPECTATOR_LAVA_FOG_FACTOR;
            } else if (living != null && living.hasEffect(MobEffects.FIRE_RESISTANCE)) {
                start = 0.0F;
                end = LAVA_RESISTANT_FOG_END;
            } else {
                start = QUARTER_FACTOR;
                end = 1.0F;
            }
        } else if (blindness != null) {
            final float distance =
                    Mth.lerp(Math.min(1.0F, blindness.getDuration() / 20.0F), renderDistance, 5.0F);
            start = distance * QUARTER_FACTOR;
            end = distance;
        } else if (fluid.is(FluidTags.WATER)) {
            start = -FLUID_FOG_START;
            end = FOG_END_LIMIT;
            if (entity instanceof LocalPlayer) {
                end *= Math.max(QUARTER_FACTOR, ((LocalPlayer) entity).getWaterVision());
            }
        } else {
            if (level != null && level.dimension() == Level.NETHER) {
                start = NETHER_FOG_START;
                end = FOG_END_LIMIT;
            } else {
                start = 0.0F;
                end = OVERWORLD_FOG_END;
            }
            final float rain = updateRainFogMultiplier(minecraft, level, camera, partialTicks);
            start += RAIN_FOG_START_OFFSET * rain;
            end = Math.max(Math.min(FOG_END_LIMIT, end), end + RAIN_FOG_END_OFFSET * rain);
            if (minecraft.gui.getBossOverlay().shouldCreateWorldFog()) {
                start = Math.min(start, NETHER_FOG_START);
                end = Math.min(end, FOG_END_LIMIT);
            }
        }

        final float span = Mth.clamp(renderDistance / 10.0F, 4.0F, 64.0F);
        return new GizmoFog(start, end, renderDistance - span, renderDistance);
    }

    private static float updateRainFogMultiplier(
            final Minecraft minecraft,
            final ClientLevel level,
            final Camera camera,
            final float partialTicks) {
        final long now = System.nanoTime();
        final float deltaTicks =
                lastRainUpdate == 0L
                        ? 0.0F
                        : Math.min(5.0F, (now - lastRainUpdate) / 50_000_000.0F);
        lastRainUpdate = now;
        if (level == null) {
            return 0.0F;
        }
        final BlockPos pos = camera.getBlockPosition();
        final Biome biome = level.getBiome(pos);
        final boolean rainsInBiome = biome.getPrecipitation() != Biome.Precipitation.NONE;
        final float skyLight =
                Mth.clamp(
                        (level.getLightEngine().getLayerListener(LightLayer.SKY).getLightValue(pos)
                                        - MIN_RAIN_FOG_SKY_LIGHT)
                                / 7.0F,
                        0.0F,
                        1.0F);
        final float target =
                level.getRainLevel(partialTicks) * skyLight * (rainsInBiome ? 1.0F : 0.5F);
        rainFogMultiplier += (target - rainFogMultiplier) * deltaTicks * RAIN_FOG_LERP;
        return rainFogMultiplier;
    }

    static float sphericalDistance(final float x, final float y, final float z) {
        return (float) Math.sqrt(x * x + y * y + z * z);
    }

    static float cylindricalDistance(final float x, final float y, final float z) {
        return Math.max((float) Math.sqrt(x * x + z * z), Math.abs(y));
    }

    /**
     * The fog 26.4's shaders blend in, 0 (none) to 1 (fully the fog colour), for the two distances.
     * The shaders get the distances per vertex and interpolate them across a line, so for a line
     * they are the interpolated ones, not those of the fragment's actual position.
     */
    float value(final float sphericalDistance, final float cylindricalDistance) {
        return Math.max(
                linear(sphericalDistance, this.environmentalStart, this.environmentalEnd),
                linear(cylindricalDistance, this.renderDistanceStart, this.renderDistanceEnd));
    }

    float[] splitPoints(
            final float sphericalStart,
            final float cylindricalStart,
            final float sphericalEnd,
            final float cylindricalEnd) {
        final float[] candidates = new float[CANDIDATE_COUNT];
        int count = 0;
        count =
                addRampEdges(
                        candidates,
                        count,
                        sphericalStart,
                        sphericalEnd,
                        this.environmentalStart,
                        this.environmentalEnd);
        count =
                addRampEdges(
                        candidates,
                        count,
                        cylindricalStart,
                        cylindricalEnd,
                        this.renderDistanceStart,
                        this.renderDistanceEnd);
        final float[] points = new float[count + 2];
        System.arraycopy(candidates, 0, points, 1, count);
        points[count + 1] = 1.0F;
        Arrays.sort(points);
        // The ramps can cross inside a stretch where both are linear; split there too.
        final float[] result = new float[points.length * 2];
        int resultCount = 0;
        for (int i = 0; i < points.length; i++) {
            if (i > 0) {
                final float a = points[i - 1];
                final float b = points[i];
                final float differenceA =
                        this.rampDifference(
                                a, sphericalStart, cylindricalStart, sphericalEnd, cylindricalEnd);
                final float differenceB =
                        this.rampDifference(
                                b, sphericalStart, cylindricalStart, sphericalEnd, cylindricalEnd);
                if (differenceA * differenceB < 0.0F) {
                    result[resultCount++] = a + (b - a) * differenceA / (differenceA - differenceB);
                }
            }
            result[resultCount++] = points[i];
        }
        return Arrays.copyOf(result, resultCount);
    }

    private static int addRampEdges(
            final float[] into,
            final int startCount,
            final float distanceStart,
            final float distanceEnd,
            final float rampStart,
            final float rampEnd) {
        int count = startCount;
        if (distanceStart == distanceEnd) {
            return count;
        }
        for (float edge : new float[] {rampStart, rampEnd}) {
            final float t = (edge - distanceStart) / (distanceEnd - distanceStart);
            if (t > 0.0F && t < 1.0F) {
                into[count++] = t;
            }
        }
        return count;
    }

    private float rampDifference(
            final float t,
            final float sphericalStart,
            final float cylindricalStart,
            final float sphericalEnd,
            final float cylindricalEnd) {
        return linear(
                        sphericalStart + (sphericalEnd - sphericalStart) * t,
                        this.environmentalStart,
                        this.environmentalEnd)
                - linear(
                        cylindricalStart + (cylindricalEnd - cylindricalStart) * t,
                        this.renderDistanceStart,
                        this.renderDistanceEnd);
    }

    private static float linear(final float distance, final float start, final float end) {
        if (distance <= start) {
            return 0.0F;
        }
        if (distance >= end) {
            return 1.0F;
        }
        return (distance - start) / (end - start);
    }

    int apply(final int argb, final float fog) {
        if (fog <= 0.0F) {
            return argb;
        }
        final int r = Mth.floor(Mth.lerp(fog, Argb.red(argb), this.red * 255.0F) + 0.5F);
        final int g = Mth.floor(Mth.lerp(fog, Argb.green(argb), this.green * 255.0F) + 0.5F);
        final int b = Mth.floor(Mth.lerp(fog, Argb.blue(argb), this.blue * 255.0F) + 0.5F);
        return Argb.color(Argb.alpha(argb), r, g, b);
    }
}
