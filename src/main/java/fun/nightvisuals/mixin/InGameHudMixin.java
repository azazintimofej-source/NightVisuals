package fun.nightvisuals.mixin;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.hud.HotBar;
import fun.nightvisuals.module.render.Animations;
import fun.nightvisuals.module.render.NoRender;
import fun.nightvisuals.module.visuals.Crosshair;
import fun.nightvisuals.protection.ConfigFetcher;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {
    @Unique private float nightVisuals$selectedHotbarSlot = 0f;
    @Unique private int nightVisuals$lastSlot = -1;
    @Unique private long nightVisuals$lastHotbarUpdateMs = System.currentTimeMillis();

    @Inject(method = "renderHotbar", at = @At("HEAD"), cancellable = true)
    private void onRenderHotbar(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        HotBar hotBar = ModuleManager.getModule(HotBar.class);

        Animations anims = ModuleManager.getModule(Animations.class);
        if (anims != null && anims.isEnabled() && Animations.hotbar.get()) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player != null) {
                int selected = client.player.getInventory().selectedSlot;

                if (nightVisuals$lastSlot == -1) {
                    nightVisuals$selectedHotbarSlot = selected;
                }

                long now = System.currentTimeMillis();
                long deltaMs = Math.max(0L, now - nightVisuals$lastHotbarUpdateMs);
                nightVisuals$lastHotbarUpdateMs = now;

                nightVisuals$selectedHotbarSlot = Animations.smooth(nightVisuals$selectedHotbarSlot, selected, 18.0f, deltaMs);
                nightVisuals$lastSlot = selected;
            }
        }

        if (hotBar != null && hotBar.isEnabled() && ConfigFetcher.getBool("hotBar")
                && HotBar.hotbarMode.is("Кастом")) {
            ci.cancel();
        }
    }

    @ModifyArg(
        method = "renderHotbar",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Ljava/util/function/Function;Lnet/minecraft/util/Identifier;IIII)V",
            ordinal = 1
        ),
        index = 2
    )
    private int modifyHotbarSelectorX(int originalX) {
        Animations anims = ModuleManager.getModule(Animations.class);
        if (anims == null || !anims.isEnabled() || !Animations.hotbar.get()) {
            return originalX;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) {
            return originalX;
        }

        HotBar hotBar = ModuleManager.getModule(HotBar.class);
        if (hotBar != null && hotBar.isEnabled() && ConfigFetcher.getBool("hotBar")
                && HotBar.hotbarMode.is("Кастом")) {
            return originalX;
        }

        int selected = client.player.getInventory().selectedSlot;

        if (Math.abs(nightVisuals$selectedHotbarSlot - selected) < 0.01f) {
            nightVisuals$selectedHotbarSlot = selected;
            return originalX;
        }

        int centerX = client.getWindow().getScaledWidth() / 2;
        int animatedX = centerX - 91 - 1 + Math.round(nightVisuals$selectedHotbarSlot * 20);

        return animatedX;
    }

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void onRenderCrosshair(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        Crosshair crosshair = ModuleManager.getModule(Crosshair.class);
        if (crosshair != null && crosshair.isEnabled()) {
            crosshair.onRenderHud(context.getMatrices());
            ci.cancel();
        }
    }

    @Inject(method = "renderStatusBars", at = @At("HEAD"), cancellable = true)
    private void onRenderStatusBars(DrawContext context, CallbackInfo ci) {
        HotBar hotBar = ModuleManager.getModule(HotBar.class);
        if (hotBar == null || !hotBar.isEnabled() || !ConfigFetcher.getBool("hotBar")) return;

        if (HotBar.hotbarMode.is("Кастом")) {
            if (HotBar.showStatusBars.get()) { ci.cancel(); return; }
            if (!HotBar.showVanillaStatusBarsInCustom.get()) { ci.cancel(); return; }
        } else {
            if (HotBar.hideVanillaStatusBars.get()) ci.cancel();
        }
    }

    @Inject(method = "renderExperienceBar", at = @At("HEAD"), cancellable = true)
    private void onRenderExpBar(DrawContext context, int x, CallbackInfo ci) {
        HotBar hotBar = ModuleManager.getModule(HotBar.class);
        if (hotBar == null || !hotBar.isEnabled() || !ConfigFetcher.getBool("hotBar")) return;

        if (HotBar.hotbarMode.is("Кастом")) {
            if (HotBar.showExperience.get()) { ci.cancel(); return; }
            if (!HotBar.showVanillaExperienceInCustom.get()) { ci.cancel(); return; }
        } else {
            if (HotBar.hideVanillaExperience.get()) ci.cancel();
        }
    }

    @Inject(method = "renderExperienceLevel", at = @At("HEAD"), cancellable = true)
    private void onRenderExpLevel(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        HotBar hotBar = ModuleManager.getModule(HotBar.class);
        if (hotBar == null || !hotBar.isEnabled() || !ConfigFetcher.getBool("hotBar")) return;

        if (HotBar.hotbarMode.is("Кастом")) {
            if (HotBar.showExperience.get() || HotBar.showStatusBars.get()) {
                ci.cancel();
            }
        } else {
            if (HotBar.hideVanillaExperience.get()) ci.cancel();
        }
    }

    @Inject(method = "renderMountHealth", at = @At("HEAD"), cancellable = true)
    private void onRenderMountHealth(DrawContext context, CallbackInfo ci) {
        HotBar hotBar = ModuleManager.getModule(HotBar.class);
        if (hotBar == null || !hotBar.isEnabled() || !ConfigFetcher.getBool("hotBar")) return;

        if (HotBar.hotbarMode.is("Кастом")) {
            if (HotBar.showStatusBars.get()) { ci.cancel(); return; }
            if (!HotBar.showVanillaMountHealthInCustom.get()) ci.cancel();
        }
    }

    @Inject(method = "renderPortalOverlay", at = @At("HEAD"), cancellable = true)
    private void onRenderPortal(DrawContext context, float nauseaStrength, CallbackInfo ci) {
        NoRender noRender = ModuleManager.getModule(NoRender.class);
        if (noRender != null && noRender.isEnabled() && NoRender.portal.get() && ConfigFetcher.getBool("noRender")) {
            ci.cancel();
        }
    }

    @Inject(method = "renderScoreboardSidebar", at = @At("HEAD"), cancellable = true)
    private void onRenderScoreboardSidebar(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        NoRender nr = ModuleManager.getModule(NoRender.class);
        if (nr != null && nr.isEnabled() && NoRender.scoreboard.get() && ConfigFetcher.getBool("noRender")) {
            ci.cancel();
        }
    }
}