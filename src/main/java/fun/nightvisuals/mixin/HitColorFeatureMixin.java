package fun.nightvisuals.mixin;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.visuals.HitColor;
import fun.nightvisuals.render.core.HitColorRenderLayer;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(FeatureRenderer.class)
public abstract class HitColorFeatureMixin {

    private static final int HIT_OVERLAY_LIGHT = 15728880;

    @Inject(
            method = "renderModel(Lnet/minecraft/client/render/entity/model/EntityModel;Lnet/minecraft/util/Identifier;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/client/render/entity/state/LivingEntityRenderState;I)V",
            at = @At("TAIL")
    )
    private static void afterFeatureRenderModel(EntityModel model, Identifier texture, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, LivingEntityRenderState state, int color, CallbackInfo ci) {
        UUID uuid = HitColor.currentRenderUUID.get();
        if (uuid == null) return;

        HitColor module = ModuleManager.getModule(HitColor.class);
        if (module == null || !module.isEnabled()) return;

        if (!HitColor.isHit(uuid)) return;

        float[] rgb = HitColor.getColorRGB(uuid);
        float hitAlpha = HitColor.getOverlayAlpha(uuid);
        if (hitAlpha <= 0.01f) return;

        VertexConsumer consumer = vertexConsumers.getBuffer(HitColorRenderLayer.getHitOverlay(texture));

        float finalAlpha = hitAlpha * 0.45f;

        int hitColor = ((int)(finalAlpha * 255) << 24)
                | ((int)(rgb[0] * 255) << 16)
                | ((int)(rgb[1] * 255) << 8)
                |  (int)(rgb[2] * 255);

        model.render(matrices, consumer, HIT_OVERLAY_LIGHT, OverlayTexture.DEFAULT_UV, hitColor);
    }
}