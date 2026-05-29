package fun.nightvisuals.module.render;

import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.settings.NumberSetting;
import net.minecraft.client.MinecraftClient;

@ModuleRegister(name = "FullBright", description = "Убирает все затемнения", category = Module.Category.RENDER)
public class FullBright extends Module {

    public static NumberSetting gamma = new NumberSetting("Гамма", 10.0f, 1.0f, 15.0f, 0.5f);

    public FullBright() {
        addSettings(gamma);
    }
}