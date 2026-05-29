package fun.nightvisuals.mixin;

import fun.nightvisuals.event.EventBus;
import fun.nightvisuals.event.impl.EventCollision;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.render.NoRender;
import fun.nightvisuals.module.utilities.Optimization;
import fun.nightvisuals.protection.ConfigFetcher;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {

    @Inject(method = "spawnSprintingParticles", at = @At("HEAD"), cancellable = true)
    private void nv$onSpawnSprintingParticles(CallbackInfo ci) {
        if (Optimization.shouldSkipSprintParticles()) {
            ci.cancel();
        }
    }

    @Inject(method = "onSwimmingStart", at = @At("HEAD"), cancellable = true)
    private void nv$onSwimmingStart(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null && self == mc.player && Optimization.shouldSkipWaterSplash()) {
            ci.cancel();
        }
    }

    @Inject(method = "isOnFire", at = @At("HEAD"), cancellable = true)
    private void onIsOnFire(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this != MinecraftClient.getInstance().player) {
            return;
        }

        try {
            NoRender mod = ModuleManager.getModule(NoRender.class);
            if (mod != null && mod.isEnabled() && NoRender.fire.get() && ConfigFetcher.getBool("noRender")) {
                cir.setReturnValue(false);
            }
        } catch (Exception e) {
            // Игнор ошибок
        }
    }

    @Inject(method = "move", at = @At("HEAD"))
    private void onMove(MovementType type, Vec3d movement, CallbackInfo ci) {
        if ((Object) this instanceof ItemEntity item) {
            if (item.horizontalCollision || item.verticalCollision) {
                EventBus.post(new EventCollision(item, item.getBlockPos(), item.getVelocity()));
            }
        }
    }
}
