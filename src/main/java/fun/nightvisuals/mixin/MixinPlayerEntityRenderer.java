package fun.nightvisuals.mixin;

import fun.nightvisuals.event.EventBus;
import fun.nightvisuals.event.impl.EventRenderPlayer;
import fun.nightvisuals.mixin.accessors.BipedEntityModelAccessor;
import fun.nightvisuals.render.core.MixinRenderContext;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class MixinPlayerEntityRenderer {

    @Inject(
            method = "render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/entity/model/EntityModel;render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumer;III)V",
                    shift = At.Shift.AFTER
            )
    )
    private void afterModelRender(LivingEntityRenderState state, MatrixStack matrices,
                                  VertexConsumerProvider provider, int light, CallbackInfo ci) {

        LivingEntity entity = MixinRenderContext.getEntity();
        if (!(entity instanceof AbstractClientPlayerEntity player)) return;

        Object renderer = (Object) this;
        if (!(renderer instanceof LivingEntityRenderer<?, ?, ?> ler)) return;

        ModelPart head;
        try {
            head = ((BipedEntityModelAccessor) ler.getModel()).getHead();
        } catch (Exception e) {
            return;
        }

        matrices.push();

        head.rotate(matrices);

        matrices.translate(0, -0.62f, 0);

        matrices.scale(1, -1, 1);

        EventBus.post(new EventRenderPlayer(player, matrices, 0f, state.bodyYaw, state.pitch, light));
        matrices.pop();
    }
}