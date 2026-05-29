package fun.nightvisuals.mixin;

import fun.nightvisuals.module.utilities.NameProtect;
import fun.nightvisuals.utils.TextUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerListEntry.class)
public class MixinPlayerListEntry {

    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void onGetDisplayName(CallbackInfoReturnable<Text> cir) {
        try {
            PlayerListEntry entry = (PlayerListEntry)(Object)this;
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null) return;
            if (!entry.getProfile().getId().equals(mc.player.getUuid())) return;

            Text original = cir.getReturnValue();
            if (original == null) return;

            String plain = original.getString();
            String testReplace = NameProtect.replace(plain);
            if (testReplace == null || testReplace.equals(plain)) return;

            if (!(original instanceof MutableText)) return;
            MutableText replaced = TextUtils.replaceInText((MutableText) original);
            if (replaced != null) cir.setReturnValue(replaced);
        } catch (Exception ignored) {}
    }
}