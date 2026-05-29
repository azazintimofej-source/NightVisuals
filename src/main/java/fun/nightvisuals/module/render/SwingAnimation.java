package fun.nightvisuals.module.render;

import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.ModeSetting;
import fun.nightvisuals.settings.NumberSetting;
import fun.nightvisuals.utils.SwingState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ChargedProjectilesComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.consume.UseAction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

@ModuleRegister(name = "SwingAnimation", description = "Визуальные анимации", category = Module.Category.RENDER)
public class SwingAnimation extends Module {

    public static ModeSetting mode = new ModeSetting("Режим", "360", "360", "Наклон", "Обычный");
    public static NumberSetting swingSpeed = new NumberSetting("Скорость", 0.5f, 0.1f, 2.0f, 0.1f);
    public static NumberSetting tiltHitHeight = new NumberSetting("Наклон вниз", 0.3f, 0.0f, 2.0f, 0.05f);
    public static NumberSetting swingPower = new NumberSetting("Сила", 1.0f, 0.1f, 3.0f, 0.1f);
    public static NumberSetting itemScale = new NumberSetting("Размер предмета", 1.0f, 0.5f, 1.8f, 0.05f);
    public static NumberSetting maxSwingProgress = new NumberSetting("Макс. прогресс", 0.85f, 0.5f, 1.0f, 0.01f);
    public static BooleanSetting customHand = new BooleanSetting("Кастом рука", false);
    public static NumberSetting handX = new NumberSetting("X", 0.0f, -1.5f, 1.5f, 0.05f);
    public static NumberSetting handY = new NumberSetting("Y", 0.0f, -1.5f, 1.5f, 0.05f);
    public static NumberSetting handZ = new NumberSetting("Z", 0.0f, -1.5f, 1.5f, 0.05f);

    private static final float DEFAULT_HIT_ROT_X = -90.0f;
    private static final float DEFAULT_HIT_ROT_Y = -15.0f;
    private static final float DEFAULT_HIT_ROT_Z = -25.0f;

    public SwingAnimation() {
        handX.setVisible(() -> customHand.getValue());
        handY.setVisible(() -> customHand.getValue());
        handZ.setVisible(() -> customHand.getValue());
        tiltHitHeight.setVisible(() -> mode.getMode().equals("Наклон"));
        addSettings(mode, swingSpeed, swingPower, itemScale, maxSwingProgress, tiltHitHeight,
                customHand, handX, handY, handZ);
    }

    private static boolean isCrossbowCharged(ItemStack stack) {
        if (!stack.isOf(Items.CROSSBOW)) return false;
        ChargedProjectilesComponent comp = stack.get(DataComponentTypes.CHARGED_PROJECTILES);
        return comp != null && !comp.isEmpty();
    }

    public static void applyAnimation(MatrixStack matrices, float swingProgress, ItemStack stack) {
        if (!ConfigFetcher.getBool("swingAnimation")) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || stack == null || stack.isEmpty()) return;

        if (mc.player.isUsingItem()) {
            UseAction action = mc.player.getActiveItem().getUseAction();
            if (action != UseAction.BLOCK) return;
        }

        if (isCrossbowCharged(stack)) return;

        if (customHand.getValue()) {
            matrices.translate(handX.getFloat(), handY.getFloat(), handZ.getFloat());
        }
        if (itemScale.getFloat() != 1.0f) {
            float scale = itemScale.getFloat();
            matrices.scale(scale, scale, scale);
        }

        float power = swingPower.getFloat();

        switch (mode.getMode()) {
            case "360": {
                float curve = MathHelper.sin(swingProgress * (float) Math.PI);
                float vanillaSide = -0.4f * curve;
                float vanillaLift = 0.2f * MathHelper.sin(swingProgress * ((float) Math.PI * 2.0f));
                float vanillaForward = -0.2f * curve;
                matrices.translate(-vanillaSide, -vanillaLift, -vanillaForward);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(swingProgress * -360.0f));
                break;
            }
            case "Наклон": {
                float hitDepth = tiltHitHeight.getFloat();
                matrices.translate(0.0f, -0.1f, -0.2f);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-116.0f));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(12.0f));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(67.0f));

                if (swingProgress > 0.001f) {
                    float arc = MathHelper.sin(swingProgress * (float) Math.PI);
                    float tilt = arc * 90.0f * hitDepth * power;
                    matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-tilt));
                }
                break;
            }
            case "Обычный": {
                float sqrtSmooth = MathHelper.sqrt(swingProgress);
                float vanillaSide = -0.4f * MathHelper.sin(sqrtSmooth * (float) Math.PI);
                float vanillaLift = 0.2f * MathHelper.sin(sqrtSmooth * ((float) Math.PI * 2.0f));
                float vanillaForward = -0.2f * MathHelper.sin(swingProgress * (float) Math.PI);
                matrices.translate(-vanillaSide, -vanillaLift, -vanillaForward);

                if (SwingState.isNonBlockSwing) {
                    float compensate = MathHelper.sin(sqrtSmooth * (float) Math.PI);
                    matrices.translate(0.0f, compensate * 0.1f, compensate * 0.2f);
                }

                float clampedProgress = Math.min(swingProgress, 0.12f);
                float raw = MathHelper.sin(clampedProgress * (float) Math.PI * 2.0f);
                float intensity = raw * 0.015f * power;

                float pitch = mc.player.getPitch(1.0f);
                float pitchFactor = MathHelper.clamp(-pitch / 90.0f, 0.0f, 1.0f);
                matrices.translate(0.0f, 0.06f * intensity * pitchFactor, 0.04f * intensity * pitchFactor);

                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees((DEFAULT_HIT_ROT_X / 2.0f) * intensity));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((DEFAULT_HIT_ROT_Y / 2.0f) * intensity));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((DEFAULT_HIT_ROT_Z / 2.0f) * intensity));
                break;
            }
        }
    }
}
