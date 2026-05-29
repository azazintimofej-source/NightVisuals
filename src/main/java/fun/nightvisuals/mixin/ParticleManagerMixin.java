package fun.nightvisuals.mixin;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.utilities.Optimization;
import fun.nightvisuals.module.visuals.HitParticles;
import fun.nightvisuals.protection.ConfigFetcher;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleManager.class)
public class ParticleManagerMixin {

    @Inject(method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("HEAD"), cancellable = true)
    private void onAddParticle(ParticleEffect parameters, double x, double y, double z,
                               double velocityX, double velocityY, double velocityZ,
                               CallbackInfoReturnable<Particle> cir) {

        if (Optimization.shouldSkipParticlesDuringLoad()) {
            cir.setReturnValue(null);
            return;
        }

        if (ModuleManager.getModule(HitParticles.class) != null && ModuleManager.getModule(HitParticles.class).isEnabled()) {
            Object type = parameters.getType();
            if (type == ParticleTypes.CRIT
                    || type == ParticleTypes.ENCHANTED_HIT
                    || type == ParticleTypes.DAMAGE_INDICATOR
                    || type == ParticleTypes.HEART) {
                cir.setReturnValue(null);
                return;
            }
        }

        Optimization opt = ModuleManager.getModule(Optimization.class);
        if (opt != null && opt.isEnabled() && Optimization.entityCulling.get()) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null) {
                double dx = x - mc.player.getX();
                double dy = y - mc.player.getY();
                double dz = z - mc.player.getZ();
                double distSq = dx * dx + dy * dy + dz * dz;
                if (distSq > 48 * 48 && (System.nanoTime() & 3) != 0) {
                    cir.setReturnValue(null);
                } else if (distSq > 32 * 32 && (System.nanoTime() & 1) == 0) {
                    cir.setReturnValue(null);
                }
            }
        }
    }

    @Inject(method = "addParticle(Lnet/minecraft/client/particle/Particle;)V", at = @At("HEAD"), cancellable = true)
    private void onAddParticleRaw(Particle particle, CallbackInfo ci) {
        if (Optimization.shouldSkipParticlesDuringLoad()) {
            ci.cancel();
            return;
        }

        Optimization opt = ModuleManager.getModule(Optimization.class);
        if (opt != null && opt.isEnabled() && Optimization.particles.get() && ConfigFetcher.getBool("optimization")) {
            ci.cancel();
        }
    }

    @Inject(method = "addBlockBreakParticles", at = @At("HEAD"), cancellable = true)
    private void nv$onAddBlockBreakParticles(BlockPos pos, BlockState state, CallbackInfo ci) {
        if (Optimization.shouldSkipParticlesDuringLoad() || Optimization.shouldSkipBreakParticles()) {
            ci.cancel();
        }
    }

    @Inject(method = "addBlockBreakingParticles", at = @At("HEAD"), cancellable = true)
    private void nv$onAddBlockBreakingParticles(BlockPos pos, Direction direction, CallbackInfo ci) {
        if (Optimization.shouldSkipParticlesDuringLoad() || Optimization.shouldSkipHitParticles()) {
            ci.cancel();
        }
    }
}
