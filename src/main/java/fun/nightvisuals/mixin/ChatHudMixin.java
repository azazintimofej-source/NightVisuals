package fun.nightvisuals.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.render.Animations;
import fun.nightvisuals.module.utilities.ChatHelper;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.MessageIndicator;
import net.minecraft.network.message.MessageSignatureData;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatHud.class)
public class ChatHudMixin {
    @Unique private long nightVisuals$messageAnimStart = -1L;
    @Unique private boolean nightVisuals$messageAnimPushed = false;
    @Unique private boolean nightVisuals$highlighting = false;

    @Inject(method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V", at = @At("HEAD"), cancellable = true)
    private void nightVisuals$onAddMessage(Text message, MessageSignatureData signature, MessageIndicator indicator, CallbackInfo ci) {
        Animations animations = ModuleManager.getModule(Animations.class);
        if (animations != null && animations.isEnabled() && Animations.chat.get()) {
            nightVisuals$messageAnimStart = System.currentTimeMillis();
        }

        if (nightVisuals$highlighting) return;

        ChatHelper mod = ModuleManager.getModule(ChatHelper.class);
        if (mod != null && mod.isEnabled()) {
            Text modified = mod.process(message);
            if (modified != message) {
                nightVisuals$highlighting = true;
                ((ChatHud) (Object) this).addMessage(modified, signature, indicator);
                nightVisuals$highlighting = false;
                ci.cancel();
            }
        }
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void nightVisuals$animateMessagesHead(DrawContext context, int currentTick, int mouseX, int mouseY, boolean focused, CallbackInfo ci) {
        nightVisuals$messageAnimPushed = false;

        Animations animations = ModuleManager.getModule(Animations.class);
        if (animations == null || !animations.isEnabled() || !Animations.chat.get()) return;
        if (focused) return;
        if (nightVisuals$messageAnimStart < 0L) return;

        long elapsed = System.currentTimeMillis() - nightVisuals$messageAnimStart;
        float progress = Math.min(1.0f, elapsed / 180.0f);
        float eased = 1.0f - (float) Math.pow(1.0f - progress, 3.0);
        float yOffset = (1.0f - eased) * 9.0f;
        float alpha = 0.72f + eased * 0.28f;

        context.getMatrices().push();
        context.getMatrices().translate(0.0, yOffset, 0.0);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, alpha);
        nightVisuals$messageAnimPushed = true;

        if (progress >= 1.0f) {
            nightVisuals$messageAnimStart = -1L;
        }
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void nightVisuals$animateMessagesReturn(DrawContext context, int currentTick, int mouseX, int mouseY, boolean focused, CallbackInfo ci) {
        if (nightVisuals$messageAnimPushed) {
            context.getMatrices().pop();
            nightVisuals$messageAnimPushed = false;
        }
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }
}