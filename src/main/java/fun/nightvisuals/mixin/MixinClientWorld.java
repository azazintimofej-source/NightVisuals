package fun.nightvisuals.mixin;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.utilities.Optimization;
import net.minecraft.block.Block;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientWorld.class)
public class MixinClientWorld {

    @Inject(method = "randomBlockDisplayTick", at = @At("HEAD"), cancellable = true)
    private void onRandomBlockTick(int centerX, int centerY, int centerZ,
                                   int radius, Random random, @Nullable Block block,
                                   BlockPos.Mutable pos, CallbackInfo ci) {
        Optimization opt = ModuleManager.getModule(Optimization.class);
        if (opt != null && opt.isEnabled() && Optimization.lowAnimations.get()
                && Optimization.entityCulling.get()) {
            if ((System.nanoTime() & 1) == 0) {
                ci.cancel();
            }
        }
    }
}