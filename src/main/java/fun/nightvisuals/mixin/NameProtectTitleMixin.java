package fun.nightvisuals.mixin;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.utilities.NameProtect;
import fun.nightvisuals.utils.TextUtils;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(InGameHud.class)
public class NameProtectTitleMixin {

    @ModifyVariable(
            method = "setTitle",
            at = @At("HEAD"), ordinal = 0, argsOnly = true
    )
    private Text modifyTitle(Text text) {
        return replaceIfNeeded(text);
    }

    @ModifyVariable(
            method = "setSubtitle",
            at = @At("HEAD"), ordinal = 0, argsOnly = true
    )
    private Text modifySubtitle(Text text) {
        return replaceIfNeeded(text);
    }

    @ModifyVariable(
            method = "setOverlayMessage",
            at = @At("HEAD"), ordinal = 0, argsOnly = true
    )
    private Text modifyOverlayMessage(Text text) {
        return replaceIfNeeded(text);
    }

    private static Text replaceIfNeeded(Text text) {
        if (text == null) return null;
        NameProtect np = ModuleManager.getModule(NameProtect.class);
        if (np == null || !np.isEnabled()) return text;

        String plain = text.getString();
        String realName = NameProtect.getRealName();
        if (realName == null || plain == null) return text;
        if (!NameProtect.stripFormatting(plain).toLowerCase().contains(realName.toLowerCase())) return text;

        if (text instanceof MutableText mutable) {
            MutableText result = TextUtils.replaceInText(mutable.copy());
            if (result != null) return result;
        }

        String replaced = NameProtect.replace(plain);
        return replaced != null && !replaced.equals(plain)
                ? Text.literal(replaced).setStyle(text.getStyle())
                : text;
    }
}