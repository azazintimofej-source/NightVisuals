package fun.nightvisuals.mixin;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.render.SwingAnimation;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {

    @Unique private ItemStack nv$currentRenderingItem = ItemStack.EMPTY;
    @Unique private float nv$capturedSwingProgress = 0f;
    @Unique private Hand nv$capturedHand = Hand.MAIN_HAND;
    @Unique private boolean nv$didApplyCustom = false;
    @Unique private boolean nv$usingRenderedHand = false;

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void nv$captureItem(
            AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand,
            float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
            VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci
    ) {
        this.nv$currentRenderingItem = item;
        this.nv$capturedSwingProgress = swingProgress;
        this.nv$capturedHand = hand;
        this.nv$didApplyCustom = false;
        this.nv$usingRenderedHand = player != null
                && player.isUsingItem()
                && player.getActiveHand() == hand
                && ItemStack.areItemsAndComponentsEqual(player.getActiveItem(), item);
    }

    @ModifyVariable(
            method = "renderFirstPersonItem",
            at = @At("HEAD"),
            ordinal = 2,
            argsOnly = true
    )
    private float nv$zeroSwingForTilt(float swingProgress,
                                      AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand,
                                      float swingProgress2, ItemStack item, float equipProgress, MatrixStack matrices,
                                      VertexConsumerProvider vertexConsumers, int light
    ) {
        SwingAnimation module = ModuleManager.getModule(SwingAnimation.class);
        if (module != null && module.isEnabled()
                && hand == Hand.MAIN_HAND
                && !item.isEmpty()
                && !this.nv$usingRenderedHand
                && SwingAnimation.mode.getMode().equals("Наклон")) {
            this.nv$capturedSwingProgress = swingProgress;
            return 0.0f;
        }
        this.nv$capturedSwingProgress = swingProgress;
        return swingProgress;
    }

    @SuppressWarnings("SpellCheckingInspection")
    @ModifyArg(
            method = "applyEquipOffset",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;translate(FFF)V"),
            index = 1
    )
    private float nv$modifyEquipY(float y) {
        SwingAnimation module = ModuleManager.getModule(SwingAnimation.class);
        if (module != null && module.isEnabled()
                && this.nv$capturedHand == Hand.MAIN_HAND
                && !this.nv$usingRenderedHand
                && !this.nv$currentRenderingItem.isEmpty()) {

            String currentMode = SwingAnimation.mode.getMode();
            if (currentMode.equals("Обычный") || currentMode.equals("Наклон")) {
                return -0.52F;
            }
        }
        return y;
    }

    @Inject(method = "applyEquipOffset", at = @At("RETURN"))
    private void nv$afterEquipOffset(MatrixStack matrices, Arm arm, float equipProgress, CallbackInfo ci) {
        if (this.nv$didApplyCustom) return;

        SwingAnimation module = ModuleManager.getModule(SwingAnimation.class);
        if (module != null && module.isEnabled()
                && this.nv$capturedHand == Hand.MAIN_HAND
                && !this.nv$usingRenderedHand
                && !this.nv$currentRenderingItem.isEmpty()) {

            SwingAnimation.applyAnimation(matrices, this.nv$capturedSwingProgress, this.nv$currentRenderingItem);
            this.nv$didApplyCustom = true;
        }
    }
}
