package fun.nightvisuals.mixin;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.utilities.Optimization;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.ItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemRenderer.class)
public class ItemRendererMixin {

    @Inject(method = "getArmorGlintConsumer", at = @At("HEAD"), cancellable = true)
    private static void onGetArmorGlint(VertexConsumerProvider provider, RenderLayer layer,
                                        boolean glint,
                                        CallbackInfoReturnable<VertexConsumer> cir) {
        if (glint) {
            Optimization opt = ModuleManager.getModule(Optimization.class);
            if (opt != null && opt.isEnabled() && Optimization.noEnchantGlint.get()) {
                cir.setReturnValue(provider.getBuffer(layer));
            }
        }
    }

    @Inject(method = "getItemGlintConsumer", at = @At("HEAD"), cancellable = true)
    private static void onGetItemGlint(VertexConsumerProvider provider, RenderLayer layer,
                                       boolean solid, boolean glint,
                                       CallbackInfoReturnable<VertexConsumer> cir) {
        if (glint) {
            Optimization opt = ModuleManager.getModule(Optimization.class);
            if (opt != null && opt.isEnabled() && Optimization.noEnchantGlint.get()) {
                cir.setReturnValue(provider.getBuffer(layer));
            }
        }
    }
}