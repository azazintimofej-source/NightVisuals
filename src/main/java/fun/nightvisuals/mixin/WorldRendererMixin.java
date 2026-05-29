package fun.nightvisuals.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.visuals.CustomWorld;
import fun.nightvisuals.module.render.SelfWeather;
import fun.nightvisuals.module.utilities.Optimization;
import fun.nightvisuals.protection.ConfigFetcher;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ColorHelper;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Random;

@Mixin(WorldRenderer.class)
public class WorldRendererMixin {

    @Shadow private SkyRendering skyRendering;
    @Shadow private BufferBuilderStorage bufferBuilders;

    @Unique private static final int STAR_COUNT = 640;
    @Unique private static final float SKY_BOX_SIZE = 16f;
    @Unique private static float[] starVertices;
    @Unique private static int starCount = 0;

    @Inject(method = "render", at = @At("HEAD"))
    private void nv$onRenderStart(CallbackInfo ci) {
        Optimization.onFrameStart();
    }

    @Inject(method = "drawBlockOutline", at = @At("HEAD"), cancellable = true)
    private void nv$onDrawBlockOutline(CallbackInfo ci) {
        if (Optimization.shouldSkipBlockOutline() || Optimization.shouldSkipDistantOutline()) {
            ci.cancel();
        }
    }

    @Inject(method = "setBlockBreakingInfo", at = @At("HEAD"), cancellable = true)
    private void nv$onSetBlockBreakingInfo(int entityId, BlockPos pos, int stage, CallbackInfo ci) {
        if (Optimization.shouldSkipCrackOverlay()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderSky", at = @At("HEAD"), cancellable = true)
    private void onRenderSky(FrameGraphBuilder frameGraphBuilder, Camera camera, float tickDelta, Fog fog, CallbackInfo ci) {
        CustomWorld mod = ModuleManager.getModule(CustomWorld.class);
        if (mod == null || !mod.isEnabled() || !mod.customSky.getValue() || !ConfigFetcher.getBool("customWorld")) return;

        int argb = mod.skyColor.getColor();
        float r = ColorHelper.getRedFloat(argb);
        float g = ColorHelper.getGreenFloat(argb);
        float b = ColorHelper.getBlueFloat(argb);
        boolean drawStars = mod.showStars.getValue();

        RenderPass renderPass = frameGraphBuilder.createPass("custom_sky");
        renderPass.setRenderer(() -> {
            RenderSystem.setShaderFog(fog);
            this.skyRendering.renderSky(r, g, b);

            if (drawStars) {
                generateStarsIfNeeded();
                MatrixStack matrixStack = new MatrixStack();
                VertexConsumerProvider.Immediate immediate = this.bufferBuilders.getEntityVertexConsumers();
                this.skyRendering.renderCelestialBodies(matrixStack, immediate, 0f, 0, 1.0f, 1.0f, fog);
                immediate.draw();
            }
        });

        ci.cancel();
    }

    @Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true)
    private void onRenderClouds(FrameGraphBuilder frameGraphBuilder, Matrix4f positionMatrix,
                                Matrix4f projectionMatrix, CloudRenderMode renderMode,
                                net.minecraft.util.math.Vec3d cameraPos, float ticks,
                                int color, float cloudHeight, CallbackInfo ci) {
        CustomWorld mod = ModuleManager.getModule(CustomWorld.class);
        if (mod != null && mod.isEnabled() && mod.customSky.getValue() && ConfigFetcher.getBool("customWorld")) {
            ci.cancel();
            return;
        }

        Optimization opt = ModuleManager.getModule(Optimization.class);
        if (opt != null && opt.isEnabled() && Optimization.clouds.get() && ConfigFetcher.getBool("optimization")) {
            ci.cancel();
        }
    }

    @Inject(method = "renderWeather", at = @At("HEAD"), cancellable = true)
    private void onRenderWeather(FrameGraphBuilder frameGraphBuilder, net.minecraft.util.math.Vec3d pos,
                                 float tickDelta, Fog fog, CallbackInfo ci) {
        SelfWeather mod = ModuleManager.getModule(SelfWeather.class);
        if (mod != null && mod.isEnabled() && SelfWeather.weatherMode.is("Ясно") && ConfigFetcher.getBool("selfWeather")) {
            ci.cancel();
        }
    }

    @Unique
    private static void generateStarsIfNeeded() {
        if (starCount > 0) return;

        int count = STAR_COUNT;
        starVertices = new float[count * 12];
        Random rng = new Random(12345L);
        float radius = 15f;

        for (int i = 0; i < count; i++) {
            float theta = (float)(Math.acos(1.0 - 2.0 * rng.nextDouble()));
            float phi = (float)(2.0 * Math.PI * rng.nextDouble());
            float px = radius * (float)(Math.sin(theta) * Math.cos(phi));
            float py = radius * (float)(Math.cos(theta));
            float pz = radius * (float)(Math.sin(theta) * Math.sin(phi));
            float dx = px / radius, dy = py / radius, dz = pz / radius;
            float ux = 0, uy = 1, uz = 0;
            float rx = uy * dz - uz * dy, ry = uz * dx - ux * dz, rz = ux * dy - uy * dx;
            float rLen = (float)Math.sqrt(rx * rx + ry * ry + rz * rz);
            if (rLen < 0.0001f) {
                ux = 0; uy = 0; uz = 1;
                rx = uy * dz - uz * dy; ry = uz * dx - ux * dz; rz = ux * dy - uy * dx;
                rLen = (float)Math.sqrt(rx * rx + ry * ry + rz * rz);
            }
            rx /= rLen; ry /= rLen; rz /= rLen;
            ux = dy * rz - dz * ry; uy = dz * rx - dx * rz; uz = dx * ry - dy * rx;
            float ss = 0.015f + rng.nextFloat() * 0.03f;
            int idx = i * 12;
            starVertices[idx] = px - rx*ss - ux*ss; starVertices[idx+1] = py - ry*ss - uy*ss; starVertices[idx+2] = pz - rz*ss - uz*ss;
            starVertices[idx+3] = px + rx*ss - ux*ss; starVertices[idx+4] = py + ry*ss - uy*ss; starVertices[idx+5] = pz + rz*ss - uz*ss;
            starVertices[idx+6] = px + rx*ss + ux*ss; starVertices[idx+7] = py + ry*ss + uy*ss; starVertices[idx+8] = pz + rz*ss + uz*ss;
            starVertices[idx+9] = px - rx*ss + ux*ss; starVertices[idx+10] = py - ry*ss + uy*ss; starVertices[idx+11] = pz - rz*ss + uz*ss;
        }
        starCount = count;
    }
}
