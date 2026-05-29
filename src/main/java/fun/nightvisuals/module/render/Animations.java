package fun.nightvisuals.module.render;

import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.settings.BooleanSetting;
import net.minecraft.util.math.MathHelper;

@ModuleRegister(name = "Animations", description = "Плавные анимации GUI", category = Module.Category.RENDER)
public class Animations extends Module {
    public static final BooleanSetting hotbar = new BooleanSetting("Плавная анимация хотбара", true);
    public static final BooleanSetting tab = new BooleanSetting("Плавная анимация таба", true);
    public static final BooleanSetting chat = new BooleanSetting("Плавная анимация чата", true);

    private float chatAnimProgress = 0.0f;
    private boolean chatIsOpen = false;

    public Animations() {
        addSettings(hotbar, tab, chat);
    }

    @Override
    public void onDisable() {
        super.onDisable();
        resetChat();
    }

    private void resetChat() {
        chatAnimProgress = 0.0f;
        chatIsOpen = false;
    }

    public static float smooth(float current, float target, float speedPerSecond, long deltaMs) {
        if (deltaMs <= 0) return current;
        float dt = deltaMs / 1000.0f;
        float blend = 1.0f - (float) Math.exp(-speedPerSecond * dt);
        float result = MathHelper.lerp(blend, current, target);
        return Math.abs(result - target) < 0.001f ? target : result;
    }

    public static float smooth(float current, float target, float speedPerSecond, float tickDelta) {
        if (tickDelta <= 0.001f) return current;
        float dt = tickDelta * 0.05f;
        float blend = 1.0f - (float) Math.exp(-speedPerSecond * dt);
        float result = MathHelper.lerp(blend, current, target);
        return Math.abs(result - target) < 0.001f ? target : result;
    }
}