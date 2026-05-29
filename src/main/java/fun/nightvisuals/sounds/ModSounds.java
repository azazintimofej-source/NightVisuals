package fun.nightvisuals.sounds;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public class ModSounds {

    public static final SoundEvent BELL   = registerSound("bell");
    public static final SoundEvent BONK   = registerSound("bonk");
    public static final SoundEvent BUBBLE = registerSound("bubble");
    public static final SoundEvent HIT1   = registerSound("hit1");
    public static final SoundEvent HIT2   = registerSound("hit2");
    public static final SoundEvent POP    = registerSound("pop");

    private static SoundEvent registerSound(String name) {
        Identifier id = Identifier.of("nightvisuals", name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    public static void initialize() {
        // Пусто
    }
}