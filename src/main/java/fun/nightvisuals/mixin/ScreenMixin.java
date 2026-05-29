package fun.nightvisuals.mixin;

import fun.nightvisuals.client.NightVisuals;
import fun.nightvisuals.client.util.CursorHoverProvider;
import fun.nightvisuals.client.util.CursorManager;
import fun.nightvisuals.gui.CsGUI;
import fun.nightvisuals.gui.HudSettingsOverlay;
import fun.nightvisuals.hud.HudElement;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ClickableWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenMixin {

    @Inject(method = "render", at = @At("HEAD"))
    private void nightvisuals$cursor(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {

        MinecraftClient client = MinecraftClient.getInstance();

        if (client == null || client.currentScreen == null) {
            CursorManager.reset();
            return;
        }

        mouseX = (int)(client.mouse.getX() * client.getWindow().getScaledWidth() / (double)client.getWindow().getWidth());
        mouseY = (int)(client.mouse.getY() * client.getWindow().getScaledHeight() / (double)client.getWindow().getHeight());

        Screen screen = client.currentScreen;

        Element element = screen.hoveredElement(mouseX, mouseY).orElse(null);

        boolean hovered = false;

        if (element instanceof ClickableWidget w) {
            hovered = w.visible && w.active && w.isMouseOver(mouseX, mouseY);
        }

        boolean hudAllowed = screen instanceof CsGUI || screen instanceof ChatScreen;

        if (!hovered && hudAllowed) {
            HudElement hud = NightVisuals.getHudElementAt(mouseX, mouseY);
            if (hud != null && hud.isDraggable()) {
                hovered = true;
            }
        }

        if (!hovered && hudAllowed && HudSettingsOverlay.isVisible()) {
            if (HudSettingsOverlay.isCloseButtonHovered()) {
                hovered = true;
            }
        }

        if (!hovered && screen instanceof CursorHoverProvider provider) {
            hovered = provider.isCursorHovering(mouseX, mouseY);
        }

        CursorManager.setHover(hovered);
    }

    @Inject(method = "removed", at = @At("TAIL"))
    private void nightvisuals$reset(CallbackInfo ci) {
        CursorManager.reset();
    }
}