package fun.nightvisuals.render.effects;

import fun.nightvisuals.render.core.NVRenderSystem;

public final class WorldRenderPipeline {
    private WorldRenderPipeline() {
    }

    public static void beginAdditive3D() {
        NVRenderSystem.begin3D(NVRenderSystem.BlendMode.ADDITIVE);
    }

    public static void begin3D(boolean hasDarkColor) {
        NVRenderSystem.begin3D(hasDarkColor ? NVRenderSystem.BlendMode.NORMAL : NVRenderSystem.BlendMode.ADDITIVE);
    }

    public static void beginAlpha3D() {
        NVRenderSystem.begin3D(NVRenderSystem.BlendMode.NORMAL);
    }

    public static void beginLines(float width) {
        NVRenderSystem.beginLines(width, true);
    }

    public static void end() {
        NVRenderSystem.end();
    }
}
