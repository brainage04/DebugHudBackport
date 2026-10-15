package io.github.brainage04.debughudbackport.debug;

import io.github.brainage04.debughudbackport.DebugHudBackportClient;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL33;
import org.lwjgl.opengl.GLCapabilities;

/**
 * 26.4's GPU utilization: the GPU time of one frame (from timestamp queries around the frame) as a
 * percentage of that frame's CPU time, averaged over the last three measured frames. Only measured
 * while the {@code gpu_utilization} entry is shown, as in 26.4.
 */
public final class GpuUtilization {
    private static final int ROTATIONS = 3;

    private static int[] queries;
    private static boolean supported = true;
    private static boolean started;
    private static boolean awaiting;
    private static boolean recordingFrame;
    private static int rotation;
    private static final long[] results = new long[ROTATIONS];
    private static long savedCpuDuration = 1;
    private static double utilization;

    private GpuUtilization() {}

    public static double get() {
        return utilization;
    }

    /** At the start of a frame, before anything is drawn. */
    public static void beginFrame() {
        recordingFrame = false;
        if (!DebugHudBackportClient.entries().isCurrentlyEnabled(DebugScreenEntries.GPU_UTILIZATION) || !isSupported()) {
            utilization = 0.0;
            return;
        }
        pollResults();
        if (!awaiting && !started) {
            rotation = (rotation + 1) % ROTATIONS;
            GL33.glQueryCounter(queries[rotation * 2], GL33.GL_TIMESTAMP);
            started = true;
            recordingFrame = true;
        }
    }

    /** After the frame is drawn, before the buffers are swapped. */
    public static void endFrame() {
        if (recordingFrame && started) {
            GL33.glQueryCounter(queries[rotation * 2 + 1], GL33.GL_TIMESTAMP);
            started = false;
            awaiting = true;
        }
    }

    /** With the frame's CPU duration, including the frame limiter, as 26.4 measures it. */
    public static void frameDuration(long nanos) {
        if (recordingFrame) {
            savedCpuDuration = Math.max(1, nanos);
        }
        if (queries != null && DebugHudBackportClient.entries().isCurrentlyEnabled(DebugScreenEntries.GPU_UTILIZATION)) {
            long average = 0;
            for (long result : results) {
                average += result;
            }
            utilization = average / ROTATIONS * 100.0 / savedCpuDuration;
        }
    }

    private static void pollResults() {
        if (!awaiting) {
            return;
        }
        int start = queries[rotation * 2];
        int end = queries[rotation * 2 + 1];
        if (GL15.glGetQueryObjecti(start, GL15.GL_QUERY_RESULT_AVAILABLE) != 0
                && GL15.glGetQueryObjecti(end, GL15.GL_QUERY_RESULT_AVAILABLE) != 0) {
            results[rotation] = GL33.glGetQueryObjecti64(end, GL15.GL_QUERY_RESULT)
                    - GL33.glGetQueryObjecti64(start, GL15.GL_QUERY_RESULT);
            awaiting = false;
        }
    }

    private static boolean isSupported() {
        if (queries == null && supported) {
            GLCapabilities capabilities = GL.getCapabilities();
            supported = capabilities.OpenGL33 || capabilities.GL_ARB_timer_query;
            if (supported) {
                queries = new int[ROTATIONS * 2];
                GL15.glGenQueries(queries);
            }
        }
        return supported;
    }
}
