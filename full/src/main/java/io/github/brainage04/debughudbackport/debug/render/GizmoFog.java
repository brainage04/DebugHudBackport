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
 * shaders blend the colour towards the fog colour by the larger of two ramps: the environmental
 * one over the straight distance from the camera, and the render distance one over the
 * cylindrical distance (the larger of the horizontal and the vertical distance). Quads, fans and
 * points are not fogged. The environments follow 26.4's {@code FogRenderer} setup (lava,
 * blindness, water, atmospheric with its rain and boss adjustments). 1.16.1's fixed-function fog
 * has neither ramp, and the lines are drawn in screen space, so the blend is done on the colours.
 * The fog colour is the one 1.16.1 computed for this frame.
 */
final class GizmoFog {
    private static final float RAIN_FOG_START_OFFSET = -160.0F;
    private static final float RAIN_FOG_END_OFFSET = -256.0F;
    private static final float MIN_RAIN_FOG_SKY_LIGHT = 8.0F;

    /** 26.4's smoothed rain fog factor; it follows the rain with a lag, so it is carried between frames. */
    private static float rainFogMultiplier;
    private static long lastRainUpdate;

    private final float environmentalStart;
    private final float environmentalEnd;
    private final float renderDistanceStart;
    private final float renderDistanceEnd;
    private final float red;
    private final float green;
    private final float blue;

    private GizmoFog(float environmentalStart, float environmentalEnd, float renderDistanceStart, float renderDistanceEnd) {
        this.environmentalStart = environmentalStart;
        this.environmentalEnd = environmentalEnd;
        this.renderDistanceStart = renderDistanceStart;
        this.renderDistanceEnd = renderDistanceEnd;
        this.red = FogRenderer.fogRed;
        this.green = FogRenderer.fogGreen;
        this.blue = FogRenderer.fogBlue;
    }

    /** No fog at all, for what 26.4 draws with {@code FogMode.NONE}: both ramps never start. */
    static GizmoFog none() {
        return new GizmoFog(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY);
    }

    /** The fog for the frame being drawn, from the main camera. */
    static GizmoFog current(float partialTicks) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        Camera camera = minecraft.gameRenderer.getMainCamera();
        float renderDistance = minecraft.options.renderDistance * 16;
        float start;
        float end;

        Entity entity = camera.getEntity();
        FluidState fluid = camera.getFluidInCamera();
        LivingEntity living = entity instanceof LivingEntity ? (LivingEntity) entity : null;
        MobEffectInstance blindness = living == null ? null : living.getEffect(MobEffects.BLINDNESS);
        if (fluid.is(FluidTags.LAVA)) {
            if (entity.isSpectator()) {
                start = -8.0F;
                end = renderDistance * 0.5F;
            } else if (living != null && living.hasEffect(MobEffects.FIRE_RESISTANCE)) {
                start = 0.0F;
                end = 5.0F;
            } else {
                start = 0.25F;
                end = 1.0F;
            }
        } else if (blindness != null) {
            float distance = Mth.lerp(Math.min(1.0F, blindness.getDuration() / 20.0F), renderDistance, 5.0F);
            start = distance * 0.25F;
            end = distance;
        } else if (fluid.is(FluidTags.WATER)) {
            start = -8.0F;
            end = 96.0F;
            if (entity instanceof LocalPlayer) {
                end *= Math.max(0.25F, ((LocalPlayer) entity).getWaterVision());
            }
        } else {
            if (level != null && level.dimension() == Level.NETHER) {
                start = 10.0F;
                end = 96.0F;
            } else {
                start = 0.0F;
                end = 1024.0F;
            }
            float rain = updateRainFogMultiplier(minecraft, level, camera, partialTicks);
            start += RAIN_FOG_START_OFFSET * rain;
            end = Math.max(Math.min(96.0F, end), end + RAIN_FOG_END_OFFSET * rain);
            if (minecraft.gui.getBossOverlay().shouldCreateWorldFog()) {
                start = Math.min(start, 10.0F);
                end = Math.min(end, 96.0F);
            }
        }

