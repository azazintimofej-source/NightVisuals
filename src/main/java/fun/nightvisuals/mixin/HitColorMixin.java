package fun.nightvisuals.mixin;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.visuals.HitColor;
import fun.nightvisuals.render.core.HitColorRenderLayer;
import fun.nightvisuals.render.core.MixinRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(LivingEntityRenderer.class)
public abstract class HitColorMixin<S extends LivingEntityRenderState, M extends EntityModel<? super S>> {

    private static final int HIT_OVERLAY_LIGHT = 15728880;

    @Shadow protected M model;
    @Shadow public abstract Identifier getTexture(S state);

    @Unique private static final ThreadLocal<Boolean> NIGHTVISUALS$DISSOLVE_PUSHED = ThreadLocal.withInitial(() -> false);

    @Inject(
            method = "render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("HEAD")
    )
    private void onRenderHead(S state, MatrixStack matrices, VertexConsumerProvider provider, int light, CallbackInfo ci) {
        NIGHTVISUALS$DISSOLVE_PUSHED.set(false);

        if (MinecraftClient.getInstance().currentScreen != null) return;

        LivingEntity entity = MixinRenderContext.getEntity();
        if (entity == null) return;

        UUID uuid = entity.getUuid();
        HitColor module = ModuleManager.getModule(HitColor.class);
        if (module == null || !module.isEnabled()) return;

        if (!HitColor.isHit(uuid)) return;

        HitColor.currentRenderUUID.set(uuid);
        state.hurt = false;
    }

    @Inject(
            method = "render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/entity/model/EntityModel;render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumer;III)V",
                    shift = At.Shift.AFTER
            )
    )
    private void afterModelRender(S state, MatrixStack matrices, VertexConsumerProvider provider, int light, CallbackInfo ci) {
        if (MinecraftClient.getInstance().currentScreen != null) return;

        UUID uuid = HitColor.currentRenderUUID.get();
        if (uuid == null) return;

        if (!HitColor.isHit(uuid)) return;

        float[] rgb = HitColor.getColorRGB(uuid);
        float hitAlpha = HitColor.getOverlayAlpha(uuid);
        if (hitAlpha <= 0.01f) return;

        Identifier texture = this.getTexture(state);
        VertexConsumer consumer = provider.getBuffer(HitColorRenderLayer.getHitOverlay(texture));

        float finalAlpha = hitAlpha * 0.55f;

        int color = ((int)(finalAlpha * 255) << 24)
                | ((int)(rgb[0] * 255) << 16)
                | ((int)(rgb[1] * 255) << 8)
                |  (int)(rgb[2] * 255);

        this.model.render(matrices, consumer, HIT_OVERLAY_LIGHT, OverlayTexture.DEFAULT_UV, color);
    }

    @Inject(
            method = "render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("TAIL")
    )
    private void onRenderTail(S state, MatrixStack matrices, VertexConsumerProvider provider, int light, CallbackInfo ci) {
        if (NIGHTVISUALS$DISSOLVE_PUSHED.get()) {
            matrices.pop();
            NIGHTVISUALS$DISSOLVE_PUSHED.set(false);
        }
        HitColor.currentRenderUUID.remove();
        MixinRenderContext.clear();
    }
}