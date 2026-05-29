package fun.nightvisuals.module.utilities;

import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.settings.NumberSetting;
import net.minecraft.client.MinecraftClient;

@ModuleRegister(name = "ShiftTab", description = "Авто-присед при крите", category = Module.Category.UTILITIES)
public class ShiftTab extends Module {

    public static NumberSetting duration = new NumberSetting("Длительность", 3f, 1f, 10f, 1f);

    private int crouchTicks = 0;

    public ShiftTab() {
        addSettings(duration);
    }

    @Override
    public void onTick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;

        if (crouchTicks > 0) {
            mc.options.sneakKey.setPressed(true);
            crouchTicks--;
            if (crouchTicks == 0) {
                mc.options.sneakKey.setPressed(false);
            }
        }
    }

    public void onCritHit() {
        if (!isEnabled()) return;
        crouchTicks = (int) duration.getFloat();
    }
}