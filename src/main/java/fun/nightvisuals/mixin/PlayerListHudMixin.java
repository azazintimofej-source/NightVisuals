package fun.nightvisuals.mixin;

import fun.nightvisuals.client.NightVisuals;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.render.Animations;
import fun.nightvisuals.module.utilities.NameProtect;
import fun.nightvisuals.module.utilities.Optimization;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerListHud.class)
public class PlayerListHudMixin {

    @Shadow private boolean visible;

    @Unique private long animStartTime = -1L;
    @Unique private boolean tabPushed = false;
    @Unique private float nightVisuals$tabOffset = HIDDEN_Y;
    @Unique private long nightVisuals$lastTabFrame = System.currentTimeMillis();

    private static final float HIDDEN_Y = -10.0f;
    private static final long DURATION_MS = 200L;

    @Inject(method = "setVisible", at = @At("HEAD"))
    private void onSetVisible(boolean visible, CallbackInfo ci) {
        Animations animations = ModuleManager.getModule(Animations.class);
        if (animations == null || !animations.isEnabled() || !Animations.tab.get()) return;
        if (visible && !this.visible) {
            animStartTime = System.currentTimeMillis();
        }
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void onRenderHead(DrawContext context, int scaledWindowWidth,
                              net.minecraft.scoreboard.Scoreboard scoreboard,
                              net.minecraft.scoreboard.ScoreboardObjective objective, CallbackInfo ci) {
        Animations animations = ModuleManager.getModule(Animations.class);
        if (animations == null || !animations.isEnabled() || !Animations.tab.get()) return;
        if (!this.visible) return;

        long now = System.currentTimeMillis();
        long deltaMs = Math.max(0L, now - nightVisuals$lastTabFrame);
        nightVisuals$lastTabFrame = now;
        float progress = animStartTime < 0 ? 1.0f :
                Math.min(1.0f, (float)(now - animStartTime) / (float) DURATION_MS);
        float eased = 1.0f - (float) Math.pow(1.0f - progress, 3.0);
        float currentY = HIDDEN_Y * (1.0f - eased);
        nightVisuals$tabOffset = Animations.smooth(nightVisuals$tabOffset, currentY, 20.0f, deltaMs);

        context.getMatrices().push();
        context.getMatrices().translate(0.0, nightVisuals$tabOffset, 0.0);
        tabPushed = true;
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void onRenderReturn(DrawContext context, int scaledWindowWidth,
                                net.minecraft.scoreboard.Scoreboard scoreboard,
                                net.minecraft.scoreboard.ScoreboardObjective objective, CallbackInfo ci) {
        if (tabPushed) {
            context.getMatrices().pop();
            tabPushed = false;
        }
    }

    @Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true)
    private void onGetPlayerName(PlayerListEntry entry, CallbackInfoReturnable<Text> cir) {
        Text original = cir.getReturnValue();
        if (original == null) return;
        String replaced = NameProtect.replace(original.getString());
        if (replaced != null && !replaced.equals(original.getString())) {
            cir.setReturnValue(Text.literal(replaced));
        }
    }

    @Inject(method = "renderLatencyIcon", at = @At("HEAD"), cancellable = true)
    private void nv$onRenderLatencyIcon(CallbackInfo ci) {
        if (Optimization.shouldSkipTabPing()) {
            ci.cancel();
        }
    }
}
