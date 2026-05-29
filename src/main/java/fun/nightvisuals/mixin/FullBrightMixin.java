package fun.nightvisuals.mixin;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.render.FullBright;
import fun.nightvisuals.protection.ConfigFetcher;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.client.render.LightmapTextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LightmapTextureManager.class)
public class FullBrightMixin {

    @Redirect(method = "update",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/option/SimpleOption;getValue()Ljava/lang/Object;",
                    ordinal = 1))
    private Object overrideGamma(SimpleOption instance) {
        FullBright module = ModuleManager.getModule(FullBright.class);
        if (module != null && module.isEnabled() && ConfigFetcher.getBool("fullBright")) {
            return (double) FullBright.gamma.getFloat();
        }
        return instance.getValue();
    }
}