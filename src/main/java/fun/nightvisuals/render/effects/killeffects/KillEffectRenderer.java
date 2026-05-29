package fun.nightvisuals.render.effects.killeffects;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.module.visuals.KillEffect;
import fun.nightvisuals.render.core.NVRenderSystem;
import fun.nightvisuals.render.effects.KillEffectInstance;
import fun.nightvisuals.render.effects.SoulDissolveRenderer;
import fun.nightvisuals.render.effects.VertexCapture;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.lwjgl.opengl.GL11;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

import static fun.nightvisuals.render.effects.killeffects.KillEffectRenderUtil.*;
import static fun.nightvisuals.render.effects.killeffects.KillEffectMode.*;

public final class KillEffectRenderer {

    private KillEffectRenderer() {}

    private static final float[] AC_BUF = new float[3];

    public static void render(
            List<KillEffectInstance> activeEffects,
            float partialTicks,
            Color colorStart, Color colorEnd,
            float soulHoleHeight,
            float cloudSizeVal, Color cloudColorVal,
            Color overlayColor
    ) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.world == null || mc.player == null
                || activeEffects == null || activeEffects.isEmpty()) {
            return;
        }

        Camera camera = mc.gameRenderer.getCamera();
        if (camera == null) return;

        Vec3d cam = camera.getPos();
        Quaternionf camRot = new Quaternionf(camera.getRotation());
        long now = System.currentTimeMillis();

        List<KillEffectInstance> toRemove = new ArrayList<>();

        setupRender(colorStart, colorEnd);
        try {
            for (KillEffectInstance ef : activeEffects) {
                if (ef == null) {
                    toRemove.add(ef);
                    continue;
                }

                if (ef.durationMs <= 0L) {
                    toRemove.add(ef);
                    continue;
                }

                long elapsed = now - ef.startTime;
                if (elapsed < 0L) elapsed = 0L;

                if (elapsed >= ef.durationMs) {
                    toRemove.add(ef);
                    continue;
                }

                float progress = MathHelper.clamp(
                        (float) elapsed / (float) ef.durationMs, 0.0F, 1.0F);
                MatrixStack stack = new MatrixStack();

                String mode = ef.mode == null ? "" : ef.mode.toLowerCase(java.util.Locale.ROOT);

                try {
                    switch (mode) {
                        case GHOST_BURST -> renderGhostBurst(stack, cam, camRot, ef, progress);
                        case BEAM        -> renderBeam(stack, cam, camRot, ef, progress);
                        case SOUL        -> renderSoul(stack, cam, camRot, ef, progress,
                                soulHoleHeight, overlayColor);
                        case LIGHTNING   -> renderLightning(stack, cam, camRot, ef, progress,
                                cloudSizeVal, cloudColorVal);
                        case SHATTER     -> renderShatter(stack, cam, camRot, ef, progress);
                        case HEAD_BURST  -> renderHeadBurst(stack, cam, camRot, ef, progress);
                        case DISSOLVE    -> renderDissolve(stack, cam, camRot, ef, progress);
                    }
                } catch (Exception ignored) {}
            }
        } finally {
            endRender();
        }

        if (!toRemove.isEmpty()) {
            activeEffects.removeAll(toRemove);
        }
    }

    private static void renderDissolve(
            MatrixStack stack, Vec3d cam, Quaternionf camRot,
            KillEffectInstance ef, float progress
    ) {
        if (!SoulDissolveRenderer.isAvailable()) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;

        LivingEntity entity = null;
        var e = mc.world.getEntityById(ef.entityId);
        if (e instanceof LivingEntity living) {
            entity = living;
        }
        if (entity == null) return;

        var dispatcher = mc.getEntityRenderDispatcher();
        var renderer = dispatcher.getRenderer(entity);
        if (!(renderer instanceof LivingEntityRenderer<?, ?, ?> livingRenderer)) return;

        VertexCapture capture = new VertexCapture();
        MatrixStack modelStack = new MatrixStack();
        livingRenderer.getModel().render(modelStack, capture, 15728880,
                OverlayTexture.DEFAULT_UV, 0xFFFFFFFF);
        if (capture.isEmpty()) return;

        double dx = entity.getX() - cam.x;
        double dy = entity.getY() - cam.y;
        double dz = entity.getZ() - cam.z;

        Matrix4f rsProj = RenderSystem.getProjectionMatrix();
        Matrix4f rsMV = RenderSystem.getModelViewMatrix();
        if (rsProj == null || rsMV == null) return;

        Matrix4f proj = new Matrix4f(rsProj);
        Matrix4f modelView = new Matrix4f(rsMV);

        modelView.translate((float) dx, (float) dy, (float) dz);
        modelView.rotate((float) Math.toRadians(180.0 - entity.bodyYaw), 0f, 1f, 0f);
        modelView.scale(-1f, -1f, 1f);
        modelView.translate(0f, -1.501f, 0f);

        Color c1, c2;
        if (KillEffect.useGradient.get()) {
            c1 = KillEffect.colorStart.getJavaColor();
            c2 = KillEffect.colorEnd.getJavaColor();
        } else {
            c1 = KillEffect.singleColor.getJavaColor();
            c2 = c1;
        }

        float[] dissolveColor = new float[] { c1.getRed()/255f, c1.getGreen()/255f, c1.getBlue()/255f };
        float[] dissolveColor2 = new float[] { c2.getRed()/255f, c2.getGreen()/255f, c2.getBlue()/255f };

        SoulDissolveRenderer.render(
                capture.getTriangles(),
                progress,
                dissolveColor,
                dissolveColor2,
                proj,
                modelView
        );
    }

    private static List<float[]> buildDissolveTriangles(
            KillEffectInstance ef, double dx, double dy, double dz
    ) {
        List<float[]> tris = new ArrayList<>();

        float hw = 0.4f;
        float hh = 0.9f;

        float[] v0 = { -hw, 0,    0, 0, 0,  1, 1, 1, 1,  0, 0, 1 };
        float[] v1 = {  hw, 0,    0, 1, 0,  1, 1, 1, 1,  0, 0, 1 };
        float[] v2 = {  hw, hh*2, 0, 1, 1,  1, 1, 1, 1,  0, 0, 1 };
        float[] v3 = { -hw, hh*2, 0, 0, 1,  1, 1, 1, 1,  0, 0, 1 };

        tris.add(v0); tris.add(v1); tris.add(v2);
        tris.add(v0); tris.add(v2); tris.add(v3);

        return tris;
    }

    private static void setupRender(Color c1, Color c2) {
        int b1 = c1.getRed() + c1.getGreen() + c1.getBlue();
        int b2 = c2.getRed() + c2.getGreen() + c2.getBlue();
        BufferRenderer.reset();
        NVRenderSystem.begin3DGhost(b1 > 50 && b2 > 50
                ? NVRenderSystem.BlendMode.ADDITIVE
                : NVRenderSystem.BlendMode.NORMAL);
    }

    private static void endRender() {
        NVRenderSystem.end();
    }

    private static void renderGhostBurst(MatrixStack stack, Vec3d cam, Quaternionf camRot,
                                         KillEffectInstance ef, float progress) {
        double cx = ef.x, cy = ef.y + ef.entityHeight * 0.5, cz = ef.z;
        float r1 = ef.c1.getRed() / 255f, g1 = ef.c1.getGreen() / 255f, b1 = ef.c1.getBlue() / 255f;
        additiveColor(r1, g1, b1, AC_BUF); r1 = AC_BUF[0]; g1 = AC_BUF[1]; b1 = AC_BUF[2];

        if (progress < 0.25f) {
            float ph = progress / 0.25f;
            float ea = easeOutCubic(ph);
            float glowR = ef.entityHeight * 0.5f * ef.size * (1f + ea * 0.3f);
            float alpha = ea * 0.35f;

            stack.push();
            stack.translate(cx - cam.x, cy - cam.y, cz - cam.z);
            stack.multiply(camRot);
            Matrix4f gm = stack.peek().getPositionMatrix();

            var buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
            buf.vertex(gm, 0, 0, 0).color(r1, g1, b1, alpha);
            for (int i = 0; i <= 32; i++) {
                float a = (float)(i * Math.PI * 2.0 / 32);
                buf.vertex(gm, (float)Math.cos(a) * glowR, (float)Math.sin(a) * glowR, 0).color(r1, g1, b1, 0f);
            }
            drawBuf(buf);
            stack.pop();
        }

        if (progress >= 0.25f) {
            float bp = (progress - 0.25f) / 0.75f;
            float time = (System.currentTimeMillis() % 100000L) / 1000f * 2.3f;

            for (int gi = 0; gi < ef.ghostCount; gi++) {
                float gp = Math.min(1f, bp * 1.1f);
                float ea = easeOutCubic(gp);
                float phi   = (float)(gi * Math.PI * 2.0 / ef.ghostCount);
                float theta = (float)Math.acos(1f - 2f * (gi + 0.5f) / ef.ghostCount);
                float dX = (float)(Math.sin(theta) * Math.cos(phi));
                float dY = (float)(Math.cos(theta)) * 0.5f + 0.2f;
                float dZ = (float)(Math.sin(theta) * Math.sin(phi));
                float flyDist = ea * ef.ghostRangeVal;
                float arcLift = (float)Math.sin(gp * (float)Math.PI) * 0.8f * ef.size;
                double gx = cx + dX * flyDist;
                double gy = cy + dY * flyDist + arcLift;
                double gz = cz + dZ * flyDist;
                float ga = (1f - easeInQuad(gp)) * 0.85f;
                if (ga <= 0.01f) continue;

                float off = (float)(gi * Math.PI * 2.0 / ef.ghostCount);
                for (int ti = 0; ti <= 20; ti++) {
                    float prg = (float)ti / 20;
                    float t = time - prg * 0.6f;
                    int packed = ensureVisible(lerpColor(ef.c1, ef.c2, prg));
                    float cr = rOf(packed), cg = gOf(packed), cb = bOf(packed);

                    double dR = 0.3f * ef.size + Math.sin(t * 1.5 + off) * 0.2;
                    double px = gx + Math.cos(t + off) * dR * (1.0 - prg * 0.5);
                    double pz = gz + Math.sin(t + off) * dR * (1.0 - prg * 0.5);
                    double py = gy + Math.sin(t * 2.0 + off) * 0.3 * (1.0 - prg * 0.5);

                    stack.push();
                    stack.translate(px - cam.x, py - cam.y, pz - cam.z);
                    stack.multiply(camRot);
                    Matrix4f m = stack.peek().getPositionMatrix();

                    float pR2 = ef.ghostSizeVal * 2f * (1f - prg);
                    float pA  = ga * (1f - prg) * 0.5f;

                    var buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
                    buf.vertex(m, 0, 0, 0).color(cr, cg, cb, pA);
                    for (int s = 0; s <= 12; s++) {
                        float a = (float)(s * Math.PI * 2.0 / 12);
                        buf.vertex(m, (float)Math.cos(a) * pR2, (float)Math.sin(a) * pR2, 0).color(0f, 0f, 0f, 0f);
                    }
                    drawBuf(buf);
                    stack.pop();
                }
            }
        }
    }

    private static void renderSoul(MatrixStack stack, Vec3d cam, Quaternionf camRot,
                                   KillEffectInstance ef, float progress,
                                   float soulHoleHeight, Color overlayColor) {
        float scR = overlayColor.getRed() / 255f;
        float scG = overlayColor.getGreen() / 255f;
        float scB = overlayColor.getBlue() / 255f;

        float phase = progress * 6.0f;
        double cx = ef.x, bhY = ef.y + soulHoleHeight, cz = ef.z;

        float mA;
        if      (progress < 0.05f) mA = easeOutCubic(progress / 0.05f);
        else if (progress > 0.85f) mA = 1f - easeInQuad((progress - 0.85f) / 0.15f);
        else                        mA = 1f;
        if (mA <= 0.01f) return;

        float r1 = ef.c1.getRed() / 255f, g1 = ef.c1.getGreen() / 255f, b1 = ef.c1.getBlue() / 255f;
        additiveColor(r1, g1, b1, AC_BUF); r1 = AC_BUF[0]; g1 = AC_BUF[1]; b1 = AC_BUF[2];

        float ea = easeOutCubic(progress);
        float cR = ef.size * 0.35f * ea;
        float cA = mA * 0.85f * (1f - progress * progress * 0.8f);

        RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        {
            stack.push();
            stack.translate(cx - cam.x, bhY - cam.y, cz - cam.z);
            stack.multiply(camRot);
            Matrix4f cM = stack.peek().getPositionMatrix();

            var buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
            batchFan(buf, cM, 0, 0, cR * 1.8f, scR * 0.3f, scG * 0.3f, scB * 0.3f, cA * 0.7f, scR * 0.1f, scG * 0.1f, scB * 0.1f, 0f, 24);
            batchFan(buf, cM, 0, 0, cR,         scR,        scG,        scB,         cA * 0.95f,scR * 0.2f, scG * 0.2f, scB * 0.2f, cA * 0.3f, 20);
            batchFan(buf, cM, 0, 0, cR * 0.5f,  scR,        scG,        scB,         cA,        scR * 0.5f, scG * 0.5f, scB * 0.5f, cA * 0.6f, 14);
            drawBuf(buf);
            stack.pop();
        }

        RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        {
            var buf2 = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);

            stack.push();
            stack.translate(cx - cam.x, bhY - cam.y, cz - cam.z);
            stack.multiply(camRot);
            stack.multiply(new Quaternionf().rotationZ((float)Math.toRadians(progress * 360f)));
            batchRing(buf2, stack.peek().getPositionMatrix(), cR * 1.7f, cR * 0.2f, r1, g1, b1, cA * 0.5f, 28);
            stack.pop();

            stack.push();
            stack.translate(cx - cam.x, bhY - cam.y, cz - cam.z);
            stack.multiply(camRot);
            batchFan(buf2, stack.peek().getPositionMatrix(), 0, 0, cR * 2.5f, r1, g1, b1, cA * 0.25f, r1, g1, b1, 0f, 16);
            stack.pop();

            float brR = Math.min(1f, r1 * 1.5f), brG = Math.min(1f, g1 * 1.5f), brB = Math.min(1f, b1 * 1.5f);
            for (int si = 0; si < 8; si++) {
                float spkA = phase * 1.8f + (float)(si * Math.PI * 2.0 / 8);
                float spkD = cR * (1.3f + (float)Math.sin(phase * 2.2f + si * 1.7f) * 0.4f);
                float spkX = (float)Math.cos(spkA) * spkD;
                float spkY = (float)Math.sin(spkA) * spkD;
                float spkS = ef.size * 0.06f * (0.6f + (float)Math.sin(phase * 3.4f + si * 2.3f) * 0.4f);
                float spkAl = mA * 0.8f * (0.5f + (float)Math.sin(phase * 2.8f + si * 1.1f) * 0.5f);
                if (spkAl <= 0) continue;

                stack.push();
                stack.translate(cx - cam.x, bhY - cam.y, cz - cam.z);
                stack.multiply(camRot);
                batchFan(buf2, stack.peek().getPositionMatrix(), spkX, spkY, spkS, brR, brG, brB, spkAl, r1, g1, b1, 0f, 6);
                stack.pop();
            }

            float sY = (float)ef.y + ef.entityHeight * 0.5f;
            float tY = (float)bhY;
            for (int sp = 0; sp < 2; sp++) {
                float spO = sp * (float)Math.PI;
                for (int pi = 0; pi < 12; pi++) {
                    float pP  = (float)pi / 12;
                    float pY2 = sY + (tY - sY) * pP;
                    float dist = ef.size * (1.2f - pP * 1.1f) * (1f - progress * 0.2f);
                    float spA2 = pP * (float)Math.PI * 5f + phase * 3.0f + spO;
                    double px = cx + Math.cos(spA2) * dist;
                    double pz = cz + Math.sin(spA2) * dist;
                    int packed = lerpColor(ef.c1, ef.c2, pP);
                    float pr = rOf(packed), pg = gOf(packed), pb = bOf(packed);
                    float pS  = ef.size * 0.035f * (1f - pP * 0.6f);
                    float pA2 = mA * 0.45f * (1f - pP * 0.2f) * ea;

                    stack.push();
                    stack.translate(px - cam.x, pY2 - cam.y, pz - cam.z);
                    stack.multiply(camRot);
                    batchFan(buf2, stack.peek().getPositionMatrix(), 0, 0, pS, pr, pg, pb, pA2, pr, pg, pb, 0f, 6);
                    stack.pop();
                }
            }
            drawBuf(buf2);
        }
        RenderSystem.defaultBlendFunc();
    }

    private static void renderBeam(MatrixStack stack, Vec3d cam, Quaternionf camRot,
                                   KillEffectInstance ef, float progress) {
        float time = (System.currentTimeMillis() % 100000L) / 1000f;

        float mA;
        if      (progress < 0.1f) mA = easeOutCubic(progress / 0.1f);
        else if (progress > 0.9f) mA = 1f - easeInQuad((progress - 0.9f) / 0.1f);
        else                       mA = 1f;
        if (mA <= 0.01f) return;

        float bH = progress < 0.1f ? easeOutCubic(progress / 0.1f) * 15f * ef.size : 15f * ef.size;
        float pulse = 1f + (float)Math.sin(time * 4f) * 0.15f;

        float r1 = ef.c1.getRed() / 255f, g1 = ef.c1.getGreen() / 255f, b1 = ef.c1.getBlue() / 255f;
        additiveColor(r1, g1, b1, AC_BUF); r1 = AC_BUF[0]; g1 = AC_BUF[1]; b1 = AC_BUF[2];

        stack.push();
        stack.translate(ef.x - cam.x, ef.y - cam.y, ef.z - cam.z);
        Matrix4f m = stack.peek().getPositionMatrix();

        float oW = ef.size * 0.5f * pulse;

        for (int ax = 0; ax < 2; ax++) {
            for (int dir = -1; dir <= 1; dir += 2) {
                var buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
                for (int seg = 0; seg <= 30; seg++) {
                    float sP = (float)seg / 30;
                    float sY = sP * bH;
                    int packed = lerpColor(ef.c1, ef.c2, sP);
                    float cr = rOf(packed), cg = gOf(packed), cb = bOf(packed);
                    float sA = mA * 0.2f * (1f - sP * 0.5f);
                    float w  = oW * (1f - sP * 0.3f) * dir;
                    if (ax == 0) { buf.vertex(m, w, sY, 0).color(cr, cg, cb, 0f); buf.vertex(m, 0, sY, 0).color(cr, cg, cb, sA); }
                    else         { buf.vertex(m, 0, sY, w).color(cr, cg, cb, 0f); buf.vertex(m, 0, sY, 0).color(cr, cg, cb, sA); }
                }
                drawBuf(buf);
            }
        }

        float iW = ef.size * 0.06f * pulse;
        for (int side = 0; side < 4; side++) {
            float rad = (float)Math.toRadians(side * 45f);
            float dx = (float)Math.cos(rad) * iW, dz = (float)Math.sin(rad) * iW;
            var buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
            for (int seg = 0; seg <= 25; seg++) {
                float sP = (float)seg / 25;
                float sY = sP * bH;
                float sA = mA * 0.7f * (1f - sP * 0.4f);
                buf.vertex(m, dx, sY, dz).color(1f, 1f, 1f, sA);
                buf.vertex(m, -dx, sY, -dz).color(1f, 1f, 1f, sA * 0.5f);
            }
            drawBuf(buf);
        }

        for (int sp = 0; sp < 2; sp++) {
            float spO = sp * (float)Math.PI;
            for (int pi = 0; pi < 15; pi++) {
                float pP = (float)pi / 15;
                float pY = ((pP + time * 0.3f) % 1f) * bH;
                float spA = pP * (float)Math.PI * 6f + time * 3f + spO;
                float spR = ef.size * 0.25f * (1f - pY / bH * 0.5f);
                float px  = (float)Math.cos(spA) * spR, pz = (float)Math.sin(spA) * spR;
                int packed = lerpColor(ef.c1, ef.c2, pY / bH);
                float pS = ef.size * 0.04f;
                float pA = mA * 0.5f * (1f - pY / bH * 0.6f);

                stack.push();
                stack.translate(px, pY, pz);
                stack.multiply(camRot);
                Matrix4f pm = stack.peek().getPositionMatrix();

                var buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
                buf.vertex(pm, 0, 0, 0).color(rOf(packed), gOf(packed), bOf(packed), pA);
                for (int i = 0; i <= 8; i++) {
                    float a = (float)(i * Math.PI * 2.0 / 8);
                    buf.vertex(pm, (float)Math.cos(a) * pS, (float)Math.sin(a) * pS, 0).color(rOf(packed), gOf(packed), bOf(packed), 0f);
                }
                drawBuf(buf);
                stack.pop();
            }
        }

        for (int ri = 0; ri < 3; ri++) {
            float rY  = ((time * 0.4f + (float)ri / 3) % 1f) * bH;
            float rR  = ef.size * 0.3f * (1f - rY / bH * 0.4f) * pulse;
            float rA2 = mA * 0.35f * (1f - rY / bH * 0.5f);
            int packed = lerpColor(ef.c1, ef.c2, rY / bH);
            float ringW = ef.size * 0.02f;

            var buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
            for (int i = 0; i <= 24; i++) {
                float a = (float)(i * Math.PI * 2.0 / 24);
                float cA2 = (float)Math.cos(a), sA = (float)Math.sin(a);
                buf.vertex(m, cA2 * (rR + ringW), rY, sA * (rR + ringW)).color(rOf(packed), gOf(packed), bOf(packed), 0f);
                buf.vertex(m, cA2 * rR,            rY, sA * rR           ).color(rOf(packed), gOf(packed), bOf(packed), rA2);
            }
            drawBuf(buf);
        }

        float floorPulse = (float)(Math.sin(time * 3f) * 0.5 + 0.5);
        float floorAlpha = mA * (0.25f + floorPulse * 0.15f);
        _drawBeamFloor(m, r1, g1, b1, floorAlpha, floorPulse, ef.size, pulse);

        float topSize = ef.size * 0.2f * (1f + (float)Math.sin(time * 6f) * 0.3f);
        stack.push();
        stack.translate(0, bH, 0);
        stack.multiply(camRot);
        Matrix4f tM = stack.peek().getPositionMatrix();

        var bufT1 = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        bufT1.vertex(tM, 0, 0, 0).color(r1, g1, b1, mA * 0.4f);
        for (int i = 0; i <= 20; i++) { float a = (float)(i * Math.PI * 2.0 / 20); bufT1.vertex(tM, (float)Math.cos(a) * topSize * 3f, (float)Math.sin(a) * topSize * 3f, 0).color(r1, g1, b1, 0f); }
        drawBuf(bufT1);

        var bufT2 = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        bufT2.vertex(tM, 0, 0, 0).color(1f, 1f, 1f, mA * 0.5f);
        for (int i = 0; i <= 16; i++) { float a = (float)(i * Math.PI * 2.0 / 16); bufT2.vertex(tM, (float)Math.cos(a) * topSize * 1.8f, (float)Math.sin(a) * topSize * 1.8f, 0).color(r1, g1, b1, 0f); }
        drawBuf(bufT2);

        var bufT3 = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        bufT3.vertex(tM, 0, 0, 0).color(1f, 1f, 1f, mA * 0.9f);
        for (int i = 0; i <= 12; i++) { float a = (float)(i * Math.PI * 2.0 / 12); bufT3.vertex(tM, (float)Math.cos(a) * topSize, (float)Math.sin(a) * topSize, 0).color(1f, 1f, 1f, 0f); }
        drawBuf(bufT3);

        stack.pop();
        stack.pop();
    }

    private static void _drawBeamFloor(Matrix4f m, float r1, float g1, float b1,
                                       float floorAlpha, float floorPulse,
                                       float size, float pulse) {
        float outerFloor = size * 1.8f * pulse;
        var b1f = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        b1f.vertex(m, 0, 0.02f, 0).color(r1, g1, b1, floorAlpha * 0.4f);
        for (int i = 0; i <= 48; i++) { float a = (float)(i * Math.PI * 2.0 / 48); b1f.vertex(m, (float)Math.cos(a) * outerFloor, 0.02f, (float)Math.sin(a) * outerFloor).color(r1, g1, b1, 0f); }
        drawBuf(b1f);

        float midFloor = size * 0.8f * pulse;
        var b2f = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        b2f.vertex(m, 0, 0.03f, 0).color(r1, g1, b1, floorAlpha * 0.6f);
        for (int i = 0; i <= 36; i++) { float a = (float)(i * Math.PI * 2.0 / 36); b2f.vertex(m, (float)Math.cos(a) * midFloor, 0.03f, (float)Math.sin(a) * midFloor).color(r1, g1, b1, 0f); }
        drawBuf(b2f);

        float coreFloor = size * 0.2f * pulse;
        var b3f = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        b3f.vertex(m, 0, 0.04f, 0).color(1f, 1f, 1f, floorAlpha * 0.9f);
        for (int i = 0; i <= 24; i++) { float a = (float)(i * Math.PI * 2.0 / 24); b3f.vertex(m, (float)Math.cos(a) * coreFloor, 0.04f, (float)Math.sin(a) * coreFloor).color(r1, g1, b1, 0f); }
        drawBuf(b3f);

        float ringFloor = size * (0.6f + floorPulse * 0.4f);
        float ringWf    = size * 0.03f;
        var bfR = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
        for (int i = 0; i <= 48; i++) {
            float a = (float)(i * Math.PI * 2.0 / 48);
            float ca = (float)Math.cos(a), sa = (float)Math.sin(a);
            bfR.vertex(m, ca * (ringFloor + ringWf), 0.05f, sa * (ringFloor + ringWf)).color(r1, g1, b1, 0f);
            bfR.vertex(m, ca * ringFloor,             0.05f, sa * ringFloor            ).color(r1, g1, b1, floorAlpha * 0.5f);
        }
        drawBuf(bfR);
    }

    private static void renderLightning(MatrixStack stack, Vec3d cam, Quaternionf camRot,
                                        KillEffectInstance ef, float progress,
                                        float cloudSizeVal, Color cloudColorVal) {
        float time  = (System.currentTimeMillis() % 100000L) / 1000f;
        double cx = ef.x, cy = ef.y, cz = ef.z;
        float mobH = ef.entityHeight;

        float cldR = cloudColorVal.getRed() / 255f;
        float cldG = cloudColorVal.getGreen() / 255f;
        float cldB = cloudColorVal.getBlue() / 255f;

        float mA;
        if      (progress < 0.05f) mA = easeOutCubic(progress / 0.05f);
        else if (progress > 0.8f)  mA = 1f - easeInQuad((progress - 0.8f) / 0.2f);
        else                        mA = 1f;
        if (mA <= 0.01f) return;

        float r1 = ef.c1.getRed() / 255f, g1 = ef.c1.getGreen() / 255f, b1 = ef.c1.getBlue() / 255f;
        additiveColor(r1, g1, b1, AC_BUF); r1 = AC_BUF[0]; g1 = AC_BUF[1]; b1 = AC_BUF[2];

        float cloudY     = mobH + 4.5f * ef.size;
        float cloudBaseR = ef.size * 1.3f * cloudSizeVal;
        float cloudA     = mA * 0.8f;
        if (progress < 0.12f) cloudA *= easeOutCubic(progress / 0.12f);
        if (progress > 0.65f) cloudA *= 1f - easeInQuad((progress - 0.65f) / 0.35f);

        if (cloudA > 0.01f) {
            RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            int blobCount = Math.max(10, (int)(14 * cloudSizeVal));

            for (int blob = 0; blob < blobCount; blob++) {
                float blobAngle = blob * ((float)Math.PI * 2f / blobCount) + time * 0.12f;
                float blobDist  = cloudBaseR * (0.2f + (float)Math.sin(blob * 2.1f + time * 0.1f) * 0.05f);
                float blobX     = (float)Math.cos(blobAngle) * blobDist;
                float blobZ     = (float)Math.sin(blobAngle) * blobDist * 0.6f;
                float blobYoff  = (float)Math.sin(blob * 1.7f + time * 0.15f) * 0.08f * ef.size * cloudSizeVal;
                float blobR     = cloudBaseR * (0.38f + (float)Math.sin(blob * 3.1f + time * 0.08f) * 0.03f);
                float blobAlpha = cloudA * (0.5f + (float)Math.sin(blob * 1.3f) * 0.04f);

                stack.push();
                stack.translate(cx - cam.x + blobX, cy - cam.y + cloudY + blobYoff, cz - cam.z + blobZ);
                stack.multiply(camRot);
                Matrix4f bm = stack.peek().getPositionMatrix();

                var buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
                buf.vertex(bm, 0, 0, 0).color(cldR, cldG, cldB, blobAlpha * 0.85f);
                for (int i = 0; i <= 24; i++) { float a = (float)(i * Math.PI * 2.0 / 24); buf.vertex(bm, (float)Math.cos(a) * blobR, (float)Math.sin(a) * blobR * 0.55f, 0).color(cldR * 0.4f, cldG * 0.4f, cldB * 0.4f, 0f); }
                drawBuf(buf);

                Matrix4f dm = stack.peek().getPositionMatrix();
                var buf2 = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
                buf2.vertex(dm, 0, 0, 0).color(cldR, cldG, cldB, blobAlpha * 0.45f);
                for (int i = 0; i <= 24; i++) { float a = (float)(i * Math.PI * 2.0 / 24); buf2.vertex(dm, (float)Math.cos(a) * blobR * 0.75f, 0, (float)Math.sin(a) * blobR * 0.45f).color(cldR * 0.25f, cldG * 0.25f, cldB * 0.25f, 0f); }
                drawBuf(buf2);
                stack.pop();
            }

            stack.push();
            stack.translate(cx - cam.x, cy - cam.y + cloudY, cz - cam.z);
            stack.multiply(camRot);
            float coreR = cloudBaseR * 0.6f;
            var bufCore = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
            bufCore.vertex(stack.peek().getPositionMatrix(), 0, 0, 0).color(cldR * 0.7f, cldG * 0.7f, cldB * 0.7f, cloudA * 0.95f);
            for (int i = 0; i <= 28; i++) { float a = (float)(i * Math.PI * 2.0 / 28); bufCore.vertex(stack.peek().getPositionMatrix(), (float)Math.cos(a) * coreR, (float)Math.sin(a) * coreR * 0.5f, 0).color(cldR * 0.25f, cldG * 0.25f, cldB * 0.25f, 0f); }
            drawBuf(bufCore);
            stack.pop();

            RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            stack.push();
            stack.translate(cx - cam.x, cy - cam.y + cloudY - 0.2f * ef.size * cloudSizeVal, cz - cam.z);
            stack.multiply(camRot);
            float glowR = cloudBaseR * 0.6f;
            var bufGlow = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
            bufGlow.vertex(stack.peek().getPositionMatrix(), 0, 0, 0).color(r1, g1, b1, cloudA * 0.45f);
            for (int i = 0; i <= 16; i++) { float a = (float)(i * Math.PI * 2.0 / 16); bufGlow.vertex(stack.peek().getPositionMatrix(), (float)Math.cos(a) * glowR, (float)Math.sin(a) * glowR * 0.5f, 0).color(r1, g1, b1, 0f); }
            drawBuf(bufGlow);
            stack.pop();
            RenderSystem.defaultBlendFunc();
        }

        RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        for (int bi = 0; bi < 3; bi++) {
            float boltDelay = bi * 0.08f;
            float boltP = (progress - boltDelay) / 0.4f;
            if (boltP < 0 || boltP > 1) continue;
            float boltA = (boltP < 0.1f ? easeOutCubic(boltP / 0.1f) : (1f - easeInQuad((boltP - 0.1f) / 0.9f))) * mA;
            if (boltA <= 0.01f) continue;

            float offX = (float)Math.sin(bi * 2.7f + 0.5f) * 0.12f * ef.size;
            float offZ = (float)Math.cos(bi * 3.1f + 0.8f) * 0.12f * ef.size;
            int segs = 12;
            float[] zigX = new float[segs + 1], zigY = new float[segs + 1], zigZ2 = new float[segs + 1];
            zigX[0] = offX; zigZ2[0] = offZ; zigY[0] = cloudY;
            float boltH = cloudY - mobH;
            for (int seg = 1; seg <= segs; seg++) {
                float segP = (float)seg / segs;
                zigY[seg] = cloudY - segP * boltH;
                float spread = (1f - segP) * 0.12f * ef.size;
                zigX[seg] = zigX[seg-1] * 0.7f + (float)Math.sin(seg * 3.7f + bi * 11f) * spread;
                zigZ2[seg] = zigZ2[seg-1] * 0.7f + (float)Math.cos(seg * 2.9f + bi * 7f) * spread;
                zigX[seg] *= (1f - segP * 0.7f); zigZ2[seg] *= (1f - segP * 0.7f);
            }

            stack.push();
            stack.translate(cx - cam.x, cy - cam.y, cz - cam.z);
            Matrix4f m2 = stack.peek().getPositionMatrix();

            float gW = ef.size * 0.15f;
            var bufG = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
            for (int seg = 0; seg <= segs; seg++) {
                int packed = lerpColor(ef.c1, ef.c2, (float)seg / segs);
                float cr = rOf(packed), cg = gOf(packed), cb = bOf(packed);
                bufG.vertex(m2, zigX[seg] - gW, zigY[seg], zigZ2[seg]).color(cr, cg, cb, 0f);
                bufG.vertex(m2, zigX[seg] + gW, zigY[seg], zigZ2[seg]).color(cr, cg, cb, boltA * 0.15f);
            }
            drawBuf(bufG);

            float mW = ef.size * 0.04f;
            var bufMW = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
            for (int seg = 0; seg <= segs; seg++) {
                bufMW.vertex(m2, zigX[seg] - mW, zigY[seg], zigZ2[seg]).color(r1, g1, b1, boltA * 0.45f);
                bufMW.vertex(m2, zigX[seg] + mW, zigY[seg], zigZ2[seg]).color(r1, g1, b1, boltA * 0.45f);
            }
            drawBuf(bufMW);

            float cW = ef.size * 0.012f;
            var bufCW = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
            for (int seg = 0; seg <= segs; seg++) {
                float br = Math.min(1f, r1 * 1.5f), bg2 = Math.min(1f, g1 * 1.5f), bb = Math.min(1f, b1 * 1.5f);
                bufCW.vertex(m2, zigX[seg] - cW, zigY[seg], zigZ2[seg]).color(br, bg2, bb, boltA * 0.85f);
                bufCW.vertex(m2, zigX[seg] + cW, zigY[seg], zigZ2[seg]).color(br, bg2, bb, boltA * 0.85f);
            }
            drawBuf(bufCW);

            for (int br = 0; br < 2; br++) {
                int brSeg = 3 + br * 3;
                if (brSeg > segs) continue;
                float brAngle = bi * 2f + br * 3.5f;
                float brDirX = (float)Math.cos(brAngle) * 0.08f * ef.size;
                float brDirZ = (float)Math.sin(brAngle) * 0.08f * ef.size;
                float brW = ef.size * 0.008f;
                var bufBr = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
                for (int bs = 0; bs <= 3; bs++) {
                    float bsP = (float)bs / 3;
                    float bsx = zigX[brSeg] + brDirX * bsP + (float)Math.sin(bs * 4f + bi * 2f) * 0.02f * ef.size;
                    float bsy = zigY[brSeg] - bsP * 0.4f * ef.size;
                    float bsz = zigZ2[brSeg] + brDirZ * bsP;
                    float bsA = boltA * 0.4f * (1f - bsP);
                    bufBr.vertex(m2, bsx - brW, bsy, bsz).color(r1, g1, b1, bsA);
                    bufBr.vertex(m2, bsx + brW, bsy, bsz).color(r1, g1, b1, bsA);
                }
                drawBuf(bufBr);
            }
            stack.pop();
        }
        RenderSystem.defaultBlendFunc();

        if (progress > 0.02f && progress < 0.55f) {
            float elecPhase = (progress - 0.02f) / 0.53f;
            float elecA = mA * 0.55f;
            if (progress < 0.08f) elecA *= (progress - 0.02f) / 0.06f;
            if (elecPhase > 0.75f) elecA *= 1f - (elecPhase - 0.75f) / 0.25f;

            RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            for (int ai = 0; ai < 6; ai++) {
                float arcDelay = ai * 0.05f;
                float arcP = Math.max(0f, Math.min(1f, (elecPhase - arcDelay) / 0.5f));
                if (arcP <= 0 || arcP >= 1) continue;
                float arcAlpha = elecA * (1f - arcP * 0.4f);
                float startAngle = time * 3f + ai * ((float)Math.PI / 3f);
                float crawlDown = arcP * mobH;
                float bodyR = ef.size * 0.22f;

                stack.push();
                stack.translate(cx - cam.x, cy - cam.y, cz - cam.z);
                Matrix4f am = stack.peek().getPositionMatrix();

                float glowW = ef.size * 0.04f;
                var bufArc = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
                for (int seg = 0; seg <= 8; seg++) {
                    float segP = (float)seg / 8;
                    float segY = mobH - crawlDown * segP;
                    float a = startAngle + segP * ((float)Math.PI * 0.7f);
                    float zx = (float)Math.cos(a) * bodyR + (float)Math.sin(seg * 5.3f + ai * 2.7f + time * 7f) * 0.05f * ef.size;
                    float zz = (float)Math.sin(a) * bodyR + (float)Math.cos(seg * 4.1f + ai * 1.9f + time * 5f) * 0.05f * ef.size;
                    float segA = arcAlpha * (1f - Math.abs(segP - 0.5f));
                    bufArc.vertex(am, zx + glowW, segY, zz + glowW).color(r1, g1, b1, segA * 0.35f);
                    bufArc.vertex(am, zx - glowW, segY, zz - glowW).color(r1, g1, b1, 0f);
                }
                drawBuf(bufArc);

                float coreW = ef.size * 0.012f;
                var bufArcC = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
                for (int seg = 0; seg <= 8; seg++) {
                    float segP = (float)seg / 8;
                    float segY = mobH - crawlDown * segP;
                    float a = startAngle + segP * ((float)Math.PI * 0.7f);
                    float zx = (float)Math.cos(a) * bodyR + (float)Math.sin(seg * 5.3f + ai * 2.7f + time * 7f) * 0.05f * ef.size;
                    float zz = (float)Math.sin(a) * bodyR + (float)Math.cos(seg * 4.1f + ai * 1.9f + time * 5f) * 0.05f * ef.size;
                    float segA = arcAlpha * (1f - Math.abs(segP - 0.5f));
                    bufArcC.vertex(am, zx + coreW, segY, zz).color(r1, g1, b1, segA * 0.7f);
                    bufArcC.vertex(am, zx - coreW, segY, zz).color(r1, g1, b1, segA * 0.7f);
                }
                drawBuf(bufArcC);
                stack.pop();
            }
            RenderSystem.defaultBlendFunc();
        }

        if (progress < 0.25f) {
            float flashP = progress / 0.25f;
            float flashA = (1f - flashP) * mA * 0.8f;
            float flashRad = ef.size * (0.2f + flashP * 1.5f);
            stack.push();
            stack.translate(cx - cam.x, cy - cam.y + mobH, cz - cam.z);
            stack.multiply(camRot);
            Matrix4f fm = stack.peek().getPositionMatrix();
            var buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
            buf.vertex(fm, 0, 0, 0).color(Math.min(1f, r1 * 1.5f), Math.min(1f, g1 * 1.5f), Math.min(1f, b1 * 1.5f), flashA);
            for (int i = 0; i <= 24; i++) { float a = (float)(i * Math.PI * 2.0 / 24); buf.vertex(fm, (float)Math.cos(a) * flashRad, (float)Math.sin(a) * flashRad, 0).color(r1, g1, b1, 0f); }
            drawBuf(buf);
            stack.pop();
        }

        if (progress >= 0.08f) {
            float dustPhase = (progress - 0.08f) / 0.92f;
            for (int di = 0; di < 30; di++) {
                float dp = Math.min(1f, dustPhase * 1.1f);
                float ea2 = easeOutCubic(dp);
                float dustAlpha = (1f - easeInQuad(dp)) * mA * 0.65f;
                if (dustAlpha <= 0.01f) continue;

                float heightBias = (float)di / 30; heightBias *= heightBias;
                float startY = mobH * (1f - heightBias);
                float angle  = (float)(di * Math.PI * 2.0 / 30) + di * 0.37f;
                float dist   = ea2 * (0.8f + heightBias * 0.8f) * ef.size;
                float dustY  = startY + (float)Math.sin(dp * Math.PI * 0.7f) * 0.4f * ef.size * (1f - heightBias) - dp * dp * 0.3f * ef.size;
                double dx = cx + Math.cos(angle) * dist + (float)Math.sin(di * 3.7f) * 0.1f * ef.size;
                double dy = cy + dustY;
                double dz = cz + Math.sin(angle) * dist + (float)Math.cos(di * 2.9f) * 0.1f * ef.size;

                int packed = lerpColor(ef.c1, ef.c2, heightBias);
                float dustSize = ef.size * (0.02f + heightBias * 0.015f);

                stack.push();
                stack.translate(dx - cam.x, dy - cam.y, dz - cam.z);
                stack.multiply(camRot);
                Matrix4f dm2 = stack.peek().getPositionMatrix();

                var bufD = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
                bufD.vertex(dm2, 0, 0, 0).color(rOf(packed), gOf(packed), bOf(packed), dustAlpha * 0.3f);
                for (int i = 0; i <= 6; i++) { float a = (float)(i * Math.PI * 2.0 / 6); bufD.vertex(dm2, (float)Math.cos(a) * dustSize * 2.5f, (float)Math.sin(a) * dustSize * 2.5f, 0).color(rOf(packed), gOf(packed), bOf(packed), 0f); }
                drawBuf(bufD);

                var bufD2 = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
                bufD2.vertex(dm2, 0, 0, 0).color(Math.min(1f, rOf(packed) * 1.3f), Math.min(1f, gOf(packed) * 1.3f), Math.min(1f, bOf(packed) * 1.3f), dustAlpha * 0.8f);
                for (int i = 0; i <= 6; i++) { float a = (float)(i * Math.PI * 2.0 / 6); bufD2.vertex(dm2, (float)Math.cos(a) * dustSize, (float)Math.sin(a) * dustSize, 0).color(rOf(packed), gOf(packed), bOf(packed), 0f); }
                drawBuf(bufD2);
                stack.pop();
            }
        }
    }

    private static void renderShatter(MatrixStack stack, Vec3d cam, Quaternionf camRot,
                                      KillEffectInstance ef, float progress) {
        double cx = ef.x, cy = ef.y + ef.entityHeight * 0.5, cz = ef.z;
        float mA;
        if      (progress < 0.03f) mA = easeOutCubic(progress / 0.03f);
        else if (progress > 0.85f) mA = 1f - easeInQuad((progress - 0.85f) / 0.15f);
        else                        mA = 1f;
        if (mA <= 0.01f) return;

        float r1 = ef.c1.getRed() / 255f, g1 = ef.c1.getGreen() / 255f, b1 = ef.c1.getBlue() / 255f;
        additiveColor(r1, g1, b1, AC_BUF); r1 = AC_BUF[0]; g1 = AC_BUF[1]; b1 = AC_BUF[2];

        if (progress >= 0.35f && progress < 0.55f) {
            float flashP = (progress - 0.35f) / 0.2f;
            float flashA = (1f - flashP) * mA * 0.95f;
            float flashR = ef.size * (0.3f + flashP * 2.5f);
            stack.push();
            stack.translate(cx - cam.x, cy - cam.y, cz - cam.z);
            stack.multiply(camRot);
            Matrix4f fm = stack.peek().getPositionMatrix();
            var buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
            buf.vertex(fm, 0, 0, 0).color(Math.min(1f, r1 * 1.5f), Math.min(1f, g1 * 1.5f), Math.min(1f, b1 * 1.5f), flashA);
            for (int i = 0; i <= 32; i++) { float a = (float)(i * Math.PI * 2.0 / 32); buf.vertex(fm, (float)Math.cos(a) * flashR, (float)Math.sin(a) * flashR, 0).color(r1, g1, b1, 0f); }
            drawBuf(buf);
            stack.pop();
        }

        if (progress >= 0.4f) {
            float shardPhase = (progress - 0.4f) / 0.6f;
            for (int si = 0; si < 16; si++) {
                float sp = Math.min(1f, shardPhase * 1.1f);
                float ea = easeOutCubic(sp);
                float shardAlpha = (1f - easeInQuad(sp)) * mA * 0.85f;
                if (shardAlpha <= 0.01f) continue;

                float phi   = (float)(si * Math.PI * 2.0 / 16);
                float theta = (float)Math.acos(1f - 2f * (si + 0.5f) / 16);
                float dX = (float)(Math.sin(theta) * Math.cos(phi));
                float dY = (float)(Math.cos(theta)) * 0.4f + 0.15f;
                float dZ = (float)(Math.sin(theta) * Math.sin(phi));
                float flyDist = ea * 2.2f * ef.size;
                float gravity = sp * sp * 1.8f * ef.size;
                double sx = cx + dX * flyDist, sy = cy + dY * flyDist - gravity, sz = cz + dZ * flyDist;

                float spin = sp * 450f + si * 25f;
                int packed = lerpColor(ef.c1, ef.c2, (float)si / 16);
                float pr = rOf(packed), pg = gOf(packed), pb = bOf(packed);
                float shardSize = ef.size * 0.09f * (1f - sp * 0.25f);

                stack.push();
                stack.translate(sx - cam.x, sy - cam.y, sz - cam.z);
                stack.multiply(camRot);
                stack.multiply(new Quaternionf().rotationZ((float)Math.toRadians(spin)));
                Matrix4f sm = stack.peek().getPositionMatrix();

                float glowS = shardSize * 3f;
                var buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
                buf.vertex(sm, 0, 0, 0).color(pr, pg, pb, shardAlpha * 0.3f);
                for (int i = 0; i <= 8; i++) { float a = (float)(i * Math.PI * 2.0 / 8); buf.vertex(sm, (float)Math.cos(a) * glowS, (float)Math.sin(a) * glowS, 0).color(pr, pg, pb, 0f); }
                drawBuf(buf);

                var buf2 = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
                buf2.vertex(sm,  0,                -shardSize,         0).color(Math.min(1f, pr * 0.4f + 0.6f), Math.min(1f, pg * 0.4f + 0.6f), Math.min(1f, pb * 0.4f + 0.6f), shardAlpha * 0.95f);
                buf2.vertex(sm,  shardSize * 0.65f, shardSize * 0.5f,  0).color(pr, pg, pb, shardAlpha * 0.7f);
                buf2.vertex(sm, -shardSize * 0.65f, shardSize * 0.4f,  0).color(pr, pg, pb, shardAlpha * 0.6f);
                drawBuf(buf2);
                stack.pop();
            }
        }
    }

    private static void renderHeadBurst(MatrixStack stack, Vec3d cam, Quaternionf camRot,
                                        KillEffectInstance ef, float progress) {
        float time = (System.currentTimeMillis() % 100000L) / 1000f;
        double cx = ef.x, headY = ef.y + ef.entityHeight * 0.85, cz = ef.z;

        float mA;
        if      (progress < 0.03f) mA = easeOutCubic(progress / 0.03f);
        else if (progress > 0.85f) mA = 1f - easeInQuad((progress - 0.85f) / 0.15f);
        else                        mA = 1f;
        if (mA <= 0.01f) return;

        float r1 = ef.c1.getRed() / 255f, g1 = ef.c1.getGreen() / 255f, b1 = ef.c1.getBlue() / 255f;
        additiveColor(r1, g1, b1, AC_BUF); r1 = AC_BUF[0]; g1 = AC_BUF[1]; b1 = AC_BUF[2];

        if (progress >= 0.25f && progress < 0.5f) {
            float ph = (progress - 0.25f) / 0.25f;
            float ea = easeOutCubic(ph);
            float flashRad = ef.size * (0.3f + ea * 1.5f);
            float flashA   = (1f - ea) * mA * 0.9f;
            stack.push();
            stack.translate(cx - cam.x, headY - cam.y, cz - cam.z);
            stack.multiply(camRot);
            Matrix4f fm = stack.peek().getPositionMatrix();
            var buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
            buf.vertex(fm, 0, 0, 0).color(Math.min(1f, r1 * 1.5f), Math.min(1f, g1 * 1.5f), Math.min(1f, b1 * 1.5f), flashA);
            for (int i = 0; i <= 24; i++) { float a = (float)(i * Math.PI * 2.0 / 24); buf.vertex(fm, (float)Math.cos(a) * flashRad, (float)Math.sin(a) * flashRad, 0).color(r1, g1, b1, 0f); }
            drawBuf(buf);
            stack.pop();
        }

        if (progress >= 0.28f) {
            float bp = (progress - 0.28f) / 0.72f;
            for (int gi = 0; gi < ef.ghostCount; gi++) {
                float gp = Math.min(1f, bp * 1.1f);
                float ea = easeOutCubic(gp);
                float ga  = (1f - easeInQuad(gp)) * 0.85f * mA;
                if (ga <= 0.01f) continue;

                float phi    = (float)(gi * Math.PI * 2.0 / ef.ghostCount);
                float spread = (float)(Math.PI / 3.0) * (0.3f + 0.7f * ((float)(gi % 3) / 2f));
                float dX = (float)(Math.sin(spread) * Math.cos(phi));
                float dY = (float)(Math.cos(spread)) * 0.8f + 0.2f;
                float dZ = (float)(Math.sin(spread) * Math.sin(phi));
                float flyDist = ea * ef.ghostRangeVal;
                float gravity = gp * gp * 0.5f * ef.size;
                double gx = cx + dX * flyDist, gy = headY + dY * flyDist - gravity, gz = cz + dZ * flyDist;
                float off = (float)(gi * Math.PI * 2.0 / ef.ghostCount);

                for (int ti = 0; ti <= 12; ti++) {
                    float prg = (float)ti / 12;
                    float t   = time * 2.5f - prg * 0.4f;
                    int packed = ensureVisible(lerpColor(ef.c1, ef.c2, prg));
                    double dR = 0.2f * ef.size + Math.sin(t * 1.5 + off) * 0.12;
                    double px = gx + Math.cos(t + off) * dR * (1.0 - prg * 0.6);
                    double pz = gz + Math.sin(t + off) * dR * (1.0 - prg * 0.6);
                    double py = gy + Math.sin(t * 2.0 + off) * 0.15 * (1.0 - prg * 0.6);

                    stack.push();
                    stack.translate(px - cam.x, py - cam.y, pz - cam.z);
                    stack.multiply(camRot);
                    Matrix4f m2 = stack.peek().getPositionMatrix();

                    float pR2 = ef.ghostSizeVal * 1.8f * (1f - prg);
                    float pA  = ga * (1f - prg) * 0.5f;

                    var buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
                    buf.vertex(m2, 0, 0, 0).color(rOf(packed), gOf(packed), bOf(packed), pA);
                    for (int s = 0; s <= 10; s++) { float a = (float)(s * Math.PI * 2.0 / 10); buf.vertex(m2, (float)Math.cos(a) * pR2, (float)Math.sin(a) * pR2, 0).color(0f, 0f, 0f, 0f); }
                    drawBuf(buf);
                    stack.pop();
                }
            }
        }
    }
}