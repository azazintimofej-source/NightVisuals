package fun.nightvisuals.mixin;

import fun.nightvisuals.commands.CommandRenamerManager;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.utilities.CommandRenamer;
import net.minecraft.client.gui.screen.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChatScreen.class)
public abstract class ChatScreenRemapMixin {

    @ModifyVariable(method = "sendMessage", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private String remapChatInput(String chatText) {
        CommandRenamer commandRenamer = ModuleManager.getModule(CommandRenamer.class);
        if (commandRenamer == null || !commandRenamer.isEnabled()) {
            return chatText;
        }
        return CommandRenamerManager.remap(chatText);
    }
}