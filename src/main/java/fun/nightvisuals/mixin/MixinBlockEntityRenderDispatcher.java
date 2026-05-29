package fun.nightvisuals.mixin;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.utilities.Optimization;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockEntityRenderDispatcher.class)
public class MixinBlockEntityRenderDispatcher {

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private <E extends net.minecraft.block.entity.BlockEntity> void onRender(
            E blockEntity, float tickDelta, MatrixStack matrices,
            VertexConsumerProvider vertexConsumers, CallbackInfo ci) {
        Optimization opt = ModuleManager.getModule(Optimization.class);
        if (opt != null && opt.isEnabled() && Optimization.entityCulling.get()) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null && blockEntity.getPos() != null) {
                double dx = blockEntity.getPos().getX() + 0.5 - mc.player.getX();
                double dy = blockEntity.getPos().getY() + 0.5 - mc.player.getY();
                double dz = blockEntity.getPos().getZ() + 0.5 - mc.player.getZ();
                double distSq = dx * dx + dy * dy + dz * dz;
                if (distSq > 40 * 40) {
                    ci.cancel();
                }
            }
        }
    }
}