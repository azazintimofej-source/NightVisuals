package fun.nightvisuals.mixin;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.utilities.Optimization;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.state.FallingBlockEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(net.minecraft.client.render.entity.FallingBlockEntityRenderer.class)
public class MixinFallingBlockRenderer {

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void onRender(FallingBlockEntityRenderState state, MatrixStack matrices,
                          VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        Optimization opt = ModuleManager.getModule(Optimization.class);
        if (opt != null && opt.isEnabled() && Optimization.noFallingBlocks.get()
                && Optimization.entityCulling.get()) {
            ci.cancel();
        }
    }
}