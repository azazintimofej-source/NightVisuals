package fun.nightvisuals.mixin;

import fun.nightvisuals.render.effects.killeffects.KillEffectState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public class EntityRemovalMixin {

    @Inject(method = "remove", at = @At("HEAD"))
    private void onEntityRemove(Entity.RemovalReason reason, CallbackInfo ci) {
        if ((Object) this instanceof LivingEntity living) {
            KillEffectState.removeDissolveCompleted(living.getId());
        }
    }
}
