package fun.nightvisuals.render.effects.jump;

import fun.nightvisuals.module.visuals.JumpCircles;
import net.minecraft.client.util.math.MatrixStack;

public final class JumpLandingModeRenderer {
    private JumpLandingModeRenderer() {}

    public static void render(JumpCircles module, MatrixStack ms, JumpLandingVisualState state) {
        String mode = module.mode.getMode();

        switch (mode) {
            case "Спираль" -> JumpLandingSpiralRenderer.render(
                    ms, state.progress(),
                    module.thicknessLines.getFloat(),
                    module.radius.getFloat(),
                    module.colorStart.getColor(),
                    module.colorEnd.getColor(),
                    module.useGradient.get()
            );
            case "Орбита" -> JumpLandingOrbitGlyphRenderer.render(
                    ms,
                    module.radius.getFloat(),
                    state.progress(),
                    module.domeEffect.get(),
                    state.red(), state.green(), state.blue(), state.alpha()
            );
            default -> renderRingMode(module, ms, state);
        }
    }

    private static void renderRingMode(JumpCircles module, MatrixStack ms, JumpLandingVisualState state) {
        var matrix = ms.peek().getPositionMatrix();

        if (module.jagged.get()) {
            JumpLandingRingRenderer.renderJagged(
                    matrix,
                    state.radius(),
                    state.red(), state.green(), state.blue(), state.alpha()
            );
        } else {
            JumpLandingRingRenderer.renderSmooth(
                    matrix,
                    state.radius(),
                    module.thicknessLines.getFloat(),
                    state.red(), state.green(), state.blue(), state.alpha()
            );
        }
    }
}