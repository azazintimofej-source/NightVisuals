package fun.nightvisuals.gui;

import fun.nightvisuals.module.Module;
import fun.nightvisuals.render.animation.AnimationUtils;
import fun.nightvisuals.render.color.AnimatedColor;

public class ModuleCard {
    private final Module module;

    public final AnimationUtils.Spring toggleAnim  = new AnimationUtils.Spring(0f, 160f, 16f);
    public final AnimationUtils.Spring hoverAnim   = AnimationUtils.Spring.bouncy();
    public final AnimationUtils.Spring pressAnim   = AnimationUtils.Spring.snappy();
    public final AnimationUtils.Spring appearAnim  = AnimationUtils.Spring.smooth();
    public final AnimatedColor colorAnim;

    public float x, y;

    public ModuleCard(Module module, int accent) {
        this.module = module;
        this.colorAnim = new AnimatedColor(accent, 0.06f);
        appearAnim.setValue(0f);
        appearAnim.setTarget(1f);
    }

    public Module getModule() { return module; }

    public void updateAnimations(boolean isHovered, float t, int accent) {
        toggleAnim.setTarget(module.isEnabled() ? 1f : 0f);
        toggleAnim.update();

        hoverAnim.setTarget(isHovered ? 1f : 0f);
        hoverAnim.update();

        pressAnim.update();
        appearAnim.update();

        colorAnim.setTarget(accent);
        colorAnim.tick();
    }
}
