package fun.nightvisuals.mixin;

import fun.nightvisuals.module.utilities.NameProtect;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(net.minecraft.client.gui.hud.ChatHud.class)
public class NameProtectChatMixin {

    @ModifyVariable(method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V",
            at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private Text modifyChatMessage(Text message) {
        try {
            NameProtect np = fun.nightvisuals.module.ModuleManager.getModule(NameProtect.class);
            if (np == null || !np.isEnabled()) return message;

            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null) return message;

            String plain = message.getString();
            if (!plain.contains(mc.player.getGameProfile().getName())) return message;

            MutableText replaced = fun.nightvisuals.utils.TextUtils.replaceInText(message.copy());
            return replaced != null ? replaced : message;
        } catch (Exception e) {
            return message;
        }
    }
}