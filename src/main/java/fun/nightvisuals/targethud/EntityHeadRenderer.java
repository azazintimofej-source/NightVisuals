package fun.nightvisuals.targethud;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;

public class EntityHeadRenderer {
    private static final float HEAD_Z_LAYER = 1200.0f;

    public static void renderHead(DrawContext context, LivingEntity entity, int x, int y, int size) {
        if (entity == null || context == null) return;

        context.getMatrices().push();
        try {
            context.getMatrices().translate(0.0f, 0.0f, HEAD_Z_LAYER);

            if (entity instanceof PlayerEntity) {
                drawPlayerHead(context, (PlayerEntity) entity, x, y, size);
            } else {
                drawMobTexture(context, entity, x, y, size);
            }

            context.draw();
        } catch (Exception ignored) {
        } finally {
            context.getMatrices().pop();
        }
    }

    private static void drawPlayerHead(DrawContext context, PlayerEntity player, int x, int y, int size) {
        Identifier skin = null;

        try {
            if (player instanceof AbstractClientPlayerEntity clientPlayer) {
                skin = clientPlayer.getSkinTextures().texture();
            }
            if (skin == null) {
                skin = DefaultSkinHelper.getSkinTextures(player.getUuid()).texture();
            }
        } catch (Exception e) {
            try {
                skin = DefaultSkinHelper.getSkinTextures(player.getUuid()).texture();
            } catch (Exception ignored) {
                return;
            }
        }

        if (skin == null) return;

        RenderSystem.enableBlend();
        context.drawTexture(RenderLayer::getGuiTextured, skin, x, y, 8.0F, 8.0F, size, size, 8, 8, 64, 64);
        context.drawTexture(RenderLayer::getGuiTextured, skin, x, y, 40.0F, 8.0F, size, size, 8, 8, 64, 64);
    }

    @SuppressWarnings("unchecked")
    private static void drawMobTexture(DrawContext context, LivingEntity entity, int x, int y, int size) {
        MinecraftClient mc = MinecraftClient.getInstance();

        try {
            EntityRenderer<?, ?> rawRenderer = mc.getEntityRenderDispatcher().getRenderer(entity);
            if (!(rawRenderer instanceof LivingEntityRenderer<?, ?, ?> livingRenderer)) return;

            LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?> renderer =
                    (LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?>) livingRenderer;

            LivingEntityRenderState state =
                    (LivingEntityRenderState) renderer.getAndUpdateRenderState(entity, mc.getRenderTickCounter().getTickDelta(true));
            Identifier texture = renderer.getTexture(state);

            if (texture != null) {
                RenderSystem.enableBlend();
                context.drawTexture(RenderLayer::getGuiTextured, texture, x, y, 8.0F, 8.0F, size, size, 8, 8, 64, 64);
            }
        } catch (Exception ignored) {
        }
    }
}
