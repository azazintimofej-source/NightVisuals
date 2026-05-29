package fun.nightvisuals.mixin;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.utilities.NameProtect;
import net.minecraft.client.gui.hud.BossBarHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(BossBarHud.class)
public class NameProtectBossBarMixin {

    @ModifyArg(
            method = "render",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;III)I"),
            index = 1
    )
    private Text modifyBossBarText(Text text) {
        if (text == null) return null;
        NameProtect np = ModuleManager.getModule(NameProtect.class);
        if (np == null || !np.isEnabled()) return text;

        String original = text.getString();
        String replaced = NameProtect.replace(original);
        if (replaced != null && !replaced.equals(original)) {
            return Text.literal(replaced).setStyle(text.getStyle());
        }
        return text;
    }
}