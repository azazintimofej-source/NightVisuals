package fun.nightvisuals.mixin;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.utilities.Optimization;
import fun.nightvisuals.render.core.MixinRenderContext;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public class MixinEntityRenderer {

    @Inject(method = "renderLabelIfPresent", at = @At("HEAD"), cancellable = true)
    private void onRenderLabel(EntityRenderState state, Text text, MatrixStack matrices,
                               VertexConsumerProvider vertexConsumers, int light,
                               CallbackInfo ci) {
        Entity entity = MixinRenderContext.getAnyEntity();
        if (entity == null) return;

        Optimization opt = ModuleManager.getModule(Optimization.class);
        if (opt != null && opt.isEnabled() && Optimization.shouldSkipNametag(entity)) {
            ci.cancel();
        }
    }
}