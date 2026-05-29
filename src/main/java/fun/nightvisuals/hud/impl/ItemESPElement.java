package fun.nightvisuals.hud.impl;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.event.impl.EventRenderWorld;
import fun.nightvisuals.hud.HudElement;
import fun.nightvisuals.module.hud.ItemESP;
import fun.nightvisuals.module.render.ClientColor;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.render.Render;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.RaycastContext;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static fun.nightvisuals.render.font.UIFont.fontSmall;

public class ItemESPElement implements HudElement {
    private static final Map<String, Vec3d> smoothedPositions = new HashMap<>();
    private static final Map<String, Float> visibilityAlpha = new HashMap<>();
    private static final int CUSTOM_TEXT_COLOR = 0xFFFFFFFF;

    private static final List<LabelData> pendingLabels = new ArrayList<>();

    public static void renderWorld(EventRenderWorld event) {
        pendingLabels.clear();

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;
        if (mc.currentScreen != null && !(mc.currentScreen instanceof ChatScreen)) return;
        if (fontSmall == null) return;
        if (!ConfigFetcher.getBool("itemESP")) return;

        float tickDelta = event.getPartialTicks();
        Vec3d cameraPos = event.getCameraPos();

        boolean thirdPerson = !mc.options.getPerspective().isFirstPerson();
        Vec3d rayOrigin = thirdPerson
                ? mc.player.getCameraPosVec(tickDelta)
                : cameraPos;

        Map<String, ItemLabelGroup> groups = new HashMap<>();
        Map<String, Vec3d> nextSmoothedPositions = new HashMap<>();

        for (var entity : mc.world.getEntities()) {
            if (!(entity instanceof ItemEntity item) || !item.isAlive()) continue;

            ItemStack stack = item.getStack();
            if (stack.isEmpty()) continue;

            double distance = item.squaredDistanceTo(mc.player);
            double maxDist = ItemESP.maxDistance.getFloat() * ItemESP.maxDistance.getFloat();
            if (distance > maxDist) continue;

            double itemX = lerp(item.prevX, item.getX(), tickDelta);
            double itemY = lerp(item.prevY, item.getY(), tickDelta);
            double itemZ = lerp(item.prevZ, item.getZ(), tickDelta);
            BlockPos groupPos = item.getBlockPos();
            String itemName = stack.getItem().getName(stack).getString();
            String groupId = groupPos.toShortString() + "|" + itemName;

            ItemLabelGroup group = groups.computeIfAbsent(groupId, ignored -> new ItemLabelGroup(groupPos, itemName));
            group.add(item, stack, itemX, itemY, itemZ);
        }

        for (ItemLabelGroup group : groups.values()) {
            String groupKey = group.getKey();
            Vec3d targetPos = new Vec3d(group.center.x, group.renderY, group.center.z);
            Vec3d previousPos = smoothedPositions.getOrDefault(groupKey, targetPos);
            Vec3d smoothPos = new Vec3d(
                    MathHelper.lerp(0.78, previousPos.x, targetPos.x),
                    MathHelper.lerp(0.84, previousPos.y, targetPos.y),
                    MathHelper.lerp(0.78, previousPos.z, targetPos.z)
            );
            nextSmoothedPositions.put(groupKey, smoothPos);

            Vec3d screenPos = worldToScreen(smoothPos, cameraPos);
            if (screenPos == null) continue;

            boolean visible = isVisible(rayOrigin, smoothPos);
            float prevAlpha = visibilityAlpha.getOrDefault(groupKey, visible ? 1f : 0f);
            float targetAlpha = visible ? 1f : 0f;
            float currentAlpha = MathHelper.lerp(0.06f, prevAlpha, targetAlpha);
            visibilityAlpha.put(groupKey, currentAlpha);

            if (currentAlpha < 0.01f) continue;

            pendingLabels.add(new LabelData(
                    group.primaryName,
                    group.totalCount,
                    (float) screenPos.x,
                    (float) screenPos.y,
                    (float) mc.player.getPos().distanceTo(smoothPos),
                    currentAlpha
            ));
        }

        smoothedPositions.clear();
        smoothedPositions.putAll(nextSmoothedPositions);
        visibilityAlpha.keySet().retainAll(nextSmoothedPositions.keySet());
    }

    public static void render2D(DrawContext dc) {
        if (fontSmall == null || pendingLabels.isEmpty()) return;

        Render.setCurrentDrawContext(dc);
        try {
            for (LabelData label : pendingLabels) {

                float maxDist = ItemESP.maxDistance.getFloat();
                float distFade = 1.0f - MathHelper.clamp((label.distance - maxDist * 0.7f) / (maxDist * 0.3f), 0f, 1f);

                float alphaMul = ItemESP.bgAlpha.getFloat() * distFade * label.visAlpha();
                float textAlpha = distFade * label.visAlpha();

                String countLabel = ItemESP.showCount.get() && label.count > 1 ? " x" + label.count : "";
                String fullText = label.name + countLabel;

                float textW = fontSmall.getWidth(fullText);
                float textH = fontSmall.getHeight();

                float padX = 6f;
                float padY = 4f;

                float boxW = textW + padX * 2f;
                float boxH = textH + padY * 2f;

                float boxX = label.screenX - boxW / 2f;
                float boxY = label.screenY - boxH;

                int baseColor = ItemESP.useClientColor.get() ? ClientColor.getPanelColor() : ItemESP.color.getColor();
                int panel = ItemESP.useClientColor.get() ? ClientColor.getPanelColor() : mix(baseColor, 0xFF000000, 0.78f);
                int outlineBase = ItemESP.useClientColor.get() ? ClientColor.getCardColor() : mix(baseColor, 0xFFFFFFFF, 0.22f);
                int textColor = ItemESP.useClientColor.get() ? ClientColor.getTextColor() : CUSTOM_TEXT_COLOR;

                int bgWithAlpha = (panel & 0x00FFFFFF) | (((int) (235f * alphaMul) & 0xFF) << 24);
                int cardOutline = (outlineBase & 0x00FFFFFF) | (((int) (145f * alphaMul) & 0xFF) << 24);
                int text = (textColor & 0x00FFFFFF) | (((int) (255f * textAlpha) & 0xFF) << 24);

                Render.shadow(dc, boxX - 2f, boxY - 1.5f, boxW + 4f, boxH + 3f, 8f,
                        (0x000000) | (((int) (80f * alphaMul) & 0xFF) << 24));

                Render.roundedRect(dc, boxX, boxY, boxW, boxH, 6f, bgWithAlpha);
                Render.roundedRect(dc, boxX - 0.5f, boxY - 0.5f, boxW + 1f, boxH + 1f, 6.5f, cardOutline);

                RenderSystem.setShaderColor(1f, 1f, 1f, textAlpha);
                fontSmall.draw(dc, fullText, boxX + padX, boxY + padY, text);
                RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            }
        } finally {
            Render.clearCurrentDrawContext();
        }
    }

