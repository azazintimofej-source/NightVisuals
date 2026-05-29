package fun.nightvisuals.mixin;

import fun.nightvisuals.friend.FriendManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ArmorFeatureRenderer.class)
public abstract class FriendArmorMixin {

    @Inject(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/client/render/entity/state/BipedEntityRenderState;FF)V",
            at = @At("HEAD"))
    private void onRenderHead(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
                              BipedEntityRenderState state, float limbAngle, float limbDistance,
                              CallbackInfo ci) {
        if (state.displayName != null && FriendManager.isFriend(state.displayName.getString())) {
            RenderSystem.setShaderColor(0.25f, 0.9f, 0.25f, 1.0f);
        }
    }

    @Inject(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/client/render/entity/state/BipedEntityRenderState;FF)V",
            at = @At("RETURN"))
    private void onRenderReturn(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
                                BipedEntityRenderState state, float limbAngle, float limbDistance,
                                CallbackInfo ci) {
        if (state.displayName != null && FriendManager.isFriend(state.displayName.getString())) {
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        }
    }
}