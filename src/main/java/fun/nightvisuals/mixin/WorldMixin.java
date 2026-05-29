package fun.nightvisuals.mixin;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.render.SelfWeather;
import fun.nightvisuals.protection.ConfigFetcher;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(World.class)
public abstract class WorldMixin {

    @Inject(method = "getRainGradient", at = @At("HEAD"), cancellable = true)
    private void onGetRainGradient(float delta, CallbackInfoReturnable<Float> cir) {
        SelfWeather mod = ModuleManager.getModule(SelfWeather.class);
        if (mod != null && mod.isEnabled() && ConfigFetcher.getBool("selfWeather")) {
            String mode = SelfWeather.weatherMode.getMode();
            if (mode.equals("Ясно"))        cir.setReturnValue(0.0f);
            else if (mode.equals("Дождь"))  cir.setReturnValue(1.0f);
            else if (mode.equals("Гроза"))  cir.setReturnValue(1.0f);
            else if (mode.equals("Кастом")) cir.setReturnValue(SelfWeather.customRain.getValue());
        }
    }

    @Inject(method = "getThunderGradient", at = @At("HEAD"), cancellable = true)
    private void onGetThunderGradient(float delta, CallbackInfoReturnable<Float> cir) {
        SelfWeather mod = ModuleManager.getModule(SelfWeather.class);
        if (mod != null && mod.isEnabled() && ConfigFetcher.getBool("selfWeather")) {
            String mode = SelfWeather.weatherMode.getMode();
            if (mode.equals("Гроза"))       cir.setReturnValue(1.0f);
            else if (mode.equals("Кастом")) cir.setReturnValue(SelfWeather.customThunder.getValue());
            else                            cir.setReturnValue(0.0f);
        }
    }
}