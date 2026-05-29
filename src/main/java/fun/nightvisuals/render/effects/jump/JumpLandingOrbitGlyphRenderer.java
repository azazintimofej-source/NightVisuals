package fun.nightvisuals.render.effects.jump;

import net.minecraft.client.util.math.MatrixStack;

public final class JumpLandingOrbitGlyphRenderer {
    private JumpLandingOrbitGlyphRenderer() {}

    public static void render(MatrixStack ms, float radius, float progress, boolean domeEffect,
                              float r, float g, float b, float alpha) {
        float inv        = 1.0f - progress;
        float orbitRadius = radius * (1.0f - inv * inv * inv);
        float glyphSize  = 0.18f * (1.0f - progress * 0.4f);
        float rotation   = progress * 400f;

        renderBaseOrbit(ms, orbitRadius, glyphSize, rotation, r, g, b, alpha);

        if (!domeEffect) return;

        renderMiddleDomeOrbit(ms, orbitRadius, glyphSize, rotation, progress, r, g, b, alpha);
        renderUpperDomeOrbit(ms, orbitRadius, glyphSize, rotation, progress, r, g, b, alpha);
    }

    private static void renderBaseOrbit(MatrixStack ms, float orbitRadius, float glyphSize,
                                        float rotation, float r, float g, float b, float alpha) {
        JumpLandingOrbitLayerRenderer.render(ms, 12, orbitRadius, 0.0f,
                glyphSize, rotation, r, g, b, alpha);
    }

    private static void renderMiddleDomeOrbit(MatrixStack ms, float orbitRadius, float glyphSize,
                                              float rotation, float progress,
                                              float r, float g, float b, float alpha) {
        JumpLandingOrbitLayerRenderer.render(ms, 10, orbitRadius * 0.85f, 0.9f * progress,
                glyphSize * 0.9f, -rotation * 1.1f, r, g, b, alpha * 0.8f);
    }

    private static void renderUpperDomeOrbit(MatrixStack ms, float orbitRadius, float glyphSize,
                                             float rotation, float progress,
                                             float r, float g, float b, float alpha) {
        JumpLandingOrbitLayerRenderer.render(ms, 7, orbitRadius * 0.5f, 1.8f * progress,
                glyphSize * 0.75f, rotation * 1.3f, r, g, b, alpha * 0.6f);
    }
}