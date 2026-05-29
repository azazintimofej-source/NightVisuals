package fun.nightvisuals.mixin;

import fun.nightvisuals.utils.TextUtils;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Screen.class)
public class NameProtectScreenTitleMixin {

    @Inject(method = "getTitle", at = @At("RETURN"), cancellable = true)
    private void nv$protectScreenTitle(CallbackInfoReturnable<Text> cir) {
        Text original = cir.getReturnValue();
        Text replaced = TextUtils.replaceText(original);
        if (replaced != original) {
            cir.setReturnValue(replaced);
        }
    }
}
