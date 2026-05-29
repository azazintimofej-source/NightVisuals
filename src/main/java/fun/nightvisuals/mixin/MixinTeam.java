package fun.nightvisuals.mixin;

import fun.nightvisuals.utils.TextUtils;
import net.minecraft.scoreboard.Team;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Team.class)
public class MixinTeam {

    @Inject(
            method = "decorateName(Lnet/minecraft/text/Text;)Lnet/minecraft/text/MutableText;",
            at = @At("RETURN"),
            cancellable = true
    )
    private void onDecorateName(Text name, CallbackInfoReturnable<MutableText> cir) {
        try {
            MutableText result = cir.getReturnValue();
            if (result == null) return;
            MutableText replaced = TextUtils.replaceInText(result);
            if (replaced != null) cir.setReturnValue(replaced);
        } catch (Exception ignored) {}
    }
}