package fun.nightvisuals.mixin;

import fun.nightvisuals.accessor.ItemEntityRenderStateAccessor;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.render.ItemPhysics;
import fun.nightvisuals.module.utilities.Optimization;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.client.render.entity.state.ItemEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.ItemEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.random.Random;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public class ItemEntityMixin {

    @Inject(method = "render(Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("HEAD"), cancellable = true)
    private void onRenderHead(ItemEntityRenderState state, MatrixStack matrices,
                              VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        Optimization opt = ModuleManager.getModule(Optimization.class);
        if (opt != null && opt.isEnabled() && Optimization.entityCulling.get()) {
            if (state.squaredDistanceToCamera > 24 * 24) {
                ci.cancel();
            }
        }
    }

    @Redirect(method = "render(Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/MathHelper;sin(F)F"))
    private float redirectSin(float value) {
        ItemPhysics module = ModuleManager.getModule(ItemPhysics.class);
        if (module != null && module.isEnabled()) {
            return -1.0f;
        }
        return MathHelper.sin(value);
    }

    @Redirect(method = "render(Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/ItemEntity;getRotation(FF)F"))
    private float redirectGetRotation(float age, float uniqueOffset) {
        ItemPhysics module = ModuleManager.getModule(ItemPhysics.class);
        if (module != null && module.isEnabled()) {
            return 0.0f;
        }
        return ItemEntity.getRotation(age, uniqueOffset);
    }

    @Inject(method = "render(Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/entity/ItemEntityRenderer;renderStack(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/client/render/entity/state/ItemStackEntityRenderState;Lnet/minecraft/util/math/random/Random;)V",
                    shift = At.Shift.BEFORE))
    private void applyItemPhysicsRotation(ItemEntityRenderState state, MatrixStack matrices,
                                          VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        ItemPhysics module = ModuleManager.getModule(ItemPhysics.class);
        if (module != null && module.isEnabled()) {
            boolean onGround = ((ItemEntityRenderStateAccessor) state).nightvisuals_isOnGround();

            if (onGround) {
                float randomYaw = (state.uniqueOffset * 360f * 7f) % 360f;
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(randomYaw));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90));
                matrices.translate(0, 0, -0.04f);
            } else {
                float age = state.age;
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(age * 5f));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(age * 10f));
            }
        }
    }

    @Redirect(method = "renderStack",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/random/Random;nextFloat()F"))
    private static float stabilizeStackOffsets(Random random) {
        ItemPhysics module = ModuleManager.getModule(ItemPhysics.class);
        if (module != null && module.isEnabled()) {
            return 0.5f;
        }
        return random.nextFloat();
    }

    @Inject(method = "updateRenderState(Lnet/minecraft/entity/ItemEntity;Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;F)V",
            at = @At("RETURN"))
    private void captureOnGround(ItemEntity entity, ItemEntityRenderState state, float tickDelta, CallbackInfo ci) {
        ((ItemEntityRenderStateAccessor) state).nightvisuals_setOnGround(entity.isOnGround());
    }
}