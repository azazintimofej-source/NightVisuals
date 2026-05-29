package fun.nightvisuals.mixin;

import fun.nightvisuals.event.EventBus;
import fun.nightvisuals.event.impl.EventFOVUpdate;
import fun.nightvisuals.mixin.accessors.GameRendererAccessor;
import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.utilities.Optimization;
import fun.nightvisuals.render.core.RenderMatrices;
import fun.nightvisuals.module.render.AspectRatio;
import fun.nightvisuals.module.render.NoRender;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.render.shader.ShaderLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {

    private final MinecraftClient mc = MinecraftClient.getInstance();

    @Inject(method = "getBasicProjectionMatrix", at = @At("RETURN"), cancellable = true)
    private void onGetBasicProjectionMatrix(float fovDegrees, CallbackInfoReturnable<Matrix4f> info) {
        RenderMatrices.setLastProjection(info.getReturnValue());

        AspectRatio ar = ModuleManager.getModule(AspectRatio.class);
        if (ar == null || !ar.isEnabled()) return;

        float customAspect = (float) AspectRatio.getAspectRatio();
        if (customAspect <= 0.01f) return;

        float currentAspect = (float) mc.getWindow().getFramebufferWidth() / (float) mc.getWindow().getFramebufferHeight();

        Matrix4f matrix = info.getReturnValue();
        matrix.m00(matrix.m00() * (currentAspect / customAspect));

        info.setReturnValue(matrix);
    }

    @Inject(method = "bobView", at = @At("HEAD"), cancellable = true)
    private void nv$onBobView(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
        if (Optimization.shouldSkipSprintBobbing()
                || Optimization.shouldSkipJumpBobbing()
                || Optimization.shouldSkipMovementBobbing()) {
            ci.cancel();
        }
    }

    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void onTiltViewWhenHurt(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
        if (NoRender.hurtCam.get() && ConfigFetcher.getBool("noRender")) ci.cancel();
    }

    @Inject(method = "showFloatingItem", at = @At("HEAD"), cancellable = true)
    private void onShowFloatingItem(ItemStack floatingItem, CallbackInfo ci) {
        NoRender nr = ModuleManager.getModule(NoRender.class);
        if (nr != null && nr.isEnabled() && NoRender.totem.get()
                && ConfigFetcher.getBool("noRender")
                && floatingItem.getItem() == net.minecraft.item.Items.TOTEM_OF_UNDYING) ci.cancel();
    }

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void onGetFov(Camera camera, float tickDelta, boolean changingFov, CallbackInfoReturnable<Float> cir) {
        EventFOVUpdate event = new EventFOVUpdate(cir.getReturnValue());
        EventBus.post(event);
        cir.setReturnValue(event.getFov());
    }

    @Inject(method = "updateFovMultiplier", at = @At("HEAD"), cancellable = true)
    private void onUpdateFovMultiplier(CallbackInfo ci) {
        NoRender nr = ModuleManager.getModule(NoRender.class);
        if (nr != null && nr.isEnabled() && NoRender.noSprintView.get() && ConfigFetcher.getBool("noRender")) {
            GameRendererAccessor accessor = (GameRendererAccessor) this;
            accessor.setLastMovementFovMultiplier(1.0f);
            accessor.setMovementFovMultiplier(1.0f);
            ci.cancel();
        }
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void onRenderHead(RenderTickCounter tickCounter, boolean tick, CallbackInfo ci) {
        if (mc.currentScreen != null) return;
        ShaderLoader.init();
    }
}