        float span = Mth.clamp(renderDistance / 10.0F, 4.0F, 64.0F);
        return new GizmoFog(start, end, renderDistance - span, renderDistance);
    }

    private static float updateRainFogMultiplier(Minecraft minecraft, ClientLevel level, Camera camera, float partialTicks) {
        long now = System.nanoTime();
        float deltaTicks = lastRainUpdate == 0L ? 0.0F : Math.min(5.0F, (now - lastRainUpdate) / 50_000_000.0F);
        lastRainUpdate = now;
        if (level == null) {
            return 0.0F;
        }
        BlockPos pos = camera.getBlockPosition();
        Biome biome = level.getBiome(pos);
        boolean rainsInBiome = biome.getPrecipitation() != Biome.Precipitation.NONE;
        float skyLight = Mth.clamp(
                (level.getLightEngine().getLayerListener(LightLayer.SKY).getLightValue(pos) - MIN_RAIN_FOG_SKY_LIGHT) / 7.0F, 0.0F, 1.0F);
        float target = level.getRainLevel(partialTicks) * skyLight * (rainsInBiome ? 1.0F : 0.5F);
        rainFogMultiplier += (target - rainFogMultiplier) * deltaTicks * 0.2F;
        return rainFogMultiplier;
    }

    /** The straight distance from the camera of a position relative to it: 26.4's {@code fog_spherical_distance}. */
    static float sphericalDistance(float x, float y, float z) {
        return (float) Math.sqrt(x * x + y * y + z * z);
    }

    /** The larger of the horizontal and the vertical distance: 26.4's {@code fog_cylindrical_distance}. */
    static float cylindricalDistance(float x, float y, float z) {
        return Math.max((float) Math.sqrt(x * x + z * z), Math.abs(y));
    }

    /**
     * The fog 26.4's shaders blend in, 0 (none) to 1 (fully the fog colour), for the two distances.
     * The shaders get the distances per vertex and interpolate them across a line, so for a line they
     * are the interpolated ones, not those of the fragment's actual position.
     */
    float value(float sphericalDistance, float cylindricalDistance) {
        return Math.max(
                linear(sphericalDistance, environmentalStart, environmentalEnd),
                linear(cylindricalDistance, renderDistanceStart, renderDistanceEnd));
    }

    /**
     * Where along a line (0 at its start, 1 at its end) the fog stops being linear, given the two
     * distances at its ends, which are interpolated linearly along it: where either ramp starts or
     * ends, and where the two ramps cross. Between consecutive values the fog is a straight line in
     * the parameter, so colours worked out at them are exact. Starts with 0 and ends with 1.
     */
    float[] splitPoints(float sphericalStart, float cylindricalStart, float sphericalEnd, float cylindricalEnd) {
        float[] candidates = new float[6];
        int count = 0;
        count = addRampEdges(candidates, count, sphericalStart, sphericalEnd, environmentalStart, environmentalEnd);
        count = addRampEdges(candidates, count, cylindricalStart, cylindricalEnd, renderDistanceStart, renderDistanceEnd);
        float[] points = new float[count + 2];
        System.arraycopy(candidates, 0, points, 1, count);
        points[count + 1] = 1.0F;
        Arrays.sort(points);
        // The ramps can cross inside a stretch where both are linear; split there too.
        float[] result = new float[points.length * 2];
        int resultCount = 0;
        for (int i = 0; i < points.length; i++) {
            if (i > 0) {
                float a = points[i - 1];
                float b = points[i];
                float differenceA = rampDifference(a, sphericalStart, cylindricalStart, sphericalEnd, cylindricalEnd);
                float differenceB = rampDifference(b, sphericalStart, cylindricalStart, sphericalEnd, cylindricalEnd);
                if (differenceA * differenceB < 0.0F) {
                    result[resultCount++] = a + (b - a) * differenceA / (differenceA - differenceB);
                }
            }
            result[resultCount++] = points[i];
        }
        return Arrays.copyOf(result, resultCount);
    }

    private static int addRampEdges(float[] into, int count, float distanceStart, float distanceEnd, float rampStart, float rampEnd) {
        if (distanceStart == distanceEnd) {
            return count;
        }
        for (float edge : new float[] {rampStart, rampEnd}) {
            float t = (edge - distanceStart) / (distanceEnd - distanceStart);
            if (t > 0.0F && t < 1.0F) {
                into[count++] = t;
            }
        }
        return count;
    }

    /** The environmental ramp's fog minus the render distance ramp's at parameter {@code t} along a line. */
    private float rampDifference(float t, float sphericalStart, float cylindricalStart, float sphericalEnd, float cylindricalEnd) {
        return linear(sphericalStart + (sphericalEnd - sphericalStart) * t, environmentalStart, environmentalEnd)
                - linear(cylindricalStart + (cylindricalEnd - cylindricalStart) * t, renderDistanceStart, renderDistanceEnd);
    }

    private static float linear(float distance, float start, float end) {
        if (distance <= start) {
            return 0.0F;
        }
        if (distance >= end) {
            return 1.0F;
        }
        return (distance - start) / (end - start);
    }

    /** {@code argb} blended towards the fog colour as 26.4 does; the alpha is kept. */
    int apply(int argb, float fog) {
        if (fog <= 0.0F) {
            return argb;
        }
        int r = Mth.floor(Mth.lerp(fog, Argb.red(argb), red * 255.0F) + 0.5F);
        int g = Mth.floor(Mth.lerp(fog, Argb.green(argb), green * 255.0F) + 0.5F);
        int b = Mth.floor(Mth.lerp(fog, Argb.blue(argb), blue * 255.0F) + 0.5F);
        return Argb.color(Argb.alpha(argb), r, g, b);
    }
}
