package fun.nightvisuals.mixin;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.utilities.NameProtect;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(InGameHud.class)
public class NameProtectScoreboardMixin {

    // Перехватываем ВСЕ вызовы drawText внутри renderScoreboardSidebar(DrawContext, ScoreboardObjective)
    @ModifyArg(
            method = "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IIIZ)I"),
            index = 1
    )
    private Text nameProtect$modifyScoreboardText(Text text) {
        NameProtect np = ModuleManager.getModule(NameProtect.class);
        if (np == null || !np.isEnabled()) return text;
        if (text == null) return text;

        String original = text.getString();
        String replaced = NameProtect.replace(original);
        if (replaced != null && !replaced.equals(original)) {
            return Text.literal(replaced).setStyle(text.getStyle());
        }
        return text;
    }
}