package fun.nightvisuals.module.render;

import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.ModeSetting;
import fun.nightvisuals.settings.NumberSetting;
import fun.nightvisuals.sounds.ModSounds;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;

@ModuleRegister(name = "HitSounds", description = "Звуки при ударе", category = Module.Category.RENDER)
public class HitSounds extends Module {

    public static ModeSetting soundMode = new ModeSetting("Звук", "Hit1",
            "Bell", "Bonk", "Bubble", "Hit1", "Hit2", "Pop");

    public static BooleanSetting onlyCrit = new BooleanSetting("Только при крите", false);
    public static BooleanSetting mobHit = new BooleanSetting("На мобов", true);

    public static NumberSetting volume = new NumberSetting("Громкость", 0.8f, 0.1f, 1.0f, 0.1f);
    public static NumberSetting pitchRandom = new NumberSetting("Рандом тона", 0.1f, 0.0f, 0.5f, 0.05f);

    public HitSounds() {
        addSettings(soundMode, onlyCrit, mobHit, volume, pitchRandom);
    }

    public void onHit() {
        if (!this.isEnabled()) return;
        if (!ConfigFetcher.getBool("hitSounds")) return;

        String selected = soundMode.getMode().toLowerCase();

        SoundEvent sound = switch (selected) {
            case "bell"   -> ModSounds.BELL;
            case "bonk"   -> ModSounds.BONK;
            case "bubble" -> ModSounds.BUBBLE;
            case "hit1"   -> ModSounds.HIT1;
            case "hit2"   -> ModSounds.HIT2;
            case "pop"    -> ModSounds.POP;
            default       -> ModSounds.HIT1;
        };

        float p = 1.0f + ((float) Math.random() * pitchRandom.getFloat() * 2 - pitchRandom.getFloat());
        float v = volume.getFloat();

        MinecraftClient.getInstance().execute(() -> {
            MinecraftClient.getInstance().getSoundManager().play(
                    PositionedSoundInstance.master(sound, p, v)
            );
        });
    }
}