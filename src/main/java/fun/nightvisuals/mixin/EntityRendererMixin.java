package fun.nightvisuals.mixin;

import fun.nightvisuals.module.ModuleManager;
import fun.nightvisuals.module.hud.ItemESP;
import fun.nightvisuals.module.visuals.ChinaHat;
import fun.nightvisuals.render.core.MixinRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public class EntityRendererMixin {

    @Inject(method = "renderLabelIfPresent", at = @At("TAIL"), cancellable = true)
    private void onRenderLabel(EntityRenderState state, Text text,
                               MatrixStack matrices, VertexConsumerProvider vertexConsumers,
                               int light, CallbackInfo ci) {
        // ItemESP
        ItemESP esp = ModuleManager.getModule(ItemESP.class);
        if (esp != null && esp.isEnabled()) {
            Entity entity = MixinRenderContext.getAnyEntity();
            if (entity instanceof ItemEntity) {
                ci.cancel();
                return;
            }
        }

        // SelfNametag
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || state.nameLabelPos == null || state.displayName == null) return;

        if (!state.displayName.getString().equals(mc.player.getName().getString())) return;

        ChinaHat chinaHat = ModuleManager.getModule(ChinaHat.class);
        if (chinaHat == null || !chinaHat.isEnabled()) return;

        boolean isSneaking = mc.player.isSneaking();
        boolean hasHelmet = !mc.player.getEquippedStack(EquipmentSlot.HEAD).isEmpty();

        float hatHeight = chinaHat.size.getFloat() * 0.7f;
        if (isSneaking) hatHeight += 0.3f;
        if (hasHelmet)  hatHeight += 0.06f;

        state.nameLabelPos = state.nameLabelPos.add(0, hatHeight, 0);
    }
}