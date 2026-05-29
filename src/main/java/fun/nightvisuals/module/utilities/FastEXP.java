package fun.nightvisuals.module.utilities;

import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.settings.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ExperienceBottleItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;

@ModuleRegister(name = "FastEXP", description = "Быстрое использование пузырьков опыта", category = Module.Category.UTILITIES)
public class FastEXP extends Module {

    public static NumberSetting speed = new NumberSetting("Скорость", 4f, 1f, 20f, 1f);

    public FastEXP() {
        addSettings(speed);
    }

    @Override
    public void onTick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.interactionManager == null) return;

        if (!mc.options.useKey.isPressed()) return;

        ItemStack mainHand = mc.player.getMainHandStack();
        ItemStack offHand = mc.player.getOffHandStack();

        Hand hand = null;
        if (mainHand.getItem() instanceof ExperienceBottleItem) {
            hand = Hand.MAIN_HAND;
        } else if (offHand.getItem() instanceof ExperienceBottleItem) {
            hand = Hand.OFF_HAND;
        }

        if (hand == null) return;

        int times = (int) speed.getFloat();
        for (int i = 0; i < times; i++) {
            mc.interactionManager.interactItem(mc.player, hand);
        }
    }
}