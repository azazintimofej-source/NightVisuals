package fun.nightvisuals.module.utilities;

import fun.nightvisuals.integration.discordrpc.DiscordRPCManager;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;

@ModuleRegister(name = "DiscordRPC", description = "Показывает NightVisuals в Discord", category = Module.Category.UTILITIES)
public class DiscordRPC extends Module {

    @Override
    public void onEnable() {
        DiscordRPCManager.init();
        DiscordRPCManager.forceUpdate();
    }

    @Override
    public void onDisable() {
        DiscordRPCManager.shutdown();
    }
}
