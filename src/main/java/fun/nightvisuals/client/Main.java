package fun.nightvisuals.client;

import net.fabricmc.api.ClientModInitializer;

public class Main implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        new NightVisuals().onInitializeClient();
    }
}