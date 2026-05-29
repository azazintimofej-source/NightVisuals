package fun.nightvisuals.mixin;

import fun.nightvisuals.client.NightVisuals;
import fun.nightvisuals.gui.HudSettingsOverlay;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.render.Animations;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public abstract class MixinChatScreen extends Screen {
    @Unique
    private long nightVisuals$chatOpenTime = System.currentTimeMillis();
    @Unique
    private boolean nightVisuals$chatPushed = false;

    protected MixinChatScreen(Text title) {
        super(title);
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;fill(IIIII)V"))
    private void cancelChatBackground(DrawContext context, int x1, int y1, int x2, int y2, int color) {
    }

    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
    private void cancelRenderBackground(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        ci.cancel();
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void nightVisuals$onInit(CallbackInfo ci) {
        nightVisuals$chatOpenTime = System.currentTimeMillis();
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void nightVisuals$animateChatHead(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        Animations animations = ModuleManager.getModule(Animations.class);
        if (animations == null || !animations.isEnabled() || !Animations.chat.get()) {
            nightVisuals$chatPushed = false;
            return;
        }

        long now = System.currentTimeMillis();
        float progress = Math.min(1.0f, (now - nightVisuals$chatOpenTime) / 220.0f);
        float eased = 1.0f - (float) Math.pow(1.0f - progress, 3.0);
        float yOffset = (1.0f - eased) * 10.0f;

        context.getMatrices().push();
        context.getMatrices().translate(0.0, yOffset, 0.0);
        nightVisuals$chatPushed = true;
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void onRender(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        // HUD elements are already rendered by the HudLayerRegistrationCallback in NightVisuals.
        // Calling renderHudInScreen here would cause a double render when chat is open.
        HudSettingsOverlay.render(context, mouseX, mouseY, delta);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void nightVisuals$animateChatReturn(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (nightVisuals$chatPushed) {
            context.getMatrices().pop();
            nightVisuals$chatPushed = false;
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void onMouseClicked(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        if (button == 0 && HudSettingsOverlay.isVisible() && !HudSettingsOverlay.isMouseOver(mouseX, mouseY)) {
            if (HudSettingsOverlay.mouseClicked(mouseX, mouseY, button)) {
                if (client != null) client.setScreen(null);
                cir.setReturnValue(true);
                return;
            }
        }

        if ((button == 1 || button == 2) && NightVisuals.openHudElementSettings(mouseX, mouseY)) {
            cir.setReturnValue(true);
            cir.cancel();
            return;
        }

        if (HudSettingsOverlay.mouseClicked(mouseX, mouseY, button)) {
            cir.setReturnValue(true);
            cir.cancel();
            return;
        }

        boolean hudClicked = NightVisuals.hudElements.stream()
                .filter(e -> "TargetHUD".equals(e.getName()) || "Potions".equals(e.getName()))
                .anyMatch(e -> e.isHovered(mouseX, mouseY));
        if (hudClicked) cir.setReturnValue(true);
    }

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void onMouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount, CallbackInfoReturnable<Boolean> cir) {
        if (HudSettingsOverlay.mouseScrolled(mouseX, mouseY, verticalAmount)) cir.setReturnValue(true);
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void onKeyPressed(int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if (HudSettingsOverlay.keyPressed(keyCode, modifiers)) {
            cir.setReturnValue(true);
            cir.cancel();
        }
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (HudSettingsOverlay.mouseReleased(mouseX, mouseY, button)) return true;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (HudSettingsOverlay.mouseDragged(mouseX, mouseY, button, deltaX, deltaY)) return true;
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (HudSettingsOverlay.keyReleased(keyCode)) return true;
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (HudSettingsOverlay.charTyped(chr)) return true;
        return super.charTyped(chr, modifiers);
    }
}