    private static Vec3d worldToScreen(Vec3d worldPos, Vec3d cameraPos) {
        MinecraftClient mc = MinecraftClient.getInstance();

        Vector3f relPos = new Vector3f(
                (float) (worldPos.x - cameraPos.x),
                (float) (worldPos.y - cameraPos.y),
                (float) (worldPos.z - cameraPos.z)
        );

        Matrix4f modelView = new Matrix4f(RenderSystem.getModelViewMatrix());
        Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());

        Vector4f clipPos = new Vector4f(relPos.x, relPos.y, relPos.z, 1.0f);
        clipPos.mul(modelView);
        clipPos.mul(projection);

        if (clipPos.w <= 0.0f) return null;

        float ndcX = clipPos.x / clipPos.w;
        float ndcY = clipPos.y / clipPos.w;

        int width = mc.getWindow().getScaledWidth();
        int height = mc.getWindow().getScaledHeight();

        float screenX = (ndcX + 1.0f) / 2.0f * width;
        float screenY = (1.0f - ndcY) / 2.0f * height;

        return new Vec3d(screenX, screenY, 0);
    }

    @SuppressWarnings("SpellCheckingInspection")
    private static double lerp(double prev, double current, float tickDelta) {
        return prev + (current - prev) * tickDelta;
    }

    private static int mix(int base, int accent, float factor) {
        factor = Math.max(0f, Math.min(1f, factor));
        int br = (base >> 16) & 0xFF, bg = (base >> 8) & 0xFF, bb = base & 0xFF;
        int ar = (accent >> 16) & 0xFF, ag = (accent >> 8) & 0xFF, ab = accent & 0xFF;
        return 0xFF000000 | (((int)(br + (ar - br) * factor)) << 16) | (((int)(bg + (ag - bg) * factor)) << 8) | ((int)(bb + (ab - bb) * factor));
    }

    @Override public void render(DrawContext context) {
        ItemESP module = fun.nightvisuals.module.ModuleManager.getModule(ItemESP.class);
        if (module != null && module.isEnabled()) {
            render2D(context);
        }
    }

    @Override public void updateDragging(int mouseX, int mouseY) {}
    @Override public int getX() { return 0; }
    @Override public int getY() { return 0; }
    @Override public int getWidth() { return 0; }
    @Override public int getHeight() { return 0; }
    @Override public void setX(int x) {}
    @Override public void setY(int y) {}
    @Override public String getName() { return "ItemESP"; }

    private record LabelData(String name, int count, float screenX, float screenY, float distance, float visAlpha) {}

    private static class ItemLabelGroup {
        private final BlockPos blockPos;
        private final String primaryName;
        private int totalCount = 0;
        private Vec3d center = Vec3d.ZERO;
        private double renderY = 0.0;
        private double sumX = 0.0, sumZ = 0.0;
        private int entries = 0;

        private ItemLabelGroup(BlockPos blockPos, String primaryName) {
            this.blockPos = blockPos;
            this.primaryName = primaryName;
        }

        private String getKey() { return blockPos.toShortString() + "|" + primaryName; }

        private void add(ItemEntity item, ItemStack stack, double x, double y, double z) {
            totalCount += stack.getCount();
            double clampedX = MathHelper.clamp(x, blockPos.getX() + 0.22, blockPos.getX() + 0.78);
            double clampedZ = MathHelper.clamp(z, blockPos.getZ() + 0.22, blockPos.getZ() + 0.78);
            sumX += clampedX;
            sumZ += clampedZ;
            entries++;
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.world == null) return;
            BlockState blockState = client.world.getBlockState(blockPos);
            VoxelShape shape = blockState.getCollisionShape(client.world, blockPos);
            double topY = blockPos.getY();
            if (!shape.isEmpty()) topY += shape.getBoundingBox().maxY;
            else { float fluidHeight = blockState.getFluidState().getHeight(); if (fluidHeight > 0f) topY += fluidHeight; }
            double candidateY = Math.max(y + item.getHeight(), topY) + 0.52;
            renderY = Math.max(renderY, candidateY);
            center = new Vec3d(sumX / entries, Math.max(y + item.getHeight() * 0.5, renderY - 0.24), sumZ / entries);
        }
    }

    private static boolean isVisible(Vec3d cameraPos, Vec3d targetPos) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return false;
        return mc.world.raycast(new RaycastContext(
                cameraPos, targetPos,
                RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE,
                mc.player
        )).getType() == HitResult.Type.MISS;
    }
}