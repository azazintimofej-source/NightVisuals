package fun.nightvisuals.mixin;

import fun.nightvisuals.render.core.MixinRenderContext;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public class EntityUpdateCaptureMixin {
    @Inject(method = "updateRenderState", at = @At("HEAD"))
    private void captureAnyEntity(Entity entity, EntityRenderState state, float tickDelta, CallbackInfo ci) {
        MixinRenderContext.setAnyEntity(entity);
    }
}