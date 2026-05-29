package fun.nightvisuals.mixin;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.visuals.CustomWorld;
import fun.nightvisuals.module.render.NoRender;
import fun.nightvisuals.cache.CustomWorldAtmosphereCache;
import fun.nightvisuals.protection.ConfigFetcher;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Fog;
import net.minecraft.client.render.FogShape;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.math.MathHelper;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BackgroundRenderer.class)
public class BackgroundRendererMixin {

    @Inject(method = "getFogColor", at = @At("RETURN"), cancellable = true)
    private static void onGetFogColor(Camera camera, float tickDelta, ClientWorld world, int clampedViewDistance, float skyDarkness,
                                      CallbackInfoReturnable<Vector4f> cir) {
        CustomWorld mod = ModuleManager.getModule(CustomWorld.class);
        if (mod == null || !mod.isEnabled() || !mod.customSky.getValue() || !ConfigFetcher.getBool("customWorld")) return;

        int sky = mod.skyColor.getColor();
        int fog = mod.fogColor.getColor();
        float mix = MathHelper.clamp(mod.fogSoftness.getFloat() * 0.7f + 0.15f, 0.15f, 0.9f);

        float skyR = ((sky >> 16) & 0xFF) / 255f;
        float skyG = ((sky >> 8) & 0xFF) / 255f;
        float skyB = (sky & 0xFF) / 255f;
        float fogR = ((fog >> 16) & 0xFF) / 255f;
        float fogG = ((fog >> 8) & 0xFF) / 255f;
        float fogB = (fog & 0xFF) / 255f;

        float r = MathHelper.lerp(mix, skyR, fogR);
        float g = MathHelper.lerp(mix, skyG, fogG);
        float b = MathHelper.lerp(mix, skyB, fogB);

        cir.setReturnValue(new Vector4f(r, g, b, 1.0f));
        CustomWorldAtmosphereCache.applyFogColor(r, g, b);
    }

    @Inject(method = "applyFog", at = @At("RETURN"), cancellable = true)
    private static void onApplyFog(Camera camera, BackgroundRenderer.FogType fogType, Vector4f color,
                                   float viewDistance, boolean thickenFog, float tickDelta,
                                   CallbackInfoReturnable<Fog> cir) {
        NoRender nr = ModuleManager.getModule(NoRender.class);
        boolean noRenderFog = nr != null && nr.isEnabled()
                && NoRender.fog.get() && ConfigFetcher.getBool("noRender");

        if (noRenderFog && NoRender.disableCustomFog.get()) {
            cir.setReturnValue(Fog.DUMMY);
            return;
        }

        CustomWorld mod = ModuleManager.getModule(CustomWorld.class);
        if (mod != null && mod.isEnabled() && mod.customFog.getValue()
                && ConfigFetcher.getBool("customWorld")) {

            MinecraftClient mc = MinecraftClient.getInstance();
            float distanceFactor = mod.fogDistance.getFloat();
            float softness = mod.fogSoftness.getFloat();
            boolean blindnessActive = mc.player != null
                    && mc.player.hasStatusEffect(StatusEffects.BLINDNESS);

            float baseLimit = fogType == BackgroundRenderer.FogType.FOG_SKY ? 120.0f : 72.0f;
            float targetEnd = Math.min(viewDistance,
                    Math.max(12.0f, viewDistance * distanceFactor));
            targetEnd = Math.min(targetEnd, baseLimit);
            if (thickenFog) {
                targetEnd = Math.min(targetEnd, 18.0f + 16.0f * distanceFactor);
            }
            if (blindnessActive) {
                targetEnd = Math.min(targetEnd, 15.0f);
            }

            float skyBias = fogType == BackgroundRenderer.FogType.FOG_SKY ? 0.18f : 0.0f;
            float startFactor = MathHelper.clamp(
                    (1.0f - softness) * 0.85f + skyBias, 0.04f, 0.78f);
            float targetStart = Math.max(0.0f, targetEnd * startFactor);
            if (blindnessActive) {
                targetStart = Math.min(targetStart,
                        Math.max(0.0f, targetEnd * 0.25f));
            }

            float fogEnd = Math.max(targetStart + 1.0f, targetEnd);
            cir.setReturnValue(new Fog(targetStart, fogEnd, FogShape.SPHERE,
                    color.x, color.y, color.z, color.w));
            return;
        }

        if (noRenderFog) {
            cir.setReturnValue(Fog.DUMMY);
        }
    }
}