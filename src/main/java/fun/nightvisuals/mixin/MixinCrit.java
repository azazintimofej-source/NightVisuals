package fun.nightvisuals.mixin;

import fun.nightvisuals.event.HitEventDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
public class MixinCrit {

    @Inject(method = "addCritParticles", at = @At("HEAD"))
    private void onCrit(Entity target, CallbackInfo ci) {
        PlayerEntity self = (PlayerEntity)(Object)this;

        World world = self.getWorld();
        if (!world.isClient()) return;

        HitEventDispatcher.dispatch(target, true);
    }
}