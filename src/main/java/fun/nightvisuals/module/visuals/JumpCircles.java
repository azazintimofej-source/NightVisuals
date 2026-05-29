package fun.nightvisuals.module.visuals;

import fun.nightvisuals.event.Event;
import fun.nightvisuals.event.impl.EventRender3D;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.render.effects.jump.JumpCircleRenderState;
import fun.nightvisuals.render.effects.jump.JumpLandingEffectRenderer;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.ColorSetting;
import fun.nightvisuals.settings.ModeSetting;
import fun.nightvisuals.settings.NumberSetting;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

@ModuleRegister(
        name = "JumpCircles",
        description = "Эффекты кругов при прыжке",
        category = Module.Category.VISUALS
)
public class JumpCircles extends Module {

    public final ModeSetting mode = new ModeSetting("Тип", "Орбита",
            "Обычный", "Волна", "Спираль", "Орбита");
    public final BooleanSetting jagged       = new BooleanSetting("Зубастик", false);
    public final BooleanSetting domeEffect   = new BooleanSetting("Купол", true);
    public final BooleanSetting firstPerson  = new BooleanSetting("Видно от 1-го лица", true);

    public final BooleanSetting useGradient  = new BooleanSetting("Градиент", true);
    public final ColorSetting   singleColor  = new ColorSetting("Цвет", new Color(0, 180, 255).getRGB());
    public final ColorSetting   colorStart   = new ColorSetting("Цвет начала", new Color(0, 255, 255).getRGB());
    public final ColorSetting   colorEnd     = new ColorSetting("Цвет конца", new Color(255, 0, 255).getRGB());

    public final NumberSetting radius         = new NumberSetting("Радиус",        1.2f,  0.2f,  4.0f,  0.1f);
    public final NumberSetting thicknessLines = new NumberSetting("Толщина линий", 2.5f,  0.5f,  5.0f,  0.1f);
    public final NumberSetting lifeTime       = new NumberSetting("Время жизни",   800,   200,   3000,  50);

    private final List<JumpCircleRenderState> circles = new ArrayList<>();

    private boolean wasOnGround = true;

    public JumpCircles() {
        jagged.setVisible(() -> {
            String m = mode.getMode();
            return !m.equals("Спираль") && !m.equals("Орбита");
        });
        domeEffect.setVisible(() -> mode.getMode().equals("Орбита"));
        singleColor.setVisible(() -> !useGradient.get());
        colorStart.setVisible(useGradient::get);
        colorEnd.setVisible(useGradient::get);

        addSettings(mode, jagged, domeEffect, firstPerson,
                useGradient, singleColor, colorStart, colorEnd,
                radius, thicknessLines, lifeTime);
    }

    @Override
    public void onEvent(Event event) {
        if (!ConfigFetcher.getBool("jumpCircles")) return;
        if (event instanceof EventRender3D e) {
            render(e.getMatrixStack(), e.getCameraPos());
        }
    }

    @Override
    public void onTick() {
        if (!ConfigFetcher.getBool("jumpCircles")) return;
        if (mc.player == null) return;

        boolean onGround = mc.player.isOnGround();

        if (onGround && !wasOnGround) {
            circles.add(new JumpCircleRenderState(
                    mc.player.getPos().add(0, 0.05, 0)
            ));
        }
        wasOnGround = onGround;

        long now = System.currentTimeMillis();
        long maxLife = lifeTime.getInt();
        circles.removeIf(circle -> (now - circle.getStartTime()) > maxLife);
    }

    public void render(MatrixStack matrixStack, Vec3d camPos) {
        if (circles.isEmpty() || mc.player == null) return;
        if (!firstPerson.get() && mc.options.getPerspective().isFirstPerson()) return;

        JumpLandingEffectRenderer.render(this, circles, camPos);
    }
}