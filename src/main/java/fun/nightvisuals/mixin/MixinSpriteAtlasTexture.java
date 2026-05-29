package fun.nightvisuals.mixin;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.utilities.Optimization;
import net.minecraft.client.texture.SpriteAtlasTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SpriteAtlasTexture.class)
public class MixinSpriteAtlasTexture {

    @Inject(method = "tickAnimatedSprites", at = @At("HEAD"), cancellable = true)
    private void nv$onTickAnimatedSprites(CallbackInfo ci) {
        Optimization opt = ModuleManager.getModule(Optimization.class);
        if (opt != null && opt.isEnabled() && Optimization.lowAnimations.get()
                && Optimization.entityCulling.get()) {
            if ((System.nanoTime() / 50_000_000L) % 2 != 0) {
                ci.cancel();
            }
        }
    }
}
